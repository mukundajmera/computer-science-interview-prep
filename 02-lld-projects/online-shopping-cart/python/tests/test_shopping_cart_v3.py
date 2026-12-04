"""
Tests for the v3-optimized track of online-shopping-cart (Python).

v3 grew from v1: it has no v2 coupon or pricing classes. What it adds is an
RLock-guarded Cart and an Inventory with per-user reservations
(get_available, reserve, commit, release).
"""

import threading
import time
import unittest
import sys
from pathlib import Path


TEST_DIR = Path(__file__).resolve().parent
HELPER_DIR = TEST_DIR.parents[2] / "test_helpers"
if str(HELPER_DIR) not in sys.path:
    sys.path.insert(0, str(HELPER_DIR))

from imports import import_modules_from


SHOPPING_MODULES = ["shopping", "shopping_entities", "v1_basic_entities"]


def shopping_entities_v3():
    return import_modules_from(
        TEST_DIR.parent / "v3-optimized",
        ["shopping_entities"],
        purge_modules=SHOPPING_MODULES,
    )["shopping_entities"]


class TestV3Shape(unittest.TestCase):
    def test_v3_has_no_coupon_or_pricing(self):
        # Pinned as current behavior: v3 grew from v1 and lacks the v2
        # Coupon, DiscountType, PriceSummary and PricingEngine classes.
        v3 = shopping_entities_v3()
        for name in ("Coupon", "DiscountType", "PriceSummary", "PricingEngine"):
            self.assertFalse(hasattr(v3, name), name)

    def test_price_comes_from_the_description_when_omitted(self):
        # Pinned as current behavior: v3 keeps the v2-style Product overload.
        v3 = shopping_entities_v3()
        prod = v3.Product("P1", "Laptop", "999.99")
        self.assertEqual(prod.price, 999.99)
        self.assertEqual(prod.description, "")


class TestV3Reservations(unittest.TestCase):
    def test_inventory_reservation(self):
        """Test inventory reservation system."""
        v3 = shopping_entities_v3()

        inv = v3.Inventory()
        inv.add_stock("P1", 10)

        # Reserve 3 for user1
        self.assertTrue(inv.reserve("P1", 3, "user1"))
        self.assertEqual(inv.get_available("P1"), 7)

        # Reserve 5 for user2
        self.assertTrue(inv.reserve("P1", 5, "user2"))
        self.assertEqual(inv.get_available("P1"), 2)

        # Try to reserve 3 more (should fail)
        self.assertFalse(inv.reserve("P1", 3, "user3"))

    def test_inventory_commit(self):
        """Test inventory commit after reservation."""
        v3 = shopping_entities_v3()

        inv = v3.Inventory()
        inv.add_stock("P1", 10)

        inv.reserve("P1", 3, "user1")
        inv.commit("P1", 3, "user1")

        self.assertEqual(inv.get_stock("P1"), 7)
        self.assertEqual(inv.get_available("P1"), 7)

    def test_inventory_release(self):
        """Test inventory release."""
        v3 = shopping_entities_v3()

        inv = v3.Inventory()
        inv.add_stock("P1", 10)

        inv.reserve("P1", 5, "user1")
        self.assertEqual(inv.get_available("P1"), 5)

        inv.release("P1", 5, "user1")
        self.assertEqual(inv.get_available("P1"), 10)

    def test_non_positive_quantities_are_rejected(self):
        v3 = shopping_entities_v3()
        inv = v3.Inventory()
        inv.add_stock("P1", 10)
        self.assertFalse(inv.reserve("P1", 0, "user1"))
        self.assertFalse(inv.reserve("P1", -2, "user1"))
        self.assertFalse(inv.commit("P1", 0, "user1"))
        self.assertFalse(inv.release("P1", -1, "user1"))
        self.assertEqual(inv.get_available("P1"), 10)

    def test_reservations_are_owner_scoped(self):
        # Pinned as current behavior: commit and release only touch the
        # calling user's own reservation.
        v3 = shopping_entities_v3()
        inv = v3.Inventory()
        inv.add_stock("P1", 10)
        inv.reserve("P1", 4, "user1")
        self.assertFalse(inv.commit("P1", 4, "user2"))
        self.assertFalse(inv.release("P1", 4, "user2"))
        self.assertEqual(inv.get_available("P1"), 6)
        self.assertTrue(inv.release("P1", 4, "user1"))
        self.assertEqual(inv.get_available("P1"), 10)

    def test_cannot_commit_or_release_more_than_reserved(self):
        v3 = shopping_entities_v3()
        inv = v3.Inventory()
        inv.add_stock("P1", 10)
        inv.reserve("P1", 3, "user1")
        self.assertFalse(inv.commit("P1", 4, "user1"))
        self.assertFalse(inv.release("P1", 4, "user1"))
        self.assertEqual(inv.get_stock("P1"), 10)
        self.assertEqual(inv.get_available("P1"), 7)

    def test_reservations_accumulate_per_user(self):
        v3 = shopping_entities_v3()
        inv = v3.Inventory()
        inv.add_stock("P1", 10)
        inv.reserve("P1", 2, "user1")
        inv.reserve("P1", 3, "user1")
        self.assertEqual(inv.get_available("P1"), 5)
        self.assertTrue(inv.commit("P1", 5, "user1"))
        self.assertEqual(inv.get_stock("P1"), 5)

    def test_concurrent_reservations(self):
        """Test concurrent inventory reservations."""
        v3 = shopping_entities_v3()

        inv = v3.Inventory()
        inv.add_stock("P1", 10)

        results = []
        lock = threading.Lock()

        def reserve(user_id: str, quantity: int):
            success = inv.reserve("P1", quantity, user_id)
            with lock:
                results.append((user_id, success))

        threads = []
        for i in range(5):
            t = threading.Thread(target=reserve, args=(f"user{i}", 3))
            threads.append(t)
            t.start()

        for t in threads:
            t.join()

        successful = sum(1 for _, success in results if success)
        # Exactly 3 users reserve 3 each (9 out of 10); the 4th would need 12.
        self.assertEqual(successful, 3)
        self.assertEqual(inv.get_available("P1"), 1)


