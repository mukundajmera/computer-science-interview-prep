"""
Tests for the v3 DistributedRateLimiter: tiers, per-user and per-endpoint
limits, HTTP headers, metrics and the in-memory store.

The module reads time.time() directly, so each test swaps the module's
``time`` for a fake clock. Nothing sleeps.
"""

import importlib.util
import os
import sys
import types
import unittest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, '..', 'v3-production', 'distributed_limiter.py')
_spec = importlib.util.spec_from_file_location('distributed_limiter_v3', _PATH)
distributed_limiter_v3 = importlib.util.module_from_spec(_spec)
# dataclasses resolve string annotations through sys.modules, so register
# the module under its unique name before executing it.
sys.modules['distributed_limiter_v3'] = distributed_limiter_v3
_spec.loader.exec_module(distributed_limiter_v3)

DistributedRateLimiter = distributed_limiter_v3.DistributedRateLimiter
InMemoryRateLimitStore = distributed_limiter_v3.InMemoryRateLimitStore
TierConfig = distributed_limiter_v3.TierConfig


class FakeClock:
    """Controllable replacement for the time module (seconds)."""

    def __init__(self, start=1000000.0):
        self.now = start

    def time(self):
        return self.now

    def advance(self, seconds):
        self.now += seconds


class TestDistributedRateLimiterV3(unittest.TestCase):

    def setUp(self):
        self.clock = FakeClock()
        self._real_time = distributed_limiter_v3.time
        distributed_limiter_v3.time = types.SimpleNamespace(time=self.clock.time)
        self.limiter = DistributedRateLimiter(InMemoryRateLimitStore())

    def tearDown(self):
        distributed_limiter_v3.time = self._real_time

    def test_user_limit_counts_down_then_rejects_with_ttl(self):
        self.limiter.add_tier(TierConfig("tiny", 3, 60))
        decisions = [self.limiter.check_rate_limit("u", "tiny") for _ in range(4)]
        self.assertEqual([d.allowed for d in decisions], [True, True, True, False])
        self.assertEqual([d.remaining for d in decisions], [2, 1, 0, 0])
        self.assertTrue(all(d.limit == 3 and d.tier == "tiny" for d in decisions))
        self.assertIsNone(decisions[0].limited_by)
        rejected = decisions[3]
        self.assertEqual(rejected.limited_by, "user")
        self.assertEqual(rejected.retry_after_ms, rejected.reset_ms)
        self.assertEqual(rejected.reset_ms, 60000)  # clock is frozen
        self.assertEqual(decisions[0].retry_after_ms, 0)

    def test_users_and_tiers_are_counted_separately(self):
        # Both tiers allow five requests per window, so a user counter key
        # that dropped the tier would reject alice's sixth request overall.
        self.limiter.add_tier(TierConfig("a", 5, 60))
        self.limiter.add_tier(TierConfig("b", 5, 60))
        for _ in range(3):
            self.assertTrue(self.limiter.check_rate_limit("alice", "a").allowed)
        self.assertTrue(self.limiter.check_rate_limit("bob", "a").allowed)
        # Same user on another tier uses a different counter key.
        for _ in range(3):
            self.assertTrue(self.limiter.check_rate_limit("alice", "b").allowed)

    def test_default_tiers_carry_expected_limits(self):
        limits = {name: self.limiter.check_rate_limit("u", name).limit
                  for name in ("free", "basic", "premium", "enterprise")}
        self.assertEqual(limits, {"free": 100, "basic": 500,
                                  "premium": 2000, "enterprise": 10000})

    def test_unknown_tier_uses_free_limits_under_its_own_name(self):
        # Pinned as current behavior: an unknown tier name falls back to the
        # free limits, but the decision and counter key keep the requested
        # name.
        decision = self.limiter.check_rate_limit("u", "platinum")
        self.assertTrue(decision.allowed)
        self.assertEqual(decision.limit, 100)
        self.assertEqual(decision.tier, "platinum")

    def test_add_tier_overrides_an_existing_tier(self):
        self.limiter.add_tier(TierConfig("free", 1, 60))
        self.assertTrue(self.limiter.check_rate_limit("u", "free").allowed)
        self.assertFalse(self.limiter.check_rate_limit("u", "free").allowed)

    def test_endpoint_limit_is_ten_times_the_tier_and_shared_by_users(self):
        self.limiter.add_tier(TierConfig("tiny", 2, 60))  # endpoint limit 20
        allowed = 0
        last = None
        for i in range(11):  # 11 users x 2 requests = 22 endpoint hits
            for _ in range(2):
                last = self.limiter.check_rate_limit("user-%d" % i, "tiny", "/search")
                if last.allowed:
                    allowed += 1
        self.assertEqual(allowed, 20)
        self.assertFalse(last.allowed)
        self.assertEqual(last.limited_by, "endpoint")
        self.assertEqual(last.limit, 20)
        self.assertEqual(self.limiter.metrics.rejected_requests, 2)

    def test_user_rejection_does_not_touch_the_endpoint_counter(self):
        self.limiter.add_tier(TierConfig("tiny", 1, 60))
        self.limiter.check_rate_limit("u", "tiny", "/a")
        rejected = self.limiter.check_rate_limit("u", "tiny", "/a")
        self.assertEqual(rejected.limited_by, "user")
        store = self.limiter._store
        endpoint_counts = [v for k, v in store._counters.items() if ":endpoint:" in k]
        self.assertEqual(endpoint_counts, [1])

    def test_headers_for_allowed_and_rejected_decisions(self):
        self.limiter.add_tier(TierConfig("tiny", 1, 60))
        ok = self.limiter.check_rate_limit("u", "tiny")
        headers = ok.get_headers()
        self.assertEqual(headers["X-RateLimit-Limit"], "1")
        self.assertEqual(headers["X-RateLimit-Remaining"], "0")
        self.assertEqual(headers["X-RateLimit-Reset"], str(1000000000 + 60000))
        self.assertNotIn("Retry-After", headers)
        rejected = self.limiter.check_rate_limit("u", "tiny")
        rejected_headers = rejected.get_headers()
        self.assertEqual(rejected_headers["Retry-After"], "60")
        self.assertEqual(rejected_headers["X-RateLimit-Remaining"], "0")

    def test_remaining_header_never_goes_negative(self):
        decision = distributed_limiter_v3.RateLimitDecision(
            allowed=True, tier="t", limit=5, remaining=-3,
            reset_ms=0, retry_after_ms=0)
        self.assertEqual(decision.get_headers()["X-RateLimit-Remaining"], "0")

    def test_retry_after_header_truncates_to_whole_seconds(self):
        self.limiter.add_tier(TierConfig("tiny", 1, 60))
        self.limiter.check_rate_limit("u", "tiny")
        self.clock.advance(0.5)  # 500ms later, the key's ttl is 59500ms
        rejected = self.limiter.check_rate_limit("u", "tiny")
        self.assertEqual(rejected.retry_after_ms, 59500)
        self.assertEqual(rejected.get_headers()["Retry-After"], "59")

    def test_metrics_count_requests_and_rejections(self):
        self.limiter.add_tier(TierConfig("tiny", 1, 60))
        self.assertEqual(self.limiter.metrics.acceptance_rate, 100.0)
        self.limiter.check_rate_limit("alice", "tiny")
        self.limiter.check_rate_limit("alice", "tiny")
        self.limiter.check_rate_limit("alice", "tiny")
        metrics = self.limiter.metrics
        self.assertEqual(metrics.total_requests, 3)
        self.assertEqual(metrics.allowed_requests, 1)
        self.assertEqual(metrics.rejected_requests, 2)
        self.assertEqual(metrics.rejections_by_tier["tiny"], 2)
        self.assertEqual(metrics.rejections_by_user["alice"], 2)
        self.assertAlmostEqual(metrics.acceptance_rate, 100.0 / 3)

    def test_new_window_gets_a_fresh_counter(self):
        self.limiter.add_tier(TierConfig("tiny", 1, 60))
        self.assertTrue(self.limiter.check_rate_limit("u", "tiny").allowed)
        self.assertFalse(self.limiter.check_rate_limit("u", "tiny").allowed)
        self.clock.advance(60)  # next fixed window, so a new counter key
        self.assertTrue(self.limiter.check_rate_limit("u", "tiny").allowed)


