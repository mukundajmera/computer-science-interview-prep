import sys
import os
import pytest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v1-basic')))
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-extended')))
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')))

from email_service import EmailService as V1EmailService, EmailMessage as V1EmailMessage
from email_service_v2 import EmailMessage as V2EmailMessage
from email_service_v3 import (
    EmailService, EmailMessage, IngestionQueue, RateLimitExceededError,
    ObjectStore, ObjectStoreError, NotificationService, PerUserSearchIndex,
)
from thread_aggregator_v3 import ThreadAggregator


class FakeClock:
    def __init__(self, start: float = 1_000_000.0):
        self.now = start

    def __call__(self) -> float:
        return self.now

    def advance(self, seconds: float):
        self.now += seconds


@pytest.fixture
def email_service():
    return EmailService(spam_keywords=["viagra", "lottery", "free money"])


# --- Parity tests: v3 must keep every v1/v2 guarantee ---

def test_v1_still_works():
    v1 = V1EmailService(spam_keywords=["viagra"])
    msg = V1EmailMessage(sender="alice@demo.com", to_recipients=["bob@demo.com"], subject="Hi")
    v1.send_email("alice@demo.com", msg)
    assert len(v1.get_mailbox("bob@demo.com").get_messages_in_folder("Inbox")) == 1


def test_send_and_inbox_delivery(email_service):
    msg = EmailMessage(
        sender="alice@demo.com",
        to_recipients=["bob@demo.com"],
        subject="Hello",
        body="How are you?"
    )
    email_service.send_email("alice@demo.com", msg)

    alice_mailbox = email_service.get_mailbox("alice@demo.com")
    assert len(alice_mailbox.get_messages_in_folder("Sent")) == 1

    bob_mailbox = email_service.get_mailbox("bob@demo.com")
    inbox = bob_mailbox.get_messages_in_folder("Inbox")
    assert len(inbox) == 1
    assert inbox[0].subject == "Hello"


def test_threading_via_in_reply_to(email_service):
    msg1 = EmailMessage(
        sender="alice@demo.com",
        to_recipients=["bob@demo.com"],
        subject="Project",
        body="Let's start"
    )
    email_service.send_email("alice@demo.com", msg1)

    msg2 = EmailMessage(
        sender="bob@demo.com",
        to_recipients=["alice@demo.com"],
        subject="Re: Project",
        body="Sure",
        in_reply_to=msg1.message_id,
        references=[msg1.message_id]
    )
    email_service.send_email("bob@demo.com", msg2)

    threads = email_service.get_conversations_in_folder("alice@demo.com", "Inbox")
    assert len(threads) == 1
    assert len(threads[0]) == 1
    assert threads[0][0].subject == "Re: Project"


def test_unread_count_tracking(email_service):
    msg1 = EmailMessage(sender="alice@demo.com", to_recipients=["bob@demo.com"], subject="S1")
    msg2 = EmailMessage(sender="alice@demo.com", to_recipients=["bob@demo.com"], subject="S2")

    email_service.send_email("alice@demo.com", msg1)
    email_service.send_email("alice@demo.com", msg2)

    bob_mailbox = email_service.get_mailbox("bob@demo.com")
    assert bob_mailbox.get_unread_count("Inbox") == 2

    received_msg1 = bob_mailbox.get_message_by_id(msg1.message_id)
    received_msg1.mark_as_read()
    assert bob_mailbox.get_unread_count("Inbox") == 1


def test_attachment_storage_pointer(email_service):
    msg = EmailMessage(
        sender="alice@demo.com",
        to_recipients=["bob@demo.com"],
        subject="Photos",
        body="See attached",
        attachment_references=["s3://bucket/photo1.jpg"]
    )
    email_service.send_email("alice@demo.com", msg)

    bob_mailbox = email_service.get_mailbox("bob@demo.com")
    received = bob_mailbox.get_messages_in_folder("Inbox")[0]

    assert len(received.attachment_references) == 1
    assert received.attachment_references[0] == "s3://bucket/photo1.jpg"


