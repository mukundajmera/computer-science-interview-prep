"""Tests for the v2-scaled track: AsyncNotificationService, the priority queue,
the dead letter queue, DeduplicationService and ProviderRateLimiter."""
import os
import sys
import time
from datetime import datetime, timedelta

import pytest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v1-basic'))
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-scaled'))

from notification_service import (
    ChannelRouter, EmailProvider, Notification, NotificationChannel,
    NotificationPriority, NotificationStatus, NotificationTemplate,
    SendNotificationRequest, UserPreferences,
)
from async_notification_service import (
    AsyncNotificationService, DeadLetterQueue, DeduplicationService,
    NotificationMessage, PriorityNotificationQueue, ProviderRateLimiter,
    TemplateNotFoundError, UserOptedOutError,
)


class FakeTemplates:
    def __init__(self):
        self.templates = {}

    def get_template(self, template_id):
        return self.templates.get(template_id)


class FakePreferences:
    def __init__(self):
        self.prefs = {}

    def get_preferences(self, user_id):
        if user_id not in self.prefs:
            self.prefs[user_id] = UserPreferences(user_id=user_id)
        return self.prefs[user_id]


class FakeRepository:
    def __init__(self):
        self.items = {}

    def save(self, notification):
        self.items[notification.notification_id] = notification

    def find_by_id(self, notification_id):
        return self.items.get(notification_id)

    def for_user(self, user_id):
        return [n for n in self.items.values() if n.user_id == user_id]


def make_notification(priority, content="body"):
    return Notification.create(
        user_id="u1", template_id="welcome", channel=NotificationChannel.EMAIL,
        priority=priority, variables={}, rendered_content=content)


class TestAsyncNotificationService:
    def setup_method(self):
        self.templates = FakeTemplates()
        self.templates.templates["welcome"] = NotificationTemplate(
            template_id="welcome", channel=NotificationChannel.EMAIL,
            name="Welcome", subject="Welcome {{name}}!",
            body="Hello {{name}}", required_variables=["name"])
        self.prefs = FakePreferences()
        # Every test user has an email address so queued messages are delivered
        # instead of entering the 60 second retry schedule.
        for user_id in ("u1", "u2", "u3"):
            self.prefs.prefs[user_id] = UserPreferences(
                user_id=user_id, email_address=f"{user_id}@example.com")
        self.repo = FakeRepository()
        router = ChannelRouter()
        router.register_provider(EmailProvider("test-email"))
        self.service = AsyncNotificationService(
            self.templates, router, self.prefs, self.repo, worker_count=2)

    def teardown_method(self):
        self.service.shutdown()

    def request(self, user_id, priority=NotificationPriority.NORMAL):
        return SendNotificationRequest(
            user_id=user_id, template_id="welcome",
            channel=NotificationChannel.EMAIL,
            variables={"name": "Ann"}, priority=priority)

    def await_status(self, notification_id, wanted):
        for _ in range(100):
            found = self.service.get_status(notification_id)
            if found is not None and found.status == wanted:
                return found
            time.sleep(0.05)
        pytest.fail(f"notification never reached {wanted}")

    def test_send_returns_queued_response_with_estimate_and_stores_notification(self):
        before = datetime.utcnow()
        response = self.service.send(self.request("u1", NotificationPriority.HIGH))
        after = datetime.utcnow()

        assert response['status'] == 'queued'
        assert self.service.get_status(response['notification_id']) is not None
        # HIGH priority estimate is 30 seconds from now.
        assert before + timedelta(seconds=30) <= response['estimated_delivery']
        assert response['estimated_delivery'] <= after + timedelta(seconds=30)

    def assert_estimate(self, priority, seconds):
        before = datetime.utcnow()
        response = self.service.send(self.request("u1", priority))
        after = datetime.utcnow()

        assert before + timedelta(seconds=seconds) <= response['estimated_delivery'], priority
        assert response['estimated_delivery'] <= after + timedelta(seconds=seconds), priority

    def test_estimated_delivery_depends_on_priority(self):
        self.assert_estimate(NotificationPriority.CRITICAL, 1)
        self.assert_estimate(NotificationPriority.HIGH, 30)
        self.assert_estimate(NotificationPriority.NORMAL, 300)
        self.assert_estimate(NotificationPriority.LOW, 3600)

    def test_worker_delivers_notification_asynchronously(self):
        response = self.service.send(self.request("u1", NotificationPriority.CRITICAL))

        delivered = self.await_status(response['notification_id'], NotificationStatus.DELIVERED)
        assert delivered.sent_at is not None
        assert delivered.delivered_at is not None
        assert delivered.attempt_count == 0
        assert delivered.rendered_content == "Hello Ann"
        assert self.service.dlq_size == 0

    def test_opted_out_user_is_rejected_before_queueing(self):
        self.prefs.prefs["u1"] = UserPreferences(user_id="u1", email_enabled=False)

        with pytest.raises(UserOptedOutError):
            self.service.send(self.request("u1"))
        assert self.repo.for_user("u1") == []

    def test_unknown_template_is_rejected(self):
        bad = SendNotificationRequest(
            user_id="u1", template_id="missing",
            channel=NotificationChannel.EMAIL, variables={})

        with pytest.raises(TemplateNotFoundError):
            self.service.send(bad)
        assert self.repo.for_user("u1") == []


