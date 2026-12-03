"""
Tests for the v3-optimized track of rate-limiter (Python).

v3 adds a RateLimiter with optional distributed quota delegation
(DistributedQuotaStore Protocol), the WeightedPermitGate for
scarcity-aware admission, and a factory whose
create_sliding_window_counter_limiter name is pinned as misleading (it
returns the local token-bucket RateLimiter). sliding_window_counter.py
does not import (same missing RateLimitAlgorithm defect as v2) - pinned.

Every class reloads the v3 modules with a purge loader so the version
under test is always v3-optimized.
"""
import importlib
import os
import sys
import threading
import unittest

V3_PATH = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized'))
RL_MODULES = ['rate_limit_config', 'token_bucket', 'rate_limiter',
              'sliding_window_log', 'sliding_window_counter',
              'weighted_permit_gate', 'rate_limiter_factory']


def load_v3():
    while V3_PATH in sys.path:
        sys.path.remove(V3_PATH)
    sys.path.insert(0, V3_PATH)
    for name in RL_MODULES:
        sys.modules.pop(name, None)
    return (importlib.import_module('rate_limit_config'),
            importlib.import_module('rate_limiter'),
            importlib.import_module('weighted_permit_gate'),
            importlib.import_module('rate_limiter_factory'))


class V3TestCase(unittest.TestCase):
    def setUp(self):
        (self.config_mod, self.limiter_mod,
         self.gate_mod, self.factory_mod) = load_v3()


class TestV3LocalTokenBucket(V3TestCase):
    def test_local_path_behaves_like_a_token_bucket(self):
        config = self.config_mod.RateLimitConfig(
            bucket_capacity=2, refill_rate_per_ms=0.001)
        limiter = self.limiter_mod.RateLimiter(config)

        self.assertTrue(limiter.allow_request("c1").allowed)
        self.assertTrue(limiter.allow_request("c1").allowed)
        self.assertFalse(limiter.allow_request("c1").allowed)

    def test_empty_client_key_raises(self):
        config = self.config_mod.RateLimitConfig.per_second(1)
        limiter = self.limiter_mod.RateLimiter(config)
        with self.assertRaises(ValueError):
            limiter.allow_request("")


class RecordingQuotaStore:
    def __init__(self, allowed=True, remaining=7):
        self.calls = []
        self.decision = None
        self.allowed = allowed
        self.remaining = remaining

    def consume(self, client_key, max_requests, window_size_ms, now_ms):
        self.calls.append(("consume", client_key, max_requests, window_size_ms))
        limiter_mod = sys.modules['rate_limiter']
        return limiter_mod.QuotaDecision(
            allowed=self.allowed, remaining_tokens=self.remaining,
            reset_time_ms=now_ms + 1000)

    def peek(self, client_key, max_requests, window_size_ms, now_ms):
        self.calls.append(("peek", client_key, max_requests, window_size_ms))
        limiter_mod = sys.modules['rate_limiter']
        return limiter_mod.QuotaDecision(
            allowed=self.allowed, remaining_tokens=self.remaining,
            reset_time_ms=now_ms + 1000)


class TestV3DistributedDelegation(V3TestCase):
    def test_allow_request_delegates_to_the_quota_store(self):
        config = self.config_mod.RateLimitConfig(
            bucket_capacity=5, refill_rate_per_ms=0.005)
        store = RecordingQuotaStore(allowed=True, remaining=7)
        limiter = self.limiter_mod.RateLimiter(config, quota_store=store)

        result = limiter.allow_request("c1")
        self.assertTrue(result.allowed)
        self.assertEqual(result.remaining_tokens, 7)

        kind, client_key, max_requests, window_size_ms = store.calls[0]
        self.assertEqual(kind, "consume")
        self.assertEqual(client_key, "c1")
        self.assertEqual(max_requests, 5)
        # window = bucket_capacity / refill_rate_per_ms = 5 / 0.005 = 1000
        self.assertEqual(window_size_ms, 1000)

    def test_distributed_rejection_is_passed_through(self):
        config = self.config_mod.RateLimitConfig.per_second(1)
        store = RecordingQuotaStore(allowed=False, remaining=0)
        limiter = self.limiter_mod.RateLimiter(config, quota_store=store)
        self.assertFalse(limiter.allow_request("c1").allowed)

    def test_get_remaining_uses_peek_not_consume(self):
        config = self.config_mod.RateLimitConfig.per_second(1)
        store = RecordingQuotaStore(allowed=True, remaining=3)
        limiter = self.limiter_mod.RateLimiter(config, quota_store=store)

        self.assertEqual(limiter.get_remaining_requests("c1"), 3)
        self.assertEqual([c[0] for c in store.calls], ["peek"])

    def test_default_window_falls_back_to_1000_when_refill_is_zero(self):
        # Pinned as current behavior: _default_window_size_ms returns 1000
        # when refill_rate_per_ms <= 0.
        config = self.config_mod.RateLimitConfig(
            bucket_capacity=5, refill_rate_per_ms=0.0)
        store = RecordingQuotaStore()
        limiter = self.limiter_mod.RateLimiter(config, quota_store=store)
        limiter.allow_request("c1")
        self.assertEqual(store.calls[0][3], 1000)


