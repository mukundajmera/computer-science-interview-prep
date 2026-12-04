"""Tests for the v3-production consistent-hashing load balancer.

Pins deterministic sticky routing, failover past unhealthy servers, minimal
remapping on removal, failure-threshold health gating, and the round-robin
and least-connections algorithms.
"""

import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-production'))

from consistent_hashing_lb import Algorithm, ConsistentHashingLB, HealthCheckConfig


def make_lb(servers=("server-a", "server-b", "server-c")):
    lb = ConsistentHashingLB(virtual_nodes_per_server=100,
                             config=HealthCheckConfig(interval_ms=3600000))
    for address in servers:
        lb.add_server(address)
    return lb


class TestConsistentHashingLBV3(unittest.TestCase):
    def tearDown(self):
        lb = getattr(self, "lb", None)
        if lb is not None:
            lb.shutdown()

    def test_sticky_routing_is_deterministic(self):
        self.lb = make_lb()
        first = self.lb.get_server_for_key("user-123")
        # Hardcoded expectation pins the md5-based hash itself in this
        # config (3 servers x 100 vnodes).
        self.assertEqual(first, "server-b")
        self.assertEqual(self.lb.get_server_for_key("user-123"), "server-b")
        # A freshly built identical balancer agrees (no per-process salt).
        other = make_lb()
        try:
            self.assertEqual(other.get_server_for_key("user-123"), "server-b")
        finally:
            other.shutdown()

    def test_failover_past_unhealthy_server(self):
        self.lb = make_lb()
        # The sticky target for "user-123" is server-b; with it down, routing
        # must fail over to a healthy server and stay consistent.
        self.lb._servers["server-b"].mark_unhealthy()
        rerouted = self.lb.get_server_for_key("user-123")
        self.assertIn(rerouted, ("server-a", "server-c"))
        self.assertEqual(self.lb.get_server_for_key("user-123"), rerouted)
        # All unhealthy: no server at all.
        self.lb._servers["server-a"].mark_unhealthy()
        self.lb._servers["server-c"].mark_unhealthy()
        self.assertIsNone(self.lb.get_server_for_key("user-123"))

    def test_wraparound_routes_to_first_ring_entry(self):
        self.lb = make_lb()
        # "probe-261" hashes to md5 4286765186, past the highest vnode hash
        # (4278111896) in this 3x100 config, so routing wraps to the first
        # ring entry. Pins the idx -> 0 wraparound in get_server_for_key.
        self.assertEqual(self.lb._hash("probe-261"), 4286765186)
        self.assertEqual(self.lb._ring_hashes[-1], 4278111896)
        self.assertEqual(self.lb.get_server_for_key("probe-261"), "server-a")

    def test_empty_ring_and_removal_semantics(self):
        self.lb = ConsistentHashingLB(virtual_nodes_per_server=10,
                                      config=HealthCheckConfig(interval_ms=3600000))
        self.assertIsNone(self.lb.get_server_for_key("k"))
        for address in ("server-a", "server-b", "server-c"):
            self.lb.add_server(address)

        keys = ["key-%d" % i for i in range(100)]
        before = {key: self.lb.get_server_for_key(key) for key in keys}
        victims = [key for key, server in before.items() if server == "server-b"]
        self.assertEqual(len(self.lb._ring_hashes), 30)
        self.lb.remove_server("server-b")
        # Stale ring entries would still route (via failover) to the same
        # answers, so pin the ring contents directly.
        self.assertEqual(len(self.lb._ring_hashes), 20)
        self.assertNotIn("server-b", set(self.lb._ring_servers.values()))
        self.assertNotIn("server-b",
                         {self.lb.get_server_for_key(key) for key in keys})
        # Non-victim keys keep their server (minimal movement).
        for key in keys:
            if key not in victims:
                self.assertEqual(self.lb.get_server_for_key(key), before[key])
        self.assertGreater(len(victims), 0)
        self.assertLess(len(victims), len(keys))

    def test_failure_threshold_marks_unhealthy_and_metrics_count(self):
        self.lb = make_lb()
        self.lb.record_failure("server-a")
        self.lb.record_failure("server-a")
        self.assertTrue(self.lb._servers["server-a"].healthy)
        self.lb.record_failure("server-a")  # third consecutive: threshold 3
        self.assertFalse(self.lb._servers["server-a"].healthy)

        self.lb.record_success("server-b", 12.0)
        metrics = self.lb._metrics
        self.assertEqual(metrics.total_requests, 4)
        self.assertEqual(metrics.failed_requests, 3)
        self.assertEqual(metrics.success_rate(), 25.0)

    def test_round_robin_and_least_connections_algorithms(self):
        self.lb = make_lb()
        self.lb.set_algorithm(Algorithm.ROUND_ROBIN)
        sequence = [self.lb.get_server() for _ in range(4)]
        self.assertEqual(sequence, ["server-a", "server-b", "server-c", "server-a"])

        self.lb.set_algorithm(Algorithm.LEAST_CONNECTIONS)
        self.lb.connection_started("server-a")
        self.assertEqual(self.lb.get_server(), "server-b")
        self.lb.connection_started("server-b")
        self.assertEqual(self.lb.get_server(), "server-c")
        self.lb.connection_ended("server-a")
        self.assertEqual(self.lb.get_server(), "server-a")


if __name__ == "__main__":
    unittest.main()
