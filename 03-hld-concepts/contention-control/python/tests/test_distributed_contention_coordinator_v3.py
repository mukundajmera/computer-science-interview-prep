"""Tests for the v3-production distributed contention coordinator.

Pins execute-once idempotency, including the current behaviour when the
action result is None: a stored None is indistinguishable from a missing
entry, so the action runs again on the next call.
"""

import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-production'))

from distributed_contention_coordinator import DistributedContentionCoordinator, IdempotencyStore


class TestDistributedContentionCoordinatorV3(unittest.TestCase):
    def test_execute_once_runs_action_and_stores_result(self):
        coord = DistributedContentionCoordinator()
        store = IdempotencyStore()

        result = coord.execute_once("op-1", lambda: "done", store)

        self.assertEqual(result, "done")
        self.assertEqual(store.get("op-1"), "done")

    def test_second_call_returns_stored_result_without_rerunning(self):
        coord = DistributedContentionCoordinator()
        store = IdempotencyStore()
        calls = []

        def action():
            calls.append(1)
            return "first"

        self.assertEqual(coord.execute_once("op-2", action, store), "first")
        self.assertEqual(coord.execute_once("op-2", action, store), "first")
        self.assertEqual(len(calls), 1)

    def test_put_if_absent_reports_duplicates(self):
        store = IdempotencyStore()
        self.assertTrue(store.put_if_absent("k", "v1"))
        self.assertFalse(store.put_if_absent("k", "v2"))
        self.assertEqual(store.get("k"), "v1")
        self.assertIsNone(store.get("missing"))

    def test_none_result_is_stored_but_reruns_on_next_call(self):
        # Current behaviour: get() returns None for both "missing" and
        # "stored None", so an action returning None is executed again on the
        # next call with the same key. Pinned as-is; see findings log.
        coord = DistributedContentionCoordinator()
        store = IdempotencyStore()
        calls = []

        def action():
            calls.append(1)
            return None

        self.assertIsNone(coord.execute_once("op-3", action, store))
        self.assertIsNone(coord.execute_once("op-3", action, store))
        self.assertEqual(len(calls), 2)


if __name__ == "__main__":
    unittest.main()
