"""Tests for the v2-extended Python track of event-bus-pubsub-broker."""
import os
import sys

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "v1-basic")))
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "v2-extended")))

import pytest

from backpressure import BoundedPartition, BoundedTopic
from consumer import Consumer
from manual_offset import AcknowledgingConsumerGroup
from partition import Partition
from partition_strategy import RoundRobinPartitionStrategy
from retry_dlq import RetryingConsumerGroup


class RecordingConsumer(Consumer):
    def __init__(self, consumer_id, fail_ids=(), fail_times=None):
        self._id = consumer_id
        self.messages = []
        self._fail_ids = set(fail_ids)
        self._fail_times = {} if fail_times is None else dict(fail_times)

    @property
    def consumer_id(self):
        return self._id

    def consume(self, message):
        if message.id in self._fail_ids:
            raise RuntimeError("always fails: " + message.id)
        remaining = self._fail_times.get(message.id, 0)
        if remaining > 0:
            self._fail_times[message.id] = remaining - 1
            raise RuntimeError("transient failure: " + message.id)
        self.messages.append(message)


def pub(topic, n, **kw):
    return topic.publish(message_id="m%d" % n, payload="p%d" % n,
                         key=kw.get("key"), timestamp_millis=1000 + n)


# ---------- item 1: bounded back-pressure ----------

def test_bounded_partition_accepts_up_to_capacity_then_rejects():
    p = BoundedPartition(Partition(0), max_size=2)
    assert p.append("m1", "t", "a", None, 1) is not None
    assert p.append("m2", "t", "b", None, 2) is not None
    assert p.append("m3", "t", "c", None, 3) is None
    assert p.append("m4", "t", "d", None, 4) is None
    assert p.rejected_count == 2
    assert p.size() == 2
    assert [m.id for m in p.read_from(0)] == ["m1", "m2"]


def test_bounded_topic_publish_reports_rejection_without_raising():
    t = BoundedTopic("orders", 1, RoundRobinPartitionStrategy(), max_partition_size=1)
    first = pub(t, 1)
    assert first.accepted and first.message.id == "m1"
    second = pub(t, 2)
    assert not second.accepted and second.message is None
    assert "full" in second.reason
    assert t.get_partition(0).rejected_count == 1


# ---------- item 2: manual ack / at-least-once ----------

def test_poll_does_not_advance_without_ack_and_redelivers():
    p = Partition(0)
    p.append("m1", "t", "a", None, 1)
    c = RecordingConsumer("c1")
    g = AcknowledgingConsumerGroup("g")
    g.add_consumer(c)
    assert g.poll(p) == 1
    assert g.committed_offset(0) == 0
    assert g.poll(p) == 1  # redelivery of the same message
    assert [m.id for m in c.messages] == ["m1", "m1"]
    g.ack(0, 0)
    assert g.committed_offset(0) == 1
    assert g.poll(p) == 0


def test_consumer_failure_leaves_message_unacked():
    p = Partition(0)
    p.append("m1", "t", "a", None, 1)
    p.append("m2", "t", "b", None, 2)
    c = RecordingConsumer("c1", fail_times={"m1": 1})
    g = AcknowledgingConsumerGroup("g")
    g.add_consumer(c)
    assert g.poll(p, max_messages=2) == 0  # m1 fails, batch stops (order kept)
    assert g.poll(p, max_messages=2) == 2  # retry: m1 now succeeds, then m2
    assert [m.id for m in c.messages] == ["m1", "m2"]


def test_poll_round_robins_across_consumers():
    p = Partition(0)
    for i in range(4):
        p.append("m%d" % i, "t", "x", None, i)
    c1, c2 = RecordingConsumer("c1"), RecordingConsumer("c2")
    g = AcknowledgingConsumerGroup("g")
    g.add_consumer(c1)
    g.add_consumer(c2)
    assert g.poll(p, max_messages=4) == 4
    assert [m.id for m in c1.messages] == ["m0", "m2"]
    assert [m.id for m in c2.messages] == ["m1", "m3"]


def test_empty_group_polls_nothing():
    p = Partition(0)
    p.append("m1", "t", "a", None, 1)
    assert AcknowledgingConsumerGroup("g").poll(p) == 0


# ---------- item 3: retry + dead-letter ----------

def test_transient_failure_retries_until_success():
    p = Partition(0)
    p.append("m1", "t", "a", None, 1)
    dlq = Partition(0)
    c = RecordingConsumer("c1", fail_times={"m1": 2})
    g = RetryingConsumerGroup("g", max_attempts=3)
    g.add_consumer(c)
    assert g.poll(p, dlq) == 0  # attempt 1 fails
    assert g.poll(p, dlq) == 0  # attempt 2 fails
    assert g.poll(p, dlq) == 1  # attempt 3 succeeds
    assert g.committed_offset(0) == 1
    assert g.dead_letters() == []
    assert dlq.size() == 0
    assert [m.id for m in c.messages] == ["m1"]


