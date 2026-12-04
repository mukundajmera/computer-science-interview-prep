"""
Tests for the v2 ConnectionRegistry: topic subscriptions for active
connections (subscribe, unsubscribe, lookup, isolation).
"""

import importlib.util
import os
import unittest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, '..', 'v2-realistic', 'connection_registry.py')
_spec = importlib.util.spec_from_file_location('connection_registry_v2', _PATH)
connection_registry_v2 = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(connection_registry_v2)

ConnectionRegistry = connection_registry_v2.ConnectionRegistry


class TestConnectionRegistryV2(unittest.TestCase):

    def test_subscribers_are_returned_sorted_for_their_topic(self):
        registry = ConnectionRegistry()
        # Insertion order differs from sorted order, and these ids iterate
        # out of sorted order as a set, so only a real sort passes.
        registry.subscribe("news", "conn-c")
        registry.subscribe("news", "conn-a")
        registry.subscribe("news", "conn-b")
        registry.subscribe("sports", "conn-c")
        # Pinned as current behavior: the python registry returns a sorted
        # list (java returns insertion order).
        self.assertEqual(registry.connections_for_topic("news"), ["conn-a", "conn-b", "conn-c"])
        self.assertEqual(registry.connections_for_topic("sports"), ["conn-c"])

    def test_subscribing_twice_keeps_one_entry(self):
        registry = ConnectionRegistry()
        registry.subscribe("news", "conn-a")
        registry.subscribe("news", "conn-a")
        self.assertEqual(registry.connections_for_topic("news"), ["conn-a"])

    def test_unsubscribe_removes_only_that_connection_and_topic(self):
        registry = ConnectionRegistry()
        registry.subscribe("news", "conn-a")
        registry.subscribe("news", "conn-b")
        registry.subscribe("sports", "conn-a")
        registry.unsubscribe("news", "conn-a")
        self.assertEqual(registry.connections_for_topic("news"), ["conn-b"])
        self.assertEqual(registry.connections_for_topic("sports"), ["conn-a"])

    def test_unknown_topic_and_unknown_connection_are_harmless(self):
        registry = ConnectionRegistry()
        self.assertEqual(registry.connections_for_topic("nothing"), [])
        registry.unsubscribe("nothing", "conn-a")  # no error
        registry.subscribe("news", "conn-a")
        registry.unsubscribe("news", "ghost")  # no error, no change
        self.assertEqual(registry.connections_for_topic("news"), ["conn-a"])
        # A lookup of an unknown topic does not create it.
        self.assertEqual(registry.connections_for_topic("nothing"), [])

    def test_returned_list_is_a_snapshot(self):
        registry = ConnectionRegistry()
        registry.subscribe("news", "conn-a")
        snapshot = registry.connections_for_topic("news")
        registry.subscribe("news", "conn-b")
        self.assertEqual(snapshot, ["conn-a"])
        snapshot.append("intruder")
        self.assertEqual(registry.connections_for_topic("news"), ["conn-a", "conn-b"])


if __name__ == '__main__':
    unittest.main()