class TestV3ThreadSafeCart(unittest.TestCase):
    def test_thread_safe_cart(self):
        """Test thread-safe cart operations."""
        v3 = shopping_entities_v3()

        cart = v3.Cart("CART-1", "user1")
        prod = v3.Product("P1", "Laptop", 999.99)

        def add_item():
            for _ in range(10):
                cart.add_item(prod, 1)

        threads = [threading.Thread(target=add_item) for _ in range(5)]
        for t in threads:
            t.start()
        for t in threads:
            t.join()

        # Should have 50 items (5 threads x 10 adds)
        items = cart.get_items()
        self.assertEqual(len(items), 1)
        self.assertEqual(items[0].quantity, 50)

    def test_cart_methods_wait_for_the_cart_lock(self):
        v3 = shopping_entities_v3()
        cart = v3.Cart("CART-1", "user1")
        prod = v3.Product("P1", "Laptop", 999.99)
        done = []

        def worker():
            cart.add_item(prod, 1)
            cart.get_total_items()
            done.append(True)

        with cart._lock:
            t = threading.Thread(target=worker)
            t.start()
            time.sleep(0.2)
            self.assertEqual(done, [])
        t.join(5)
        self.assertEqual(done, [True])
        self.assertEqual(cart.get_total_items(), 1)

    def test_update_quantity_to_zero_removes_the_item(self):
        # Pinned as current behavior: same rule as v1/v2, but v3 deletes the
        # line inside the lock instead of calling remove_item.
        v3 = shopping_entities_v3()
        cart = v3.Cart("CART-1", "user1")
        prod = v3.Product("P1", "Laptop", 100.00)
        cart.add_item(prod, 2)
        self.assertTrue(cart.update_quantity("P1", 0))
        self.assertTrue(cart.is_empty())
        self.assertFalse(cart.update_quantity("P1", 1))


if __name__ == "__main__":
    unittest.main()
