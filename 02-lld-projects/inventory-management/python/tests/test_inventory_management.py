"""Tests for Inventory Management versions."""

import importlib
import os
import sys
import unittest


def load_version(version_folder: str):
    base = os.path.dirname(__file__)
    version_path = os.path.join(base, "..", version_folder)
    if version_path in sys.path:
        sys.path.remove(version_path)
    sys.path.insert(0, version_path)
    if "inventory" in sys.modules:
        del sys.modules["inventory"]
    return importlib.import_module("inventory")


class RecordingListener:
    def __init__(self):
        self.events = []

    def on_low_stock(self, warehouse_id: str, product_id: str, current_qty: int) -> None:
        self.events.append((warehouse_id, product_id, current_qty))


class TestV1Basic(unittest.TestCase):
    def test_core_operations(self):
        inv = load_version("v1-basic")
        manager = inv.InventoryManager()
        manager.add_warehouse("W1")
        manager.add_warehouse("W2")

        manager.add_stock("W1", "P1", 10)
        self.assertTrue(manager.remove_stock("W1", "P1", 4))
        self.assertTrue(manager.transfer_stock("W1", "W2", "P1", 3))

        self.assertEqual(manager.check_availability("P1", 3), ["W1", "W2"])
        self.assertFalse(manager.remove_stock("W1", "P1", 10))

    def test_alerts(self):
        inv = load_version("v1-basic")
        manager = inv.InventoryManager()
        manager.add_warehouse("W1")
        manager.add_stock("W1", "P2", 5)

        listener = RecordingListener()
        manager.register_low_stock_alert("W1", "P2", 4, listener)
        manager.remove_stock("W1", "P2", 2)

        self.assertEqual(len(listener.events), 1)
        self.assertEqual(listener.events[0], ("W1", "P2", 3))


if __name__ == "__main__":
    unittest.main()
