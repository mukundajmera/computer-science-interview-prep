"""
Tests for the v1-basic track of online-shopping-cart (Python).

The v2 and v3 cases that used to live here moved to test_shopping_cart_v2.py
and test_shopping_cart_v3.py.
"""

import unittest
import sys
from pathlib import Path


TEST_DIR = Path(__file__).resolve().parent
HELPER_DIR = TEST_DIR.parents[2] / "test_helpers"
if str(HELPER_DIR) not in sys.path:
    sys.path.insert(0, str(HELPER_DIR))

from imports import import_modules_from


SHOPPING_MODULES = ["shopping", "shopping_entities", "v1_basic_entities"]


def version_path(version: str) -> Path:
    return TEST_DIR.parent / version


def shopping_entities(version: str):
    return import_modules_from(
        version_path(version),
        ["shopping_entities"],
        purge_modules=SHOPPING_MODULES,
    )["shopping_entities"]


class TestV1BasicCart(unittest.TestCase):
    """Test V1 basic cart functionality."""

    def test_product_creation(self):
        """Test product creation."""
        v1 = shopping_entities("v1-basic")
        cat = v1.Category("C1", "Electronics")
        prod = v1.Product("P1", "Laptop", "A laptop", 999.99, cat, 2.0)

        self.assertEqual(prod.id, "P1")
        self.assertEqual(prod.name, "Laptop")
        self.assertEqual(prod.price, 999.99)
        self.assertEqual(prod.weight, 2.0)

    def test_product_price_defaults_to_none(self):
        # Pinned as current behavior: v1 requires the price positionally; a
        # call without it raises TypeError (v2/v3 added the description
        # overload).
        v1 = shopping_entities("v1-basic")
        with self.assertRaises(TypeError):
            v1.Product("P1", "Laptop", "999.99")

    def test_cart_add_remove(self):
        """Test cart add and remove operations."""
        v1 = shopping_entities("v1-basic")

        cart = v1.Cart("CART-1", "user1")
        prod1 = v1.Product("P1", "Laptop", "A laptop", 999.99)
        prod2 = v1.Product("P2", "Phone", "A phone", 499.99)

        cart.add_item(prod1, 1)
        cart.add_item(prod2, 2)

        self.assertEqual(cart.get_total_items(), 3)
        self.assertEqual(cart.get_unique_products(), 2)

        cart.remove_item("P1")
        self.assertEqual(cart.get_total_items(), 2)
        self.assertEqual(cart.get_unique_products(), 1)

    def test_add_same_product_merges_quantity(self):
        # Pinned as current behavior: adding a product that is already in the
        # cart raises its quantity instead of adding a second line.
        v1 = shopping_entities("v1-basic")
        cart = v1.Cart("CART-1", "user1")
        prod = v1.Product("P1", "Laptop", "A laptop", 100.00)
        cart.add_item(prod, 1)
        cart.add_item(prod, 2)
        self.assertEqual(cart.get_unique_products(), 1)
        self.assertEqual(cart.get_total_items(), 3)
        self.assertEqual(cart.get_subtotal(), 300.00)

    def test_update_quantity_to_zero_removes_the_item(self):
        # Pinned as current behavior: a non-positive update_quantity removes
        # the line and returns True.
        v1 = shopping_entities("v1-basic")
        cart = v1.Cart("CART-1", "user1")
        prod = v1.Product("P1", "Laptop", "A laptop", 100.00)
        cart.add_item(prod, 2)
        self.assertTrue(cart.update_quantity("P1", 0))
        self.assertTrue(cart.is_empty())
        self.assertFalse(cart.update_quantity("P1", 1))

    def test_cart_subtotal(self):
        """Test cart subtotal calculation."""
        v1 = shopping_entities("v1-basic")

        cart = v1.Cart("CART-1", "user1")
        prod = v1.Product("P1", "Laptop", "A laptop", 100.00)

        cart.add_item(prod, 3)
        self.assertEqual(cart.get_subtotal(), 300.00)

    def test_cart_has_no_lock_or_pricing(self):
        # Pinned as current behavior: v1 has no cart lock and no Coupon,
        # DiscountType, PriceSummary or PricingEngine (those are v2; the lock
        # is v3).
        v1 = shopping_entities("v1-basic")
        cart = v1.Cart("CART-1", "user1")
        self.assertIsNone(getattr(cart, "_lock", None))
        for name in ("Coupon", "DiscountType", "PriceSummary", "PricingEngine"):
            self.assertFalse(hasattr(v1, name), name)

    def test_inventory(self):
        """Test inventory operations."""
        v1 = shopping_entities("v1-basic")

        inv = v1.Inventory()
        inv.add_stock("P1", 10)

        self.assertEqual(inv.get_stock("P1"), 10)
        self.assertTrue(inv.check_stock("P1", 5))
        self.assertFalse(inv.check_stock("P1", 15))

        inv.deduct_stock("P1", 3)
        self.assertEqual(inv.get_stock("P1"), 7)

    def test_v1_inventory_has_no_reservations(self):
        # Pinned as current behavior: reserve/commit/release/get_available
        # are v3.
        v1 = shopping_entities("v1-basic")
        inv = v1.Inventory()
        for name in ("reserve", "commit", "release", "get_available"):
            self.assertFalse(hasattr(inv, name), name)


class TestShoppingService(unittest.TestCase):
    """Test shopping service end-to-end."""

    def test_full_checkout_flow(self):
        """Test complete checkout flow."""
        v1 = shopping_entities("v1-basic")

        v1.ShoppingService.reset_instance()
        service = v1.ShoppingService()

        # Add products
        prod = v1.Product("P1", "Laptop", "A laptop", 999.99)
        service.add_product(prod, 10)

        # Create cart and add items
        cart = service.create_cart("user1")
        service.add_to_cart(cart.id, "P1", 2)

        self.assertEqual(cart.get_subtotal(), 1999.98)

        # Checkout
        result = service.checkout(cart.id)
        self.assertTrue(result)

        # Cart should be empty
        self.assertTrue(cart.is_empty())

        # Stock should be reduced
        self.assertEqual(service.inventory.get_stock("P1"), 8)


if __name__ == "__main__":
    unittest.main()
