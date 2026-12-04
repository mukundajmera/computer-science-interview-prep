"""Tests for the v3 message queue simulator (keyed partitioning from v2, plus batch polling).
The module is loaded under its own name so these tests never exercise another version."""
import importlib.util
import os
import sys
import unittest

_PATH = os.path.join(os.path.dirname(__file__), "..", "v3-optimized", "simulator.py")
_spec = importlib.util.spec_from_file_location("simulator_v3", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
Simulator = _module.MessageQueueEvolutionSimulator


class TestSimulatorV3(unittest.TestCase):
    def setUp(self):
        self.sim = Simulator()

    # --- Gen 1: routing and acknowledgement ---
    def routed(self, bind_key, routing_key):
        sim = Simulator()
        sim.create_exchange("x")
        sim.create_queue("q")
        sim.bind_queue("x", "q", bind_key)
        sim.publish_amqp("x", routing_key, "m")
        return len(sim.queues["q"])

    def test_exchange_type_defaults_to_topic_and_is_stored(self):
        self.sim.create_exchange("a")
        self.sim.create_exchange("b", "fanout")
        self.assertEqual({"a": "topic", "b": "fanout"}, self.sim.exchanges)

    def test_publishing_to_an_unknown_exchange_fails(self):
        with self.assertRaises(ValueError) as ctx:
            self.sim.publish_amqp("nope", "k", "m")
        self.assertEqual("Exchange nope not found", str(ctx.exception))

    def test_routing_rules(self):
        self.assertEqual(1, self.routed("#", "anything.at.all"))
        self.assertEqual(1, self.routed("order.created", "order.created"))
        self.assertEqual(0, self.routed("order.created", "order.paid"))
        self.assertEqual(1, self.routed("order.*", "order.created"))
        self.assertEqual(0, self.routed("order.*", "user.signup"))
        # the wildcard only checks the prefix, so a key equal to the prefix also matches
        self.assertEqual(1, self.routed("order.*", "order"))
        self.assertEqual(0, self.routed("other", "order.created"))
        self.assertEqual(0, self.routed("order.*", "ordex.created"))
        self.assertIs(False, self.sim._matches_routing_key("order.*", "user.signup"))
        self.assertIs(False, self.sim._matches_routing_key("other", "order.created"))
        self.assertIs(True, self.sim._matches_routing_key("order.*", "order.created"))

    def test_messages_are_queued_unacked_in_publish_order(self):
        self.sim.create_exchange("x")
        self.sim.create_queue("q")
        self.sim.bind_queue("x", "q", "#")
        self.sim.publish_amqp("x", "k", "one")
        self.sim.publish_amqp("x", "k", "two")
        self.assertEqual([{"msg": "one", "acked": False}, {"msg": "two", "acked": False}], list(self.sim.queues["q"]))
        self.assertEqual({"x": [("q", "#")]}, dict(self.sim.bindings))

    def test_consume_peeks_and_ack_removes(self):
        self.sim.create_exchange("x")
        self.sim.create_queue("q")
        self.sim.bind_queue("x", "q", "#")
        self.sim.publish_amqp("x", "k", "one")
        self.sim.publish_amqp("x", "k", "two")
        self.assertEqual("one", self.sim.consume_amqp("q")["msg"])
        self.assertEqual("one", self.sim.consume_amqp("q")["msg"])
        self.assertEqual("one", self.sim.ack_amqp("q")["msg"])
        self.assertEqual("two", self.sim.consume_amqp("q")["msg"])
        self.assertEqual("two", self.sim.ack_amqp("q")["msg"])

    def test_empty_or_unknown_queues_give_none(self):
        self.sim.create_queue("q")
        self.assertIsNone(self.sim.consume_amqp("q"))
        self.assertIsNone(self.sim.ack_amqp("q"))
        self.assertIsNone(self.sim.consume_amqp("missing"))
        self.assertIsNone(self.sim.ack_amqp("missing"))

    # --- Gen 2: partitions and offsets ---
    def test_creating_a_topic_twice_keeps_the_first_layout(self):
        self.sim.create_topic_partitions("t", 2)
        self.sim.publish_kafka("t", 1, "kept")
        self.sim.create_topic_partitions("t", 5)
        self.assertEqual(2, len(self.sim.topics["t"]))
        self.assertEqual([{"offset": 0, "msg": "kept"}], self.sim.topics["t"][1])

    def test_publish_returns_offsets_per_partition(self):
        self.sim.create_topic_partitions("t", 2)
        self.assertEqual(0, self.sim.publish_kafka("t", 0, "a"))
        self.assertEqual(1, self.sim.publish_kafka("t", 0, "b"))
        self.assertEqual(0, self.sim.publish_kafka("t", 1, "c"))
        self.assertEqual([{"offset": 0, "msg": "a"}, {"offset": 1, "msg": "b"}], self.sim.topics["t"][0])

    def test_unknown_topic_or_partition_fails_on_publish_and_consume(self):
        self.sim.create_topic_partitions("t", 2)
        for call in (lambda: self.sim.publish_kafka("nope", 0, "m"), lambda: self.sim.publish_kafka("t", 2, "m"),
                     lambda: self.sim.consume_kafka("nope", 0, "g"), lambda: self.sim.consume_kafka("t", 2, "g")):
            with self.assertRaises(ValueError) as ctx:
                call()
            self.assertEqual("Topic/Partition not found", str(ctx.exception))
        # a failed call must not create the unknown topic as a side effect
        self.assertEqual(["t"], list(self.sim.topics))

    def test_consume_without_commit_repeats_and_commit_advances(self):
        self.sim.create_topic_partitions("t", 1)
        self.sim.publish_kafka("t", 0, "a")
        self.sim.publish_kafka("t", 0, "b")
        self.assertEqual("a", self.sim.consume_kafka("t", 0, "g")["msg"])
        self.assertEqual("a", self.sim.consume_kafka("t", 0, "g")["msg"])
        self.sim.commit_offset_kafka("t", 0, "g", 0)
        self.assertEqual({"g_t_0": 1}, dict(self.sim.consumer_offsets))
        self.assertEqual("b", self.sim.consume_kafka("t", 0, "g")["msg"])
        self.sim.commit_offset_kafka("t", 0, "g", 1)
        self.assertIsNone(self.sim.consume_kafka("t", 0, "g"))

    def test_groups_and_partitions_keep_separate_offsets(self):
        self.sim.create_topic_partitions("t", 2)
        self.sim.publish_kafka("t", 0, "p0")
        self.sim.publish_kafka("t", 1, "p1")
        self.sim.commit_offset_kafka("t", 0, "g1", 0)
        self.assertIsNone(self.sim.consume_kafka("t", 0, "g1"))
        self.assertEqual("p0", self.sim.consume_kafka("t", 0, "g2")["msg"])
        self.assertEqual("p1", self.sim.consume_kafka("t", 1, "g1")["msg"])

    def test_replay_moves_the_offset_back(self):
        self.sim.create_topic_partitions("t", 1)
        for i in range(3):
            self.sim.publish_kafka("t", 0, "m%d" % i)
            self.sim.commit_offset_kafka("t", 0, "g", i)
        self.assertIsNone(self.sim.consume_kafka("t", 0, "g"))
        self.sim.replay_kafka("t", 0, "g", 1)
        self.assertEqual({"g_t_0": 1}, dict(self.sim.consumer_offsets))
        self.assertEqual("m1", self.sim.consume_kafka("t", 0, "g")["msg"])

    # --- Gen 3: segment roll and tiered storage ---
    def test_segments_roll_after_three_messages(self):
        self.assertEqual(3, self.sim.SEGMENT_SIZE)
        self.sim.publish_pulsar("tp", "a")
        self.sim.publish_pulsar("tp", "b")
        self.assertEqual((0, ["a", "b"]), (len(self.sim.tiered_storage["tp"]), self.sim.active_ledgers["tp"]))
        self.sim.publish_pulsar("tp", "c")
        self.assertEqual([["a", "b", "c"]], self.sim.tiered_storage["tp"])
        self.assertEqual([], self.sim.active_ledgers["tp"])
        self.sim.publish_pulsar("tp", "d")
        self.assertEqual(["d"], self.sim.active_ledgers["tp"])

    def test_consume_reads_cold_then_active_data(self):
        for i in range(8):
            self.sim.publish_pulsar("tp", "L%d" % i)
        self.assertEqual({"source": "S3_TIERED", "msg": "L0"}, self.sim.consume_pulsar("tp", 0))
        self.assertEqual({"source": "S3_TIERED", "msg": "L2"}, self.sim.consume_pulsar("tp", 2))
        self.assertEqual({"source": "S3_TIERED", "msg": "L5"}, self.sim.consume_pulsar("tp", 5))
        self.assertEqual({"source": "ACTIVE_BOOKIE", "msg": "L6"}, self.sim.consume_pulsar("tp", 6))
        self.assertEqual({"source": "ACTIVE_BOOKIE", "msg": "L7"}, self.sim.consume_pulsar("tp", 7))
        self.assertIsNone(self.sim.consume_pulsar("tp", 8))

    def test_partitions_do_not_share_segments(self):
        for i in range(3):
            self.sim.publish_pulsar("one", "m%d" % i)
        self.sim.publish_pulsar("two", "x")
        self.assertEqual(1, len(self.sim.tiered_storage["one"]))
        self.assertEqual(0, len(self.sim.tiered_storage["two"]))
        self.assertIsNone(self.sim.consume_pulsar("two", 1))

    # --- v2: keyed partitioning ---
    def test_key_hash_matches_the_java_string_hash(self):
        self.assertEqual(97, _module._key_hash("a"))
        self.assertEqual(3105, _module._key_hash("ab"))
        # beyond 2**31, so a signed 32-bit hash would differ
        self.assertEqual(3458935471, _module._key_hash("user-1"))
        # long keys wrap at 32 bits
        self.assertEqual(1097476992, _module._key_hash("zzzzzzzzzzzz"))
        # characters outside the basic plane count as two UTF-16 units
        self.assertEqual(1996812, _module._key_hash("\u00e9\U0001F600"))

    def test_partition_for_key_is_the_hash_modulo_the_partition_count(self):
        self.sim.create_topic_partitions("t3", 3)
        self.sim.create_topic_partitions("t4", 4)
        self.assertEqual([1, 0, 1, 2, 0], [self.sim.partition_for_key("t3", k) for k in ("a", "ab", "user-1", "user-2", "user-3")])
        self.assertEqual([1, 1, 3, 0, 1], [self.sim.partition_for_key("t4", k) for k in ("a", "ab", "user-1", "user-2", "user-3")])
        self.assertEqual(0, self.sim.partition_for_key("t3", "\u00e9\U0001F600"))

    def test_the_same_key_always_gets_the_same_partition(self):
        self.sim.create_topic_partitions("t", 5)
        first = self.sim.partition_for_key("t", "order-9")
        self.assertEqual(4, first)
        self.assertEqual(first, self.sim.partition_for_key("t", "order-9"))

    def test_keyed_publish_appends_to_the_key_partition_in_order(self):
        self.sim.create_topic_partitions("t", 3)
        self.assertEqual((1, 0), self.sim.publish_kafka_keyed("t", "user-1", "first"))
        self.assertEqual((1, 1), self.sim.publish_kafka_keyed("t", "user-1", "second"))
        self.assertEqual((2, 0), self.sim.publish_kafka_keyed("t", "user-2", "other"))
        self.assertEqual([{"offset": 0, "msg": "first"}, {"offset": 1, "msg": "second"}], self.sim.topics["t"][1])
        self.assertEqual([{"offset": 0, "msg": "other"}], self.sim.topics["t"][2])
        self.assertEqual([], self.sim.topics["t"][0])

    def test_keyed_publish_works_with_the_consumer_side(self):
        self.sim.create_topic_partitions("t", 3)
        partition, _ = self.sim.publish_kafka_keyed("t", "user-1", "hello")
        self.assertEqual("hello", self.sim.consume_kafka("t", partition, "g")["msg"])

    def test_keyed_publishing_rejects_bad_input(self):
        self.sim.create_topic_partitions("t", 3)
        self.sim.create_topic_partitions("empty", 0)
        for call, text in ((lambda: self.sim.partition_for_key("nope", "k"), "Topic/Partition not found"),
                           (lambda: self.sim.partition_for_key("empty", "k"), "Topic/Partition not found"),
                           (lambda: self.sim.publish_kafka_keyed("nope", "k", "m"), "Topic/Partition not found"),
                           (lambda: self.sim.partition_for_key("t", ""), "key must not be empty"),
                           (lambda: self.sim.publish_kafka_keyed("t", None, "m"), "key must not be empty"),
                           (lambda: self.sim.partition_for_key("nope", ""), "Topic/Partition not found")):
            with self.assertRaises(ValueError) as ctx:
                call()
            self.assertEqual(text, str(ctx.exception))
        self.assertEqual([[], [], []], self.sim.topics["t"])
        self.assertEqual(["t", "empty"], list(self.sim.topics))

    # --- v3: batch polling ---
    def fill(self, count=5):
        self.sim.create_topic_partitions("t", 2)
        for i in range(count):
            self.sim.publish_kafka("t", 0, "m%d" % i)

    def test_a_batch_returns_the_next_messages_and_moves_the_offset(self):
        self.fill()
        batch = self.sim.poll_kafka_batch("t", 0, "g", 2)
        self.assertEqual([{"offset": 0, "msg": "m0"}, {"offset": 1, "msg": "m1"}], batch)
        self.assertEqual({"g_t_0": 2}, dict(self.sim.consumer_offsets))
        self.assertEqual(["m2", "m3"], [m["msg"] for m in self.sim.poll_kafka_batch("t", 0, "g", 2)])
        self.assertEqual("m4", self.sim.consume_kafka("t", 0, "g")["msg"])

    def test_the_last_batch_can_be_short_and_then_polls_are_empty(self):
        self.fill(3)
        self.assertEqual(3, len(self.sim.poll_kafka_batch("t", 0, "g", 10)))
        self.assertEqual({"g_t_0": 3}, dict(self.sim.consumer_offsets))
        self.assertEqual([], self.sim.poll_kafka_batch("t", 0, "g", 10))
        self.assertEqual({"g_t_0": 3}, dict(self.sim.consumer_offsets))
        self.assertIsNone(self.sim.consume_kafka("t", 0, "g"))

    def test_an_empty_partition_gives_an_empty_batch_and_later_messages_are_not_skipped(self):
        self.fill()
        self.assertEqual([], self.sim.poll_kafka_batch("t", 1, "g", 3))
        self.sim.publish_kafka("t", 1, "late")
        self.assertEqual([{"offset": 0, "msg": "late"}], self.sim.poll_kafka_batch("t", 1, "g", 3))

    def test_a_batch_of_one_matches_a_single_consume_and_commit(self):
        self.fill()
        self.assertEqual([{"offset": 0, "msg": "m0"}], self.sim.poll_kafka_batch("t", 0, "g", 1))
        self.assertEqual("m1", self.sim.consume_kafka("t", 0, "g")["msg"])

    def test_groups_poll_independently_and_replay_rewinds_a_batch(self):
        self.fill()
        self.sim.poll_kafka_batch("t", 0, "g1", 4)
        self.assertEqual(["m0", "m1"], [m["msg"] for m in self.sim.poll_kafka_batch("t", 0, "g2", 2)])
        self.sim.replay_kafka("t", 0, "g1", 1)
        self.assertEqual(["m1"], [m["msg"] for m in self.sim.poll_kafka_batch("t", 0, "g1", 1)])

    def test_the_returned_batch_is_a_copy_of_the_log_slice(self):
        self.fill()
        batch = self.sim.poll_kafka_batch("t", 0, "g", 2)
        batch.append("extra")
        self.assertEqual(5, len(self.sim.topics["t"][0]))

    def test_batch_polling_rejects_bad_input(self):
        self.fill()
        for call, text in ((lambda: self.sim.poll_kafka_batch("t", 0, "g", 0), "max_messages must be >= 1"),
                           (lambda: self.sim.poll_kafka_batch("t", 0, "g", -1), "max_messages must be >= 1"),
                           (lambda: self.sim.poll_kafka_batch("nope", 0, "g", 1), "Topic/Partition not found"),
                           (lambda: self.sim.poll_kafka_batch("t", 2, "g", 1), "Topic/Partition not found"),
                           (lambda: self.sim.poll_kafka_batch("nope", 0, "g", 0), "max_messages must be >= 1")):
            with self.assertRaises(ValueError) as ctx:
                call()
            self.assertEqual(text, str(ctx.exception))
        self.assertEqual(0, self.sim.consumer_offsets["g_t_0"])
        self.assertEqual(["t"], list(self.sim.topics))

    def test_a_huge_limit_returns_the_remainder(self):
        self.fill(4)
        self.assertEqual(["m0"], [m["msg"] for m in self.sim.poll_kafka_batch("t", 0, "g", 1)])
        self.assertEqual(["m1", "m2", "m3"], [m["msg"] for m in self.sim.poll_kafka_batch("t", 0, "g", 2 ** 31 - 1)])
        self.assertIsNone(self.sim.consume_kafka("t", 0, "g"))

    def test_a_limit_exactly_at_the_log_size_takes_everything(self):
        self.fill(4)
        self.assertEqual(4, len(self.sim.poll_kafka_batch("t", 0, "g", 4)))
        self.assertIsNone(self.sim.consume_kafka("t", 0, "g"))
        self.assertEqual(3, len(self.sim.poll_kafka_batch("t", 0, "g2", 3)))
        self.assertEqual("m3", self.sim.consume_kafka("t", 0, "g2")["msg"])


if __name__ == "__main__":
    unittest.main()
