"""Tests for the v2-extended track of the message queue example.

v2 adds consumer ids, partition assignment inside a consumer group, ack and nack,
redelivery of nacked messages and committed offsets. Each test loads the v2 modules
with the repo's isolated_module_path helper and drops them afterwards.
"""
import importlib
import sys
import unittest
from contextlib import ExitStack
from pathlib import Path

TEST_DIR = Path(__file__).resolve().parent
HELPER_DIR = TEST_DIR.parents[2] / "test_helpers"
if str(HELPER_DIR) not in sys.path:
    sys.path.insert(0, str(HELPER_DIR))

from imports import assert_module_from, isolated_module_path

VERSION_DIR = TEST_DIR.parent / "v2-extended"
V1_DIR = TEST_DIR.parent / "v1-basic"
MODULES = ["message", "partition", "topic", "consumer_group", "broker",
           "consumer", "producer", "retry_policy", "subscriber_dag"]


class V2Case(unittest.TestCase):
    def setUp(self):
        stack = ExitStack()
        stack.enter_context(isolated_module_path(VERSION_DIR, MODULES))
        self.addCleanup(stack.close)
        self.Message = importlib.import_module("message").Message
        self.Broker = importlib.import_module("broker").MessageQueueBroker
        self.Producer = importlib.import_module("producer").Producer
        consumer_mod = importlib.import_module("consumer")
        assert_module_from(consumer_mod, VERSION_DIR)
        self.Consumer = consumer_mod.Consumer
        self.RetryPolicy = importlib.import_module("retry_policy").RetryPolicy
        self.DAG = importlib.import_module("subscriber_dag").SubscriberDAG
        self.broker = self.Broker()

    def topic(self, name="t", parts=1):
        self.broker.create_topic(name, parts)
        return self.broker.get_topic(name)

    def send(self, topic, *ids):
        producer = self.Producer(self.broker)
        for i in ids:
            producer.send(topic, self.Message(i, "p" + i))

    def consumer(self, group="g", regex="t"):
        return self.Consumer(self.broker, group, regex)

    @staticmethod
    def ids(messages):
        return [m.id for m in messages]


class BrokerTests(V2Case):
    def test_publish_goes_round_robin_over_partitions(self):
        t = self.topic("t", 3)
        self.send("t", "1", "2", "3", "4")
        self.assertEqual([2, 1, 1], [p.size() for p in t.partitions])
        self.assertEqual("1", t.partitions[0].read(0).id)
        self.assertEqual("4", t.partitions[0].read(1).id)

    def test_publish_to_an_unknown_topic_fails(self):
        with self.assertRaises(ValueError) as ctx:
            self.send("ghost", "1")
        self.assertEqual("Topic does not exist: ghost", str(ctx.exception))

    def test_creating_a_topic_twice_keeps_the_first(self):
        t = self.topic("t", 2)
        self.broker.create_topic("t", 9)
        self.assertIs(t, self.broker.get_topic("t"))
        self.assertEqual(2, len(t.partitions))
        self.assertIsNone(self.broker.get_topic("nope"))

    def test_consumer_group_is_created_once_per_id(self):
        g1 = self.broker.get_or_create_consumer_group("g")
        self.assertIs(g1, self.broker.get_or_create_consumer_group("g"))
        self.assertIsNot(g1, self.broker.get_or_create_consumer_group("other"))

    def test_topic_regex_matches_from_the_start_of_the_name(self):
        # Pinned as current behavior: re.match anchors only at the start, so "ord" matches "orders".
        for name in ("orders", "orders-eu", "payments"):
            self.topic(name)
        got = sorted(t.name for t in self.broker.get_topics_matching("ord"))
        self.assertEqual(["orders", "orders-eu"], got)
        self.assertEqual([], self.broker.get_topics_matching("zzz"))


