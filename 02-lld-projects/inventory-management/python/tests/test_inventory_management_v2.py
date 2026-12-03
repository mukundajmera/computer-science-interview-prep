import importlib.util
import os
import sys
import threading
import unittest
from typing import List, Tuple

HERE = os.path.dirname(os.path.abspath(__file__))


def load_track(folder: str, name: str):
    """Load one version folder under a unique module name so v1 is never tested by mistake."""
    path = os.path.join(HERE, "..", folder, "inventory.py")
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module  # dataclasses look the module up here
    spec.loader.exec_module(module)
    return module


class Recorder:
    def __init__(self) -> None:
        self.events: List[Tuple[str, str, int]] = []

    def on_low_stock(self, warehouse_id: str, product_id: str, current_qty: int) -> None:
        self.events.append((warehouse_id, product_id, current_qty))


class InventoryV2Test(unittest.TestCase):
    """v2-extended: adds stock reservations (reserve / release / commit) and availability_snapshot."""

    @classmethod
    def setUpClass(cls):
        cls.mod = load_track("v2-extended", "inventory_v2")

    def _manager(self, *warehouses):
        manager = self.mod.InventoryManager()
        for w in warehouses:
            manager.add_warehouse(w)
        return manager

    def test_low_stock_alert_fires_only_strictly_below_the_threshold(self):
        manager = self._manager("W1")
        manager.add_stock("W1", "P", 10)
        rec = Recorder()
        manager.register_low_stock_alert("W1", "P", 5, rec)
        self.assertEqual(rec.events, [])  # 10 is not below 5
        manager.remove_stock("W1", "P", 5)  # exactly 5: not below
        self.assertEqual(rec.events, [])
        manager.remove_stock("W1", "P", 1)
        self.assertEqual(rec.events, [("W1", "P", 4)])

    def test_registering_an_alert_on_already_low_stock_fires_at_once(self):
        manager = self._manager("W1")
        manager.add_stock("W1", "P", 2)
        rec = Recorder()
        manager.register_low_stock_alert("W1", "P", 5, rec)
        self.assertEqual(rec.events, [("W1", "P", 2)])

    def test_failed_removal_changes_nothing_and_does_not_alert(self):
        manager = self._manager("W1")
        manager.add_stock("W1", "P", 3)
        rec = Recorder()
        manager.register_low_stock_alert("W1", "P", 2, rec)
        self.assertFalse(manager.remove_stock("W1", "P", 4))
        self.assertEqual(manager.check_availability("P", 3), ["W1"])
        self.assertEqual(rec.events, [])

    def test_unknown_warehouse_and_non_positive_quantity_raise_value_error(self):
        manager = self._manager("W1")
        with self.assertRaises(ValueError):
            manager.add_stock("nope", "P", 1)
        with self.assertRaises(ValueError):
            manager.add_stock("W1", "P", 0)
        with self.assertRaises(ValueError):
            manager.remove_stock("W1", "P", -1)
        with self.assertRaises(ValueError):
            manager.transfer_stock("W1", "W1", "P", 0)

    def test_reserve_takes_stock_and_numbers_reservations_in_order(self):
        manager = self._manager("W1", "W2")
        manager.add_stock("W1", "P", 10)
        r1 = manager.reserve_stock("W1", "P", 4)
        r2 = manager.reserve_stock("W1", "P", 3)
        self.assertEqual((r1.reservation_id, r2.reservation_id), ("R-1", "R-2"))
        self.assertEqual((r1.warehouse_id, r1.product_id, r1.quantity, r1.active), ("W1", "P", 4, True))
        self.assertEqual(manager.availability_snapshot("P"), {"W1": 3, "W2": 0})

    def test_reserve_more_than_available_returns_none_and_burns_no_id(self):
        manager = self._manager("W1")
        manager.add_stock("W1", "P", 2)
        self.assertIsNone(manager.reserve_stock("W1", "P", 3))
        self.assertEqual(manager.availability_snapshot("P"), {"W1": 2})
        self.assertEqual(manager.reserve_stock("W1", "P", 2).reservation_id, "R-1")

    def test_release_returns_the_stock_once_only(self):
        manager = self._manager("W1")
        manager.add_stock("W1", "P", 5)
        res = manager.reserve_stock("W1", "P", 5)
        self.assertTrue(manager.release_reservation(res.reservation_id))
        self.assertFalse(res.active)
        self.assertEqual(manager.availability_snapshot("P"), {"W1": 5})
        self.assertFalse(manager.release_reservation(res.reservation_id))
        self.assertEqual(manager.availability_snapshot("P"), {"W1": 5})
        self.assertFalse(manager.release_reservation("R-99"))

    def test_commit_keeps_the_stock_removed_and_blocks_a_later_release(self):
        manager = self._manager("W1")
        manager.add_stock("W1", "P", 5)
        res = manager.reserve_stock("W1", "P", 2)
        self.assertTrue(manager.commit_reservation(res.reservation_id))
        self.assertFalse(res.active)
        self.assertFalse(manager.commit_reservation(res.reservation_id))
        self.assertFalse(manager.release_reservation(res.reservation_id))
        self.assertEqual(manager.availability_snapshot("P"), {"W1": 3})
        self.assertFalse(manager.commit_reservation("R-99"))

    def test_reserve_and_release_fire_low_stock_alerts(self):
        manager = self._manager("W1")
        manager.add_stock("W1", "P", 6)
        rec = Recorder()
        manager.register_low_stock_alert("W1", "P", 4, rec)
        res = manager.reserve_stock("W1", "P", 3)  # 6 -> 3, below 4
        self.assertEqual(rec.events, [("W1", "P", 3)])
        manager.release_reservation(res.reservation_id)  # back to 6, no alert
        self.assertEqual(rec.events, [("W1", "P", 3)])

    def test_reserve_rejects_unknown_warehouse_and_non_positive_quantity(self):
        manager = self._manager("W1")
        with self.assertRaises(ValueError):
            manager.reserve_stock("nope", "P", 1)
        with self.assertRaises(ValueError):
            manager.reserve_stock("W1", "P", 0)

    def test_v2_drops_two_v1_input_checks(self):
        # Pinned as current behavior: v1 raises ValueError for both; v2 accepts them and v3 only restores the first.
        manager = self._manager("W1", "W2")
        manager.add_stock("W1", "P", 1)
        self.assertEqual(manager.check_availability("P", 0), ["W1", "W2"])
        manager.register_low_stock_alert("W1", "P", -1, Recorder())

    def test_snapshot_lists_every_warehouse_including_zero_stock(self):
        manager = self._manager("A", "B")
        manager.add_stock("B", "P", 2)
        self.assertEqual(manager.availability_snapshot("P"), {"A": 0, "B": 2})
        self.assertEqual(manager.availability_snapshot("other"), {"A": 0, "B": 0})

    def test_transfer_moves_stock_and_fails_cleanly_when_short(self):
        manager = self._manager("A", "B")
        manager.add_stock("A", "P", 5)
        self.assertTrue(manager.transfer_stock("A", "B", "P", 5))
        self.assertEqual(manager.availability_snapshot("P"), {"A": 0, "B": 5})
        self.assertFalse(manager.transfer_stock("A", "B", "P", 1))
        self.assertEqual(manager.availability_snapshot("P"), {"A": 0, "B": 5})


if __name__ == "__main__":
    unittest.main()
