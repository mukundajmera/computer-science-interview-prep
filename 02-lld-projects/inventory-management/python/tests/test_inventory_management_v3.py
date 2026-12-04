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


class InventoryV3Test(unittest.TestCase):
    """v3-optimized: per-warehouse RLocks, ordered lock acquisition for transfers; no reservations."""

    @classmethod
    def setUpClass(cls):
        cls.mod = load_track("v3-optimized", "inventory_v3")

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

    def test_concurrent_removals_never_oversell(self):
        manager = self._manager("W1")
        manager.add_stock("W1", "P", 100)
        start = threading.Barrier(20)
        wins: List[bool] = []

        def worker():
            start.wait(2)
            wins.append(manager.remove_stock("W1", "P", 10))

        threads = [threading.Thread(target=worker) for _ in range(20)]
        for t in threads:
            t.start()
        for t in threads:
            t.join(5)
        self.assertEqual(wins.count(True), 10)
        self.assertEqual(wins.count(False), 10)
        self.assertEqual(manager.check_availability("P", 1), [])

    def test_opposite_transfers_do_not_deadlock_and_conserve_stock(self):
        manager = self._manager("A", "B")
        manager.add_stock("A", "P", 500)
        manager.add_stock("B", "P", 500)

        def shuttle(src, dst):
            for _ in range(200):
                manager.transfer_stock(src, dst, "P", 1)

        threads = [threading.Thread(target=shuttle, args=("A", "B")), threading.Thread(target=shuttle, args=("B", "A"))]
        for t in threads:
            t.start()
        for t in threads:
            t.join(10)
        self.assertFalse(any(t.is_alive() for t in threads))
        total = sum(manager._warehouses[w].get_stock("P") for w in ("A", "B"))
        self.assertEqual(total, 1000)

    def test_transfer_moves_stock_atomically_and_fails_cleanly_when_short(self):
        manager = self._manager("A", "B")
        manager.add_stock("A", "P", 9)
        self.assertTrue(manager.transfer_stock("A", "B", "P", 4))
        self.assertEqual(manager.check_availability("P", 5), ["A"])
        self.assertEqual(manager.check_availability("P", 4), ["A", "B"])
        self.assertFalse(manager.transfer_stock("A", "B", "P", 6))
        self.assertEqual(manager.check_availability("P", 5), ["A"])
        with self.assertRaises(ValueError):
            manager.transfer_stock("A", "nope", "P", 1)
        self.assertEqual(manager.check_availability("P", 5), ["A"])  # nothing removed before the error

    def test_transfer_fires_alerts_on_both_sides(self):
        manager = self._manager("A", "B")
        manager.add_stock("A", "P", 5)
        src, dst = Recorder(), Recorder()
        manager.register_low_stock_alert("A", "P", 4, src)
        manager.register_low_stock_alert("B", "P", 3, dst)
        self.assertEqual(dst.events, [("B", "P", 0)])  # registered on empty stock
        manager.transfer_stock("A", "B", "P", 2)  # A: 5 -> 3 (below 4); B: 0 -> 2 (still below 3)
        self.assertEqual(src.events, [("A", "P", 3)])
        self.assertEqual(dst.events, [("B", "P", 0), ("B", "P", 2)])

    def test_check_availability_validates_and_keeps_warehouse_order(self):
        manager = self._manager("Z", "A")
        manager.add_stock("Z", "P", 1)
        manager.add_stock("A", "P", 1)
        self.assertEqual(manager.check_availability("P", 1), ["Z", "A"])
        with self.assertRaises(ValueError):
            manager.check_availability("P", 0)

    def test_listener_can_call_back_into_the_manager_without_deadlock(self):
        manager = self._manager("W1")
        manager.add_stock("W1", "P", 5)
        seen = []

        class Reentrant:
            def on_low_stock(self_inner, warehouse_id, product_id, current_qty):
                seen.append(manager.check_availability(product_id, 1))

        manager.register_low_stock_alert("W1", "P", 4, Reentrant())
        done = threading.Thread(target=manager.remove_stock, args=("W1", "P", 2))
        done.start()
        done.join(3)
        self.assertFalse(done.is_alive())
        self.assertEqual(seen, [["W1"]])

    def test_v3_has_no_reservations_and_accepts_a_negative_threshold(self):
        # Pinned as current behavior: the Python v3 manager has no reserve_stock family
        # (v2 does), and, like v2, no negative-threshold check (v1 raises ValueError).
        manager = self._manager("W1")
        self.assertFalse(hasattr(manager, "reserve_stock"))
        self.assertFalse(hasattr(manager, "availability_snapshot"))
        manager.register_low_stock_alert("W1", "P", -1, Recorder())


if __name__ == "__main__":
    unittest.main()
