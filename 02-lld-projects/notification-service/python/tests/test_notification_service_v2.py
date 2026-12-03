"""Tests for the v2-extended track of the notification service example.

v2 adds a priority queue and a per-channel rate limiter to the dispatcher. The service
still delivers on a worker thread per intent and does not use the dispatcher queue.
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


class V2Tests(Base):
    VERSION = "v2-extended"

    def test_lower_priority_number_dequeues_first(self):
        d = self.n.Dispatcher()
        d.enqueue(self.n.Notification("low", "m", "EMAIL", priority=2))
        d.enqueue(self.n.Notification("high", "m", "EMAIL", priority=1))
        self.assertEqual("high", d.queue.queue[0].user_id)

    def test_equal_priority_is_ordered_by_timestamp(self):
        with mock.patch.object(self.n.time, "time", side_effect=[1.0, 2.0]):
            first = self.n.Notification("first", "m", "EMAIL")
            second = self.n.Notification("second", "m", "EMAIL")
        d = self.n.Dispatcher()
        d.enqueue(second)
        d.enqueue(first)
        self.assertEqual("first", d.queue.get().user_id)
        self.assertEqual("second", d.queue.get().user_id)

    def test_default_priority_is_one(self):
        self.assertEqual(1, self.n.Notification("u", "m", "EMAIL").priority)

    def test_process_one_on_an_empty_queue_returns_false(self):
        self.assertFalse(self.n.Dispatcher().process_one())

    def test_rate_limit_blocks_and_requeues(self):
        d = self.n.Dispatcher(rate_limit=1)
        d.enqueue(self.n.Notification("u1", "m1", "EMAIL"))
        d.enqueue(self.n.Notification("u2", "m2", "EMAIL"))
        self.assertTrue(d.process_one())
        self.assertFalse(d.process_one())
        self.assertEqual(1, d.queue.qsize())

    def test_rate_limit_is_counted_per_channel(self):
        d = self.n.Dispatcher(rate_limit=1)
        d.enqueue(self.n.Notification("u1", "m", "EMAIL"))
        d.enqueue(self.n.Notification("u2", "m", "SMS"))
        self.assertTrue(d.process_one())
        self.assertTrue(d.process_one())

    def test_rate_limiter_never_refills(self):
        # Pinned as current behavior: the counter has no window, so a channel stays blocked for good.
        d = self.n.Dispatcher(rate_limit=1)
        d.enqueue(self.n.Notification("u1", "m", "EMAIL"))
        self.assertTrue(d.process_one())
        for _ in range(3):
            d.enqueue(self.n.Notification("u2", "m", "EMAIL"))
            self.assertFalse(d.process_one())

    def test_unknown_channel_is_dropped_and_still_uses_a_token(self):
        # Pinned as current behavior: the notification is removed and the limiter count goes up.
        d = self.n.Dispatcher(rate_limit=5)
        d.enqueue(self.n.Notification("u1", "m", "PUSH"))
        self.assertFalse(d.process_one())
        self.assertEqual(0, d.queue.qsize())
        self.assertEqual(1, d.rate_limiter.counts["PUSH"])

    def test_process_one_returns_true_even_if_the_channel_reports_failure(self):
        # Pinned as current behavior: v2 ignores the return value of send (v3 retries on it).
        n = self.n

        class Failing(n.Channel):
            def send(self, notification):
                return False

        d = n.Dispatcher()
        d.channels["EMAIL"] = Failing()
        d.enqueue(n.Notification("u1", "m", "EMAIL"))
        self.assertTrue(d.process_one())
        self.assertEqual(0, d.queue.qsize())

    def test_dispatcher_accepts_and_ignores_max_retries(self):
        d = self.n.Dispatcher(max_retries=9, anything="x")
        self.assertFalse(hasattr(d, "max_retries"))

    def test_service_idempotency_unsubscribe_and_overflow(self):
        svc = self.s.NotificationService(self.n.Dispatcher(), capacity=2, max_retries=1)
        S = self.s.IntentState
        self.assertEqual(S.PENDING, svc.submit_intent("PROMO", "u1", "EMAIL", "m"))
        self.assertEqual(S.CONFLICT, svc.submit_intent("PROMO", "u1", "EMAIL", "m"))
        svc.unsubscribe("u2")
        self.assertEqual(S.FAILED, svc.submit_intent("PROMO", "u2", "EMAIL", "m"))
        self.join_workers()
        small = self.s.NotificationService(self.n.Dispatcher(), capacity=0, max_retries=0)
        self.assertEqual(S.FAILED, small.submit_intent("PROMO", "u3", "EMAIL", "m"))
        self.assertEqual(S.CONFLICT, small.submit_intent("PROMO", "u3", "EMAIL", "m"))

    def test_unsubscribe_check_runs_before_the_idempotency_check(self):
        svc = self.s.NotificationService(self.n.Dispatcher(), capacity=2, max_retries=0)
        svc.submit_intent("A", "u1", "EMAIL", "m")
        svc.unsubscribe("u1")
        self.assertEqual(self.s.IntentState.FAILED, svc.submit_intent("A", "u1", "EMAIL", "m"))
        self.join_workers()

    def test_wrap_channel_replaces_the_dispatcher_channel(self):
        d = self.n.Dispatcher()
        svc = self.s.NotificationService(d, capacity=1, max_retries=0)
        marker = self.n.Channel()
        svc.wrap_channel("EMAIL", marker)
        self.assertIs(marker, d.channels["EMAIL"])

    def test_worker_delivers_through_the_channel_with_a_key_prefixed_message(self):
        n = self.n
        seen = []

        class Spy(n.Channel):
            def send(self, notification):
                seen.append((notification.user_id, notification.message, notification.channel_type))
                return True

        svc = self.s.NotificationService(n.Dispatcher(), capacity=1, max_retries=0)
        svc.wrap_channel("EMAIL", Spy())
        svc.submit_intent("A", "u1", "EMAIL", "hello")
        self.join_workers()
        self.assertEqual([("u1", "A:u1:EMAIL|hello", "EMAIL")], seen)
        self.assertEqual(self.s.IntentState.COMPLETED, svc.get_intent_state("A:u1:EMAIL"))

    def test_service_bypasses_the_dispatcher_queue_and_rate_limit(self):
        # Pinned as current behavior: the service calls channel.send itself.
        d = self.n.Dispatcher(rate_limit=0)
        svc = self.s.NotificationService(d, capacity=1, max_retries=0)
        svc.submit_intent("A", "u1", "EMAIL", "m")
        self.join_workers()
        self.assertEqual(self.s.IntentState.COMPLETED, svc.get_intent_state("A:u1:EMAIL"))
        self.assertEqual(0, d.queue.qsize())

    def test_unknown_channel_ends_failed_after_the_retry_loop(self):
        svc = self.s.NotificationService(self.n.Dispatcher(), capacity=1, max_retries=1)
        svc.submit_intent("A", "u1", "PUSH", "m")
        self.join_workers()
        self.assertEqual(self.s.IntentState.FAILED, svc.get_intent_state("A:u1:PUSH"))

    def test_failed_send_retries_max_retries_plus_one_times(self):
        n = self.n
        calls = []

        class Failing(n.Channel):
            def send(self, notification):
                calls.append(1)
                return False

        svc = self.s.NotificationService(n.Dispatcher(), capacity=1, max_retries=2)
        svc.wrap_channel("EMAIL", Failing())
        svc.submit_intent("A", "u1", "EMAIL", "m")
        self.join_workers()
        self.assertEqual(3, len(calls))
        self.assertEqual(self.s.IntentState.FAILED, svc.get_intent_state("A:u1:EMAIL"))

    def test_provider_exception_ends_failed(self):
        n = self.n

        class Boom(n.Channel):
            def send(self, notification):
                raise RuntimeError("down")

        svc = self.s.NotificationService(n.Dispatcher(), capacity=1, max_retries=0)
        svc.wrap_channel("EMAIL", Boom())
        svc.submit_intent("A", "u1", "EMAIL", "m")
        self.join_workers()
        self.assertEqual(self.s.IntentState.FAILED, svc.get_intent_state("A:u1:EMAIL"))

    def test_submit_does_not_block_on_a_hanging_provider(self):
        gate = threading.Event()
        entered = threading.Event()
        n = self.n

        class Hanging(n.Channel):
            def send(self, notification):
                entered.set()
                gate.wait(5)
                return True

        svc = self.s.NotificationService(n.Dispatcher(), capacity=2, max_retries=0)
        svc.wrap_channel("HANG", Hanging())
        try:
            self.assertEqual(self.s.IntentState.PENDING, svc.submit_intent("A", "u4", "HANG", "m"))
            self.assertTrue(entered.wait(5))
            self.assertEqual(self.s.IntentState.IN_PROGRESS, svc.get_intent_state("A:u4:HANG"))
            # capacity is held while the provider hangs
            self.assertEqual(self.s.IntentState.PENDING, svc.submit_intent("A", "u5", "HANG", "m"))
            self.assertEqual(self.s.IntentState.FAILED, svc.submit_intent("A", "u6", "HANG", "m"))
        finally:
            gate.set()
        self.join_workers()
        self.assertEqual(self.s.IntentState.COMPLETED, svc.get_intent_state("A:u4:HANG"))

    def test_capacity_is_freed_after_delivery(self):
        svc = self.s.NotificationService(self.n.Dispatcher(), capacity=1, max_retries=0)
        svc.submit_intent("A", "u1", "EMAIL", "m")
        self.join_workers()
        self.assertEqual(0, svc.current_size)
        self.assertEqual(self.s.IntentState.PENDING, svc.submit_intent("A", "u2", "EMAIL", "m"))
        self.join_workers()

    def test_intent_state_enum_numbering_differs_from_v1(self):
        S = self.s.IntentState
        self.assertEqual(4, S.FAILED.value)
        self.assertEqual(5, S.CONFLICT.value)


if __name__ == "__main__":
    unittest.main()
