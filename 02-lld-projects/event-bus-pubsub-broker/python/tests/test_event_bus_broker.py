"""Unit and concurrency tests for the v1-basic Event Bus / Pub-Sub Broker."""

import os
import sys
import threading
import unittest
from typing import List

sys.path.insert(
    0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "v1-basic"))
)

from broker import Broker  # noqa: E402
from consumer import Consumer  # noqa: E402
from message import Message  # noqa: E402
from partition_strategy import KeyHashPartitionStrategy  # noqa: E402
from producer import Producer  # noqa: E402


BASE_EPOCH_MILLIS = 1700000000000


class MutableClock:
    """Controllable clock returning epoch milliseconds without sleeping."""

    def __init__(self, initial_millis: int) -> None:
        self._current_millis = initial_millis
        self._lock = threading.Lock()

    def advance_millis(self, delta: int) -> None:
        with self._lock:
            self._current_millis += delta

    def __call__(self) -> int:
        with self._lock:
            return self._current_millis


class RecordingConsumer(Consumer):
    """Thread-safe test consumer capturing all delivered messages."""

    def __init__(self, cid: str) -> None:
        self._id = cid
        self._received: List[Message] = []
        self._lock = threading.Lock()

    @property
    def consumer_id(self) -> str:
        return self._id

    def consume(self, message: Message) -> None:
        with self._lock:
            self._received.append(message)

    @property
    def received(self) -> List[Message]:
        with self._lock:
            return list(self._received)


class FaultyConsumer(Consumer):
    """Consumer that raises an exception on every message to verify fault isolation."""

    def __init__(self, cid: str) -> None:
        self._id = cid

    @property
    def consumer_id(self) -> str:
        return self._id

    def consume(self, message: Message) -> None:
        raise RuntimeError("Simulated consumer failure")


def _payloads(messages: List[Message]) -> List[str]:
    return [m.payload for m in messages]


