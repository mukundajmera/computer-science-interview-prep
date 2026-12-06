"""
Tests for the v2-extended track of rate-limiter (Python).

v2 adds a pluggable RateLimitAlgorithm (token bucket and sliding window log),
a richer RateLimitResult (retry_after_ms, algorithm_used, HTTP headers), a
window size on the config, and a factory. Before this change the v2 folder
held byte-identical copies of the v1 files, so sliding_window_log and
rate_limiter_factory could not be imported; these tests replace the old
tests that pinned that broken state.
"""
import importlib
import os
import sys
import unittest
from unittest import mock

V2_PATH = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-extended'))
RL_MODULES = ['rate_limit_config', 'token_bucket', 'rate_limiter',
              'sliding_window_log', 'sliding_window_counter',
              'weighted_permit_gate', 'rate_limiter_factory']


def load_v2():
    while V2_PATH in sys.path:
        sys.path.remove(V2_PATH)
    sys.path.insert(0, V2_PATH)
    for name in RL_MODULES:
        sys.modules.pop(name, None)
    return {n: importlib.import_module(n) for n in
            ('rate_limit_config', 'token_bucket', 'rate_limiter',
             'sliding_window_log', 'rate_limiter_factory')}


class Clock:
    def __init__(self, ms=1_000_000):
        self.ms = ms

    def time(self):
        return self.ms / 1000.0

    def advance(self, ms):
        self.ms += ms


class V2Case(unittest.TestCase):
    def setUp(self):
        self.m = load_v2()
        self.clock = Clock()
        for name in ('token_bucket', 'sliding_window_log'):
            patcher = mock.patch.object(self.m[name].time, 'time', self.clock.time)
            patcher.start()
            self.addCleanup(patcher.stop)


class TestV2Imports(V2Case):
    def test_every_v2_module_imports(self):
        for name in ('sliding_window_log', 'rate_limiter_factory'):
            self.assertIn(name, self.m)


class TestV2Config(V2Case):
    def test_per_second(self):
        c = self.m['rate_limit_config'].RateLimitConfig.per_second(5)
        self.assertEqual((c.bucket_capacity, c.max_requests, c.window_size_ms), (5, 5, 1000))
        self.assertEqual(c.refill_rate_per_ms, 0.005)

    def test_per_minute_uses_the_full_minute_as_capacity_and_window(self):
        c = self.m['rate_limit_config'].RateLimitConfig.per_minute(120)
        self.assertEqual((c.bucket_capacity, c.max_requests, c.window_size_ms), (120, 120, 60000))
        self.assertEqual(c.refill_rate_per_ms, 0.002)


class TestV2Result(V2Case):
    def test_headers_for_an_allowed_result(self):
        r = self.m['rate_limit_config'].RateLimitResult(True, 3, 5000)
        self.assertEqual(r.get_headers(), {"X-RateLimit-Remaining": "3", "X-RateLimit-Reset": "5"})
        self.assertEqual(r.retry_after_ms, 0)
        self.assertEqual(r.remaining_tokens, 3)

    def test_headers_for_a_rejected_result_include_retry_after(self):
        r = self.m['rate_limit_config'].RateLimitResult(False, 0, 9000, 2500, "X")
        self.assertEqual(r.get_headers(), {"X-RateLimit-Remaining": "0",
                                           "X-RateLimit-Reset": "9", "Retry-After": "2"})
        self.assertIn("algorithm=X", str(r))


