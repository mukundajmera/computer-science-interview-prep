"""Tests for the v2-realistic PubSubQueue: fan-out per consumer group,
visibility-timeout redelivery, ack semantics, and DLQ delivery limits."""

import os
import sys
import time
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-realistic'))

from pubsub_queue import PubSubQueue


class TestPubSubQueueV2(unittest.TestCase):
    def test_publish_fans_out_distinct_messages_per_group(self):
        q = PubSubQueue()
        q.create_topic("t")
        q.subscribe("t", "g1")
        q.subscribe("t", "g2")
        self.assertEqual(q.publish("t", "hello"), 2)
        m1 = q.pull("t", "g1")
        m2 = q.pull("t", "g2")
        self.assertEqual(m1.payload, "hello")
        self.assertEqual(m2.payload, "hello")
        self.assertNotEqual(m1.id, m2.id)  # each group gets its own Message copy
        # Unknown topic/group handling.
        self.assertEqual(q.publish("nope", "x"), 0)
        self.assertIsNone(q.pull("t", "no-group"))
        self.assertFalse(q.ack("t", "no-group", "any"))

    def test_visibility_timeout_redelivers_unacked_message(self):
        q = PubSubQueue()
        q.subscribe("t", "g", visibility_timeout_sec=0.05)
        q.publish("t", "m")
        first = q.pull("t", "g")
        self.assertEqual(first.delivery_count, 1)
        # Still invisible: no immediate redelivery.
        self.assertIsNone(q.pull("t", "g"))
        time.sleep(0.08)
        again = q.pull("t", "g")
        self.assertIsNotNone(again)
        self.assertEqual(again.id, first.id)
        self.assertEqual(again.delivery_count, 2)
        self.assertTrue(q.ack("t", "g", again.id))
        self.assertFalse(q.ack("t", "g", again.id))  # already gone from in-flight
        time.sleep(0.08)
        self.assertIsNone(q.pull("t", "g"))  # acked: no redelivery

    def test_max_deliveries_sends_to_dlq_without_final_delivery(self):
        # Pinned as current behavior: delivery_count is incremented AT pull,
        # and on reaching max_deliveries the message is DLQ'd and pull returns
        # None - so with the default of 3 a message is handed out only twice.
        q = PubSubQueue()
        q.subscribe("t", "g", visibility_timeout_sec=0.02)
        q.publish("t", "poison")
        first = q.pull("t", "g")
        self.assertIsNotNone(first)
        time.sleep(0.05)
        second = q.pull("t", "g")
        self.assertIsNotNone(second)
        self.assertEqual(second.delivery_count, 2)
        time.sleep(0.05)
        self.assertIsNone(q.pull("t", "g"))  # third pull DLQs it sight-unseen
        dlq = q.get_dlq("t", "g")
        self.assertEqual(len(dlq), 1)
        self.assertEqual(dlq[0].id, first.id)
        self.assertEqual(dlq[0].delivery_count, 3)


if __name__ == "__main__":
    unittest.main()
