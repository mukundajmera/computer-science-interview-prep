"""Tests for the mlops concept demos (mirrors MlopsDemosTest.java)."""

import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import feature_store
import model_serving


class TestMlopsDemos(unittest.TestCase):
    def test_point_in_time_join_prevents_leakage(self):
        store = feature_store.FeatureStore()
        store.ingest("user-1", "clicks_7d", 5, timestamp=10)
        store.ingest("user-1", "clicks_7d", 12, timestamp=20)
        # An event at t=15 must see the t=10 value, never the t=20 one;
        # an event before any ingest sees nothing.
        events = [("user-1", "clicks_7d", 15), ("user-1", "clicks_7d", 25), ("user-1", "clicks_7d", 5)]
        self.assertEqual([5, 12, None], store.point_in_time_join(events))
        # The online store serves only explicitly materialized values.
        self.assertIsNone(store.get_online("user-1", "clicks_7d"))
        self.assertTrue(store.materialize("user-1", "clicks_7d", as_of=15))
        self.assertEqual(5, store.get_online("user-1", "clicks_7d"))
        self.assertFalse(store.materialize("user-1", "missing", as_of=15))

    def test_kv_cache_math_and_paged_allocation(self):
        # model-inference-serving.md: 2 x 80 x 64 x 128 x 2 = 2.6 MB per token.
        self.assertEqual(2_621_440, model_serving.kv_cache_bytes_per_token(80, 64, 128, 2))
        # PagedAttention: 33 tokens need 3 blocks of 16, wasting < 1 block
        # instead of a contiguous 2048-slot reservation.
        blocks = model_serving.paged_blocks_needed(33, block_size=16)
        self.assertEqual(3, blocks)
        self.assertLess(blocks * 16 - 33, 16)
        self.assertEqual(0, model_serving.paged_blocks_needed(0))

    def test_continuous_batching_cuts_idle_slots(self):
        requests = [4, 1, 1, 1]
        static_busy, static_idle = model_serving.simulate_static_batching(requests, 2)
        cont_busy, cont_idle = model_serving.simulate_continuous_batching(requests, 2)
        self.assertEqual(static_busy, cont_busy)
        self.assertLess(cont_idle, static_idle)
        self.assertEqual((7, 3), (static_busy, static_idle))
        self.assertEqual((7, 1), (cont_busy, cont_idle))


if __name__ == "__main__":
    unittest.main()
