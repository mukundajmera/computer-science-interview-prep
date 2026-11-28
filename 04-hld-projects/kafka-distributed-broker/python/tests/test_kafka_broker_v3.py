import sys
import os
import unittest
import zlib

sys.path.append(os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-extended')))
sys.path.append(os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')))

from kafka_broker_v2.partition_log import PartitionLogV2
from kafka_broker_v2.consumer_group_coordinator import ConsumerGroupCoordinatorV2
from kafka_broker_v3.broker_cluster_v3 import (
    BrokerClusterV3, TransactionError, BackpressureError as TxnBackpressureError)
from kafka_broker_v3.batch_accumulator import (
    BatchAccumulator, CompressedBatch, BackpressureError)
from kafka_broker_v3.sticky_assignor import StickyAssignor


def make_cluster():
    cluster = BrokerClusterV3(["b1", "b2", "b3"])
    cluster.create_partition("p0", ["b1", "b2", "b3"], "b1")
    cluster.create_partition("p1", ["b1", "b2", "b3"], "b1")
    return cluster


class TestTransactions(unittest.TestCase):
    """Item 1 (FOLLOW-UPS.md #3): transactional multi-partition writes."""

    def test_transaction_invisible_until_commit_then_atomic(self):
        cluster = make_cluster()
        cluster.begin_transaction("producer-1")
        cluster.produce_transactional("producer-1", "p0", b"a")
        cluster.produce_transactional("producer-1", "p1", b"b")
        # Nothing fetchable before commit on EITHER partition.
        self.assertEqual(cluster.fetch("p0", 0), [])
        self.assertEqual(cluster.fetch("p1", 0), [])
        offsets = cluster.commit_transaction("producer-1")
        self.assertEqual(offsets, {"p0": [0], "p1": [0]})
        self.assertEqual(cluster.fetch("p0", 0), [b"a"])
        self.assertEqual(cluster.fetch("p1", 0), [b"b"])
        self.assertEqual(cluster.committed_transactions, 1)

    def test_abort_discards_everything(self):
        cluster = make_cluster()
        cluster.begin_transaction("producer-1")
        cluster.produce_transactional("producer-1", "p0", b"a")
        cluster.abort_transaction("producer-1")
        self.assertEqual(cluster.fetch("p0", 0), [])
        self.assertEqual(cluster.aborted_transactions, 1)
        # The log is untouched: the next normal produce gets offset 0.
        self.assertEqual(cluster.produce("p0", b"x", acks=1), 0)

    def test_no_open_transaction_raises(self):
        cluster = make_cluster()
        with self.assertRaises(TransactionError):
            cluster.produce_transactional("producer-1", "p0", b"a")
        with self.assertRaises(TransactionError):
            cluster.commit_transaction("producer-1")
        with self.assertRaises(TransactionError):
            cluster.abort_transaction("producer-1")

    def test_one_open_transaction_per_producer(self):
        cluster = make_cluster()
        cluster.begin_transaction("producer-1")
        with self.assertRaises(TransactionError):
            cluster.begin_transaction("producer-1")
        cluster.commit_transaction("producer-1")
        # After commit the producer can start the next transaction.
        cluster.begin_transaction("producer-1")
        cluster.abort_transaction("producer-1")

    def test_transaction_pending_bytes_bounded(self):
        cluster = make_cluster()
        cluster.max_transaction_pending_bytes = 10
        cluster.begin_transaction("producer-1")
        cluster.produce_transactional("producer-1", "p0", b"12345")
        with self.assertRaises(TxnBackpressureError):
            cluster.produce_transactional("producer-1", "p0", b"123456")
        cluster.abort_transaction("producer-1")

    def test_oversized_message_rejected_at_produce_time(self):
        cluster = make_cluster()
        cluster.begin_transaction("producer-1")
        with self.assertRaises(ValueError):
            cluster.produce_transactional("producer-1", "p0", b"x" * 2000)
        # The transaction is still usable after a rejected message.
        cluster.produce_transactional("producer-1", "p0", b"ok")
        cluster.commit_transaction("producer-1")
        self.assertEqual(cluster.fetch("p0", 0), [b"ok"])


    def test_isr_failure_blocks_commit_and_leaves_txn_open(self):
        # Review round 2 (B finding 1): with followers down, the commit
        # must raise BEFORE appending anything, and the transaction must
        # stay open so the caller can abort or retry.
        cluster = make_cluster()
        cluster.fail_broker("b2")
        cluster.fail_broker("b3")
        cluster.begin_transaction("producer-1")
        cluster.produce_transactional("producer-1", "p0", b"a")
        cluster.produce_transactional("producer-1", "p1", b"b")
        with self.assertRaises(TransactionError):
            cluster.commit_transaction("producer-1")
        # Nothing was appended to EITHER partition's log.
        self.assertEqual(cluster.fetch("p0", 0), [])
        self.assertEqual(cluster.fetch("p1", 0), [])
        leader = cluster.brokers["b1"]
        self.assertEqual(leader.replicas["p0"].log.get_log_end_offset(), 0)
        self.assertEqual(leader.replicas["p1"].log.get_log_end_offset(), 0)
        # The transaction is still open: abortable, and the counters move.
        cluster.abort_transaction("producer-1")
        self.assertEqual(cluster.aborted_transactions, 1)
        self.assertEqual(cluster.committed_transactions, 0)

    def test_commit_retries_after_cluster_heals(self):
        cluster = make_cluster()
        cluster.fail_broker("b2")
        cluster.fail_broker("b3")
        cluster.begin_transaction("producer-1")
        cluster.produce_transactional("producer-1", "p0", b"a")
        with self.assertRaises(TransactionError):
            cluster.commit_transaction("producer-1")
        cluster.recover_broker("b2")
        cluster.recover_broker("b3")
        offsets = cluster.commit_transaction("producer-1")
        self.assertEqual(offsets, {"p0": [0]})
        self.assertEqual(cluster.fetch("p0", 0), [b"a"])


class TestBatchAccumulator(unittest.TestCase):
    """Item 2 (PITFALLS.md 'Ignoring the Network'): batching + compression."""

    def test_size_trigger_flushes_full_batch(self):
        acc = BatchAccumulator(batch_size_bytes=10, linger_ms=1000.0)
        self.assertIsNone(acc.add("p0", b"12345"))
        batch = acc.add("p0", b"67890")
        self.assertIsNotNone(batch)
        self.assertEqual(batch.partition_id, "p0")
        self.assertEqual(batch.messages, [b"12345", b"67890"])  # append order
        self.assertEqual(acc.pending_bytes(), 0)

    def test_linger_trigger_flushes_partial_batch(self):
        now = [0.0]
        acc = BatchAccumulator(batch_size_bytes=1000, linger_ms=100.0,
                               clock=lambda: now[0])
        acc.add("p0", b"hello")
        self.assertEqual(acc.poll_due(), [])  # not due yet
        now[0] = 150.0
        due = acc.poll_due()
        self.assertEqual(len(due), 1)
        self.assertEqual(due[0].messages, [b"hello"])

    def test_compression_shrinks_repetitive_payload(self):
        acc = BatchAccumulator(batch_size_bytes=500)
        batch = None
        for _ in range(20):  # 46 bytes each; flushes at 11 messages
            flushed = acc.add("p0", b"the-same-event-payload," * 2)
            if flushed is not None:
                batch = flushed
        self.assertIsNotNone(batch)
        self.assertEqual(len(batch.messages), 11)
        self.assertLess(batch.compression_ratio(), 0.2)
        self.assertLess(batch.compressed_bytes, batch.uncompressed_bytes)

    def test_backpressure_when_bound_reached(self):
        acc = BatchAccumulator(batch_size_bytes=1000, max_buffered_bytes=1005)
        acc.add("p0", b"x" * 500)
        acc.add("p1", b"x" * 500)
        with self.assertRaises(BackpressureError):
            acc.add("p2", b"x" * 500)

    def test_batch_feeds_cluster_in_order(self):
        cluster = make_cluster()
        acc = BatchAccumulator(batch_size_bytes=8)
        acc.add("p0", b"aaaa")
        batch = acc.add("p0", b"bbbb")
        offsets = cluster.produce_batch(batch.partition_id, batch.messages, acks=-1)
        self.assertEqual(offsets, [0, 1])
        self.assertEqual(cluster.fetch("p0", 0), [b"aaaa", b"bbbb"])


class TestStickyAssignor(unittest.TestCase):
    """Item 3 (FOLLOW-UPS.md #1): churn-minimizing cooperative rebalance."""

    def test_initial_assignment_balanced(self):
        assignor = StickyAssignor()
        assignment = assignor.assign(["m1", "m2", "m3"],
                                     ["p0", "p1", "p2", "p3", "p4", "p5"], {})
        self.assertEqual(sorted(len(v) for v in assignment.values()), [2, 2, 2])
        self.assertEqual(sum(len(v) for v in assignment.values()), 6)

    def test_member_join_moves_the_minimum(self):
        assignor = StickyAssignor()
        previous = assignor.assign(["m1", "m2"], ["p0", "p1", "p2", "p3"], {})
        new = assignor.assign(["m1", "m2", "m3"], ["p0", "p1", "p2", "p3"], previous)
        # 4 partitions over 3 members: 2/1/1. Exactly the partitions the
        # new member needs move - v2's range assignor can move all 4.
        self.assertEqual(sorted(len(v) for v in new.values()), [1, 1, 2])
        # Only ONE partition moves: m2 gives p3 to the new member. v2's
        # range assignor rebuilds from scratch and moves more.
        self.assertEqual(StickyAssignor.count_moves(previous, new), 1)
        self.assertEqual(new["m3"], ["p3"])
        self.assertEqual(new["m1"], previous["m1"])  # m1 keeps everything
        for member, owned in new.items():
            for partition in owned:
                self.assertIn(partition, ["p0", "p1", "p2", "p3"])

    def test_member_leaves_orphans_spread_others_keep_theirs(self):
        assignor = StickyAssignor()
        previous = assignor.assign(["m1", "m2", "m3"],
                                   ["p0", "p1", "p2", "p3", "p4", "p5"], {})
        surviving = {m: list(p) for m, p in previous.items() if m != "m3"}
        new = assignor.assign(["m1", "m2"],
                              ["p0", "p1", "p2", "p3", "p4", "p5"],
                              {m: p for m, p in previous.items()})
        self.assertEqual(sorted(len(v) for v in new.values()), [3, 3])
        # m3's two partitions moved; m1 and m2 kept everything they had.
        for member, owned in surviving.items():
            for partition in owned:
                self.assertIn(partition, new[member])

    def test_late_low_sorting_member_moves_one(self):
        # Review round 2 (B finding 2): capacities float between floor
        # and ceil; a new member whose id sorts FIRST must not force the
        # incumbents to reshuffle.
        assignor = StickyAssignor()
        previous = {"B": ["p0", "p1", "p2"], "C": ["p3", "p4"]}
        after_d = assignor.assign(["B", "C", "D"],
                                  ["p0", "p1", "p2", "p3", "p4"], previous)
        self.assertEqual(StickyAssignor.count_moves(previous, after_d), 1)
        after_a = assignor.assign(["A", "B", "C", "D"],
                                  ["p0", "p1", "p2", "p3", "p4"], after_d)
        self.assertEqual(StickyAssignor.count_moves(after_d, after_a), 1)
        self.assertEqual(len(after_a["A"]), 1)
        loads = sorted(len(v) for v in after_a.values())
        self.assertEqual(loads, [1, 1, 1, 2])

    def test_even_division_leave_keeps_survivors_partitions(self):
        # Review round 3 (B): with even division every capacity is the
        # floor, so a surviving member at its fair share keeps everything.
        assignor = StickyAssignor()
        previous = {"B": ["p0"], "C": ["p1"]}
        after = assignor.assign(["C", "D"], ["p0", "p1"], previous)
        self.assertEqual(StickyAssignor.count_moves(previous, after), 1)
        self.assertEqual(after["C"], ["p1"])  # untouched
        self.assertEqual(after["D"], ["p0"])  # the orphan

    def test_stable_assignment_moves_nothing(self):
        # Review round 3 (A): re-assigning an unchanged membership over 12
        # partitions and 4 members must be a no-op.
        assignor = StickyAssignor()
        members = ["m1", "m2", "m3", "m4"]
        partitions = ["p{:02d}".format(i) for i in range(12)]
        first = assignor.assign(members, partitions, None)
        again = assignor.assign(members, partitions, first)
        self.assertEqual(StickyAssignor.count_moves(first, again), 0)
        self.assertEqual(again, first)

    def test_even_division_join_moves_only_the_newcomer_share(self):
        # Review round 3 (A): 12 partitions over 3 members, a 4th joins:
        # exactly 3 partitions move (the newcomer's fair share).
        assignor = StickyAssignor()
        partitions = ["p{:02d}".format(i) for i in range(12)]
        previous = assignor.assign(["m1", "m2", "m3"], partitions, None)
        after = assignor.assign(["m1", "m2", "m3", "m4"], partitions, previous)
        self.assertEqual(StickyAssignor.count_moves(previous, after), 3)
        loads = sorted(len(v) for v in after.values())
        self.assertEqual(loads, [3, 3, 3, 3])
        for member in ["m1", "m2", "m3"]:
            self.assertTrue(set(after[member]).issubset(set(previous[member])))

    def test_no_members_returns_empty(self):
        self.assertEqual(StickyAssignor().assign([], ["p0"], {}), {})


class TestV2ParityThroughV3(unittest.TestCase):
    """v1/v2 scenarios re-run against the v3 cluster to lock behavior in."""

    def test_produce_fetch_hw(self):
        cluster = make_cluster()
        offset = cluster.produce("p0", b"msg", acks=-1)
        self.assertEqual(offset, 0)
        self.assertEqual(cluster.fetch("p0", 0), [b"msg"])

    def test_idempotent_produce_dedupes_retry(self):
        cluster = make_cluster()
        first = cluster.produce_idempotent("p0", b"msg", -1, "prod", 0)
        retry = cluster.produce_idempotent("p0", b"msg", -1, "prod", 0)
        self.assertEqual(first, retry)
        self.assertEqual(cluster.fetch("p0", 0), [b"msg"])
        with self.assertRaises(ValueError):
            cluster.produce_idempotent("p0", b"other", -1, "prod", 5)

    def test_retention_deletes_inactive_segments(self):
        log = PartitionLogV2(max_segment_bytes=10)
        for i in range(8):
            log.append(b"12345")  # 5 bytes, 2 per segment
        self.assertGreater(len(log.segments), 2)
        deleted = log.enforce_retention(max_total_bytes=15)
        self.assertGreater(deleted, 0)
        self.assertLessEqual(log.disk_usage_bytes(), 15 + 10)

    def test_coordinator_lag_and_rebalance(self):
        clock = [0.0]
        coordinator = ConsumerGroupCoordinatorV2(heartbeat_timeout=5.0,
                                                 clock=lambda: clock[0])
        coordinator.register_group("g1", ["p0", "p1"])
        coordinator.join_group("g1", "m1")
        self.assertEqual(coordinator.get_assignment("g1", "m1"), ["p0", "p1"])
        coordinator.join_group("g1", "m2")
        self.assertEqual(coordinator.get_assignment("g1", "m1"), ["p0"])
        coordinator.commit_offset("g1", "p0", 3)
        self.assertEqual(coordinator.consumer_lag("g1", "p0", 10), 7)
        clock[0] = 10.0
        coordinator.check_health()
        self.assertEqual(coordinator.members["g1"], {})


if __name__ == "__main__":
    unittest.main()
