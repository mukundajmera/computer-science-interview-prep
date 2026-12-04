"""Strategy pattern v3 tests: composable discount strategies."""
import importlib.util
from pathlib import Path
import unittest


PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, relative_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / relative_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module

discount_v3 = load_module("discount_strategy_v3", "python/v3-advanced/discount_strategy.py")


class TestDiscountStrategyV3(unittest.TestCase):
    def test_simple_strategies(self):
        self.assertAlmostEqual(100.0, discount_v3.NoDiscount().apply(100))
        self.assertAlmostEqual(80.0, discount_v3.PercentageDiscount(20).apply(100))
        self.assertAlmostEqual(85.0, discount_v3.FixedDiscount(15).apply(100))
        self.assertEqual(0, discount_v3.FixedDiscount(15).apply(10))

    def test_threshold_applies_only_at_or_above_limit(self):
        strategy = discount_v3.ThresholdDiscount(50, discount_v3.PercentageDiscount(10))
        self.assertAlmostEqual(40.0, strategy.apply(40))
        self.assertAlmostEqual(45.0, strategy.apply(50))
        self.assertAlmostEqual(90.0, strategy.apply(100))

    def test_composite_applies_in_order(self):
        pct_first = discount_v3.CompositeDiscount(
            discount_v3.PercentageDiscount(10), discount_v3.FixedDiscount(5)
        )
        fixed_first = discount_v3.CompositeDiscount(
            discount_v3.FixedDiscount(5), discount_v3.PercentageDiscount(10)
        )
        # 100 -> 90 -> 85 versus 100 -> 95 -> 85.5
        self.assertAlmostEqual(85.0, pct_first.apply(100))
        self.assertAlmostEqual(85.5, fixed_first.apply(100))
        self.assertEqual("10% off + $5.00 off", pct_first.description())

    def test_best_discount_picks_lowest_price_and_empty_is_identity(self):
        best = discount_v3.BestDiscount(
            discount_v3.PercentageDiscount(15), discount_v3.FixedDiscount(20)
        )
        self.assertAlmostEqual(80.0, best.apply(100))
        self.assertAlmostEqual(30.0, best.apply(50))
        self.assertAlmostEqual(77.0, discount_v3.BestDiscount().apply(77.0))

    def test_buy_x_get_y_and_engine_default(self):
        deal = discount_v3.BuyXGetYDiscount(buy=2, get_free=1, unit_price=10.0)
        # 6 units: two full sets of 3, so 2 free units are removed.
        self.assertAlmostEqual(40.0, deal.apply(60.0))
        # 2 units: no full set, no saving.
        self.assertAlmostEqual(20.0, deal.apply(20.0))
        engine = discount_v3.PricingEngine()
        self.assertAlmostEqual(100.0, engine.calculate(100))
        engine.set_strategy(discount_v3.PercentageDiscount(50))
        self.assertAlmostEqual(50.0, engine.calculate(100))

    def test_functional_helpers(self):
        combined = discount_v3.compose_discounts(
            discount_v3.make_percentage_discount(10), discount_v3.make_fixed_discount(5)
        )
        self.assertAlmostEqual(85.0, combined(100))
        self.assertEqual(0, discount_v3.make_fixed_discount(500)(100))


if __name__ == "__main__":
    unittest.main()
