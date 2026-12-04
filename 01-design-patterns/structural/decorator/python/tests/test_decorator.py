"""
Tests for Decorator Pattern implementations
"""
import unittest
import sys
import os

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v1-basic'))


class TestV1CoffeeShop(unittest.TestCase):
    """Tests for V1 Basic Coffee Shop"""
    
    def test_espresso_base_cost(self):
        """Espresso should have base cost"""
        from coffee_shop import Espresso
        
        espresso = Espresso()
        
        self.assertAlmostEqual(espresso.cost(), 1.99, places=2)
        self.assertEqual(espresso.description, "Espresso")
    
    def test_single_decorator(self):
        """Single decorator should add cost and description"""
        from coffee_shop import Espresso, Milk
        
        beverage = Milk(Espresso())
        
        self.assertAlmostEqual(beverage.cost(), 2.29, places=2)
        self.assertIn("Milk", beverage.description)
    
    def test_stacked_decorators(self):
        """Multiple decorators should stack correctly"""
        from coffee_shop import DarkRoast, Mocha, Whip
        
        beverage = DarkRoast()  # 1.49
        beverage = Mocha(beverage)  # +0.50
        beverage = Mocha(beverage)  # +0.50
        beverage = Whip(beverage)   # +0.40
        
        self.assertAlmostEqual(beverage.cost(), 2.89, places=2)
        self.assertIn("Dark Roast", beverage.description)
        # Should have Mocha twice
        self.assertEqual(beverage.description.count("Mocha"), 2)
    
    def test_decorator_order_independence(self):
        """Order of decorators should not affect total cost"""
        from coffee_shop import Espresso, Milk, Mocha
        
        order1 = Mocha(Milk(Espresso()))
        order2 = Milk(Mocha(Espresso()))
        
        self.assertAlmostEqual(order1.cost(), order2.cost(), places=2)


if __name__ == "__main__":
    unittest.main()