def test_folder_move_and_delete(email_service):
    msg = EmailMessage(sender="alice@demo.com", to_recipients=["bob@demo.com"], subject="Hello")
    email_service.send_email("alice@demo.com", msg)

    bob_mailbox = email_service.get_mailbox("bob@demo.com")
    assert len(bob_mailbox.get_messages_in_folder("Inbox")) == 1

    bob_mailbox.delete_message(msg.message_id)
    assert len(bob_mailbox.get_messages_in_folder("Inbox")) == 0
    assert len(bob_mailbox.get_messages_in_folder("Trash")) == 1

    spam_msg = EmailMessage(sender="eve@demo.com", to_recipients=["bob@demo.com"], subject="Win Free Money")
    email_service.send_email("eve@demo.com", spam_msg)

    assert len(bob_mailbox.get_messages_in_folder("Spam")) == 1
    assert bob_mailbox.get_messages_in_folder("Spam")[0].subject == "Win Free Money"


# --- v2 item 1: asynchronous, fail-closed inbound ingestion ---

def test_inbound_enqueue_then_process(email_service):
    msg = EmailMessage(sender="ext@yahoo.example", to_recipients=["bob@demo.com"], subject="External")
    accepted = email_service.receive_email_inbound("bob@demo.com", msg)
    assert accepted is True
    # Async: nothing delivered until the worker runs.
    bob_mailbox = email_service.get_mailbox("bob@demo.com")
    assert len(bob_mailbox.get_messages_in_folder("Inbox")) == 0
    assert email_service.ingestion_queue.depth() == 1

    delivered = email_service.process_pending()
    assert delivered == 1
    assert len(bob_mailbox.get_messages_in_folder("Inbox")) == 1
    assert email_service.ingestion_queue.depth() == 0


def test_inbound_fails_closed_when_queue_down(email_service):
    email_service.ingestion_queue.inject_failures(1)
    msg = EmailMessage(sender="ext@yahoo.example", to_recipients=["bob@demo.com"], subject="Retry me")
    accepted = email_service.receive_email_inbound("bob@demo.com", msg)
    # Transient 4xx: nothing accepted, nothing queued, sender will retry.
    assert accepted is False
    assert email_service.ingestion_queue.depth() == 0

    # The MTA's retry succeeds once the queue recovers.
    accepted_retry = email_service.receive_email_inbound("bob@demo.com", msg)
    assert accepted_retry is True
    assert email_service.process_pending() == 1
    assert len(email_service.get_mailbox("bob@demo.com").get_messages_in_folder("Inbox")) == 1


def test_inbound_spam_routed_after_processing(email_service):
    spam = EmailMessage(sender="eve@demo.com", to_recipients=["bob@demo.com"], subject="Win Free Money")
    assert email_service.receive_email_inbound("bob@demo.com", spam) is True
    # Not yet classified: spam routing happens in the async pipeline.
    assert len(email_service.get_mailbox("bob@demo.com").get_messages_in_folder("Spam")) == 0
    email_service.process_pending()
    assert len(email_service.get_mailbox("bob@demo.com").get_messages_in_folder("Spam")) == 1


def test_inbound_fifo_order_preserved(email_service):
    for i in range(3):
        email_service.receive_email_inbound("bob@demo.com", EmailMessage(
            sender="ext@demo.com", to_recipients=["bob@demo.com"], subject=f"m{i}"))
    email_service.process_pending()
    inbox = email_service.get_mailbox("bob@demo.com").get_messages_in_folder("Inbox")
    assert [m.subject for m in inbox] == ["m0", "m1", "m2"]


# --- v2 item 2: outbound rate limiting ---

def test_rate_limit_allows_within_window():
    clock = FakeClock()
    service = EmailService(max_sends_per_window=3, rate_window_seconds=60.0, clock=clock)
    for i in range(3):
        service.send_email("alice@demo.com", EmailMessage(
            sender="alice@demo.com", to_recipients=["bob@demo.com"], subject=f"n{i}"))
    assert len(service.get_mailbox("bob@demo.com").get_messages_in_folder("Inbox")) == 3


def test_rate_limit_blocks_over_limit():
    clock = FakeClock()
    service = EmailService(max_sends_per_window=2, rate_window_seconds=60.0, clock=clock)
    for i in range(2):
        service.send_email("alice@demo.com", EmailMessage(
            sender="alice@demo.com", to_recipients=["bob@demo.com"], subject=f"n{i}"))
    with pytest.raises(RateLimitExceededError):
        service.send_email("alice@demo.com", EmailMessage(
            sender="alice@demo.com", to_recipients=["bob@demo.com"], subject="n2"))
    # The rejected send delivered nothing, not even the Sent copy.
    assert len(service.get_mailbox("bob@demo.com").get_messages_in_folder("Inbox")) == 2
    assert len(service.get_mailbox("alice@demo.com").get_messages_in_folder("Sent")) == 2


