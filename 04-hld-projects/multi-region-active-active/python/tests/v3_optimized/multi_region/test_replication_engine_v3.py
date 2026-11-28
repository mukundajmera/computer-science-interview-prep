"""v3 test suite: far-future quarantine, anti-entropy repair, session
guard, and the v1/v2 scenarios re-run against the v3 database."""
import time
import unittest

from v2_extended.multi_region.hybrid_logical_clock import HybridLogicalClock
from v2_extended.multi_region.record import Record
from v3_optimized.multi_region.region_database import (
    RegionDatabaseV3, ReplicationMetricsV3)
from v3_optimized.multi_region.anti_entropy_repair import AntiEntropyRepair
from v3_optimized.multi_region.session_guard import SessionGuard


class FakeClock:
    """Deterministic clock source for drift and ordering tests."""

    def __init__(self, start_ms=1_000_000):
        self.now = start_ms

    def __call__(self):
        return self.now

    def advance(self, ms):
        self.now += ms


def make_pair(clock=None, queue_capacity=None):
    clock = clock or FakeClock()
    metrics_a, metrics_b = ReplicationMetricsV3(), ReplicationMetricsV3()
    a = RegionDatabaseV3("US", ["EU"], queue_capacity=queue_capacity,
                         metrics=metrics_a, clock_source=clock)
    b = RegionDatabaseV3("EU", ["US"], queue_capacity=queue_capacity,
                         metrics=metrics_b, clock_source=clock)
    return a, b, metrics_a, metrics_b


class TestV2ParityThroughV3(unittest.TestCase):
    """v1/v2 scenarios re-run against the v3 database."""

    def test_basic_replication(self):
        us, eu, _, _ = make_pair()
        us.write("user1", "data-from-us")
        self.assertIsNone(eu.read("user1"))
        us.replicate_to(eu)
        self.assertEqual(eu.read("user1").data, "data-from-us")

    def test_conflict_resolution_lww(self):
        us, eu, _, _ = make_pair()
        us.set_partitioned(True)
        eu.set_partitioned(True)
        us.write("user1", "data-from-us")
        time.sleep(0.01)
        eu.write("user1", "data-from-eu")
        us.set_partitioned(False)
        eu.set_partitioned(False)
        us.replicate_to(eu)
        eu.replicate_to(us)
        # Both replicas converge on the same winner.
        self.assertEqual(us.read("user1").data, eu.read("user1").data)

    def test_bounded_queue_drops_oldest_and_counts(self):
        us, eu, _, _ = make_pair(queue_capacity=2)
        us.set_partitioned(True)
        for i in range(4):
            us.write("k{}".format(i), "v{}".format(i))
        self.assertEqual(us.lag("EU"), 2)
        self.assertEqual(us.dropped_records, 2)

    def test_drift_clamp_still_bounds_the_local_clock(self):
        clock = FakeClock()
        us, _, metrics_us, _ = make_pair(clock=clock)
        # A record INSIDE the drift bound still merges (the quarantine
        # only refuses records past max_drift).
        inside = Record("y", "y", HybridLogicalClock(clock.now + 30_000, 0), "EU")
        us.apply_replication(inside)
        self.assertIsNotNone(us.read("y"))
        self.assertEqual(metrics_us.drift_clamps, 0)  # inside the bound, no clamp
        self.assertEqual(us.clock.physical_time, clock.now + 30_000)


class TestFarFutureQuarantine(unittest.TestCase):
    """Item 1: a skewed far-future write must never win LWW (PITFALLS)."""

    def test_far_future_write_does_not_overwrite_local_value(self):
        clock = FakeClock()
        us, _, metrics_us, _ = make_pair(clock=clock)
        us.write("k", "local-newer")
        skewed = Record("k", "skewed-remote",
                        HybridLogicalClock(clock.now + 60_001, 0), "EU")
        us.apply_replication(skewed)
        self.assertEqual(us.read("k").data, "local-newer")
        self.assertEqual(us.quarantined_records, 1)
        self.assertEqual(metrics_us.quarantines, 1)

    def test_legitimately_newer_remote_write_still_wins(self):
        clock = FakeClock()
        us, _, _, _ = make_pair(clock=clock)
        us.write("k", "local-older")
        clock.advance(5_000)
        newer = Record("k", "remote-newer",
                       HybridLogicalClock(clock.now, 0), "EU")
        us.apply_replication(newer)
        self.assertEqual(us.read("k").data, "remote-newer")
        self.assertEqual(us.quarantined_records, 0)

    def test_far_future_write_for_new_key_is_refused(self):
        clock = FakeClock()
        us, _, _, _ = make_pair(clock=clock)
        skewed = Record("fresh", "skewed",
                        HybridLogicalClock(clock.now + 3_600_000, 0), "EU")
        us.apply_replication(skewed)
        self.assertIsNone(us.read("fresh"))
        self.assertEqual(us.quarantined_records, 1)