class TestV2TokenBucket(V2Case):
    def limiter(self, n=2):
        return self.m['rate_limiter_factory'].RateLimiterFactory.per_second(n)

    def test_burst_then_reject_with_retry_after(self):
        lim = self.limiter(2)
        a, b, c = (lim.allow_request("c1") for _ in range(3))
        self.assertTrue(a.allowed and b.allowed)
        self.assertEqual((a.remaining_requests, b.remaining_requests), (1, 0))
        self.assertFalse(c.allowed)
        self.assertEqual(c.remaining_requests, 0)
        self.assertEqual(c.retry_after_ms, 500)
        self.assertEqual(c.reset_time_ms, self.clock.ms + 500)
        self.assertEqual(c.algorithm_used, "TokenBucket")

    def test_allowed_result_reports_reset_when_the_bucket_is_full(self):
        a = self.limiter(2).allow_request("c1")
        self.assertEqual(a.reset_time_ms, self.clock.ms + 1000)
        self.assertEqual(a.retry_after_ms, 0)

    def test_retry_after_counts_only_the_missing_part_of_a_token(self):
        lim = self.limiter(2)
        for _ in range(3):
            lim.allow_request("c1")
        self.clock.advance(250)  # 0.5 token back
        r = lim.allow_request("c1")
        self.assertFalse(r.allowed)
        self.assertEqual(r.retry_after_ms, 250)

    def test_refill_over_time(self):
        lim = self.limiter(2)
        for _ in range(3):
            lim.allow_request("c1")
        self.clock.advance(500)
        self.assertTrue(lim.allow_request("c1").allowed)
        self.assertFalse(lim.allow_request("c1").allowed)

    def test_refill_is_capped_at_capacity(self):
        lim = self.limiter(2)
        lim.allow_request("c1")
        self.clock.advance(10_000)
        self.assertEqual(lim.get_remaining_requests("c1"), 2)

    def test_clients_are_isolated_and_counted(self):
        lim = self.limiter(1)
        self.assertTrue(lim.allow_request("a").allowed)
        self.assertFalse(lim.allow_request("a").allowed)
        self.assertTrue(lim.allow_request("b").allowed)
        self.assertEqual(lim.client_count, 2)

    def test_remaining_does_not_consume_and_unknown_client_is_full(self):
        lim = self.limiter(3)
        self.assertEqual(lim.get_remaining_requests("new"), 3)
        self.assertEqual(lim.client_count, 0)
        lim.allow_request("a")
        self.assertEqual(lim.get_remaining_requests("a"), 2)
        self.assertEqual(lim.get_remaining_requests("a"), 2)

    def test_reset_client(self):
        lim = self.limiter(1)
        lim.allow_request("a")
        lim.reset_client("a")
        self.assertEqual(lim.client_count, 0)
        self.assertTrue(lim.allow_request("a").allowed)

    def test_empty_client_key_is_rejected(self):
        for key in ("", None):
            with self.assertRaises(ValueError):
                self.limiter().allow_request(key)

    def test_config_only_constructor_uses_a_token_bucket(self):
        m = self.m
        lim = m['rate_limiter'].RateLimiter(m['rate_limit_config'].RateLimitConfig.per_second(1))
        first = lim.allow_request("a")
        self.assertTrue(first.allowed)
        self.assertEqual(first.algorithm_used, "TokenBucket")
        self.assertFalse(lim.allow_request("a").allowed)

    def test_constructor_without_a_config_is_rejected(self):
        with self.assertRaises(ValueError):
            self.m['rate_limiter'].RateLimiter(self.m['token_bucket'].TokenBucket())

    def test_bucket_without_default_config_starts_full_from_the_limiter_config(self):
        m = self.m
        cfg = m['rate_limit_config'].RateLimitConfig.per_second(2)
        lim = m['rate_limiter'].RateLimiter(m['token_bucket'].TokenBucket(), cfg)
        self.assertEqual(lim.allow_request("a").remaining_requests, 1)

    def test_state_metadata(self):
        s = self.m['token_bucket'].TokenBucket(
            self.m['rate_limit_config'].RateLimitConfig.per_second(2)).create_initial_state()
        self.assertEqual(s.created_at, self.clock.ms)
        self.assertEqual(s.memory_usage, 48)
        self.assertEqual(s.tokens, 2)

    def test_sentinel_state_starts_full_and_does_not_refill_again_later(self):
        # A bucket with no default config creates a "not initialised" state. The
        # first call fills it from the limiter's config and stamps the refill time,
        # so a long gap before the first call does not count as elapsed time.
        m = self.m
        cfg = m['rate_limit_config'].RateLimitConfig(2, 0.001)
        bucket = m['token_bucket'].TokenBucket()
        state = bucket.create_initial_state()
        self.clock.advance(5000)
        got = [bucket.try_acquire(state, cfg).allowed for _ in range(3)]
        self.assertEqual(got, [True, True, False])

    def test_try_acquire_and_remaining_fall_back_to_the_default_config(self):
        m = self.m
        cfg = m['rate_limit_config'].RateLimitConfig.per_second(2)
        bucket = m['token_bucket'].TokenBucket(cfg)
        state = bucket.create_initial_state()
        self.assertEqual(bucket.try_acquire(state).remaining_requests, 1)
        self.clock.advance(100)  # 0.2 token back, so the config is actually read
        self.assertEqual(bucket.get_remaining_requests(state), 1)
        self.assertEqual(bucket.get_remaining_tokens(state), 1)

    def test_result_defaults(self):
        r = self.m['rate_limit_config'].RateLimitResult(True, 1, 2)
        self.assertEqual((r.retry_after_ms, r.algorithm_used), (0, "TokenBucket"))
        c = self.m['rate_limit_config'].RateLimitConfig(5, 0.005)
        self.assertEqual(c.window_size_ms, 1000)

    def test_per_minute_factory_config(self):
        lim = self.m['rate_limiter_factory'].RateLimiterFactory.per_minute(120)
        self.assertEqual(lim._config.window_size_ms, 60000)
        self.assertEqual(lim._config.refill_rate_per_ms, 0.002)
        for _ in range(121):
            lim.allow_request("a")
        self.clock.advance(500)  # 0.002 tokens/ms * 500 ms = 1 token
        self.assertTrue(lim.allow_request("a").allowed)
        self.assertFalse(lim.allow_request("a").allowed)