def test_rate_limit_window_resets():
    clock = FakeClock()
    service = EmailService(max_sends_per_window=1, rate_window_seconds=60.0, clock=clock)
    service.send_email("alice@demo.com", EmailMessage(
        sender="alice@demo.com", to_recipients=["bob@demo.com"], subject="first"))
    with pytest.raises(RateLimitExceededError):
        service.send_email("alice@demo.com", EmailMessage(
            sender="alice@demo.com", to_recipients=["bob@demo.com"], subject="second"))
    clock.advance(61.0)
    service.send_email("alice@demo.com", EmailMessage(
        sender="alice@demo.com", to_recipients=["bob@demo.com"], subject="after window"))
    subjects = [m.subject for m in service.get_mailbox("bob@demo.com").get_messages_in_folder("Inbox")]
    assert subjects == ["first", "after window"]


def test_rate_limit_is_per_sender():
    clock = FakeClock()
    service = EmailService(max_sends_per_window=1, rate_window_seconds=60.0, clock=clock)
    service.send_email("alice@demo.com", EmailMessage(
        sender="alice@demo.com", to_recipients=["bob@demo.com"], subject="from alice"))
    # Bob's quota is independent of Alice's.
    service.send_email("bob@demo.com", EmailMessage(
        sender="bob@demo.com", to_recipients=["alice@demo.com"], subject="from bob"))
    assert len(service.get_mailbox("alice@demo.com").get_messages_in_folder("Inbox")) == 1


# --- v2 item 3: order-independent threading ---

def _msg(subject, ts, in_reply_to=None, references=None):
    m = EmailMessage(sender="x@demo.com", to_recipients=["y@demo.com"], subject=subject,
                     in_reply_to=in_reply_to, references=references)
    m.timestamp = ts
    return m


def test_threading_reply_arriving_before_parent():
    parent = _msg("Parent", ts=1.0)
    reply = _msg("Re: Parent", ts=2.0, in_reply_to=parent.message_id,
                 references=[parent.message_id])
    # v1 bug scenario: the reply appears BEFORE its parent in the list.
    threads = ThreadAggregator.group_messages_into_threads([reply, parent])
    assert len(threads) == 1
    assert [m.subject for m in threads[0]] == ["Parent", "Re: Parent"]


def test_threading_multi_level_chain_shuffled():
    m1 = _msg("Root", ts=1.0)
    m2 = _msg("Re: Root", ts=2.0, in_reply_to=m1.message_id, references=[m1.message_id])
    m3 = _msg("Re: Re: Root", ts=3.0, in_reply_to=m2.message_id,
              references=[m1.message_id, m2.message_id])
    threads = ThreadAggregator.group_messages_into_threads([m3, m1, m2])
    assert len(threads) == 1
    assert [m.subject for m in threads[0]] == ["Root", "Re: Root", "Re: Re: Root"]


def test_threading_cycle_in_headers_terminates():
    a = _msg("A", ts=1.0)
    b = _msg("B", ts=2.0, in_reply_to=a.message_id, references=[a.message_id])
    a.in_reply_to = b.message_id
    a.references = [b.message_id]
    threads = ThreadAggregator.group_messages_into_threads([a, b])
    assert len(threads) == 1
    assert len(threads[0]) == 2


def test_threading_unknown_reference_starts_new_thread():
    orphan = _msg("Orphan reply", ts=1.0, in_reply_to="missing@elsewhere",
                  references=["missing@elsewhere"])
    threads = ThreadAggregator.group_messages_into_threads([orphan])
    assert len(threads) == 1
    assert threads[0][0].subject == "Orphan reply"


# --- v3 item 3: body offload to object storage (PITFALLS #4) ---

def test_body_offloaded_once_for_all_copies(email_service):
    # The "50 recipients, 50 copies?" probe: one physical body, shared ref.
    msg = EmailMessage(sender="alice@demo.com",
                       to_recipients=["bob@demo.com", "carol@demo.com"],
                       subject="Hi", body="shared body bytes")
    email_service.send_email("alice@demo.com", msg)

    assert email_service.object_store.put_count == 1
    body_ref = msg.body_ref
    assert body_ref is not None
    assert email_service.object_store.get(body_ref) == "shared body bytes"

    sent = email_service.get_mailbox("alice@demo.com").get_messages_in_folder("Sent")[0]
    bob = email_service.get_mailbox("bob@demo.com").get_messages_in_folder("Inbox")[0]
    carol = email_service.get_mailbox("carol@demo.com").get_messages_in_folder("Inbox")[0]
    assert sent.body_ref == body_ref
    assert bob.body_ref == body_ref
    assert carol.body_ref == body_ref