def test_persistent_failure_dead_letters_and_unblocks_later_messages():
    p = Partition(0)
    p.append("poison", "orders", "bad", None, 1)
    p.append("m2", "orders", "good", None, 2)
    dlq = Partition(0)
    c = RecordingConsumer("c1", fail_ids={"poison"})
    g = RetryingConsumerGroup("g", max_attempts=2)
    g.add_consumer(c)

    assert g.poll(p, dlq) == 0   # attempt 1 fails -> retry pending
    assert g.poll(p, dlq) == 1   # attempt 2 exhausts -> DLQ, then m2 succeeds
    assert g.committed_offset(0) == 2

    letters = g.dead_letters()
    assert len(letters) == 1
    letter = letters[0]
    assert letter.message_id == "poison"
    assert letter.original_topic == "orders"
    assert letter.original_offset == 0
    assert letter.attempts == 2
    assert "RuntimeError" in letter.last_error

    assert dlq.size() == 1
    dead = dlq.read_from(0)[0]
    assert dead.topic_name == "orders.DLQ"
    assert dead.payload == "bad"
    assert [m.id for m in c.messages] == ["m2"]


def test_dead_lettered_message_is_not_redelivered():
    p = Partition(0)
    p.append("poison", "t", "bad", None, 1)
    dlq = Partition(0)
    c = RecordingConsumer("c1", fail_ids={"poison"})
    g = RetryingConsumerGroup("g", max_attempts=1)
    g.add_consumer(c)
    assert g.poll(p, dlq) == 0  # single attempt -> straight to DLQ
    assert len(g.dead_letters()) == 1
    assert g.poll(p, dlq) == 0  # nothing left to deliver
    assert dlq.size() == 1


def test_dlq_full_blocks_without_loss():
    """Round-1 review: a full bounded DLQ must not ack or record - the
    message stays pending and the batch stops."""
    p = Partition(0)
    for i in range(3):
        p.append("poison%d" % i, "t", "bad", None, i)
    dlq = BoundedPartition(Partition(9), 1)
    c = RecordingConsumer("c1", fail_ids={"poison0", "poison1", "poison2"})
    g = RetryingConsumerGroup("g", max_attempts=1)
    g.add_consumer(c)
    assert g.poll(p, dlq, max_messages=10) == 0
    # poison0 dead-lettered; poison1 blocked on the full DLQ: not acked,
    # not recorded, batch stopped.
    assert dlq.size() == 1
    assert len(g.dead_letters()) == 1
    assert g.committed_offset(0) == 1
    # Still blocked on the next poll; nothing silently lost.
    assert g.poll(p, dlq, max_messages=10) == 0
    assert dlq.size() == 1
    assert len(g.dead_letters()) == 1
    assert g.committed_offset(0) == 1


def test_ack_rejects_never_delivered_offsets():
    """Round-1 review: a stale/buggy ack must not skip unseen messages."""
    g = AcknowledgingConsumerGroup("g")
    with pytest.raises(ValueError):
        g.ack(0, 100)
    p = Partition(0)
    p.append("m1", "t", "a", None, 1)
    g.add_consumer(RecordingConsumer("c1"))
    assert g.poll(p) == 1
    g.ack(0, 0)
    assert g.committed_offset(0) == 1
    with pytest.raises(ValueError):
        g.ack(0, 5)


def test_ack_inside_consume_callback_does_not_deadlock():
    """Round-1 review (both reviewers): manual-ack groups are naturally
    used by acking inside the callback; the poll lock is reentrant."""
    p = Partition(0)
    p.append("m1", "t", "a", None, 1)
    g = AcknowledgingConsumerGroup("g")

    class AckingConsumer(Consumer):
        @property
        def consumer_id(self):
            return "c1"

        def consume(self, message):
            g.ack(message.partition_id, message.offset)

    g.add_consumer(AckingConsumer())
    assert g.poll(p) == 1
    assert g.committed_offset(0) == 1
    assert g.poll(p) == 0


def test_dead_letters_read_inside_consume_callback_does_not_deadlock():
    """Round-1 review (A): the retry group's lock is reentrant too."""
    p = Partition(0)
    p.append("m1", "t", "a", None, 1)
    dlq = Partition(0)
    g = RetryingConsumerGroup("g", max_attempts=2)
    seen = []

    class InspectingConsumer(Consumer):
        @property
        def consumer_id(self):
            return "c1"

        def consume(self, message):
            seen.append(len(g.dead_letters()))

    g.add_consumer(InspectingConsumer())
    assert g.poll(p, dlq) == 1
    assert seen == [0]
