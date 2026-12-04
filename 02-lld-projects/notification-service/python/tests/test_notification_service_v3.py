"""Tests for the v3-optimized track of the notification service example.

v3 adds retry with exponential backoff, a user preference matrix, more channels and a
service that enqueues intents and tracks state through a wrapped channel.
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


class V3Tests(Base):
    VERSION = "v3-optimized"

    def disp(self, **kw):
        return self.n.Dispatcher(**kw)

    def failing_channel(self, calls=None):
        n = self.n

        class Failing(n.Channel):
            def send(self, notification):
                if calls is not None:
                    calls.append(notification.attempts)
                return False

        return Failing()

    # ---- dispatcher
    def test_process_one_on_an_empty_queue_returns_false(self):
        self.assertFalse(self.disp().process_one())

    def test_priority_orders_the_queue(self):
        d = self.disp()
        d.enqueue(self.n.Notification("low", "m", "EMAIL", priority=3))
        d.enqueue(self.n.Notification("high", "m", "EMAIL", priority=1))
        self.assertEqual("high", d.queue.get().user_id)

    def test_failed_send_is_requeued_with_exponential_backoff(self):
        d = self.disp(max_retries=3)
        d.channels["EMAIL"] = self.failing_channel()
        note = self.n.Notification("u1", "m", "EMAIL")
        d.enqueue(note)
        with mock.patch.object(self.n.time, "time", return_value=100.0):
            self.assertFalse(d.process_one())
        self.assertEqual(1, note.attempts)
        self.assertEqual(102.0, note.next_retry_time)
        with mock.patch.object(self.n.time, "time", return_value=102.0):
            self.assertFalse(d.process_one())
        self.assertEqual(2, note.attempts)
        self.assertEqual(106.0, note.next_retry_time)

    def test_retry_is_not_picked_up_before_it_is_ripe(self):
        d = self.disp(max_retries=3)
        d.channels["EMAIL"] = self.failing_channel()
        d.enqueue(self.n.Notification("u1", "m", "EMAIL"))
        with mock.patch.object(self.n.time, "time", return_value=100.0):
            d.process_one()
            self.assertFalse(d.process_one())
        self.assertEqual(1, d.retry_queue.qsize())
        self.assertEqual(0, d.queue.qsize())

    def test_retry_succeeds_once_the_channel_recovers(self):
        n = self.n

        class FailOnce(n.Channel):
            def send(self, notification):
                return notification.attempts > 0

        d = self.disp(max_retries=3)
        d.channels["EMAIL"] = FailOnce()
        note = n.Notification("u1", "m", "EMAIL")
        d.enqueue(note)
        self.assertFalse(d.process_one())
        with mock.patch.object(n.time, "time", return_value=note.next_retry_time + 1):
            self.assertTrue(d.process_one())

    def test_notification_is_dropped_after_max_retries(self):
        calls = []
        d = self.disp(max_retries=2)
        d.channels["EMAIL"] = self.failing_channel(calls)
        note = self.n.Notification("u1", "m", "EMAIL")
        d.enqueue(note)
        t = [100.0]
        with mock.patch.object(self.n.time, "time", side_effect=lambda: t[0]):
            for _ in range(5):
                d.process_one()
                t[0] += 10
        self.assertEqual([0, 1, 2], calls)
        self.assertEqual(0, d.queue.qsize())
        self.assertEqual(0, d.retry_queue.qsize())

    def test_zero_max_retries_drops_on_the_first_failure(self):
        d = self.disp(max_retries=0)
        d.channels["EMAIL"] = self.failing_channel()
        d.enqueue(self.n.Notification("u1", "m", "EMAIL"))
        self.assertFalse(d.process_one())
        self.assertEqual(0, d.retry_queue.qsize())

    def test_unknown_channel_is_dropped_without_a_retry(self):
        d = self.disp()
        d.enqueue(self.n.Notification("u1", "m", "FAX"))
        self.assertFalse(d.process_one())
        self.assertEqual(0, d.queue.qsize())
        self.assertEqual(0, d.retry_queue.qsize())

    def test_rate_limited_notification_goes_to_the_retry_queue(self):
        d = self.disp(rate_limit=1, max_retries=3)
        d.enqueue(self.n.Notification("u1", "m", "SMS"))
        d.enqueue(self.n.Notification("u2", "m", "SMS"))
        with mock.patch.object(self.n.time, "time", return_value=100.0):
            self.assertTrue(d.process_one())
            self.assertFalse(d.process_one())
        self.assertEqual(1, d.retry_queue.qsize())

    def test_rate_limit_never_refills_so_retries_end_in_a_drop(self):
        # Pinned as current behavior: the limiter has no window.
        d = self.disp(rate_limit=1, max_retries=1)
        d.enqueue(self.n.Notification("u1", "m", "SMS"))
        d.enqueue(self.n.Notification("u2", "m", "SMS"))
        t = [100.0]
        with mock.patch.object(self.n.time, "time", side_effect=lambda: t[0]):
            results = []
            for _ in range(4):
                results.append(d.process_one())
                t[0] += 10
        self.assertEqual([True, False, False, False], results)
        self.assertEqual(0, d.retry_queue.qsize())
        self.assertEqual(0, d.queue.qsize())

    def test_email_channel_fails_for_the_fail_first_user_every_time(self):
        # Pinned as current behavior: the demo channel checks the user id, not the attempt count.
        email = self.n.EmailChannel()
        self.assertFalse(email.send(self.n.Notification("fail_first", "m", "EMAIL")))
        retry = self.n.Notification("fail_first", "m", "EMAIL")
        retry.attempts = 5
        self.assertFalse(email.send(retry))
        self.assertTrue(email.send(self.n.Notification("u1", "m", "EMAIL")))

    # ---- preferences
    def test_default_preference_is_email(self):
        m = self.n.UserPreferenceMatrix()
        self.assertEqual(["EMAIL"], m.get_preferred_channels("nobody", "PROMO"))

    def test_preferences_are_kept_per_user_and_type(self):
        m = self.n.UserPreferenceMatrix()
        m.set_preference("u1", "PROMO", ["SMS"])
        m.set_preference("u1", "ALERT", ["PUSH"])
        self.assertEqual(["SMS"], m.get_preferred_channels("u1", "PROMO"))
        self.assertEqual(["PUSH"], m.get_preferred_channels("u1", "ALERT"))
        self.assertEqual(["EMAIL"], m.get_preferred_channels("u2", "PROMO"))

    def test_dispatch_by_preference_enqueues_one_notification_per_channel(self):
        d = self.disp(max_retries=1)
        d.user_preferences.set_preference("u1", "MARKETING", ["SMS", "PUSH"])
        d.user_preferences.set_preference("u2", "ALERT", ["SLACK"])
        self.assertTrue(d.dispatch_based_on_preference("u1", "sale", "MARKETING"))
        self.assertTrue(d.dispatch_based_on_preference("u2", "error", "ALERT", priority=0))
        got = []
        while not d.queue.empty():
            got.append(d.queue.get())
        self.assertEqual("SLACK", got[0].channel_type)
        self.assertEqual({"SMS", "PUSH", "SLACK"}, {x.channel_type for x in got})

    def test_dispatch_by_preference_with_an_empty_channel_list_enqueues_nothing(self):
        d = self.disp()
        d.user_preferences.set_preference("u1", "PROMO", [])
        self.assertFalse(d.dispatch_based_on_preference("u1", "m", "PROMO"))
        self.assertEqual(0, d.queue.qsize())

    # ---- service
    def test_service_idempotency_and_overflow(self):
        svc = self.s.NotificationService(self.disp(rate_limit=100, max_retries=1), capacity=5, max_retries=1)
        S = self.s.IntentState
        self.assertEqual(S.PENDING, svc.submit_intent("PROMO", "u1", "EMAIL", "Hello"))
        self.assertEqual(S.CONFLICT, svc.submit_intent("PROMO", "u1", "EMAIL", "Hello"))
        for i in range(4):
            svc.submit_intent("PROMO", "u%d" % (i + 10), "EMAIL", "Hello")
        self.assertEqual(S.FAILED, svc.submit_intent("PROMO", "u100", "EMAIL", "Hello"))

    def test_unsubscribed_user_fails_and_is_not_recorded(self):
        svc = self.s.NotificationService(self.disp(), capacity=5, max_retries=1)
        svc.unsubscribe("u3")
        self.assertEqual(self.s.IntentState.FAILED, svc.submit_intent("PROMO", "u3", "EMAIL", "m"))
        self.assertIsNone(svc.get_intent_state("PROMO:u3:EMAIL"))

    def test_submit_only_enqueues_and_leaves_the_intent_pending(self):
        d = self.disp()
        svc = self.s.NotificationService(d, capacity=5, max_retries=1)
        svc.submit_intent("PROMO", "u1", "SMS", "hi", priority=2)
        self.assertEqual(self.s.IntentState.PENDING, svc.get_intent_state("PROMO:u1:SMS"))
        queued = d.queue.get()
        self.assertEqual(("u1", "PROMO:u1:SMS|hi", "SMS", 2),
                         (queued.user_id, queued.message, queued.channel_type, queued.priority))
        self.assertEqual([], RecordingThread.started)

    def test_delivery_state_transitions(self):
        n = self.n
        d = self.disp(rate_limit=100, max_retries=1)
        svc = self.s.NotificationService(d, capacity=10, max_retries=1)

        class Ok(n.Channel):
            def send(self, notification):
                return True

        svc.wrap_channel("EMAIL", self.failing_channel())
        svc.wrap_channel("SMS", Ok())
        svc.submit_intent("ALERT", "u1", "EMAIL", "Hello")
        svc.submit_intent("ALERT", "u2", "SMS", "Hello")
        S = self.s.IntentState
        self.assertEqual(S.PENDING, svc.get_intent_state("ALERT:u1:EMAIL"))
        with mock.patch.object(n.time, "time", return_value=1000.0):
            d.process_one()
            d.process_one()
        self.assertEqual(S.COMPLETED, svc.get_intent_state("ALERT:u2:SMS"))
        self.assertEqual(S.IN_PROGRESS, svc.get_intent_state("ALERT:u1:EMAIL"))
        with mock.patch.object(n.time, "time", return_value=1010.0):
            d.process_one()
        self.assertEqual(S.FAILED, svc.get_intent_state("ALERT:u1:EMAIL"))

    def test_service_max_retries_zero_fails_on_the_first_failure(self):
        d = self.disp(max_retries=5)
        svc = self.s.NotificationService(d, capacity=2, max_retries=0)
        svc.wrap_channel("EMAIL", self.failing_channel())
        svc.submit_intent("A", "u1", "EMAIL", "m")
        d.process_one()
        self.assertEqual(self.s.IntentState.FAILED, svc.get_intent_state("A:u1:EMAIL"))
        self.assertEqual(0, svc.current_size)

    def test_capacity_is_freed_on_success_and_on_final_failure(self):
        n = self.n

        class Ok(n.Channel):
            def send(self, notification):
                return True

        d = self.disp()
        svc = self.s.NotificationService(d, capacity=1, max_retries=0)
        svc.wrap_channel("SMS", Ok())
        svc.submit_intent("A", "u1", "SMS", "m")
        self.assertEqual(1, svc.current_size)
        d.process_one()
        self.assertEqual(0, svc.current_size)
        self.assertEqual(self.s.IntentState.PENDING, svc.submit_intent("A", "u2", "SMS", "m"))

    def test_wrapped_channel_exception_counts_as_failure(self):
        n = self.n

        class Boom(n.Channel):
            def send(self, notification):
                raise RuntimeError("down")

        d = self.disp()
        svc = self.s.NotificationService(d, capacity=1, max_retries=0)
        svc.wrap_channel("EMAIL", Boom())
        svc.submit_intent("A", "u1", "EMAIL", "m")
        self.assertFalse(d.process_one())
        self.assertEqual(self.s.IntentState.FAILED, svc.get_intent_state("A:u1:EMAIL"))

    def test_process_callback_ignores_a_finished_intent(self):
        svc = self.s.NotificationService(self.disp(), capacity=1, max_retries=0)
        svc.submit_intent("A", "u1", "EMAIL", "m")
        svc.process_callback("A:u1:EMAIL", True)
        svc.process_callback("A:u1:EMAIL", False)
        self.assertEqual(self.s.IntentState.COMPLETED, svc.get_intent_state("A:u1:EMAIL"))

    def test_dispatch_submits_one_intent_per_preferred_channel(self):
        d = self.disp()
        d.user_preferences.set_preference("u1", "PROMO", ["SMS", "PUSH"])
        svc = self.s.NotificationService(d, capacity=5, max_retries=0)
        svc.dispatch("PROMO", "u1", "hi")
        self.assertEqual(self.s.IntentState.PENDING, svc.get_intent_state("PROMO:u1:SMS"))
        self.assertEqual(self.s.IntentState.PENDING, svc.get_intent_state("PROMO:u1:PUSH"))
        self.assertEqual(2, d.queue.qsize())

    def test_dispatch_skips_unsubscribed_users(self):
        d = self.disp()
        svc = self.s.NotificationService(d, capacity=5, max_retries=0)
        svc.unsubscribe("u1")
        svc.dispatch("PROMO", "u1", "hi")
        self.assertEqual(0, d.queue.qsize())

    def test_rate_limited_drop_leaves_the_intent_pending_and_holds_capacity(self):
        # Pinned as current behavior: a notification dropped by the dispatcher never reaches the
        # wrapped channel, so the service is never told and the slot is not freed.
        n = self.n

        class Ok(n.Channel):
            def send(self, notification):
                return True

        d = self.disp(rate_limit=0, max_retries=0)
        svc = self.s.NotificationService(d, capacity=1, max_retries=0)
        svc.wrap_channel("SMS", Ok())
        svc.submit_intent("A", "u1", "SMS", "m")
        self.assertFalse(d.process_one())
        self.assertEqual(self.s.IntentState.PENDING, svc.get_intent_state("A:u1:SMS"))
        self.assertEqual(1, svc.current_size)
        self.assertEqual(self.s.IntentState.FAILED, svc.submit_intent("A", "u2", "SMS", "m"))

    def test_service_does_not_start_threads(self):
        svc = self.s.NotificationService(self.disp(), capacity=1, max_retries=0)
        svc.submit_intent("A", "u1", "EMAIL", "m")
        self.assertEqual([], RecordingThread.started)


if __name__ == "__main__":
    unittest.main()