class ConsumerTests(V2Case):
    def test_poll_returns_nothing_for_an_empty_topic(self):
        self.topic()
        self.assertEqual([], self.consumer().poll())

    def test_each_poll_reads_at_most_one_message_per_partition(self):
        self.topic("t", 1)
        self.send("t", "1", "2", "3")
        c = self.consumer()
        self.assertEqual(["1"], self.ids(c.poll()))
        self.assertEqual(["2"], self.ids(c.poll()))
        self.assertEqual(["3"], self.ids(c.poll()))
        self.assertEqual([], c.poll())

    def test_one_poll_reads_one_message_from_each_partition(self):
        self.topic("t", 3)
        self.send("t", "1", "2", "3")
        got = self.consumer().poll()
        self.assertEqual(["1", "2", "3"], sorted(self.ids(got)))

    def test_consumer_ids_are_unique_and_registered(self):
        self.topic()
        a, b = self.consumer(), self.consumer()
        self.assertNotEqual(a.id, b.id)
        group = self.broker.get_or_create_consumer_group("g")
        self.assertEqual({a.id, b.id}, group.consumers)
        self.assertEqual("g", a.group_id)

    def test_closed_consumer_leaves_the_group_and_polls_nothing(self):
        self.topic()
        self.send("t", "1")
        c = self.consumer()
        c.close()
        self.assertEqual(set(), self.broker.get_or_create_consumer_group("g").consumers)
        self.assertEqual([], c.poll())
        c.close()

    def test_a_polled_message_is_not_read_again_until_nacked(self):
        self.topic()
        self.send("t", "1", "2")
        c = self.consumer()
        self.assertEqual(["1"], self.ids(c.poll()))
        self.assertEqual(["2"], self.ids(c.poll()))
        self.assertEqual([], c.poll())

    def test_groups_keep_their_own_positions(self):
        self.topic()
        self.send("t", "1")
        self.assertEqual(["1"], self.ids(self.consumer("g1").poll_and_commit()))
        self.assertEqual(["1"], self.ids(self.consumer("g2").poll_and_commit()))
        self.assertEqual([], self.consumer("g1").poll_and_commit())

    def test_regex_consumer_reads_every_matching_topic(self):
        self.topic("orders-a")
        self.topic("orders-b")
        self.topic("other")
        self.send("orders-a", "a1")
        self.send("orders-b", "b1")
        self.send("other", "x1")
        got = self.consumer("g", "orders").poll()
        self.assertEqual(["a1", "b1"], sorted(self.ids(got)))

    def test_consumer_with_no_matching_topic_polls_nothing(self):
        self.topic("t")
        self.send("t", "1")
        self.assertEqual([], self.consumer("g", "zzz").poll())

    def test_v1_commit_api_is_gone(self):
        # Pinned as current behavior: v2 replaced get_offset/commit_offset/commit with ack and nack.
        self.topic()
        group = self.broker.get_or_create_consumer_group("g")
        self.assertFalse(hasattr(group, "commit_offset"))
        self.assertFalse(hasattr(group, "get_offset"))
        self.assertFalse(hasattr(self.consumer(), "commit"))


