import threading
import time
import unittest

from v2_extended.multi_region.region_database import RegionDatabase, ReplicationMetrics
from v2_extended.multi_region.hybrid_logical_clock import HybridLogicalClock
from v2_extended.multi_region.record import Record

"""
v2 test suite: the four v1 tests re-run against the v2 modules (parity),
plus one test per v2 improvement: bounded replication queues, the
clock-drift bound with an injectable clock source, and replication
metrics hooks.
"""


class FakeClock:
    """Deterministic clock source for drift and ordering tests."""

    def __init__(self, start_ms=1_000_000):
        self.now = start_ms

    def __call__(self):
        return self.now

    def advance(self, ms):
        self.now += ms


class TestV1Parity(unittest.TestCase):

    def test_basic_replication(self):
        us = RegionDatabase("US", ["EU", "APAC"])
        eu = RegionDatabase("EU", ["US", "APAC"])

        us.write("user1", "data-from-us")
        self.assertIsNone(eu.read("user1"))

        us.replicate_to(eu)

        record = eu.read("user1")
        self.assertIsNotNone(record)
        self.assertEqual(record.data, "data-from-us")

    def test_conflict_resolution_lww(self):
        us = RegionDatabase("US", ["EU"])
        eu = RegionDatabase("EU", ["US"])

        us.set_partitioned(True)
        eu.set_partitioned(True)

        us.write("user1", "data-from-us")
        time.sleep(0.01)
        eu.write("user1", "data-from-eu")

        us.set_partitioned(False)
        eu.set_partitioned(False)

        us.replicate_to(eu)
        eu.replicate_to(us)

        self.assertEqual(us.read("user1").data, "data-from-eu")
        self.assertEqual(eu.read("user1").data, "data-from-eu")

    def test_conflict_resolution_tiebreaker(self):
        us = RegionDatabase("US", ["EU"])
        eu = RegionDatabase("EU", ["US"])

        clock = HybridLogicalClock(1000, 0)
        record_us = Record("user1", "data-us", clock, "US")
        record_eu = Record("user1", "data-eu", clock, "EU")

        us.apply_replication(record_us)
        eu.apply_replication(record_eu)

        us.apply_replication(record_eu)
        eu.apply_replication(record_us)

        self.assertEqual(us.read("user1").data, "data-us")
        self.assertEqual(eu.read("user1").data, "data-us")

    def test_network_partition_split_brain(self):
        us = RegionDatabase("US", ["EU"])
        eu = RegionDatabase("EU", ["US"])

        us.set_partitioned(True)
        eu.set_partitioned(True)

        us.write("shared-doc", "content-from-us")
        time.sleep(0.01)

        us.replicate_to(eu)
        self.assertIsNone(eu.read("shared-doc"))

        eu.write("shared-doc", "content-from-eu-updated")

        us.set_partitioned(False)
        eu.set_partitioned(False)

        us.replicate_to(eu)
        eu.replicate_to(us)

        self.assertEqual(us.read("shared-doc").data, "content-from-eu-updated")
        self.assertEqual(eu.read("shared-doc").data, "content-from-eu-updated")


class TestBoundedReplicationQueues(unittest.TestCase):

    def test_overflow_drops_oldest_and_counts(self):
        us = RegionDatabase("US", ["EU"], queue_capacity=2)
        eu = RegionDatabase("EU", ["US"])

        us.write("k1", "v1")
        us.write("k2", "v2")
        us.write("k3", "v3")  # over capacity: k1's record drops

        self.assertEqual(us.lag("EU"), 2)
        self.assertEqual(us.dropped_records, 1)
        self.assertEqual(us.metrics.queue_overflows, 1)

        us.replicate_to(eu)
        self.assertIsNone(eu.read("k1"))  # the dropped write is gone
        self.assertEqual(eu.read("k2").data, "v2")
        self.assertEqual(eu.read("k3").data, "v3")
        # The divergence is observable, not silent: the source still has
        # k1 and dropped_records explains why the replica does not.
        self.assertEqual(us.read("k1").data, "v1")
        self.assertEqual(us.dropped_records, 1)

    def test_unbounded_default_keeps_everything(self):
        us = RegionDatabase("US", ["EU"])
        eu = RegionDatabase("EU", ["US"])

        for i in range(10):
            us.write("k%d" % i, "v%d" % i)
        self.assertEqual(us.lag("EU"), 10)
        self.assertEqual(us.dropped_records, 0)

        us.replicate_to(eu)
        for i in range(10):
            self.assertEqual(eu.read("k%d" % i).data, "v%d" % i)

    def test_lag_unknown_peer_reports_zero(self):
        us = RegionDatabase("US", ["EU"])
        self.assertEqual(us.lag("NOWHERE"), 0)  # mirrors the Java API

    def test_lag_reports_queue_depth_per_peer(self):
        us = RegionDatabase("US", ["EU", "APAC"], queue_capacity=5)
        us.write("k1", "v1")
        us.write("k2", "v2")
        self.assertEqual(us.lag("EU"), 2)
        self.assertEqual(us.lag("APAC"), 2)

    def test_capacity_must_be_positive(self):
        with self.assertRaises(ValueError):
            RegionDatabase("US", ["EU"], queue_capacity=0)


