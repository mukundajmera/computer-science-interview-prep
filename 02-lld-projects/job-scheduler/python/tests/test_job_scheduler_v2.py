import os
import sys
import unittest

_V2_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), "../v2-extended"))
if _V2_DIR not in sys.path:
    sys.path.insert(0, _V2_DIR)
for _mod in (
    "exponential_backoff_policy",
    "fixed_interval_trigger",
    "job_scheduler",
    "one_time_trigger",
    "priority_job_queue",
    "retry_policy",
    "scheduler_metrics",
    "trigger",
    "worker_pool",
):
    sys.modules.pop(_mod, None)

from exponential_backoff_policy import ExponentialBackoffPolicy
from fixed_interval_trigger import FixedIntervalTrigger
from job_scheduler import JobScheduler
from one_time_trigger import OneTimeTrigger
from priority_job_queue import PriorityJobQueue


class TestV2(unittest.TestCase):
    def test_one_time_and_fixed_interval_triggers(self) -> None:
        one_time = OneTimeTrigger(1000)
        self.assertEqual(one_time.next_fire_time(999), 1000)
        self.assertIsNone(one_time.next_fire_time(1000))
        self.assertFalse(one_time.is_recurring())

        interval = FixedIntervalTrigger(start_at_ms=100, interval_ms=50)
        self.assertEqual(interval.next_fire_time(0), 100)
        self.assertEqual(interval.next_fire_time(100), 150)
        self.assertEqual(interval.next_fire_time(125), 150)
        self.assertTrue(interval.is_recurring())

    def test_exponential_backoff_policy(self) -> None:
        policy = ExponentialBackoffPolicy(max_retries=2, base_delay_ms=100, multiplier=2.0, max_delay_ms=250)
        self.assertTrue(policy.should_retry(1))
        self.assertTrue(policy.should_retry(2))
        self.assertFalse(policy.should_retry(3))
        self.assertEqual(policy.next_delay_ms(1), 100)
        self.assertEqual(policy.next_delay_ms(2), 200)
        self.assertEqual(policy.next_delay_ms(3), 250)

    def test_priority_queue_ordering_and_capacity(self) -> None:
        queue = PriorityJobQueue(capacity=2)
        self.assertTrue(queue.push("low", 100, 1, "low"))
        self.assertTrue(queue.push("high", 100, 10, "high"))
        self.assertFalse(queue.push("overflow", 100, 5, "overflow"))

        first = queue.pop_due(100)
        second = queue.pop_due(100)
        self.assertEqual(first[0], "high")
        self.assertEqual(second[0], "low")

    def test_scheduler_retries_recurring_and_cancel(self) -> None:
        scheduler = JobScheduler(max_workers=2)
        try:
            attempts = {"count": 0}

            def flaky() -> None:
                attempts["count"] += 1
                if attempts["count"] == 1:
                    raise RuntimeError("transient")

            policy = ExponentialBackoffPolicy(max_retries=2, base_delay_ms=50, multiplier=2.0, max_delay_ms=500)
            self.assertTrue(scheduler.schedule("flaky", flaky, OneTimeTrigger(100), retry_policy=policy, now_ms=0))
            self.assertEqual(scheduler.run_due(100), 1)
            self.assertEqual(scheduler.get_status("flaky"), "RETRYING")

            self.assertEqual(scheduler.run_due(150), 1)
            self.assertEqual(scheduler.get_status("flaky"), "SUCCEEDED")

            ticks = []
            scheduler.schedule("tick", lambda: ticks.append(1), FixedIntervalTrigger(100, 50), now_ms=0)
            scheduler.run_due(100)
            scheduler.run_due(150)
            self.assertEqual(len(ticks), 2)
            self.assertTrue(scheduler.cancel("tick"))
            self.assertEqual(scheduler.get_status("tick"), "CANCELLED")

            snap = scheduler.metrics.snapshot()
            self.assertEqual(snap["submitted"], 2)
            self.assertEqual(snap["retried"], 1)
            self.assertEqual(snap["succeeded"], 3)
            self.assertEqual(snap["cancelled"], 1)
        finally:
            scheduler.stop()


if __name__ == "__main__":
    unittest.main()
