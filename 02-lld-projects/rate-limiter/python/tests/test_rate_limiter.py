"""
Tests for the v1-basic track of rate-limiter (Python).

v1 is the token-bucket RateLimiter: per-client buckets, burst up to
capacity, constant refill, reset and client isolation.

The previous version of this file never imported the production code - it
simulated bucket arithmetic in plain loops ("Would call
limiter.allow_request()"), so it tested nothing. This rewrite exercises the
real v1 modules. Every class reloads the v1 modules with a purge loader so
the version under test is always v1-basic.
"""
import importlib
import os
import sys
import unittest

V1_PATH = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v1-basic'))
RL_MODULES = ['rate_limit_config', 'token_bucket', 'rate_limiter',
              'sliding_window_log', 'sliding_window_counter',
              'weighted_permit_gate', 'rate_limiter_factory']


def load_v1():
    while V1_PATH in sys.path:
        sys.path.remove(V1_PATH)
    sys.path.insert(0, V1_PATH)
    for name in RL_MODULES:
        sys.modules.pop(name, None)
    return (importlib.import_module('rate_limit_config'),
            importlib.import_module('token_bucket'),
            importlib.import_module('rate_limiter'))


class V1TestCase(unittest.TestCase):
    def setUp(self):
        self.config_mod, self.bucket_mod, self.limiter_mod = load_v1()

    def make_limiter(self, capacity=3, refill_per_ms=0.001):
        config = self.config_mod.RateLimitConfig(
            bucket_capacity=capacity, refill_rate_per_ms=refill_per_ms)
        return self.limiter_mod.RateLimiter(config)


class TestV1TokenBucketBurstAndRejection(V1TestCase):
    def test_burst_up_to_capacity_then_rejected(self):
        # Default refill is 1 token per 1000 ms, far too slow to add a
        # token between back-to-back calls.
        limiter = self.make_limiter(capacity=3)

        results = [limiter.allow_request("c1") for _ in range(4)]
        self.assertTrue(all(r.allowed for r in results[:3]))
        self.assertFalse(results[3].allowed)

        # Remaining tokens count down 2, 1, 0 on the allowed requests.
        self.assertEqual([r.remaining_tokens for r in results[:3]], [2, 1, 0])
        self.assertEqual(results[3].remaining_tokens, 0)

    def test_rejected_result_points_at_a_future_reset(self):
        limiter = self.make_limiter(capacity=1, refill_per_ms=0.001)
        self.assertTrue(limiter.allow_request("c1").allowed)
        rejected = limiter.allow_request("c1")
        self.assertFalse(rejected.allowed)
        # One token short at 0.001 tokens/ms means a ~1000 ms wait.
        self.assertGreater(rejected.reset_time_ms, 0)


class TestV1Refill(V1TestCase):
    def test_tokens_refill_with_elapsed_time(self):
        # Rate 0.001 tokens/ms (1 per second): a whole token needs 1000 ms
        # of real time, so wall-clock jitter between calls cannot add one.
        # Capacity 3 with 2 tokens due leaves headroom, so the exact
        # refill math (not just the cap) is asserted.
        limiter = self.make_limiter(capacity=3, refill_per_ms=0.001)
        self.assertTrue(limiter.allow_request("c1").allowed)
        self.assertTrue(limiter.allow_request("c1").allowed)
        self.assertTrue(limiter.allow_request("c1").allowed)
        self.assertFalse(limiter.allow_request("c1").allowed)

        # Move the client's last refill time 2000 ms into the past:
        # exactly 2 tokens are due. Deterministic, no sleeping.
        state = limiter._client_states["c1"]
        state.last_refill_time_ms -= 2000

        self.assertEqual(limiter.get_remaining_requests("c1"), 2)
        refilled = limiter.allow_request("c1")
        self.assertTrue(refilled.allowed)
        self.assertEqual(refilled.remaining_tokens, 1)
        self.assertTrue(limiter.allow_request("c1").allowed)
        self.assertFalse(limiter.allow_request("c1").allowed)

    def test_refill_is_capped_at_capacity(self):
        limiter = self.make_limiter(capacity=2, refill_per_ms=1.0)
        self.assertEqual(limiter.get_remaining_requests("c1"), 2)

        # A huge due amount still caps at capacity.
        limiter.allow_request("c1")
        limiter._client_states["c1"].last_refill_time_ms -= 100000
        self.assertEqual(limiter.get_remaining_requests("c1"), 2)


class TestV1Clients(V1TestCase):
    def test_empty_client_key_raises(self):
        limiter = self.make_limiter()
        with self.assertRaises(ValueError):
            limiter.allow_request("")
        with self.assertRaises(ValueError):
            limiter.allow_request(None)

    def test_clients_are_isolated(self):
        limiter = self.make_limiter(capacity=1)
        self.assertTrue(limiter.allow_request("a").allowed)
        self.assertFalse(limiter.allow_request("a").allowed)
        # A different client still has a full bucket.
        self.assertTrue(limiter.allow_request("b").allowed)
        self.assertEqual(limiter.client_count, 2)

    def test_reset_client_restores_quota(self):
        limiter = self.make_limiter(capacity=1)
        self.assertTrue(limiter.allow_request("a").allowed)
        self.assertFalse(limiter.allow_request("a").allowed)
        limiter.reset_client("a")
        self.assertTrue(limiter.allow_request("a").allowed)

    def test_unknown_client_has_full_remaining(self):
        limiter = self.make_limiter(capacity=4)
        self.assertEqual(limiter.get_remaining_requests("never-seen"), 4)
        # Peeking does not create state.
        self.assertEqual(limiter.client_count, 0)


class TestV1ConfigFactories(V1TestCase):
    def test_per_second(self):
        config = self.config_mod.RateLimitConfig.per_second(10)
        self.assertEqual(config.bucket_capacity, 10)
        self.assertAlmostEqual(config.refill_rate_per_ms, 0.01)

    def test_per_minute_burst_is_at_least_one(self):
        # Pinned as current behavior: per_minute bursts are
        # max(1, requests // 60), so 30/min still allows a burst of 1.
        config = self.config_mod.RateLimitConfig.per_minute(30)
        self.assertEqual(config.bucket_capacity, 1)
        self.assertAlmostEqual(config.refill_rate_per_ms, 0.0005)

        config120 = self.config_mod.RateLimitConfig.per_minute(120)
        self.assertEqual(config120.bucket_capacity, 2)


if __name__ == '__main__':
    unittest.main()