class TestAntiEntropyRepair(unittest.TestCase):
    """Item 2: one repair pass converges replicas after a partition."""

    def test_repair_heals_records_dropped_during_partition(self):
        us, eu, metrics_us, metrics_eu = make_pair(queue_capacity=2)
        us.set_partitioned(True)
        eu.set_partitioned(True)
        for i in range(4):
            us.write("k{}".format(i), "us-{}".format(i))
        eu.write("e0", "eu-0")
        self.assertEqual(us.dropped_records, 2)  # queue overflowed
        us.set_partitioned(False)
        eu.set_partitioned(False)
        us.replicate_to(eu)  # only the newest two survive the drop
        self.assertIsNone(eu.read("k0"))
        self.assertIsNone(eu.read("k1"))
        self.assertIsNone(us.read("e0"))  # eu never replicated back

        healed = AntiEntropyRepair.repair(us, eu)
        self.assertEqual(healed, 3)  # k0, k1 -> EU; e0 -> US
        for i in range(4):
            self.assertEqual(eu.read("k{}".format(i)).data, "us-{}".format(i))
        self.assertEqual(us.read("e0").data, "eu-0")
        self.assertEqual(metrics_eu.records_healed, 2)
        self.assertEqual(metrics_us.records_healed, 1)

    def test_repair_on_converged_replicas_heals_nothing(self):
        us, eu, _, _ = make_pair()
        us.write("k", "v")
        us.replicate_to(eu)
        self.assertEqual(AntiEntropyRepair.repair(us, eu), 0)

    def test_repair_keeps_the_true_lww_winner(self):
        clock = FakeClock()
        us, eu, _, _ = make_pair(clock=clock)
        us.set_partitioned(True)
        eu.set_partitioned(True)
        us.write("k", "us-older")
        clock.advance(10_000)
        eu.write("k", "eu-newer")
        us.set_partitioned(False)
        eu.set_partitioned(False)
        AntiEntropyRepair.repair(us, eu)
        self.assertEqual(us.read("k").data, "eu-newer")
        self.assertEqual(eu.read("k").data, "eu-newer")

    def test_repair_cannot_smuggle_a_quarantined_record(self):
        skewed_clock = FakeClock(start_ms=5_000_000)
        us = RegionDatabaseV3("US", ["EU"], clock_source=skewed_clock)
        eu_clock = FakeClock(start_ms=1_000_000)
        eu = RegionDatabaseV3("EU", ["US"], clock_source=eu_clock)
        us.write("k", "skewed-far-future")  # us's own clock is skewed
        healed = AntiEntropyRepair.repair(us, eu)
        self.assertEqual(healed, 0)  # not delivered, not counted as healed
        self.assertIsNone(eu.read("k"))
        self.assertEqual(eu.quarantined_records, 1)


class TestSessionGuard(unittest.TestCase):
    """Item 3: read-your-writes across a mid-session region switch."""

    def test_traveling_session_keeps_its_writes(self):
        clock = FakeClock()
        us, eu, _, _ = make_pair(clock=clock)
        guard = SessionGuard()
        guard.note_write("sess-1", "profile", us.write("profile", "name=ada"))
        clock.advance(1_000)
        guard.note_write("sess-1", "cart", us.write("cart", "item=42"))
        # The user hops to the EU BEFORE async replication runs.
        self.assertIsNone(eu.read("profile"))
        self.assertIsNone(eu.read("cart"))
        applied = guard.attach("sess-1", us, eu)
        self.assertEqual(applied, 2)
        self.assertEqual(eu.read("profile").data, "name=ada")
        self.assertEqual(eu.read("cart").data, "item=42")

    def test_attach_without_writes_is_a_noop(self):
        us, eu, _, _ = make_pair()
        guard = SessionGuard()
        self.assertEqual(guard.attach("sess-unknown", us, eu), 0)
        self.assertIsNone(guard.watermark("sess-unknown"))

    def test_watermark_is_monotonic(self):
        guard = SessionGuard()
        guard.note_write("s", "k", HybridLogicalClock(2_000, 0))
        guard.note_write("s", "k", HybridLogicalClock(1_000, 0))  # stale, ignored
        self.assertEqual(guard.watermark("s").physical_time, 2_000)

    def test_overwrite_after_watermark_still_reaches_session(self):
        # Another writer overwrites the session's key AFTER the session's
        # watermark; read-your-writes must deliver the newer value, not
        # strand the key (round-2 review fix).
        clock = FakeClock()
        us, eu, _, _ = make_pair(clock=clock)
        guard = SessionGuard()
        guard.note_write("sess-1", "doc", us.write("doc", "v1"))
        clock.advance(10)
        us.write("doc", "v2")  # another writer, above the watermark
        self.assertIsNone(eu.read("doc"))
        applied = guard.attach("sess-1", us, eu)
        self.assertEqual(applied, 1)
        self.assertEqual(eu.read("doc").data, "v2")

    def test_attach_only_repairs_written_keys(self):
        us, eu, _, _ = make_pair()
        guard = SessionGuard()
        guard.note_write("sess-1", "doc", us.write("doc", "v1"))
        us.write("other", "x")  # never written by this session
        applied = guard.attach("sess-1", us, eu)
        self.assertEqual(applied, 1)
        self.assertIsNone(eu.read("other"))


if __name__ == "__main__":
    unittest.main()