class TestInMemoryRateLimitStoreV3(unittest.TestCase):

    def setUp(self):
        self.clock = FakeClock()
        self._real_time = distributed_limiter_v3.time
        distributed_limiter_v3.time = types.SimpleNamespace(time=self.clock.time)

    def tearDown(self):
        distributed_limiter_v3.time = self._real_time

    def test_increment_counts_and_reports_remaining_ttl(self):
        store = InMemoryRateLimitStore()
        self.assertEqual(store.get_count("k"), 0)
        self.assertEqual(store.increment("k", 1000), (1, 1000))
        self.clock.advance(0.25)
        self.assertEqual(store.increment("k", 1000), (2, 750))
        self.assertEqual(store.get_count("k"), 2)

    def test_key_expires_only_after_its_window_has_passed(self):
        store = InMemoryRateLimitStore()
        store.increment("k", 1000)
        self.clock.advance(1.0)  # now == expiry: not expired yet
        self.assertEqual(store.increment("k", 1000)[0], 2)
        self.clock.advance(1.001)  # past the original expiry
        self.assertEqual(store.increment("k", 1000), (1, 1000))

    def test_keys_are_independent(self):
        store = InMemoryRateLimitStore()
        store.increment("a", 1000)
        store.increment("a", 1000)
        store.increment("b", 1000)
        self.assertEqual(store.get_count("a"), 2)
        self.assertEqual(store.get_count("b"), 1)


if __name__ == '__main__':
    unittest.main()
