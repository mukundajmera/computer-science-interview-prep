"""Tests for the v3-production DurableQueue: sequential offsets, consume vs
commit semantics, forward-only commits, and restart durability.

Note: key->partition routing uses Python's salted hash(), so no hardcoded
key->partition expectation is possible; the tests pin routing properties
instead (same key always lands in one partition within a process).
"""

import os
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-production'))

from durable_queue import DurableQueue, IdempotentConsumerWrapper


class TestDurableQueueV3(unittest.TestCase):
    def test_produce_assigns_sequential_offsets_per_partition(self):
        with tempfile.TemporaryDirectory() as d:
            q = DurableQueue(d, num_partitions=4)
            p0, o0 = q.produce("same-key", "m0")
            p1, o1 = q.produce("same-key", "m1")
            p2, o2 = q.produce("same-key", "m2")
            self.assertEqual(p0, p1)
            self.assertEqual(p1, p2)  # same key, same partition
            self.assertEqual((o0, o1, o2), (0, 1, 2))
            part = q.partitions[p0]
            self.assertEqual(part.read(o1).payload, "m1")
            self.assertIsNone(part.read(99))

    def test_consume_reads_at_committed_offset_without_advancing(self):
        with tempfile.TemporaryDirectory() as d:
            q = DurableQueue(d, num_partitions=1)
            q.produce("k", "first")
            q.produce("k", "second")
            a = q.consume("g", 0)
            b = q.consume("g", 0)
            self.assertEqual(a.payload, "first")
            self.assertEqual(b.payload, "first")  # no advance without commit
            q.commit_offset("g", 0, 1)
            self.assertEqual(q.consume("g", 0).payload, "second")
            # Commits only move forward.
            q.commit_offset("g", 0, 0)
            self.assertEqual(q.consume("g", 0).payload, "second")
            q.commit_offset("g", 0, 2)
            self.assertIsNone(q.consume("g", 0))  # past the end

    def test_state_survives_restart(self):
        with tempfile.TemporaryDirectory() as d:
            q = DurableQueue(d, num_partitions=1)
            q.produce("k", "m0")
            q.produce("k", "m1")
            q.commit_offset("g", 0, 1)
            reopened = DurableQueue(d, num_partitions=1)
            self.assertEqual(reopened.consume("g", 0).payload, "m1")
            # A fresh group still starts at offset 0 after restart.
            self.assertEqual(reopened.consume("other", 0).payload, "m0")
            # The next-offset counter is recovered too: no offset reuse.
            part_id, off = reopened.produce("k", "m2")
            self.assertEqual(off, 2)

    def test_idempotent_consumer_dedups_replay(self):
        with tempfile.TemporaryDirectory() as d:
            q = DurableQueue(d, num_partitions=1)
            q.produce("k", "good")
            calls = []
            wrapper = IdempotentConsumerWrapper(q, "g", max_retries=2)
            self.assertTrue(wrapper.consume_and_process(0, lambda p: calls.append(p)))
            self.assertEqual(calls, ["good"])
            self.assertEqual(q.consumer_offsets["g"][0], 1)
            # Replay the same offset: the processor must NOT run again, and
            # the wrapper re-commits past the duplicate.
            q.consumer_offsets["g"][0] = 0
            self.assertTrue(wrapper.consume_and_process(0, lambda p: calls.append(p)))
            self.assertEqual(calls, ["good"])
            self.assertEqual(q.consumer_offsets["g"][0], 1)

    def test_idempotent_consumer_skips_duplicates_and_dlqs_poison(self):
        with tempfile.TemporaryDirectory() as d:
            q = DurableQueue(d, num_partitions=1)
            q.produce("k", "good")
            q.produce("k", "poison")
            seen = []
            wrapper = IdempotentConsumerWrapper(q, "g", max_retries=2)
            self.assertTrue(wrapper.consume_and_process(0, lambda p: seen.append(p)))
            self.assertEqual(seen, ["good"])
            self.assertTrue(q.consumer_offsets["g"][0] == 1)
            # Poison message: fails twice, then DLQ'd and skipped over.
            def boom(payload):
                raise ValueError("bad payload")
            self.assertFalse(wrapper.consume_and_process(0, boom))
            self.assertFalse(wrapper.consume_and_process(0, boom))
            self.assertEqual(len(wrapper.dlq), 1)
            self.assertEqual(wrapper.dlq[0].payload, "poison")
            self.assertEqual(q.consumer_offsets["g"][0], 2)


if __name__ == "__main__":
    unittest.main()