class TestV2SlidingWindowLog(V2Case):
    def limiter(self, n=3):
        m = self.m
        return m['rate_limiter_factory'].RateLimiterFactory.create_sliding_window_log_limiter(
            m['rate_limit_config'].RateLimitConfig.per_second(n))

    def test_allows_up_to_the_limit_then_rejects_with_retry_after(self):
        lim = self.limiter(3)
        results = []
        for _ in range(4):
            results.append(lim.allow_request("a"))
            self.clock.advance(100)
        self.assertEqual([r.allowed for r in results], [True, True, True, False])
        self.assertEqual([r.remaining_requests for r in results], [2, 1, 0, 0])
        last = results[3]
        self.assertEqual(last.algorithm_used, "SlidingWindowLog")
        # oldest request at t0 expires at t0 + 1000; now is t0 + 300
        self.assertEqual(last.reset_time_ms, 1_000_000 + 1000)
        self.assertEqual(last.retry_after_ms, 700)

    def test_allowed_result_reset_is_when_the_oldest_request_expires(self):
        lim = self.limiter(3)
        lim.allow_request("a")
        self.clock.advance(200)
        r = lim.allow_request("a")
        self.assertEqual(r.reset_time_ms, 1_000_000 + 1000)

    def test_first_allowed_result_reset_is_one_window_ahead(self):
        r = self.limiter(3).allow_request("a")
        self.assertEqual(r.reset_time_ms, 1_000_000 + 1000)
        self.assertEqual(r.retry_after_ms, 0)

    def test_old_requests_leave_the_window(self):
        lim = self.limiter(2)
        lim.allow_request("a")
        lim.allow_request("a")
        self.assertFalse(lim.allow_request("a").allowed)
        self.clock.advance(1001)
        self.assertTrue(lim.allow_request("a").allowed)

    def test_a_request_exactly_at_the_window_edge_still_counts(self):
        lim = self.limiter(1)
        lim.allow_request("a")
        self.clock.advance(1000)
        self.assertFalse(lim.allow_request("a").allowed)
        self.clock.advance(1)
        self.assertTrue(lim.allow_request("a").allowed)

    def test_no_burst_allowance_beyond_the_limit(self):
        lim = self.limiter(2)
        self.assertEqual(sum(lim.allow_request("a").allowed for _ in range(10)), 2)

    def test_remaining_requests(self):
        lim = self.limiter(3)
        self.assertEqual(lim.get_remaining_requests("a"), 3)
        lim.allow_request("a")
        self.assertEqual(lim.get_remaining_requests("a"), 2)
        self.clock.advance(1001)
        self.assertEqual(lim.get_remaining_requests("a"), 3)

    def test_remaining_requests_never_negative(self):
        lim = self.limiter(1)
        lim.allow_request("a")
        lim.allow_request("a")
        self.assertEqual(lim.get_remaining_requests("a"), 0)

    def test_clients_are_isolated_and_reset_works(self):
        lim = self.limiter(1)
        lim.allow_request("a")
        self.assertTrue(lim.allow_request("b").allowed)
        lim.reset_client("a")
        self.assertTrue(lim.allow_request("a").allowed)

    def test_wrong_state_type_is_rejected(self):
        m = self.m
        algo = m['sliding_window_log'].SlidingWindowLog()
        cfg = m['rate_limit_config'].RateLimitConfig.per_second(1)
        bad = m['token_bucket'].TokenBucket(cfg).create_initial_state()
        with self.assertRaises(ValueError):
            algo.try_acquire(bad, cfg)
        self.assertEqual(algo.get_remaining_requests(bad, cfg), 1)

    def test_state_metadata(self):
        state = self.m['sliding_window_log'].SlidingWindowLog().create_initial_state()
        self.assertEqual(state.created_at, self.clock.ms)
        self.assertEqual(state.memory_usage, 0)
        state.add_request(1)
        self.assertEqual(state.memory_usage, 8)


class TestV2Factory(V2Case):
    def test_per_minute_uses_a_token_bucket_with_the_full_minute_capacity(self):
        lim = self.m['rate_limiter_factory'].RateLimiterFactory.per_minute(120)
        self.assertEqual(sum(lim.allow_request("a").allowed for _ in range(130)), 120)

    def test_token_bucket_factory_method(self):
        m = self.m
        lim = m['rate_limiter_factory'].RateLimiterFactory.create_token_bucket_limiter(
            m['rate_limit_config'].RateLimitConfig.per_second(1))
        self.assertEqual(lim.allow_request("a").algorithm_used, "TokenBucket")


if __name__ == '__main__':
    unittest.main()
