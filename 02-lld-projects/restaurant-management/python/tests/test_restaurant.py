"""
Tests for the v1-basic track of restaurant-management (Python).

v1 covers the core flow: tables, menu, orders and bills. Reservations,
waitlist and the kitchen display are v3 additions and are not here.

The unmarked file in this folder used to be a v3 test file (it loaded
v3-optimized and tested WaitlistEntry); it moved to test_restaurant_v3.py
per the marker-name rule, and this file is the v1-only replacement. Every
class reloads the v1 modules with a purge loader so the version under test
is always v1-basic.
"""
import importlib
import os
import sys
import unittest

V1_PATH = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v1-basic'))


def load_v1():
    while V1_PATH in sys.path:
        sys.path.remove(V1_PATH)
    sys.path.insert(0, V1_PATH)
    sys.modules.pop('restaurant', None)
    return importlib.import_module('restaurant')


class V1TestCase(unittest.TestCase):
    def setUp(self):
        self.mod = load_v1()
        self.service = self.mod.RestaurantService()
        self.service.add_table("T1", 2)
        self.service.add_table("T2", 4)
        self.service.add_menu_item("A1", "Appetizer", 10.0, self.mod.MenuCategory.APPETIZER)
        self.service.add_menu_item("M1", "Main", 25.0, self.mod.MenuCategory.MAIN_COURSE)


class TestV1Tables(V1TestCase):
    def test_seat_party_marks_table_occupied(self):
        self.assertTrue(self.service.seat_party("T2", 4))
        self.assertEqual(self.service.get_table("T2").status,
                         self.mod.TableStatus.OCCUPIED)
        # Already occupied: cannot seat again.
        self.assertFalse(self.service.seat_party("T2", 2))

    def test_seat_party_rejects_oversized_and_unknown(self):
        self.assertFalse(self.service.seat_party("T1", 5))  # capacity 2
        self.assertFalse(self.service.seat_party("NOPE", 1))

    def test_available_tables_shrink_after_seating(self):
        self.assertEqual(len(self.service.get_available_tables(2)), 2)
        self.service.seat_party("T1", 2)
        available = self.service.get_available_tables(2)
        self.assertEqual([t.id for t in available], ["T2"])

    def test_v1_cannot_seat_a_reserved_table(self):
        # Pinned as current behavior, contrast with v3 only (Python v2 is a
        # copy of v1): v1 can_accommodate requires AVAILABLE, so a RESERVED
        # table cannot be seated directly.
        table = self.service.get_table("T1")
        table.status = self.mod.TableStatus.RESERVED
        self.assertFalse(self.service.seat_party("T1", 2))


class TestV1Menu(V1TestCase):
    def test_menu_by_category_skips_unavailable(self):
        self.assertEqual(len(self.service.get_menu_by_category(
            self.mod.MenuCategory.MAIN_COURSE)), 1)
        self.service.get_menu_item("M1").available = False
        self.assertEqual(len(self.service.get_menu_by_category(
            self.mod.MenuCategory.MAIN_COURSE)), 0)


class TestV1Orders(V1TestCase):
    def test_create_order_requires_an_occupied_table(self):
        # Edge case: ordering before seating is rejected.
        self.assertIsNone(self.service.create_order("T1"))
        self.assertIsNone(self.service.create_order("NOPE"))

        self.service.seat_party("T1", 2)
        order = self.service.create_order("T1")
        self.assertIsNotNone(order)
        self.assertEqual(order.id, "ORD-1")
        self.assertEqual(order.status, self.mod.OrderStatus.PLACED)
        self.assertIs(self.service.get_table("T1").current_order, order)

    def test_add_items_and_total(self):
        self.service.seat_party("T1", 2)
        order = self.service.create_order("T1")

        self.assertTrue(self.service.add_item_to_order(order.id, "A1", 2, None))
        self.assertTrue(self.service.add_item_to_order(order.id, "M1", 2, "no salt"))
        # 2 * 10 + 2 * 25 = 70
        self.assertAlmostEqual(order.get_total(), 70.0)
        self.assertEqual(len(order.items), 2)

    def test_add_item_rejects_unknown_or_unavailable(self):
        self.service.seat_party("T1", 2)
        order = self.service.create_order("T1")

        self.assertFalse(self.service.add_item_to_order("NOPE", "A1", 1, None))
        self.assertFalse(self.service.add_item_to_order(order.id, "NOPE", 1, None))
        self.service.get_menu_item("A1").available = False
        self.assertFalse(self.service.add_item_to_order(order.id, "A1", 1, None))

    def test_update_order_status(self):
        self.service.seat_party("T1", 2)
        order = self.service.create_order("T1")
        self.service.update_order_status(order.id, self.mod.OrderStatus.PREPARING)
        self.assertEqual(order.status, self.mod.OrderStatus.PREPARING)


class TestV1Billing(V1TestCase):
    def make_order(self):
        self.service.seat_party("T1", 2)
        order = self.service.create_order("T1")
        self.service.add_item_to_order(order.id, "M1", 2, None)
        return order

    def test_bill_math(self):
        order = self.make_order()
        bill = self.service.generate_bill(order.id, 0.10)

        self.assertIsNotNone(bill)
        self.assertAlmostEqual(bill.subtotal, 50.0)
        self.assertAlmostEqual(bill.tax, 5.0)
        self.assertAlmostEqual(bill.get_total(), 55.0)
        self.assertFalse(bill.paid)

    def test_generate_bill_twice_returns_none(self):
        order = self.make_order()
        self.assertIsNotNone(self.service.generate_bill(order.id, 0.10))
        # Edge case: a BILLED order cannot be billed again.
        self.service.update_order_status(order.id, self.mod.OrderStatus.BILLED)
        self.assertIsNone(self.service.generate_bill(order.id, 0.10))

    def test_pay_bill_frees_the_table(self):
        order = self.make_order()
        bill = self.service.generate_bill(order.id, 0.10)

        self.assertTrue(self.service.pay_bill(bill.id, 10.0))
        self.assertTrue(bill.paid)
        self.assertAlmostEqual(bill.tip, 10.0)
        self.assertAlmostEqual(bill.get_total(), 65.0)
        self.assertEqual(order.status, self.mod.OrderStatus.COMPLETED)

        table = self.service.get_table("T1")
        self.assertEqual(table.status, self.mod.TableStatus.AVAILABLE)
        self.assertIsNone(table.current_order)

        # Edge case: paying twice is rejected.
        self.assertFalse(self.service.pay_bill(bill.id, 5.0))


if __name__ == '__main__':
    unittest.main()