class TestV3Factory(V3TestCase):
    def test_sliding_window_counter_factory_returns_token_bucket_limiter(self):
        # Pinned as current behavior: the factory method named
        # create_sliding_window_counter_limiter actually returns the local
        # token-bucket RateLimiter (the module docstring says
        # "illustrative"); enable_cleanup is accepted but ignored.
        limiter = self.factory_mod.RateLimiterFactory.create_sliding_window_counter_limiter(
            self.config_mod.RateLimitConfig.per_second(2), enable_cleanup=False)
        self.assertIsInstance(limiter, self.limiter_mod.RateLimiter)
        self.assertTrue(limiter.allow_request("c1").allowed)
        self.assertTrue(limiter.allow_request("c1").allowed)
        self.assertFalse(limiter.allow_request("c1").allowed)

    def test_per_second_factory(self):
        limiter = self.factory_mod.RateLimiterFactory.per_second(3)
        self.assertTrue(limiter.allow_request("c1").allowed)
        self.assertTrue(limiter.allow_request("c1").allowed)
        self.assertTrue(limiter.allow_request("c1").allowed)
        self.assertFalse(limiter.allow_request("c1").allowed)


class TestV3SlidingWindowCounterBroken(V3TestCase):
    def test_sliding_window_counter_does_not_import(self):
        # Pinned as current behavior (DEFECT, same family as v2): the v3
        # config is a v1 copy without RateLimitAlgorithm.
        with self.assertRaises(ImportError):
            importlib.import_module('sliding_window_counter')


class TestV3WeightedPermitGate(V3TestCase):
    def test_acquire_and_release_weighted_permits(self):
        gate = self.gate_mod.WeightedPermitGate(5)
        self.assertTrue(gate.try_acquire(3, 0))
        self.assertEqual(gate.available_permits, 2)
        self.assertTrue(gate.try_acquire(2, 0))
        self.assertEqual(gate.available_permits, 0)

        gate.release(4)
        self.assertEqual(gate.available_permits, 4)

    def test_acquire_times_out_when_the_pool_is_full(self):
        gate = self.gate_mod.WeightedPermitGate(1)
        self.assertTrue(gate.try_acquire(1, 0))
        # No permits left: a 20 ms timeout expires and returns False.
        self.assertFalse(gate.try_acquire(1, 20))

    def test_release_wakes_a_waiting_acquirer(self):
        gate = self.gate_mod.WeightedPermitGate(1)
        self.assertTrue(gate.try_acquire(1, 0))

        acquired = []

        def waiter():
            acquired.append(gate.try_acquire(1, 5000))

        t = threading.Thread(target=waiter)
        t.start()
        threading.Event().wait(0.05)  # let the waiter block
        gate.release(1)
        t.join(timeout=5)
        self.assertEqual(acquired, [True])

    def test_release_is_floored_at_zero(self):
        # Pinned as current behavior: releasing more permits than are in
        # use clamps the used count at 0 instead of going negative.
        gate = self.gate_mod.WeightedPermitGate(5)
        self.assertTrue(gate.try_acquire(2, 0))
        gate.release(3)
        self.assertEqual(gate.available_permits, 5)

    def test_invalid_permits_raise(self):
        gate = self.gate_mod.WeightedPermitGate(3)
        with self.assertRaises(ValueError):
            gate.try_acquire(0, 0)
        with self.assertRaises(ValueError):
            gate.try_acquire(4, 0)  # more than the pool
        with self.assertRaises(ValueError):
            gate.release(0)
        with self.assertRaises(ValueError):
            self.gate_mod.WeightedPermitGate(0)


if __name__ == '__main__':
    unittest.main()