def test_body_lazy_loads_after_offload(email_service):
    msg = EmailMessage(sender="alice@demo.com", to_recipients=["bob@demo.com"],
                       subject="Hi", body="lazy me")
    email_service.send_email("alice@demo.com", msg)

    received = email_service.get_mailbox("bob@demo.com").get_messages_in_folder("Inbox")[0]
    # Metadata holds no body bytes until the first read.
    assert received._body is None
    assert received.body == "lazy me"
    assert received._body == "lazy me"  # cached after first load


def test_v2_typed_message_passes_through_inline(email_service):
    msg = V2EmailMessage(sender="alice@demo.com", to_recipients=["bob@demo.com"],
                         subject="Hi", body="inline")
    email_service.send_email("alice@demo.com", msg)
    assert email_service.object_store.put_count == 0  # nothing offloaded
    received = email_service.get_mailbox("bob@demo.com").get_messages_in_folder("Inbox")[0]
    assert received.body == "inline"


def test_inbound_offloads_before_enqueue_and_fails_closed_on_store_outage(email_service):
    email_service.object_store.inject_failures(1)
    msg = EmailMessage(sender="ext@yahoo.example", to_recipients=["bob@demo.com"],
                       subject="Body first", body="payload")
    # Store down: transient 4xx, nothing queued (fail closed).
    assert email_service.receive_email_inbound("bob@demo.com", msg) is False
    assert email_service.ingestion_queue.depth() == 0

    # MTA retry: body durable, then queued, then processed.
    assert email_service.receive_email_inbound("bob@demo.com", msg) is True
    assert email_service.process_pending() == 1
    received = email_service.get_mailbox("bob@demo.com").get_messages_in_folder("Inbox")[0]
    assert received.body == "payload"


# --- v3 item 1: per-user partitioned search index (PITFALLS #2) ---

def test_search_uses_only_the_searching_users_partition(email_service):
    email_service.send_email("alice@demo.com", EmailMessage(
        sender="alice@demo.com", to_recipients=["bob@demo.com"],
        subject="quarterly report", body="numbers"))
    email_service.send_email("dave@demo.com", EmailMessage(
        sender="dave@demo.com", to_recipients=["carol@demo.com"],
        subject="quarterly budget", body="other numbers"))

    # Bob's search only touches his own partition: Carol's matching mail
    # is invisible to him.
    results = email_service.search_messages("bob@demo.com", "quarterly")
    assert [m.subject for m in results] == ["quarterly report"]
    results = email_service.search_messages("carol@demo.com", "quarterly")
    assert [m.subject for m in results] == ["quarterly budget"]
    # The partitions are independent per user.
    assert email_service.search_index.partition_size("bob@demo.com") == 1
    assert email_service.search_index.partition_size("carol@demo.com") == 1


def test_search_matches_body_after_offload(email_service):
    email_service.send_email("alice@demo.com", EmailMessage(
        sender="alice@demo.com", to_recipients=["bob@demo.com"],
        subject="Hi", body="s3tr0n unique term"))
    received = email_service.get_mailbox("bob@demo.com").get_messages_in_folder("Inbox")[0]
    assert received._body is None  # body offloaded
    results = email_service.search_messages("bob@demo.com", "s3tr0n")
    assert len(results) == 1
    assert results[0].message_id == received.message_id


def test_search_results_match_v2_semantics_and_order(email_service):
    # Sender's Sent copy is searchable too (v2 searches Inbox/Sent/Drafts).
    email_service.send_email("alice@demo.com", EmailMessage(
        sender="alice@demo.com", to_recipients=["bob@demo.com"],
        subject="hello there", body="b"))
    alice_results = email_service.search_messages("alice@demo.com", "hello")
    assert len(alice_results) == 1
    assert alice_results[0].is_read  # the Sent copy
    bob_results = email_service.search_messages("bob@demo.com", "hello")
    assert len(bob_results) == 1
    assert not bob_results[0].is_read  # the Inbox copy
    # Spam is not in the searched folders (v2 semantics).
    email_service.send_email("eve@demo.com", EmailMessage(
        sender="eve@demo.com", to_recipients=["bob@demo.com"],
        subject="hello spam", body="free money"))
    bob_results = email_service.search_messages("bob@demo.com", "hello")
    assert len(bob_results) == 1


