"""Tests for the v2-realistic contention policy coordinator.

Pins the per-resource policy switch: the default policy for an unset
resource, the serial-queue path, and the current fall-through behaviour of
the non-queue policies.
"""

import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-realistic'))

from contention_policy_coordinator import ContentionPolicy, ContentionPolicyCoordinator


class TestContentionPolicyCoordinatorV2(unittest.TestCase):
    def test_unset_policy_defaults_to_direct_execution(self):
        coord = ContentionPolicyCoordinator()
        calls = []

        result = coord.execute("never-configured", lambda: calls.append(1) or "ran")

        self.assertEqual(result, "ran")
        self.assertEqual(calls, [1])
        # The default path must not create a serial queue for the resource.
        self.assertNotIn("never-configured", coord._queue_by_resource)

    def test_serial_queue_returns_result_and_drains(self):
        coord = ContentionPolicyCoordinator()
        coord.set_policy("res", ContentionPolicy.SERIAL_QUEUE)

        first = coord.execute("res", lambda: "one")
        second = coord.execute("res", lambda: "two")

        self.assertEqual(first, "one")
        self.assertEqual(second, "two")
        # The serial path must actually create the queue (a direct-execution
        # fall-through would not), and each execute drains it.
        self.assertIn("res", coord._queue_by_resource)
        self.assertEqual(len(coord._queue_by_resource["res"]), 0)

    def test_non_queue_policies_execute_directly(self):
        # Pinned as current behavior: PESSIMISTIC and DISTRIBUTED_LOCK fall
        # through to the same direct execution as OPTIMISTIC and create no queue.
        coord = ContentionPolicyCoordinator()
        for policy in (ContentionPolicy.OPTIMISTIC, ContentionPolicy.PESSIMISTIC,
                       ContentionPolicy.DISTRIBUTED_LOCK):
            coord.set_policy(policy.value, policy)
            self.assertEqual(coord.execute(policy.value, lambda: policy.value), policy.value)
            self.assertNotIn(policy.value, coord._queue_by_resource)

    def test_serial_queue_action_error_propagates_and_queue_drains(self):
        coord = ContentionPolicyCoordinator()
        coord.set_policy("res", ContentionPolicy.SERIAL_QUEUE)

        def boom():
            raise ValueError("action failed")

        with self.assertRaises(ValueError):
            coord.execute("res", boom)
        # The action was popped before it ran, so the failure leaves the
        # queue empty (use .get: indexing the defaultdict would create it).
        self.assertEqual(len(coord._queue_by_resource.get("res", ())), 0)
        # The resource still works after the failure.
        self.assertEqual(coord.execute("res", lambda: "recovered"), "recovered")


if __name__ == "__main__":
    unittest.main()
