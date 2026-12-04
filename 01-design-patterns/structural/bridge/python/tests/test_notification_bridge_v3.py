import importlib.util
from pathlib import Path

import pytest

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


nb = load_module("notification_bridge_v3", "python/v3-advanced/notification_bridge.py")


def test_urgent_notification_switches_sender_at_runtime():
    notification = nb.UrgentNotification(nb.EmailSender("ops@example.com"))
    email = notification.notify("db latency", "incident-7")
    notification.set_sender(nb.SmsSender("+15551234567"))
    sms = notification.notify("db latency", "incident-7")
    assert (email.channel, email.recipient, email.priority) == ("email", "ops@example.com", "HIGH")
    assert (sms.channel, sms.recipient, sms.priority) == ("sms", "+15551234567", "HIGH")
    assert email.subject == sms.subject == "Urgent: incident-7"
    assert email.body == "db latency"


def test_routine_notification_uses_update_subject_and_normal_priority():
    receipt = nb.RoutineNotification(nb.InAppSender("user-1")).notify("body", "weekly")
    assert receipt == nb.DeliveryReceipt("in-app", "user-1", "Update: weekly", "body", "NORMAL")


def test_digest_sends_one_low_priority_receipt_per_sender():
    digest = nb.DigestNotification([nb.EmailSender("team@example.com"), nb.InAppSender("user-123")])
    receipts = digest.notify("3 alerts pending", "daily-summary")
    assert [r.channel for r in receipts] == ["email", "in-app"]
    assert all(r.subject == "Digest: daily-summary" and r.priority == "LOW" for r in receipts)


def test_digest_with_no_senders_returns_empty_list():
    assert nb.DigestNotification([]).notify("x", "y") == []


def test_digest_copies_the_sender_list():
    senders = [nb.EmailSender("a@example.com")]
    digest = nb.DigestNotification(senders)
    senders.append(nb.SmsSender("+1"))
    assert len(digest.notify("x", "y")) == 1


def test_notification_base_is_abstract():
    with pytest.raises(TypeError):
        nb.Notification(nb.EmailSender("a@example.com"))
