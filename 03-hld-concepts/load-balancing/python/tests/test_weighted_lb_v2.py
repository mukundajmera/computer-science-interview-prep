"""Tests for the v2-realistic weighted round-robin load balancer.

Pins the weight-expanded rotation order, health-gating of the rotation, and
the consecutive-failure/success thresholds, driving the health check
synchronously instead of waiting for the background loop.
"""

import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-realistic'))

from weighted_lb import HealthCheckConfig, Server, WeightedLoadBalancer


def make_lb(checker=lambda addr: True, unhealthy_threshold=2, healthy_threshold=2):
    servers = [Server("a", 2), Server("b", 1)]
    config = HealthCheckConfig(
        interval_seconds=10000,  # background loop effectively disabled
        unhealthy_threshold=unhealthy_threshold,
        healthy_threshold=healthy_threshold,
        checker=checker,
    )
    return WeightedLoadBalancer(servers, config)


class TestWeightedLoadBalancerV2(unittest.TestCase):
    def tearDown(self):
        lb = getattr(self, "lb", None)
        if lb is not None:
            lb.shutdown()

    def test_weight_expanded_rotation_order(self):
        self.lb = make_lb()
        # Weight 2 expands "a" to two slots: the cycle is a, a, b.
        sequence = [self.lb.get_next_server() for _ in range(7)]
        self.assertEqual(sequence, ["a", "a", "b", "a", "a", "b", "a"])
        self.assertEqual(self.lb.get_request_distribution(), {"a": 5, "b": 2})

    def test_no_healthy_servers_returns_none(self):
        self.lb = make_lb()
        self.lb.mark_server_unhealthy("a")
        self.lb.mark_server_unhealthy("b")
        self.assertIsNone(self.lb.get_next_server())
        self.assertEqual(self.lb.get_healthy_server_count(), 0)

    def test_manual_unhealthy_mark_removes_server_from_rotation(self):
        self.lb = make_lb()
        self.lb.mark_server_unhealthy("b")
        sequence = [self.lb.get_next_server() for _ in range(3)]
        self.assertEqual(sequence, ["a", "a", "a"])
        self.assertEqual(self.lb.get_healthy_server_count(), 1)

    def test_health_thresholds_gate_removal_and_recovery(self):
        state = {"up": True}
        self.lb = make_lb(checker=lambda addr: state["up"], unhealthy_threshold=2,
                          healthy_threshold=2)
        # One failed round: below threshold, still in rotation.
        state["up"] = False
        self.lb._perform_health_checks()
        self.assertEqual(self.lb.get_healthy_server_count(), 2)
        # Second consecutive failure: both servers drop out.
        self.lb._perform_health_checks()
        self.assertEqual(self.lb.get_healthy_server_count(), 0)
        self.assertIsNone(self.lb.get_next_server())
        # One success: not enough to recover.
        state["up"] = True
        self.lb._perform_health_checks()
        self.assertEqual(self.lb.get_healthy_server_count(), 0)
        # Second consecutive success: recovery.
        self.lb._perform_health_checks()
        self.assertEqual(self.lb.get_healthy_server_count(), 2)
        self.assertEqual(self.lb.get_next_server(), "a")

    def test_recovery_requires_consecutive_successes(self):
        # healthy_threshold=2: an interleaved up/down/up sequence must NOT
        # recover, because each failure resets the success streak.
        state = {"up": False}
        self.lb = make_lb(checker=lambda addr: state["up"], unhealthy_threshold=2,
                          healthy_threshold=2)
        self.lb._perform_health_checks()
        self.lb._perform_health_checks()  # both servers unhealthy
        self.assertEqual(self.lb.get_healthy_server_count(), 0)
        for _ in range(2):  # up, down, then up, down again
            state["up"] = True
            self.lb._perform_health_checks()
            state["up"] = False
            self.lb._perform_health_checks()
            self.assertEqual(self.lb.get_healthy_server_count(), 0)
        # Two truly consecutive successes do recover.
        state["up"] = True
        self.lb._perform_health_checks()
        self.lb._perform_health_checks()
        self.assertEqual(self.lb.get_healthy_server_count(), 2)

    def test_checker_exception_counts_as_failure(self):
        def boom(addr):
            raise RuntimeError("check failed")

        self.lb = make_lb(checker=boom, unhealthy_threshold=1)
        self.lb._perform_health_checks()
        self.assertEqual(self.lb.get_healthy_server_count(), 0)


if __name__ == "__main__":
    unittest.main()