class TestQueues:
    def test_priority_queue_orders_by_priority_then_enqueue_time(self):
        queue = PriorityNotificationQueue()
        prefs = UserPreferences(user_id="u1")
        order = [NotificationPriority.LOW, NotificationPriority.NORMAL,
                 NotificationPriority.CRITICAL, NotificationPriority.HIGH,
                 NotificationPriority.NORMAL]
        ids = []
        for priority in order:
            notification = make_notification(priority)
            ids.append(notification.notification_id)
            queue.enqueue(NotificationMessage(notification=notification, preferences=prefs))
            time.sleep(0.005)
        assert queue.size() == 5

        polled = [queue.poll(timeout=1.0).notification.notification_id for _ in range(5)]

        # CRITICAL, HIGH, then the two NORMAL ones in enqueue order, then LOW.
        assert polled == [ids[2], ids[3], ids[1], ids[4], ids[0]]
        assert queue.poll(timeout=0.01) is None
        assert queue.size() == 0

    def test_dead_letter_queue_is_fifo_and_empty_poll_returns_none(self):
        dlq = DeadLetterQueue()
        prefs = UserPreferences(user_id="u1")
        first = make_notification(NotificationPriority.NORMAL, "a")
        second = make_notification(NotificationPriority.NORMAL, "b")

        assert dlq.poll() is None
        dlq.add(NotificationMessage(notification=first, preferences=prefs))
        dlq.add(NotificationMessage(notification=second, preferences=prefs))

        assert dlq.size() == 2
        assert dlq.poll().notification is first
        assert dlq.poll().notification is second
        assert dlq.size() == 0

    def test_message_retry_counter_starts_at_zero_and_increments(self):
        message = NotificationMessage(
            notification=make_notification(NotificationPriority.LOW),
            preferences=UserPreferences(user_id="u1"))

        assert message.retry_count == 0
        message.increment_retry()
        message.increment_retry()
        assert message.retry_count == 2


