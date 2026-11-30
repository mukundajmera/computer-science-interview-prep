import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')))

from cursor_broker import CursorSubscriptionBroker


class TestCursorSubscriptionBrokerV3(unittest.TestCase):
    def test_publish_then_poll_round_trips_in_order(self):
        broker = CursorSubscriptionBroker("t", 2, 16)
        broker.subscribe("s1", True)
        broker.publish("m1")
        broker.publish("m2")
        broker.publish("m3")
        out = broker.poll("s1", 10)
        self.assertEqual(3, len(out))
        # ordering is per partition: round-robin puts m1,m3 on p0 and m2 on p1
        self.assertEqual("m1", out[0].payload)
        self.assertEqual("m3", out[1].payload)
        self.assertEqual("m2", out[2].payload)
        self.assertEqual([], broker.poll("s1", 10))  # cursor advanced

    def test_keyed_messages_land_on_one_partition(self):
        broker = CursorSubscriptionBroker("t", 4, 16)
        broker.subscribe("s1", True)
        broker.publish("a", key="user-7")
        broker.publish("b", key="user-7")
        broker.publish("c", key="user-7")
        out = broker.poll("s1", 10)
        self.assertEqual(3, len(out))
        partition = out[0].partition_id
        self.assertTrue(all(m.partition_id == partition for m in out))
        self.assertEqual(0, out[0].offset)
        self.assertEqual(1, out[1].offset)  # per-key ordering preserved

    def test_subscribers_have_independent_cursors(self):
        broker = CursorSubscriptionBroker("t", 1, 16)
        broker.subscribe("fast", True)
        broker.publish("m1")
        self.assertEqual(1, len(broker.poll("fast", 10)))
        broker.subscribe("slow", True)  # starts at retained base: sees m1 too
        out = broker.poll("slow", 10)
        self.assertEqual(1, len(out))
        self.assertEqual("m1", out[0].payload)

    def test_late_subscriber_without_from_beginning_sees_only_new(self):
        broker = CursorSubscriptionBroker("t", 1, 16)
        broker.publish("old")
        broker.subscribe("late", False)
        broker.publish("new")
        out = broker.poll("late", 10)
        self.assertEqual(1, len(out))
        self.assertEqual("new", out[0].payload)

    def test_backpressure_rejects_when_slowest_subscriber_lags(self):
        broker = CursorSubscriptionBroker("t", 1, 2)
        broker.subscribe("stuck", True)
        self.assertIsNotNone(broker.publish("m1"))
        self.assertIsNotNone(broker.publish("m2"))
        self.assertIsNone(broker.publish("m3"))  # full and m1 unconsumed -> reject
        self.assertEqual(1, broker.rejected_count(0))

    def test_eviction_advances_base_once_all_cursors_pass(self):
        broker = CursorSubscriptionBroker("t", 1, 2)
        broker.subscribe("s1", True)
        broker.publish("m1")
        broker.publish("m2")
        broker.poll("s1", 10)  # cursor now past m1 and m2
        self.assertIsNotNone(broker.publish("m3"))  # evicts m1 instead of rejecting
        self.assertEqual(1, broker.base_offset(0))
        broker.subscribe("new", True)  # starts at retained base, cannot see m1
        out = broker.poll("new", 10)
        self.assertEqual(2, len(out))
        self.assertEqual("m2", out[0].payload)

    def test_lagging_subscriber_pins_retention_for_everyone(self):
        broker = CursorSubscriptionBroker("t", 1, 2)
        broker.subscribe("caught-up", True)
        broker.subscribe("lagging", True)
        broker.publish("m1")
        broker.publish("m2")
        broker.poll("caught-up", 10)
        self.assertIsNone(broker.publish("m3"))  # lagging still needs m1
        self.assertEqual([], broker.poll("caught-up", 10))
        broker.poll("lagging", 10)  # now everyone passed m1
        self.assertIsNotNone(broker.publish("m3"))

    def test_lag_tracks_unconsumed_messages(self):
        broker = CursorSubscriptionBroker("t", 2, 16)
        broker.subscribe("s1", True)
        broker.publish("a")
        broker.publish("b")
        self.assertEqual(1, broker.lag("s1", 0))
        self.assertEqual(1, broker.lag("s1", 1))
        broker.poll("s1", 1)  # one message from each partition
        self.assertEqual(0, broker.lag("s1", 0))
        self.assertEqual(0, broker.lag("s1", 1))


if __name__ == '__main__':
    unittest.main()