class TestEventBusBroker(unittest.TestCase):
    """Behavioral parity test suite matching EventBusBrokerTest.java."""

    def setUp(self) -> None:
        Broker.reset_instance()
        self.clock = MutableClock(BASE_EPOCH_MILLIS)
        self.broker = Broker(clock=self.clock)
        self.producer = Producer("test-producer", self.broker)

    def tearDown(self) -> None:
        Broker.reset_instance()

    def test_create_list_and_delete_topic(self) -> None:
        self.broker.create_topic("payments", 3)
        self.broker.create_topic("analytics", 2)
        self.broker.create_topic("orders", 4)

        self.assertEqual(["analytics", "orders", "payments"], self.broker.list_topics())
        with self.assertRaises(ValueError):
            self.broker.create_topic("orders", 2)

        self.assertTrue(self.broker.delete_topic("orders"))
        self.assertFalse(self.broker.delete_topic("orders"))
        self.assertEqual(["analytics", "payments"], self.broker.list_topics())

    def test_key_hash_crc32_fixed_vectors(self) -> None:
        strategy = KeyHashPartitionStrategy()

        self.assertEqual(1, strategy.select_partition("order-1001", 4))
        self.assertEqual(3, strategy.select_partition("user-42", 4))
        self.assertEqual(2, strategy.select_partition("event-\u03b1\u03b2\u03b3", 5))

    def test_publish_with_key_always_lands_in_same_partition(self) -> None:
        self.broker.create_topic("orders", 4)

        partitions = set()
        for i in range(10):
            msg = self.producer.publish("orders", "event-" + str(i), "order-1001")
            partitions.add(msg.partition_id)
            self.assertEqual(i, msg.offset)
        self.assertEqual({1}, partitions)

    def test_publish_with_null_key_uses_round_robin(self) -> None:
        self.broker.create_topic("events", 3)

        assigned = []
        for i in range(6):
            msg = self.producer.publish("events", "payload-" + str(i), None)
            assigned.append(msg.partition_id)
        self.assertEqual([0, 1, 2, 0, 1, 2], assigned)

    def test_ordering_preserved_within_partition(self) -> None:
        self.broker.create_topic("orders", 4)
        consumer = RecordingConsumer("c1")
        self.broker.subscribe("orders", consumer, group_id="order-group")

        for i in range(15):
            self.producer.publish("orders", "step-" + str(i), "order-1001")

        received = consumer.received
        self.assertEqual(15, len(received))
        for i, msg in enumerate(received):
            self.assertEqual("step-" + str(i), msg.payload)
            self.assertEqual(i, msg.offset)
            self.assertEqual(1, msg.partition_id)

    def test_consumer_group_load_balancing_round_robin(self) -> None:
        self.broker.create_topic("jobs", 2)
        worker_a = RecordingConsumer("worker-a")
        worker_b = RecordingConsumer("worker-b")
        self.broker.subscribe("jobs", worker_a, group_id="workers")
        self.broker.subscribe("jobs", worker_b, group_id="workers")

        for i in range(6):
            self.producer.publish("jobs", "job-" + str(i), "fixed-key")

        self.assertEqual(["job-0", "job-2", "job-4"], _payloads(worker_a.received))
        self.assertEqual(["job-1", "job-3", "job-5"], _payloads(worker_b.received))

    def test_broadcast_across_multiple_consumer_groups(self) -> None:
        self.broker.create_topic("notifications", 3)
        email_consumer = RecordingConsumer("email-1")
        push_consumer = RecordingConsumer("push-1")
        solo_consumer = RecordingConsumer("audit-solo")

        self.broker.subscribe("notifications", email_consumer, group_id="email-group")
        self.broker.subscribe("notifications", push_consumer, group_id="push-group")
        self.broker.subscribe("notifications", solo_consumer)

        self.producer.publish("notifications", "welcome", "user-42")
        self.producer.publish("notifications", "receipt", "user-42")

        self.assertEqual(["welcome", "receipt"], _payloads(email_consumer.received))
        self.assertEqual(["welcome", "receipt"], _payloads(push_consumer.received))
        self.assertEqual(["welcome", "receipt"], _payloads(solo_consumer.received))

    def test_retained_backlog_delivered_on_late_subscribe(self) -> None:
        self.broker.create_topic("logs", 2)
        self.producer.publish("logs", "log-0", "svc-a")
        self.producer.publish("logs", "log-1", "svc-a")
        self.producer.publish("logs", "log-2", "svc-a")

        late_group_a = RecordingConsumer("late-a")
        self.broker.subscribe("logs", late_group_a, group_id="group-a")
        self.assertEqual(["log-0", "log-1", "log-2"], _payloads(late_group_a.received))

        second_in_group_a = RecordingConsumer("late-a-2")
        self.broker.subscribe("logs", second_in_group_a, group_id="group-a")
        self.assertEqual([], second_in_group_a.received)

        late_group_b = RecordingConsumer("late-b")
        self.broker.subscribe("logs", late_group_b, group_id="group-b")
        self.assertEqual(["log-0", "log-1", "log-2"], _payloads(late_group_b.received))

    def test_delete_topic_prevents_further_publish_and_subscribe(self) -> None:
        self.broker.create_topic("temp", 2)
        consumer = RecordingConsumer("c1")
        self.broker.subscribe("temp", consumer, group_id="g1")
        self.producer.publish("temp", "before-delete", "k1")
        self.assertEqual(1, len(consumer.received))

        self.assertTrue(self.broker.delete_topic("temp"))
        with self.assertRaises(ValueError):
            self.producer.publish("temp", "after", "k1")
        with self.assertRaises(ValueError):
            self.broker.subscribe("temp", RecordingConsumer("c2"), group_id="g2")

    def test_concurrent_publishing_from_eight_threads_no_lost_messages(self) -> None:
        num_threads = 8
        messages_per_thread = 100
        total_messages = num_threads * messages_per_thread

        self.broker.create_topic("high-volume", 4)
        consumer = RecordingConsumer("collector")
        self.broker.subscribe("high-volume", consumer, group_id="collectors")

        barrier = threading.Barrier(num_threads)
        errors: List[Exception] = []
        error_lock = threading.Lock()

        def worker(thread_id: int) -> None:
            try:
                barrier.wait()
                thread_producer = Producer("p-" + str(thread_id), self.broker)
                for i in range(messages_per_thread):
                    key = "key-" + str(thread_id % 4)
                    thread_producer.publish(
                        "high-volume",
                        "t" + str(thread_id) + "-m" + str(i),
                        key,
                    )
            except Exception as exc:
                with error_lock:
                    errors.append(exc)

        threads = [
            threading.Thread(target=worker, args=(t,)) for t in range(num_threads)
        ]
        for thread in threads:
            thread.start()
        for thread in threads:
            thread.join(timeout=5.0)
            self.assertFalse(thread.is_alive(), "Publisher thread timed out")

        self.assertEqual([], errors)

        topic = self.broker.get_topic("high-volume")
        retained_total = 0
        for partition in topic.partitions:
            records = partition.read_from(0)
            for idx, record in enumerate(records):
                self.assertEqual(idx, record.offset)
            retained_total += len(records)
        self.assertEqual(total_messages, retained_total)

        delivered = consumer.received
        self.assertEqual(total_messages, len(delivered))
        self.assertEqual(total_messages, len(set(_payloads(delivered))))

    def test_unsubscribe_stops_delivery_and_resumes_from_saved_offset(self) -> None:
        self.broker.create_topic("alerts", 2)
        c1 = RecordingConsumer("c1")
        self.broker.subscribe("alerts", c1, group_id="ops")

        self.producer.publish("alerts", "alert-1", "host-1")
        self.assertEqual(["alert-1"], _payloads(c1.received))

        self.assertTrue(self.broker.unsubscribe("alerts", "c1", group_id="ops"))
        self.assertFalse(self.broker.unsubscribe("alerts", "c1", group_id="ops"))

        self.producer.publish("alerts", "alert-2", "host-1")
        self.assertEqual(["alert-1"], _payloads(c1.received))

        c2 = RecordingConsumer("c2")
        self.broker.subscribe("alerts", c2, group_id="ops")
        self.assertEqual(["alert-2"], _payloads(c2.received))

    def test_faulty_consumer_isolated_from_other_groups(self) -> None:
        self.broker.create_topic("metrics", 2)
        faulty = FaultyConsumer("faulty-1")
        healthy = RecordingConsumer("healthy-1")

        self.broker.subscribe("metrics", faulty, group_id="faulty-group")
        self.broker.subscribe("metrics", healthy, group_id="healthy-group")

        self.producer.publish("metrics", "cpu=90", "node-1")
        self.assertEqual(["cpu=90"], _payloads(healthy.received))

    def test_injectable_clock_produces_deterministic_timestamps(self) -> None:
        self.broker.create_topic("audit", 1)

        first = self.producer.publish("audit", "login", "u1")
        self.clock.advance_millis(5000)
        second = self.producer.publish("audit", "logout", "u1")

        self.assertEqual(BASE_EPOCH_MILLIS, first.timestamp_millis)
        self.assertEqual(BASE_EPOCH_MILLIS + 5000, second.timestamp_millis)

    def test_singleton_get_instance_and_reset_instance(self) -> None:
        first = Broker.get_instance()
        second = Broker.get_instance()
        self.assertIs(first, second)

        first.create_topic("singleton-topic", 1)
        self.assertEqual(["singleton-topic"], second.list_topics())

        Broker.reset_instance()
        fresh = Broker.get_instance()
        self.assertIsNot(first, fresh)
        self.assertEqual([], fresh.list_topics())


if __name__ == "__main__":
    unittest.main()