class AckNackTests(V2Case):
    def committed(self, group="g", topic="t", partition=0):
        g = self.broker.get_or_create_consumer_group(group)
        return g.committed_offsets.get(topic, {}).get(partition)

    def test_ack_moves_the_committed_offset(self):
        self.topic()
        self.send("t", "1", "2")
        c = self.consumer()
        self.assertIsNone(self.committed())
        m1 = c.poll()[0]
        self.assertEqual(0, self.committed())
        c.ack(m1)
        self.assertEqual(1, self.committed())
        m2 = c.poll()[0]
        c.ack(m2)
        self.assertEqual(2, self.committed())

    def test_out_of_order_ack_holds_the_commit_at_the_oldest_unacked(self):
        self.topic()
        self.send("t", "1", "2", "3")
        c = self.consumer()
        m1 = c.poll()[0]
        m2 = c.poll()[0]
        m3 = c.poll()[0]
        c.ack(m3)
        self.assertEqual(0, self.committed())
        c.ack(m1)
        self.assertEqual(1, self.committed())
        c.ack(m2)
        self.assertEqual(3, self.committed())

    def test_nack_redelivers_before_newer_messages(self):
        self.topic()
        self.send("t", "1", "2", "3")
        c = self.consumer()
        m1 = c.poll()[0]
        c.nack(m1)
        self.assertEqual(["1"], self.ids(c.poll()))
        self.assertEqual(["2"], self.ids(c.poll()))

    def test_two_nacked_messages_come_back_oldest_first(self):
        self.topic()
        self.send("t", "1", "2")
        c = self.consumer()
        m1 = c.poll()[0]
        m2 = c.poll()[0]
        c.nack(m2)
        c.nack(m1)
        self.assertEqual(["1"], self.ids(c.poll()))
        self.assertEqual(["2"], self.ids(c.poll()))

    def test_a_redelivered_message_counts_as_unacked_again(self):
        self.topic()
        self.send("t", "1")
        c = self.consumer()
        c.nack(c.poll()[0])
        group = self.broker.get_or_create_consumer_group("g")
        self.assertEqual(set(), group.unacked_messages["t"][0])
        c.poll()
        self.assertEqual({0}, group.unacked_messages["t"][0])

    def test_acking_a_message_after_its_nack_does_nothing(self):
        self.topic()
        self.send("t", "1")
        c = self.consumer()
        m = c.poll()[0]
        c.nack(m)
        c.ack(m)
        self.assertEqual(0, self.committed())

    def test_nacked_message_is_not_committed_until_acked(self):
        self.topic()
        self.send("t", "1")
        c = self.consumer()
        m = c.poll()[0]
        c.nack(m)
        self.assertEqual(0, self.committed())
        again = c.poll()[0]
        self.assertEqual("1", again.id)
        c.ack(again)
        self.assertEqual(1, self.committed())

    def test_ack_and_nack_of_unknown_messages_do_nothing(self):
        self.topic()
        self.send("t", "1")
        c = self.consumer()
        stranger = self.Message("zz", "x")
        c.ack(stranger)
        c.nack(stranger)
        self.assertIsNone(self.committed())
        self.assertEqual(["1"], self.ids(c.poll()))

    def test_acking_the_same_message_twice_is_harmless(self):
        self.topic()
        self.send("t", "1")
        c = self.consumer()
        m = c.poll()[0]
        c.ack(m)
        c.ack(m)
        self.assertEqual(1, self.committed())

    def test_poll_and_commit_acks_everything_it_returns(self):
        self.topic("t", 2)
        self.send("t", "1", "2")
        c = self.consumer()
        self.assertEqual(2, len(c.poll_and_commit()))
        group = self.broker.get_or_create_consumer_group("g")
        self.assertEqual({0: set(), 1: set()}, group.unacked_messages["t"])
        self.assertEqual({0: 1, 1: 1}, group.committed_offsets["t"])


