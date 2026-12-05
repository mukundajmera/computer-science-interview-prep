import importlib.util
import os
import sys
import unittest
from unittest import mock

_PATH = os.path.join(os.path.dirname(__file__), "..", "v2-extended", "read_replica_router.py")
_spec = importlib.util.spec_from_file_location("read_replica_router_v2", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
ReadReplicaRouter = _module.ReadReplicaRouter

class TestReadReplicaRouterV2(unittest.TestCase):

    def test_writes_always_go_to_primary(self):
        router = ReadReplicaRouter("primary-db", ["replica-1", "replica-2"], max_lag_ms=5000)
        self.assertEqual(router.route_write("user1"), "primary-db")
        self.assertEqual(router.route_write("user2"), "primary-db")

    def test_reads_load_balance_across_healthy_replicas(self):
        router = ReadReplicaRouter("primary-db", ["replica-1", "replica-2"], max_lag_ms=5000)
        routed = set()
        for _ in range(10):
            routed.add(router.route_read("user-read-only"))

        self.assertIn("replica-1", routed)
        self.assertIn("replica-2", routed)
        self.assertNotIn("primary-db", routed)

    def test_eviction_on_unhealthy_replica(self):
        router = ReadReplicaRouter("primary-db", ["replica-1", "replica-2"], max_lag_ms=5000)
        router.update_replica_health("replica-1", False)

        routed = set()
        for _ in range(10):
            routed.add(router.route_read("user-read-only"))

        self.assertIn("replica-2", routed)
        self.assertNotIn("replica-1", routed)

        # All unhealthy -> fallback to primary
        router.update_replica_health("replica-2", False)
        self.assertEqual(router.route_read("user-read-only"), "primary-db")

    def test_eviction_on_high_lag(self):
        router = ReadReplicaRouter("primary-db", ["replica-1", "replica-2"], max_lag_ms=5000)
        router.update_replica_lag("replica-1", 6000)

        routed = set()
        for _ in range(10):
            routed.add(router.route_read("user-read-only"))

        self.assertIn("replica-2", routed)
        self.assertNotIn("replica-1", routed)

        # Both lag too much -> fallback to primary
        router.update_replica_lag("replica-2", 7000)
        self.assertEqual(router.route_read("user-read-only"), "primary-db")

    def test_read_your_own_writes(self):
        router = ReadReplicaRouter("primary-db", ["replica-1", "replica-2"], max_lag_ms=5000)

        router.set_mock_time(1000)
        router.route_write("user1") # user1 writes at t=1000

        router.set_mock_time(1500) # elapsed = 500ms

        # replica-1 is too stale (lag 600 >= elapsed 500)
        router.update_replica_lag("replica-1", 600)
        # replica-2 is fresh enough (lag 200 < elapsed 500)
        router.update_replica_lag("replica-2", 200)

        # user1 strictly reads from replica-2
        routed_user1 = set()
        for _ in range(10):
            routed_user1.add(router.route_read("user1"))

        self.assertIn("replica-2", routed_user1)
        self.assertNotIn("replica-1", routed_user1)
        self.assertNotIn("primary-db", routed_user1)

        # user2 hasn't written, reads from both
        routed_user2 = set()
        for _ in range(10):
            routed_user2.add(router.route_read("user2"))

        self.assertIn("replica-1", routed_user2)
        self.assertIn("replica-2", routed_user2)

    def test_least_lag_picks_the_smallest_lag_replica(self):
        router = ReadReplicaRouter("primary-db", ["replica-1", "replica-2", "replica-3"], max_lag_ms=5000, strategy="least_lag")
        router.update_replica_lag("replica-1", 100)
        router.update_replica_lag("replica-2", 50)
        router.update_replica_lag("replica-3", 200)
        for _ in range(3):
            self.assertEqual(router.route_read("user"), "replica-2")

    def test_least_lag_skips_an_unhealthy_replica(self):
        router = ReadReplicaRouter("primary-db", ["replica-1", "replica-2"], max_lag_ms=5000, strategy="least_lag")
        router.update_replica_lag("replica-1", 10)
        router.update_replica_lag("replica-2", 900)
        router.update_replica_health("replica-1", False)
        self.assertEqual(router.route_read("user"), "replica-2")

    def test_least_lag_tie_keeps_list_order(self):
        router = ReadReplicaRouter("primary-db", ["replica-1", "replica-2"], max_lag_ms=5000, strategy="least_lag")
        router.update_replica_lag("replica-1", 100)
        router.update_replica_lag("replica-2", 100)
        self.assertEqual(router.route_read("user"), "replica-1")

    def test_least_lag_respects_max_lag(self):
        router = ReadReplicaRouter("primary-db", ["replica-1", "replica-2"], max_lag_ms=100, strategy="least_lag")
        router.update_replica_lag("replica-1", 5000)  # over the threshold: not eligible
        router.update_replica_lag("replica-2", 90)
        self.assertEqual(router.route_read("user"), "replica-2")
        router.update_replica_lag("replica-2", 5000)
        self.assertEqual(router.route_read("user"), "primary-db")

    def test_unknown_strategy_raises(self):
        with self.assertRaises(ValueError):
            ReadReplicaRouter("primary-db", ["replica-1"], max_lag_ms=5000, strategy="bogus")

    def test_round_robin_is_the_default(self):
        router = ReadReplicaRouter("primary-db", ["replica-1", "replica-2"], max_lag_ms=5000)
        routed = set()
        for _ in range(4):
            routed.add(router.route_read("user"))
        self.assertEqual(routed, {"replica-1", "replica-2"})


    def test_replica_defaults_to_zero_lag(self):
        router = ReadReplicaRouter("primary-db", ["replica-1"], max_lag_ms=5000)
        self.assertEqual(router.replicas[0].lag_ms, 0)

    def test_round_robin_starts_with_the_first_replica(self):
        router = ReadReplicaRouter("primary-db", ["replica-1", "replica-2"], max_lag_ms=5000)
        self.assertEqual(router.route_read("user"), "replica-1")
        self.assertEqual(router.route_read("user"), "replica-2")
        self.assertEqual(router.route_read("user"), "replica-1")

    def test_real_clock_used_when_no_mock_time_set(self):
        router = ReadReplicaRouter("primary-db", ["replica-1"], max_lag_ms=5000)
        with mock.patch("time.time", return_value=2.5):
            self.assertEqual(router._now(), 2500)

    def test_replica_at_exactly_max_lag_stays_eligible(self):
        router = ReadReplicaRouter("primary-db", ["replica-1"], max_lag_ms=100)
        router.update_replica_lag("replica-1", 100)
        self.assertEqual(router.route_read("user"), "replica-1")
        router.update_replica_lag("replica-1", 101)
        self.assertEqual(router.route_read("user"), "primary-db")

    def test_ryow_skips_a_replica_whose_lag_equals_the_elapsed_time(self):
        router = ReadReplicaRouter("primary-db", ["replica-1"], max_lag_ms=5000)
        router.set_mock_time(1000)
        router.route_write("user")
        router.set_mock_time(1600)  # elapsed = 600
        router.update_replica_lag("replica-1", 600)
        self.assertEqual(router.route_read("user"), "primary-db")
        router.update_replica_lag("replica-1", 599)
        self.assertEqual(router.route_read("user"), "replica-1")


    def test_strategy_names_are_exact(self):
        ReadReplicaRouter("primary-db", ["replica-1"], max_lag_ms=5000, strategy="round_robin")
        ReadReplicaRouter("primary-db", ["replica-1"], max_lag_ms=5000, strategy="least_lag")
        for bad in ("round-robin", "least-lag", "ROUND_ROBIN"):
            with self.assertRaises(ValueError):
                ReadReplicaRouter("primary-db", ["replica-1"], max_lag_ms=5000, strategy=bad)

    def test_mock_time_zero_uses_the_mock_clock(self):
        router = ReadReplicaRouter("primary-db", ["replica-1"], max_lag_ms=5000)
        router.set_mock_time(0)
        router.route_write("user")
        router.set_mock_time(5)  # mock elapsed = 5
        router.update_replica_lag("replica-1", 1)
        self.assertEqual(router.route_read("user"), "replica-1")


if __name__ == '__main__':
    unittest.main()