class TestClockDriftBound(unittest.TestCase):

    def test_injectable_clock_drives_deterministic_ordering(self):
        clock_us = FakeClock(1000)
        clock_eu = FakeClock(1000)
        us = RegionDatabase("US", ["EU"], clock_source=clock_us)
        eu = RegionDatabase("EU", ["US"], clock_source=clock_eu)

        us.write("doc", "from-us")
        clock_eu.advance(10)  # EU's clock is 10ms ahead
        eu.write("doc", "from-eu")

        us.replicate_to(eu)
        eu.replicate_to(us)

        self.assertEqual(us.read("doc").data, "from-eu")
        self.assertEqual(eu.read("doc").data, "from-eu")

    def test_skewed_remote_clock_is_clamped(self):
        local_clock = FakeClock(1000)
        us = RegionDatabase("US", ["EU"], clock_source=local_clock,
                            max_drift_ms=100)
        # A remote record stamped an hour ahead of local physical time.
        skewed = Record("doc", "from-skewed-clock",
                        HybridLogicalClock(1000 + 3_600_000, 0), "EU")
        us.apply_replication(skewed)

        self.assertEqual(us.clock.drift_clamped_count, 1)
        self.assertEqual(us.metrics.drift_clamps, 1)
        # The local HLC moves only to the drift ceiling, not an hour out.
        self.assertLessEqual(us.clock.physical_time, 1000 + 100)

    def test_normal_remote_clock_not_clamped(self):
        local_clock = FakeClock(1000)
        us = RegionDatabase("US", ["EU"], clock_source=local_clock,
                            max_drift_ms=1000)
        record = Record("doc", "from-eu", HybridLogicalClock(1500, 3), "EU")
        us.apply_replication(record)

        self.assertEqual(us.clock.drift_clamped_count, 0)
        self.assertEqual(us.clock.physical_time, 1500)
        self.assertEqual(us.clock.logical_counter, 4)


class TestConcurrentReplication(unittest.TestCase):
    """The bounded queue must survive concurrent writers and drainers:
    write() mutates the deque under the lock, replicate_to() drains
    under the same lock (into a local list, so cross-replication cannot
    deadlock), and lag() reads under it."""

    def test_concurrent_writes_and_replication_stay_consistent(self):
        us = RegionDatabase("US", ["EU"], queue_capacity=4)
        eu = RegionDatabase("EU", ["US"])
        errors = []

        def writer():
            try:
                for i in range(200):
                    us.write("k%d" % i, "v%d" % i)
            except Exception as error:  # pragma: no cover - failure path
                errors.append(error)

        def replicator():
            try:
                for _ in range(200):
                    us.replicate_to(eu)
            except Exception as error:  # pragma: no cover - failure path
                errors.append(error)

        threads = [threading.Thread(target=writer),
                   threading.Thread(target=replicator)]
        for thread in threads:
            thread.start()
        for thread in threads:
            thread.join()

        self.assertEqual(errors, [])
        us.replicate_to(eu)  # final drain after the threads finish
        # Every one of the 200 writes left the queue exactly once:
        # either replicated to EU or counted as a drop.
        self.assertEqual(us.metrics.replications + us.dropped_records, 200)


class TestReplicationMetrics(unittest.TestCase):

    def test_write_and_replicate_events_counted(self):
        metrics = ReplicationMetrics()
        us = RegionDatabase("US", ["EU"], metrics=metrics)
        eu = RegionDatabase("EU", ["US"], metrics=metrics)

        us.write("k1", "v1")
        us.write("k2", "v2")
        self.assertEqual(metrics.writes, 2)
        self.assertEqual(metrics.replications, 0)

        us.replicate_to(eu)
        self.assertEqual(metrics.replications, 2)

    def test_partition_suppresses_replication_events(self):
        metrics = ReplicationMetrics()
        us = RegionDatabase("US", ["EU"], metrics=metrics)
        eu = RegionDatabase("EU", ["US"], metrics=metrics)

        us.write("k1", "v1")
        us.set_partitioned(True)
        us.replicate_to(eu)

        self.assertEqual(metrics.replications, 0)
        self.assertIsNone(eu.read("k1"))


if __name__ == '__main__':
    unittest.main()