class AssignmentTests(V2Case):
    def test_two_consumers_split_the_partitions_without_overlap(self):
        t = self.topic("t", 4)
        a, b = self.consumer(), self.consumer()
        group = self.broker.get_or_create_consumer_group("g")
        pa = [p.id for _, p in group.get_assigned_partitions(a.id, [t])]
        pb = [p.id for _, p in group.get_assigned_partitions(b.id, [t])]
        self.assertEqual(2, len(pa))
        self.assertEqual(2, len(pb))
        self.assertEqual([0, 1, 2, 3], sorted(pa + pb))

    def test_three_partitions_over_two_consumers_split_two_and_one(self):
        t = self.topic("t", 3)
        a, b = self.consumer(), self.consumer()
        group = self.broker.get_or_create_consumer_group("g")
        sizes = sorted(len(group.get_assigned_partitions(c.id, [t])) for c in (a, b))
        self.assertEqual([1, 2], sizes)

    def test_each_message_is_delivered_once_across_a_group(self):
        self.topic("t", 4)
        self.send("t", "1", "2", "3", "4")
        a, b = self.consumer(), self.consumer()
        got = self.ids(a.poll_and_commit()) + self.ids(b.poll_and_commit())
        self.assertEqual(["1", "2", "3", "4"], sorted(got))
        self.assertEqual([], a.poll_and_commit() + b.poll_and_commit())

    def test_a_single_consumer_gets_partitions_in_id_order(self):
        t = self.topic("t", 4)
        c = self.consumer()
        group = self.broker.get_or_create_consumer_group("g")
        self.assertEqual([0, 1, 2, 3], [p.id for _, p in group.get_assigned_partitions(c.id, [t])])

    def test_a_consumer_that_is_not_registered_gets_no_partitions(self):
        t = self.topic("t", 2)
        group = self.broker.get_or_create_consumer_group("g")
        self.assertEqual([], group.get_assigned_partitions("ghost", [t]))

    def test_leaving_consumer_hands_its_partitions_to_the_rest(self):
        t = self.topic("t", 4)
        a, b = self.consumer(), self.consumer()
        group = self.broker.get_or_create_consumer_group("g")
        b.close()
        self.assertEqual(4, len(group.get_assigned_partitions(a.id, [t])))

    def test_assignment_covers_every_matching_topic_in_name_order(self):
        t1 = self.topic("a", 1)
        t2 = self.topic("b", 1)
        c = self.consumer("g", "a|b")
        group = self.broker.get_or_create_consumer_group("g")
        got = [(t.name, p.id) for t, p in group.get_assigned_partitions(c.id, [t2, t1])]
        self.assertEqual([("a", 0), ("b", 0)], got)


class SharedPartsTests(V2Case):
    def test_retry_succeeds_on_a_later_attempt(self):
        calls = []

        def flaky():
            calls.append(1)
            if len(calls) < 3:
                raise RuntimeError("no")

        policy = self.RetryPolicy(max_retries=3, backoff_millis=0)
        self.assertTrue(policy.execute(flaky, self.Message("m", "x")))
        self.assertEqual(3, len(calls))
        self.assertEqual([], policy.dead_letter_queue)

    def test_retry_with_zero_retries_tries_once_then_dead_letters(self):
        calls = []

        def fail():
            calls.append(1)
            raise RuntimeError("no")

        msg = self.Message("m", "x")
        policy = self.RetryPolicy(max_retries=0, backoff_millis=0)
        self.assertFalse(policy.execute(fail, msg))
        self.assertEqual(1, len(calls))
        self.assertEqual([msg], policy.dead_letter_queue)

    def test_dag_runs_dependencies_first(self):
        order = []
        dag = self.DAG()
        for n in "ABCD":
            dag.add_subscriber(n, lambda n=n: order.append(n))
        dag.add_dependency("A", "B")
        dag.add_dependency("A", "C")
        dag.add_dependency("B", "D")
        dag.add_dependency("C", "D")
        dag.execute()
        self.assertEqual("A", order[0])
        self.assertEqual("D", order[-1])
        self.assertEqual(["A", "B", "C", "D"], order)

    def test_dag_cycle_is_rejected_before_anything_runs(self):
        ran = []
        dag = self.DAG()
        dag.add_subscriber("A", lambda: ran.append("A"))
        dag.add_subscriber("B", lambda: ran.append("B"))
        dag.add_dependency("A", "B")
        dag.add_dependency("B", "A")
        with self.assertRaises(ValueError) as ctx:
            dag.execute()
        self.assertEqual("Cycle detected in subscriber DAG", str(ctx.exception))
        self.assertEqual([], ran)

    def test_message_partition_topic_and_retry_files_match_v1(self):
        # Pinned as current behavior: v2 changed only consumer and consumer_group (and
        # broker.py, producer.py, subscriber_dag.py, retry_policy.py are the v1 files).
        for name in ("message.py", "partition.py", "topic.py", "producer.py",
                     "retry_policy.py", "subscriber_dag.py", "broker.py"):
            self.assertEqual((V1_DIR / name).read_bytes(), (VERSION_DIR / name).read_bytes(), name)


if __name__ == "__main__":
    unittest.main()
