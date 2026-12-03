"""
Tests for the v2-extended track of restaurant-management (Python).

Pinned as current behavior: v2-extended is a byte-identical copy of
v1-basic (verified with diff -rq; the task file lists it as a known copy).
Reservations, waitlist and the kitchen display only arrive in v3. These
tests load the v2 folder with a purge loader, pin the v1-identical
behavior and pin the absence of the v3-only surface. When v2 gains its own
features these tests should be replaced with real v2 tests.
"""
import importlib
import os
import sys
import unittest

V2_PATH = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-extended'))


def load_v2():
    while V2_PATH in sys.path:
        sys.path.remove(V2_PATH)
    sys.path.insert(0, V2_PATH)
    sys.modules.pop('restaurant', None)
    return importlib.import_module('restaurant')


class TestV2CopyOfV1(unittest.TestCase):
    def setUp(self):
        self.mod = load_v2()

    def test_core_flow_matches_v1(self):
        service = self.mod.RestaurantService()
        service.add_table("T1", 2)
        service.add_menu_item("M1", "Main", 25.0, self.mod.MenuCategory.MAIN_COURSE)

        # Ordering before seating is rejected, like v1.
        self.assertIsNone(service.create_order("T1"))

        self.assertTrue(service.seat_party("T1", 2))
        order = service.create_order("T1")
        self.assertEqual(order.id, "ORD-1")
        self.assertTrue(service.add_item_to_order(order.id, "M1", 2, None))
        self.assertAlmostEqual(order.get_total(), 50.0)

        bill = service.generate_bill(order.id, 0.10)
        self.assertAlmostEqual(bill.get_total(), 55.0)
        self.assertTrue(service.pay_bill(bill.id, 10.0))
        self.assertEqual(order.status, self.mod.OrderStatus.COMPLETED)
        self.assertEqual(service.get_table("T1").status, self.mod.TableStatus.AVAILABLE)

    def test_v2_has_no_v3_surface(self):
        # Pinned as current behavior: the v3-only classes and service
        # methods do not exist in v2.
        self.assertFalse(hasattr(self.mod, 'WaitlistEntry'))
        self.assertFalse(hasattr(self.mod, 'Reservation'))
        self.assertFalse(hasattr(self.mod, 'KitchenDisplay'))

        service = self.mod.RestaurantService()
        self.assertFalse(hasattr(service, 'make_reservation'))
        self.assertFalse(hasattr(service, 'add_to_waitlist'))
        self.assertFalse(hasattr(service, 'submit_order_to_kitchen'))

    def test_v2_table_has_no_reserve_or_release(self):
        # Pinned as current behavior: Table.try_reserve, try_seat and
        # release are v3 additions.
        table = self.mod.Table("T1", 4)
        self.assertFalse(hasattr(table, 'try_reserve'))
        self.assertFalse(hasattr(table, 'try_seat'))
        self.assertFalse(hasattr(table, 'release'))

    def test_v2_bill_has_no_split(self):
        # Pinned as current behavior: Bill.split_evenly is a v3 addition.
        service = self.mod.RestaurantService()
        service.add_table("T1", 2)
        service.add_menu_item("M1", "Main", 25.0, self.mod.MenuCategory.MAIN_COURSE)
        service.seat_party("T1", 2)
        order = service.create_order("T1")
        service.add_item_to_order(order.id, "M1", 1, None)
        bill = service.generate_bill(order.id, 0.10)
        self.assertFalse(hasattr(bill, 'split_evenly'))


if __name__ == '__main__':
    unittest.main()