# --- v3 item 2: real-time new-mail notifications (FOLLOW-UPS #1) ---

def test_new_mail_notification_on_send(email_service):
    events = []
    email_service.notifications.subscribe("bob@demo.com", events.append)
    email_service.send_email("alice@demo.com", EmailMessage(
        sender="alice@demo.com", to_recipients=["bob@demo.com"], subject="S1"))
    email_service.send_email("alice@demo.com", EmailMessage(
        sender="alice@demo.com", to_recipients=["bob@demo.com"], subject="S2"))

    assert events == [
        {"type": "NEW_MAIL", "folder": "Inbox", "unread_count": 1},
        {"type": "NEW_MAIL", "folder": "Inbox", "unread_count": 2},
    ]


def test_notification_for_spam_folder(email_service):
    events = []
    email_service.notifications.subscribe("bob@demo.com", events.append)
    email_service.send_email("eve@demo.com", EmailMessage(
        sender="eve@demo.com", to_recipients=["bob@demo.com"], subject="Win Free Money"))
    assert events == [{"type": "NEW_MAIL", "folder": "Spam", "unread_count": 1}]


def test_notification_after_async_processing(email_service):
    events = []
    email_service.notifications.subscribe("bob@demo.com", events.append)
    email_service.receive_email_inbound("bob@demo.com", EmailMessage(
        sender="ext@demo.com", to_recipients=["bob@demo.com"], subject="External"))
    assert events == []  # not yet processed
    email_service.process_pending()
    assert events == [{"type": "NEW_MAIL", "folder": "Inbox", "unread_count": 1}]


def test_no_notification_for_the_senders_sent_copy(email_service):
    events = []
    email_service.notifications.subscribe("alice@demo.com", events.append)
    email_service.send_email("alice@demo.com", EmailMessage(
        sender="alice@demo.com", to_recipients=["bob@demo.com"], subject="S1"))
    assert events == []


def test_unsubscribe_stops_events(email_service):
    events = []
    listener = events.append
    email_service.notifications.subscribe("bob@demo.com", listener)
    email_service.notifications.unsubscribe("bob@demo.com", listener)
    email_service.send_email("alice@demo.com", EmailMessage(
        sender="alice@demo.com", to_recipients=["bob@demo.com"], subject="S1"))
    assert events == []


# --- round-2 fixes (review findings) ---

def test_search_finds_drafts_added_directly(email_service):
    # Review finding: v2 searches Drafts too, but only send/receive fed the
    # index. Any message in a searched folder must be found.
    draft = EmailMessage(sender="alice@demo.com", to_recipients=[],
                         subject="draft hello", body="draft body")
    email_service.get_mailbox("alice@demo.com").add_message("Drafts", draft)
    results = email_service.search_messages("alice@demo.com", "draft")
    assert [m.message_id for m in results] == [draft.message_id]


def test_search_reflects_edits_and_deletes(email_service):
    mailbox = email_service.get_mailbox("alice@demo.com")
    draft = EmailMessage(sender="alice@demo.com", to_recipients=[],
                         subject="note", body="first wording")
    mailbox.add_message("Drafts", draft)
    assert len(email_service.search_messages("alice@demo.com", "first")) == 1

    # Body edit: the index never goes stale.
    draft.body = "changed content"
    assert email_service.search_messages("alice@demo.com", "first") == []
    assert len(email_service.search_messages("alice@demo.com", "changed")) == 1

    # Moved to Trash: no longer in a searched folder, index entry dropped.
    mailbox.delete_message(draft.message_id)
    assert email_service.search_messages("alice@demo.com", "changed") == []
    assert email_service.search_index.partition_size("alice@demo.com") == 0


def test_raising_subscriber_does_not_break_send_fanout(email_service):
    def boom(event):
        raise RuntimeError("subscriber down")
    got = []
    email_service.notifications.subscribe("bob@demo.com", boom)
    email_service.notifications.subscribe("bob@demo.com", got.append)
    email_service.send_email("alice@demo.com", EmailMessage(
        sender="alice@demo.com", to_recipients=["bob@demo.com", "carol@demo.com"],
        subject="S", body="b"))

    # Both recipients got the mail; the healthy subscriber still got the event.
    assert len(email_service.get_mailbox("bob@demo.com").get_messages_in_folder("Inbox")) == 1
    assert len(email_service.get_mailbox("carol@demo.com").get_messages_in_folder("Inbox")) == 1
    assert got == [{"type": "NEW_MAIL", "folder": "Inbox", "unread_count": 1}]
    assert email_service.notifications.listener_error_count == 1


