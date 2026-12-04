"""Tests for the v1-basic track of the notification service example.

v2 and v3 have their own marker files (test_notification_service_v2.py and _v3.py).
"""
import sys
import threading
import unittest
from contextlib import ExitStack
from pathlib import Path
from unittest import mock

TEST_DIR = Path(__file__).resolve().parent
HELPER_DIR = TEST_DIR.parents[2] / "test_helpers"
if str(HELPER_DIR) not in sys.path:
    sys.path.insert(0, str(HELPER_DIR))

from imports import assert_module_from, isolated_module_path

MODULES = ["notification", "notification_service"]


class RecordingThread(threading.Thread):
    """Thread that remembers every instance so a test can join the workers."""

    started = []

    def start(self):
        RecordingThread.started.append(self)
        super().start()


class Base(unittest.TestCase):
    VERSION = None

    def setUp(self):
        import importlib
        version_dir = TEST_DIR.parent / self.VERSION
        stack = ExitStack()
        stack.enter_context(isolated_module_path(version_dir, MODULES))
        self.addCleanup(stack.close)
        self.n = importlib.import_module("notification")
        self.s = importlib.import_module("notification_service")
        assert_module_from(self.n, version_dir)
        assert_module_from(self.s, version_dir)
        RecordingThread.started = []
        patcher = mock.patch.object(self.s.threading, "Thread", RecordingThread)
        patcher.start()
        self.addCleanup(patcher.stop)

    def join_workers(self):
        for t in list(RecordingThread.started):
            t.join(5)
            self.assertFalse(t.is_alive(), "worker thread did not finish")


class V1Tests(Base):
    VERSION = "v1-basic"

    def test_dispatch_known_channel_returns_true(self):
        d = self.n.Dispatcher()
        self.assertTrue(d.dispatch(self.n.Notification("u1", "hello", "EMAIL")))
        self.assertTrue(d.dispatch(self.n.Notification("u1", "hello", "SMS")))

    def test_dispatch_unknown_channel_returns_false(self):
        d = self.n.Dispatcher()
        self.assertFalse(d.dispatch(self.n.Notification("u1", "hello", "PUSH")))

    def test_v1_notification_has_no_priority(self):
        self.assertFalse(hasattr(self.n.Notification("u1", "m", "EMAIL"), "priority"))

    def test_idempotent_submit_returns_conflict(self):
        svc = self.s.NotificationService(self.n.Dispatcher(), capacity=2, max_retries=1)
        self.assertEqual(self.s.IntentState.PENDING, svc.submit_intent("PROMO", "u1", "EMAIL", "m"))
        self.assertEqual(self.s.IntentState.CONFLICT, svc.submit_intent("PROMO", "u1", "EMAIL", "m"))
        self.join_workers()

    def test_unsubscribed_user_fails(self):
        svc = self.s.NotificationService(self.n.Dispatcher(), capacity=2, max_retries=1)
        svc.unsubscribe("u2")
        self.assertEqual(self.s.IntentState.FAILED, svc.submit_intent("PROMO", "u2", "EMAIL", "m"))
        self.assertIsNone(svc.get_intent_state("PROMO:u2:EMAIL"))

    def test_zero_capacity_fails_and_records_the_failure(self):
        svc = self.s.NotificationService(self.n.Dispatcher(), capacity=0, max_retries=0)
        self.assertEqual(self.s.IntentState.FAILED, svc.submit_intent("PROMO", "u3", "EMAIL", "m"))
        self.assertEqual(self.s.IntentState.FAILED, svc.get_intent_state("PROMO:u3:EMAIL"))
        # Pinned as current behavior: the failed key is remembered, so a resubmit is a CONFLICT.
        self.assertEqual(self.s.IntentState.CONFLICT, svc.submit_intent("PROMO", "u3", "EMAIL", "m"))

    def test_submit_does_not_block_on_a_hanging_provider(self):
        gate = threading.Event()
        entered = threading.Event()
        n = self.n

        class Hanging(n.Channel):
            def send(self, notification):
                entered.set()
                gate.wait(5)
                return False

        d = n.Dispatcher()
        d.channels["HANG"] = Hanging()
        svc = self.s.NotificationService(d, capacity=10, max_retries=0)
        try:
            self.assertEqual(self.s.IntentState.PENDING, svc.submit_intent("ALERT", "u4", "HANG", "m"))
            self.assertTrue(entered.wait(5))
            self.assertIn(svc.get_intent_state("ALERT:u4:HANG"), (self.s.IntentState.IN_PROGRESS,))
        finally:
            gate.set()
        self.join_workers()
        self.assertEqual(self.s.IntentState.FAILED, svc.get_intent_state("ALERT:u4:HANG"))

    def test_successful_delivery_completes_and_frees_capacity(self):
        svc = self.s.NotificationService(self.n.Dispatcher(), capacity=1, max_retries=0)
        svc.submit_intent("A", "u1", "EMAIL", "m")
        self.join_workers()
        self.assertEqual(self.s.IntentState.COMPLETED, svc.get_intent_state("A:u1:EMAIL"))
        self.assertEqual(self.s.IntentState.PENDING, svc.submit_intent("A", "u2", "EMAIL", "m"))
        self.join_workers()

    def test_failed_send_is_retried_max_retries_plus_one_times(self):
        n = self.n
        calls = []

        class Failing(n.Channel):
            def send(self, notification):
                calls.append(1)
                return False

        d = n.Dispatcher()
        d.channels["EMAIL"] = Failing()
        svc = self.s.NotificationService(d, capacity=1, max_retries=2)
        svc.submit_intent("A", "u1", "EMAIL", "m")
        self.join_workers()
        self.assertEqual(3, len(calls))
        self.assertEqual(self.s.IntentState.FAILED, svc.get_intent_state("A:u1:EMAIL"))

    def test_provider_exception_counts_as_a_failed_attempt(self):
        n = self.n

        class Boom(n.Channel):
            def send(self, notification):
                raise RuntimeError("down")

        d = n.Dispatcher()
        d.channels["EMAIL"] = Boom()
        svc = self.s.NotificationService(d, capacity=1, max_retries=0)
        svc.submit_intent("A", "u1", "EMAIL", "m")
        self.join_workers()
        self.assertEqual(self.s.IntentState.FAILED, svc.get_intent_state("A:u1:EMAIL"))


if __name__ == "__main__":
    unittest.main()
