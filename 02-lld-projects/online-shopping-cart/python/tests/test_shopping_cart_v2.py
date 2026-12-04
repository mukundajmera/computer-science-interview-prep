"""
Tests for the v2-extended track of online-shopping-cart (Python).

v2 adds a description-price overload on Product, coupons (DiscountType and
Coupon), PriceSummary and the PricingEngine.
"""

import unittest
import sys
from datetime import datetime, timedelta
from pathlib import Path


TEST_DIR = Path(__file__).resolve().parent
HELPER_DIR = TEST_DIR.parents[2] / "test_helpers"
if str(HELPER_DIR) not in sys.path:
    sys.path.insert(0, str(HELPER_DIR))

from imports import import_modules_from


SHOPPING_MODULES = ["shopping", "shopping_entities", "v1_basic_entities"]


def shopping_entities_v2():
    return import_modules_from(
        TEST_DIR.parent / "v2-extended",
        ["shopping_entities"],
        purge_modules=SHOPPING_MODULES,
    )["shopping_entities"]


class TestV2ProductOverload(unittest.TestCase):
    def test_price_comes_from_the_description_when_omitted(self):
        # Pinned as current behavior: with no price argument, v2 parses the
        # price out of the description and blanks the description.
        v2 = shopping_entities_v2()
        prod = v2.Product("P1", "Laptop", "999.99")
        self.assertEqual(prod.price, 999.99)
        self.assertEqual(prod.description, "")

    def test_bad_description_price_raises(self):
        v2 = shopping_entities_v2()
        with self.assertRaises(ValueError):
            v2.Product("P1", "Laptop", "not-a-number")


class TestV2Coupons(unittest.TestCase):
    def test_coupon_percentage_discount(self):
        """Test percentage coupon discount."""
        v2 = shopping_entities_v2()

        coupon = v2.Coupon(
            code="SAVE20",
            discount_type=v2.DiscountType.PERCENTAGE,
            value=20,
            min_amount=50,
            max_discount=100,
            expires_at=datetime.now() + timedelta(days=1)
        )

        # 20% of 200 = 40
        discount = coupon.calculate_discount(200)
        self.assertEqual(discount, 40.0)

    def test_percentage_discount_is_capped_by_max_discount(self):
        # 20% of 2000 = 400, capped at 100.
        v2 = shopping_entities_v2()
        coupon = v2.Coupon("CAP", v2.DiscountType.PERCENTAGE, 20, max_discount=100)
        self.assertEqual(coupon.calculate_discount(2000), 100.0)
        coupon_uncapped = v2.Coupon("NOCAP", v2.DiscountType.PERCENTAGE, 20)
        self.assertEqual(coupon_uncapped.calculate_discount(2000), 400.0)

    def test_coupon_fixed_discount(self):
        """Test fixed amount coupon discount."""
        v2 = shopping_entities_v2()

        coupon = v2.Coupon(
            code="FLAT30",
            discount_type=v2.DiscountType.FIXED_AMOUNT,
            value=30,
            min_amount=100,
            expires_at=datetime.now() + timedelta(days=1)
        )

        discount = coupon.calculate_discount(150)
        self.assertEqual(discount, 30.0)

    def test_fixed_discount_never_exceeds_the_subtotal(self):
        # Pinned as current behavior: FIXED_AMOUNT discounts at most the
        # subtotal itself.
        v2 = shopping_entities_v2()
        coupon = v2.Coupon("FLAT30", v2.DiscountType.FIXED_AMOUNT, 30)
        self.assertEqual(coupon.calculate_discount(20), 20.0)

    def test_coupon_min_amount(self):
        """Test coupon minimum amount requirement."""
        v2 = shopping_entities_v2()

        coupon = v2.Coupon(
            code="SAVE10",
            discount_type=v2.DiscountType.PERCENTAGE,
            value=10,
            min_amount=100,
            expires_at=datetime.now() + timedelta(days=1)
        )

        # Below minimum, no discount
        discount = coupon.calculate_discount(50)
        self.assertEqual(discount, 0)

    def test_min_amount_boundary_applies(self):
        # Pinned as current behavior: the check is subtotal < min_amount, so
        # a cart exactly at the minimum gets the discount.
        v2 = shopping_entities_v2()
        coupon = v2.Coupon("SAVE10", v2.DiscountType.PERCENTAGE, 10, min_amount=100)
        self.assertEqual(coupon.calculate_discount(100), 10.0)
        self.assertEqual(coupon.calculate_discount(99.99), 0.0)

    def test_expired_coupon_gives_no_discount(self):
        v2 = shopping_entities_v2()
        coupon = v2.Coupon(
            code="OLD",
            discount_type=v2.DiscountType.PERCENTAGE,
            value=20,
            expires_at=datetime.now() - timedelta(days=1)
        )
        self.assertEqual(coupon.calculate_discount(200), 0.0)


class TestV2PricingEngine(unittest.TestCase):
    def test_pricing_engine(self):
        """Test pricing engine calculations."""
        v2 = shopping_entities_v2()

        cart = v2.Cart("CART-1", "user1")
        prod = v2.Product("P1", "Laptop", 1000.00, weight=2.0)
        cart.add_item(prod, 1)

        engine = v2.PricingEngine(tax_rate=0.1, shipping_per_kg=5.0, free_shipping_threshold=500)
        summary = engine.calculate(cart, None)

        self.assertEqual(summary.subtotal, 1000.00)
        self.assertEqual(summary.tax, 100.00)  # 10% of 1000
        self.assertEqual(summary.shipping, 0)  # Free shipping over 500
        self.assertEqual(summary.total, 1100.00)

    def test_tax_applies_after_the_discount(self):
        # Pinned as current behavior: tax is on subtotal minus discount.
        v2 = shopping_entities_v2()
        cart = v2.Cart("CART-1", "user1")
        cart.add_item(v2.Product("P1", "Laptop", 200.00, weight=1.0), 1)
        coupon = v2.Coupon("SAVE20", v2.DiscountType.PERCENTAGE, 20)
        engine = v2.PricingEngine(tax_rate=0.1, shipping_per_kg=5.0, free_shipping_threshold=500)
        summary = engine.calculate(cart, coupon)
        self.assertEqual(summary.discount, 40.00)
        self.assertEqual(summary.tax, 16.00)  # 10% of 160
        self.assertEqual(summary.shipping, 5.00)  # 1 kg under the threshold
        self.assertEqual(summary.total, 181.00)

    def test_free_shipping_threshold_boundary(self):
        # Pinned as current behavior: subtotal >= threshold ships free.
        v2 = shopping_entities_v2()
        engine = v2.PricingEngine(tax_rate=0.0, shipping_per_kg=5.0, free_shipping_threshold=500)

        cart_at = v2.Cart("CART-1", "user1")
        cart_at.add_item(v2.Product("P1", "Laptop", 500.00, weight=2.0), 1)
        self.assertEqual(engine.calculate(cart_at, None).shipping, 0.0)

        cart_under = v2.Cart("CART-2", "user1")
        cart_under.add_item(v2.Product("P2", "Phone", 499.99, weight=2.0), 1)
        self.assertEqual(engine.calculate(cart_under, None).shipping, 10.00)

    def test_price_summary_rounds_to_cents(self):
        v2 = shopping_entities_v2()
        summary = v2.PriceSummary(100.005, 10.004, 5.005, 2.0)
        self.assertEqual(summary.subtotal, round(100.005, 2))
        self.assertEqual(summary.total, round(summary.subtotal - summary.discount + summary.tax + summary.shipping, 2))


if __name__ == "__main__":
    unittest.main()