class TestDeduplicationService:
    def test_idempotency_key_round_trip_and_empty_keys_ignored(self):
        dedup = DeduplicationService()

        assert dedup.check_idempotency_key("k1") is None
        dedup.store_idempotency_key("k1", "n-1")
        assert dedup.check_idempotency_key("k1") == "n-1"
        assert dedup.check_idempotency_key("k2") is None

        dedup.store_idempotency_key("", "n-2")
        assert dedup.check_idempotency_key("") is None
        assert dedup.check_idempotency_key(None) is None

    def test_content_duplicate_within_window_ignores_variable_order(self):
        dedup = DeduplicationService()

        assert dedup.is_content_duplicate("u1", "t1", "email", {"a": "1", "b": "2"}) is False
        assert dedup.is_content_duplicate("u1", "t1", "email", {"a": "1", "b": "2"}) is True
        assert dedup.is_content_duplicate("u1", "t1", "email", {"b": "2", "a": "1"}) is True

    def test_content_duplicate_key_covers_user_template_channel_and_variables(self):
        dedup = DeduplicationService()
        base = {"a": "1"}

        assert dedup.is_content_duplicate("u1", "t1", "email", base) is False
        assert dedup.is_content_duplicate("u2", "t1", "email", base) is False
        assert dedup.is_content_duplicate("u1", "t2", "email", base) is False
        assert dedup.is_content_duplicate("u1", "t1", "sms", base) is False
        assert dedup.is_content_duplicate("u1", "t1", "email", {"a": "2"}) is False
        # Missing variables form their own key.
        assert dedup.is_content_duplicate("u1", "t1", "email", None) is False
        assert dedup.is_content_duplicate("u1", "t1", "email", None) is True

    def test_content_duplicate_window_expires_after_one_hour_and_cleanup_drops_old_entries(self):
        dedup = DeduplicationService()
        assert dedup.is_content_duplicate("u1", "t1", "email", {"a": "1"}) is False
        # No clock seam: age the stored timestamp directly.
        assert len(dedup._content_hashes) == 1
        key = next(iter(dedup._content_hashes))

        dedup._content_hashes[key] = time.time() - 59 * 60
        assert dedup.is_content_duplicate("u1", "t1", "email", {"a": "1"}) is True

        dedup._content_hashes[key] = time.time() - 61 * 60
        dedup.cleanup()
        assert dedup._content_hashes == {}

        dedup._content_hashes[key] = time.time() - 61 * 60
        assert dedup.is_content_duplicate("u1", "t1", "email", {"a": "1"}) is False

    def test_cleanup_keeps_fresh_entries(self):
        dedup = DeduplicationService()
        assert dedup.is_content_duplicate("u1", "t1", "email", None) is False

        dedup.cleanup()

        assert dedup.is_content_duplicate("u1", "t1", "email", None) is True


class TestProviderRateLimiter:
    def test_unconfigured_provider_is_never_limited(self):
        limiter = ProviderRateLimiter()
        assert all(limiter.allow_request("unknown") for _ in range(50))

    def test_bucket_allows_capacity_then_rejects_then_refills(self):
        limiter = ProviderRateLimiter()
        limiter.configure("sendgrid", 2)

        assert limiter.allow_request("sendgrid") is True
        assert limiter.allow_request("sendgrid") is True
        assert limiter.allow_request("sendgrid") is False
        # Another provider is unaffected.
        assert limiter.allow_request("twilio") is True

        # 2 tokens per second: after 700ms at least one token is back.
        time.sleep(0.7)
        assert limiter.allow_request("sendgrid") is True

    def test_refill_never_raises_tokens_above_capacity(self):
        limiter = ProviderRateLimiter()
        limiter.configure("capped", 2)
        bucket = limiter._buckets["capped"]

        # Bucket is full; pretend the last refill was 100 seconds ago.
        bucket.last_refill = time.time() - 100
        assert limiter.allow_request("capped") is True

        # Capacity 2, one token consumed: refill is capped, so about 1 is left, not ~200.
        assert bucket.tokens <= 1.5
        assert limiter.allow_request("capped") is True
        assert limiter.allow_request("capped") is False

    def test_reconfigure_resets_the_bucket(self):
        limiter = ProviderRateLimiter()
        limiter.configure("sendgrid", 1)
        assert limiter.allow_request("sendgrid") is True
        assert limiter.allow_request("sendgrid") is False

        limiter.configure("sendgrid", 1)

        assert limiter.allow_request("sendgrid") is True
