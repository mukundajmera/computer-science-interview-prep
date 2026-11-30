import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..', 'v3-optimized')))

from orchestrator_v3 import EventStore, RetryPolicy, WorkflowEngine

POLICY = RetryPolicy(max_attempts=4, initial_interval_ms=1000,
                     backoff_coefficient=2.0, maximum_interval_ms=5000)


class TestOrchestratorV3(unittest.TestCase):
    def test_backoff_delays_are_exponential_and_capped(self):
        self.assertEqual(1000, POLICY.delay_for_attempt(1))
        self.assertEqual(2000, POLICY.delay_for_attempt(2))
        self.assertEqual(4000, POLICY.delay_for_attempt(3))
        self.assertEqual(5000, POLICY.delay_for_attempt(4))  # capped
        self.assertEqual(5000, POLICY.delay_for_attempt(10))

    def test_failed_activity_retries_with_backoff(self):
        store = EventStore()
        now = [10000]
        wf = WorkflowEngine.start(store, "wf1", lambda: now[0])
        wf.schedule_activity("t1", "charge_card")
        self.assertEqual("RETRY_AT:12000", wf.fail_activity("t1", POLICY))
        self.assertEqual(1, wf.get_activity("t1").attempts)
        self.assertEqual("PENDING", wf.get_activity("t1").status)

    def test_retries_exhausted_fails_terminally(self):
        store = EventStore()
        now = [0]
        wf = WorkflowEngine.start(store, "wf1", lambda: now[0])
        wf.schedule_activity("t1", "charge_card")
        self.assertEqual("RETRY_AT:2000", wf.fail_activity("t1", POLICY))
        self.assertEqual("RETRY_AT:4000", wf.fail_activity("t1", POLICY))
        self.assertEqual("RETRY_AT:5000", wf.fail_activity("t1", POLICY))  # capped
        self.assertEqual("FAILED", wf.fail_activity("t1", POLICY))
        self.assertEqual("FAILED", wf.get_activity("t1").status)

    def test_resume_replays_log_without_duplicates(self):
        store = EventStore()
        now = [0]
        wf = WorkflowEngine.start(store, "wf1", lambda: now[0])
        wf.schedule_activity("t1", "reserve")
        wf.complete_activity("t1", "ok-1")
        events_before_crash = wf.event_count()
        # "crash": brand-new engine over the same durable store
        recovered = WorkflowEngine.resume(store, "wf1", lambda: now[0])
        self.assertEqual("COMPLETED", recovered.get_activity("t1").status)
        self.assertEqual("ok-1", recovered.get_activity("t1").result)
        # replayed engine re-issues its calls: no duplicate events appended
        recovered.schedule_activity("t1", "reserve")
        recovered.complete_activity("t1", "DIFFERENT")
        self.assertEqual(events_before_crash, recovered.event_count())
        self.assertEqual("ok-1", recovered.get_activity("t1").result)

    def test_completion_is_idempotent_across_redelivery(self):
        store = EventStore()
        wf = WorkflowEngine.start(store, "wf1", lambda: 0)
        wf.schedule_activity("t1", "charge_card")
        self.assertEqual("r1", wf.complete_activity("t1", "r1"))
        self.assertEqual("r1", wf.complete_activity("t1", "r2"))
        self.assertEqual(3, wf.event_count())  # start + scheduled + one completion

    def test_durable_timer_survives_restart_and_fires_once(self):
        store = EventStore()
        now = [1000]
        wf = WorkflowEngine.start(store, "wf1", lambda: now[0])
        wf.start_timer("t-1", 5000)
        recovered = WorkflowEngine.resume(store, "wf1", lambda: now[0])
        self.assertIn("t-1", recovered.timer_ids())
        self.assertEqual([], recovered.poll_expired_timers(5999))
        fired = recovered.poll_expired_timers(6000)
        self.assertEqual(["t-1"], fired)
        self.assertEqual([], recovered.poll_expired_timers(7000))  # no double fire
        # restart again after firing: still no re-fire
        recovered2 = WorkflowEngine.resume(store, "wf1", lambda: now[0])
        self.assertEqual([], recovered2.poll_expired_timers(99999))

    def test_restarted_timer_is_not_double_scheduled(self):
        store = EventStore()
        wf = WorkflowEngine.start(store, "wf1", lambda: 1000)
        fire_at = wf.start_timer("t-1", 5000)
        recovered = WorkflowEngine.resume(store, "wf1", lambda: 1000)
        self.assertEqual(fire_at, recovered.start_timer("t-1", 9999))
        self.assertEqual(1, len(recovered.timer_ids()))
        self.assertEqual(2, recovered.event_count())  # start + one TIMER_STARTED

    def test_workflow_completion_is_replay_safe(self):
        store = EventStore()
        wf = WorkflowEngine.start(store, "wf1", lambda: 0)
        wf.complete_workflow()
        recovered = WorkflowEngine.resume(store, "wf1", lambda: 0)
        self.assertTrue(recovered.is_completed())
        recovered.complete_workflow()  # no duplicate event
        self.assertEqual(2, recovered.event_count())


if __name__ == '__main__':
    unittest.main()
