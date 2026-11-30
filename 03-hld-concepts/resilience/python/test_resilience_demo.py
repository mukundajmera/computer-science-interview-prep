"""Tests for the resilience demo (mirrors ResilienceDemoTest.java)."""

import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import resilience_demo as rd


class TestResilienceDemo(unittest.TestCase):
    def test_timeout_degrades_to_cache_not_error(self):
        # Over budget: stale cached answer, not a hard 500.
        value, source = rd.serve_with_timeout(500, 100, "live", "stale")
        self.assertEqual(("stale", rd.FALLBACK_CACHE), (value, source))
        # Within budget: the fresh value.
        self.assertEqual(("live", rd.FRESH), rd.serve_with_timeout(50, 100, "live", "stale"))
        # Exactly at budget still counts as on time.
        self.assertEqual(("live", rd.FRESH), rd.serve_with_timeout(100, 100, "live", "stale"))

    def test_bulkhead_isolation_and_littles_law(self):
        payments = rd.Bulkhead(1)
        search = rd.Bulkhead(1)
        self.assertTrue(payments.try_acquire())
        # The slow payments dependency exhausts only its own pool...
        self.assertFalse(payments.try_acquire())
        self.assertEqual(1, payments.rejected)
        # ...while search keeps serving.
        self.assertTrue(search.try_acquire())
        payments.release()
        self.assertTrue(payments.try_acquire())
        # Little's Law: 100 rps at 50ms latency needs 5 in-flight slots.
        self.assertEqual(5.0, rd.littles_law_concurrency(100, 0.05))

    def test_priority_shedding_and_codel(self):
        queue = rd.PriorityDropQueue(2)
        self.assertEqual(("enqueued", None), queue.offer("sync-job", priority=1))
        self.assertEqual(("enqueued", None), queue.offer("checkout", priority=9))
        # Full: a new low-priority request is shed...
        self.assertEqual(("shed", "analytics"), queue.offer("analytics", priority=1))
        # ...but a critical one evicts the lowest-priority waiter.
        self.assertEqual(("enqueued", "sync-job"), queue.offer("payment", priority=9))
        self.assertEqual(["checkout", "payment"], queue.queued_ids())

        codel = rd.CoDelMonitor(target_sojourn_ms=50, window_size=3)
        self.assertEqual([False, False, False], [codel.should_drop(s) for s in [10, 20, 30]])
        # Delay climbs; only once the whole window sits above target, drop.
        self.assertFalse(codel.should_drop(80))
        self.assertFalse(codel.should_drop(90))
        self.assertTrue(codel.should_drop(100))


if __name__ == "__main__":
    unittest.main()
