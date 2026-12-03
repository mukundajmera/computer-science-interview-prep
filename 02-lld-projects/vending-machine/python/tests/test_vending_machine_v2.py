"""
Tests for Vending Machine v2 Extended: the currency module.

v2 adds currency.py (Coin, Note and ProductCategory enums) on top of the
v1 core, which is otherwise byte-identical to v1. The v1 suite covers the
machine itself, so these tests pin the new enums: values, string formats
and membership.
"""
import unittest
import sys
import os

# currency shares its module name with v3-optimized, so evict any cached
# copy before loading v2-extended.
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-extended'))
sys.modules.pop('currency', None)

from currency import Coin, Note, ProductCategory


class TestV2Coin(unittest.TestCase):
    def test_coin_values(self):
        self.assertAlmostEqual(Coin.PENNY.value, 0.01)
        self.assertAlmostEqual(Coin.NICKEL.value, 0.05)
        self.assertAlmostEqual(Coin.DIME.value, 0.10)
        self.assertAlmostEqual(Coin.QUARTER.value, 0.25)
        self.assertAlmostEqual(Coin.HALF_DOLLAR.value, 0.50)
        self.assertAlmostEqual(Coin.DOLLAR.value, 1.00)

    def test_coin_str_includes_name_and_value(self):
        self.assertEqual(str(Coin.PENNY), "PENNY ($0.01)")
        self.assertEqual(str(Coin.QUARTER), "QUARTER ($0.25)")
        self.assertEqual(str(Coin.DOLLAR), "DOLLAR ($1.00)")

    def test_six_coin_denominations(self):
        self.assertEqual(len(list(Coin)), 6)


class TestV2Note(unittest.TestCase):
    def test_note_values(self):
        self.assertAlmostEqual(Note.ONE.value, 1.00)
        self.assertAlmostEqual(Note.FIVE.value, 5.00)
        self.assertAlmostEqual(Note.TEN.value, 10.00)
        self.assertAlmostEqual(Note.TWENTY.value, 20.00)

    def test_note_str_is_bill_wording(self):
        self.assertEqual(str(Note.ONE), "$1 bill")
        self.assertEqual(str(Note.TWENTY), "$20 bill")


class TestV2ProductCategory(unittest.TestCase):
    def test_four_categories(self):
        names = {c.name for c in ProductCategory}
        self.assertEqual(names, {"SNACK", "BEVERAGE", "CANDY", "HEALTHY"})

    def test_category_values_match_names(self):
        for category in ProductCategory:
            self.assertEqual(category.value, category.name)


if __name__ == "__main__":
    unittest.main()
