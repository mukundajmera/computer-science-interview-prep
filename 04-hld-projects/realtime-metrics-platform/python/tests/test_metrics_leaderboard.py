import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v1-basic')))

from metrics_leaderboard_service import InMemoryMetricsLeaderboardService  # noqa: E402


class MetricsLeaderboardServiceTest(unittest.TestCase):
    """Tests the REAL v1 core in python/v1-basic (no local fakes)."""

    def new_service(self):
        clock = iter(range(1_000_000, 2_000_000))
        return InMemoryMetricsLeaderboardService(60_000, clock_ms=lambda: next(clock))

    def test_ingest_aggregates_repeated_points_per_actor(self):
        svc = self.new_service()
        svc.ingest_point("views", "actor1", 10.0, 1_000)
        svc.ingest_point("views", "actor1", 5.0, 2_000)
        snap = svc.get_snapshot("views", 10)
        self.assertEqual(len(snap.entries), 1)
        self.assertEqual(snap.entries[0].score, 15.0)  # summed, not last-write
        self.assertEqual(snap.entries[0].updated_at_ms, 2_000)
        self.assertEqual(snap.leaderboard_id, "views")

    def test_ranking_order_and_tie_break(self):
        svc = self.new_service()
        svc.ingest_point("views", "bob", 20.0, 1_000)
        svc.ingest_point("views", "amy", 20.0, 1_001)
        svc.ingest_point("views", "zoe", 5.0, 1_002)
        top = svc.get_snapshot("views", 10).entries
        self.assertEqual([e.actor_id for e in top], ["amy", "bob", "zoe"])

    def test_snapshot_respects_limit(self):
        svc = self.new_service()
        svc.ingest_point("views", "a", 1.0, 1_000)
        svc.ingest_point("views", "b", 2.0, 1_001)
        self.assertEqual(len(svc.get_snapshot("views", 1).entries), 1)
        self.assertEqual(svc.get_snapshot("views", 0).entries, [])

    def test_tumbling_windows_split_points(self):
        svc = self.new_service()
        svc.ingest_point("views", "a", 10.0, 59_999)
        svc.ingest_point("views", "a", 20.0, 60_000)
        svc.ingest_point("views", "b", 5.0, 60_001)
        rollups = svc.query_rollups("views", 0, 120_000)
        self.assertEqual(len(rollups), 2)
        self.assertEqual(rollups[0].window_start_ms, 0)
        self.assertEqual(rollups[0].total_value, 10.0)
        self.assertEqual(rollups[0].point_count, 1)
        self.assertEqual(rollups[1].window_start_ms, 60_000)
        self.assertEqual(rollups[1].total_value, 25.0)
        self.assertEqual(rollups[1].point_count, 2)
        self.assertEqual(svc.get_snapshot("views", 10).entries[0].score, 30.0)

    def test_query_rollups_range_filter(self):
        svc = self.new_service()
        svc.ingest_point("views", "a", 1.0, 0)
        svc.ingest_point("views", "a", 2.0, 60_000)
        svc.ingest_point("views", "a", 3.0, 120_000)
        rollups = svc.query_rollups("views", 60_000, 120_000)
        self.assertEqual(len(rollups), 1)
        self.assertEqual(rollups[0].window_start_ms, 60_000)
        self.assertEqual(svc.query_rollups("views", 500_000, 600_000), [])

    def test_negative_timestamp_lands_in_floor_window(self):
        svc = self.new_service()
        svc.ingest_point("views", "a", 7.0, -1)
        rollups = svc.query_rollups("views", -60_000, 0)
        self.assertEqual(len(rollups), 1)
        self.assertEqual(rollups[0].window_start_ms, -60_000)

    def test_projection_contract(self):
        svc = self.new_service()
        svc.record_result("lb", "actor1", 3.0, 1_000)
        svc.record_result("lb", "actor2", 9.0, 1_001)
        self.assertEqual(svc.top_k("lb", 1)[0].actor_id, "actor2")
        self.assertEqual(len(svc.snapshot("lb", 10).entries), 2)

    def test_empty_snapshot(self):
        svc = self.new_service()
        snap = svc.get_snapshot("nope", 10)
        self.assertEqual(snap.leaderboard_id, "nope")
        self.assertEqual(snap.entries, [])


if __name__ == "__main__":
    unittest.main()
