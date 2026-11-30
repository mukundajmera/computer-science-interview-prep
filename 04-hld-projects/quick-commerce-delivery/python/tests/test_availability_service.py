import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v1-basic')))

from availability_service import (  # noqa: E402
    AvailabilityService, InMemoryCenterResolver, InMemoryInventoryRepository,
    InMemoryOrderRepository, OrderLine, RiderAssignmentService,
    distance_km, eta_minutes,
)


def centers_with_two_stores():
    centers = InMemoryCenterResolver()
    centers.add_center("near", 12.9716, 77.5946)  # Bengaluru center
    centers.add_center("far", 13.0827, 80.2707)   # Chennai
    return centers


class AvailabilityServiceTest(unittest.TestCase):
    """Tests the REAL v1 core in python/v1-basic (no local fakes)."""

    def test_resolve_nearest_first(self):
        centers = centers_with_two_stores()
        self.assertEqual(centers.resolve(12.97, 77.59, 10), ["near", "far"])
        self.assertEqual(centers.resolve(13.08, 80.27, 10), ["far", "near"])
        self.assertEqual(centers.resolve(12.97, 77.59, 1), ["near"])

    def test_lookup_reports_stock_and_eta(self):
        centers = centers_with_two_stores()
        inventory = InMemoryInventoryRepository(centers)
        inventory.set_stock("near", "milk-1l", 7)
        svc = AvailabilityService(centers, inventory, InMemoryOrderRepository())
        items = svc.lookup(12.97, 77.59, "milk", 1, 10)
        self.assertEqual(len(items), 1)
        self.assertEqual(items[0].item_id, "milk-1l")
        self.assertEqual(items[0].center_id, "near")
        self.assertEqual(items[0].available_qty, 7)
        self.assertGreaterEqual(items[0].eta_minutes, 1)

    def test_reserve_is_atomic_all_or_nothing(self):
        centers = centers_with_two_stores()
        inventory = InMemoryInventoryRepository(centers)
        inventory.set_stock("near", "milk-1l", 2)
        inventory.set_stock("near", "bread", 1)
        too_much = [OrderLine("milk-1l", 2), OrderLine("bread", 5)]
        self.assertFalse(inventory.reserve("near", too_much))
        self.assertEqual(inventory.available("near", "milk-1l"), 2)
        self.assertEqual(inventory.available("near", "bread"), 1)
        self.assertTrue(inventory.reserve("near", [OrderLine("milk-1l", 2)]))
        self.assertEqual(inventory.available("near", "milk-1l"), 0)

    def test_place_order_reserves_and_is_idempotent(self):
        centers = centers_with_two_stores()
        inventory = InMemoryInventoryRepository(centers)
        inventory.set_stock("near", "milk-1l", 3)
        svc = AvailabilityService(centers, inventory, InMemoryOrderRepository())
        lines = [OrderLine("milk-1l", 2)]
        order_id = svc.place_order("user1", 12.97, 77.59, lines, "key-1")
        self.assertEqual(inventory.available("near", "milk-1l"), 1)
        self.assertEqual(svc.place_order("user1", 12.97, 77.59, lines, "key-1"), order_id)
        self.assertEqual(inventory.available("near", "milk-1l"), 1)  # not reserved twice

    def test_place_order_falls_back_then_fails(self):
        centers = centers_with_two_stores()
        inventory = InMemoryInventoryRepository(centers)
        orders = InMemoryOrderRepository()
        inventory.set_stock("far", "milk-1l", 5)  # only the far store has it
        svc = AvailabilityService(centers, inventory, orders)
        order_id = svc.place_order("user1", 12.97, 77.59, [OrderLine("milk-1l", 1)], "key-far")
        self.assertEqual(orders.get(order_id).center_id, "far")
        with self.assertRaises(RuntimeError):
            svc.place_order("user2", 12.97, 77.59, [OrderLine("milk-1l", 99)], "key-x")

    def test_rider_batching_capacity_and_busy_state(self):
        centers = centers_with_two_stores()
        inventory = InMemoryInventoryRepository(centers)
        orders = InMemoryOrderRepository()
        inventory.set_stock("near", "milk-1l", 100)
        svc = AvailabilityService(centers, inventory, orders)
        for i in range(4):
            svc.place_order(f"user{i}", 12.97, 77.59, [OrderLine("milk-1l", 1)], f"key-{i}")
        riders = RiderAssignmentService(orders)
        riders.add_rider("r1", "near", 3)
        riders.add_rider("r2", "near", 2)
        first = riders.assign_batches("near")
        self.assertEqual(len(first), 2)
        self.assertEqual(len(first[0].order_ids), 3)  # r1 at capacity
        self.assertEqual(len(first[1].order_ids), 1)  # r2 gets the leftover
        self.assertEqual(riders.assign_batches("near"), [])  # both busy now
        self.assertTrue(riders.complete_batch(first[0].batch_id))
        self.assertFalse(riders.complete_batch(first[0].batch_id))
        self.assertFalse(riders.get_rider("r1").busy)

    def test_haversine_and_eta(self):
        d = distance_km(12.9716, 77.5946, 13.0827, 80.2707)
        self.assertTrue(250 < d < 350, f"Bengaluru-Chennai should be ~290 km, got {d}")
        self.assertEqual(eta_minutes(0.0), 1)
        self.assertEqual(eta_minutes(5.0), 10)  # 5km at 30km/h = 10 min


if __name__ == "__main__":
    unittest.main()