def test_raising_subscriber_does_not_drop_queued_mail(email_service):
    def boom(event):
        raise RuntimeError("subscriber down")
    email_service.notifications.subscribe("bob@demo.com", boom)
    email_service.receive_email_inbound("bob@demo.com", EmailMessage(
        sender="ext@demo.com", to_recipients=["bob@demo.com"], subject="m0"))
    email_service.receive_email_inbound("carol@demo.com", EmailMessage(
        sender="ext@demo.com", to_recipients=["carol@demo.com"], subject="m1"))

    # The whole batch is delivered despite the broken subscriber.
    assert email_service.process_pending() == 2
    assert len(email_service.get_mailbox("bob@demo.com").get_messages_in_folder("Inbox")) == 1
    assert len(email_service.get_mailbox("carol@demo.com").get_messages_in_folder("Inbox")) == 1
    assert email_service.ingestion_queue.depth() == 0
    assert email_service.notifications.listener_error_count == 1


def test_failed_offload_does_not_burn_rate_limit_slot():
    clock = FakeClock()
    service = EmailService(max_sends_per_window=1, rate_window_seconds=60.0, clock=clock)
    service.object_store.inject_failures(1)
    # Store down: the send fails closed and must NOT consume the quota slot.
    with pytest.raises(ObjectStoreError):
        service.send_email("alice@demo.com", EmailMessage(
            sender="alice@demo.com", to_recipients=["bob@demo.com"], subject="lost"))
    # The retry goes through on the same quota...
    service.send_email("alice@demo.com", EmailMessage(
        sender="alice@demo.com", to_recipients=["bob@demo.com"], subject="retried"))
    # ...and only now is the single slot consumed.
    with pytest.raises(RateLimitExceededError):
        service.send_email("alice@demo.com", EmailMessage(
            sender="alice@demo.com", to_recipients=["bob@demo.com"], subject="over"))
    assert len(service.get_mailbox("bob@demo.com").get_messages_in_folder("Inbox")) == 1


def test_inbound_worker_retries_then_dead_letters(email_service, monkeypatch):
    real_receive = email_service.receive_email

    def flaky(recipient_id, message):
        if recipient_id == "bad@demo.com":
            raise RuntimeError("delivery boom")
        return real_receive(recipient_id, message)

    monkeypatch.setattr(email_service, "receive_email", flaky)
    email_service.receive_email_inbound("bad@demo.com", EmailMessage(
        sender="ext@demo.com", to_recipients=["bad@demo.com"], subject="bad"))
    email_service.receive_email_inbound("carol@demo.com", EmailMessage(
        sender="ext@demo.com", to_recipients=["carol@demo.com"], subject="good"))

    # No head-of-line blocking: the healthy entry delivers in the same pass.
    assert email_service.process_pending() == 1
    assert len(email_service.get_mailbox("carol@demo.com").get_messages_in_folder("Inbox")) == 1
    assert email_service.ingestion_queue.depth() == 1  # bad one requeued

    # Attempts 2 and 3 fail too; then it dead-letters and the queue drains.
    email_service.process_pending()
    email_service.process_pending()
    assert email_service.ingestion_queue.depth() == 0
    assert len(email_service.dead_letters) == 1
    assert email_service.dead_letters[0][0] == "bad@demo.com"


def test_inbound_worker_success_clears_attempt_counter(email_service, monkeypatch):
    real_receive = email_service.receive_email
    state = {"fail": True}

    def flaky(recipient_id, message):
        if state["fail"]:
            raise RuntimeError("transient")
        return real_receive(recipient_id, message)

    monkeypatch.setattr(email_service, "receive_email", flaky)
    email_service.receive_email_inbound("bob@demo.com", EmailMessage(
        sender="ext@demo.com", to_recipients=["bob@demo.com"], subject="retry me"))
    assert email_service.process_pending() == 0
    state["fail"] = False
    assert email_service.process_pending() == 1
    assert email_service.dead_letters == []
    assert len(email_service.get_mailbox("bob@demo.com").get_messages_in_folder("Inbox")) == 1
