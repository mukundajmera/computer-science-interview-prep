"""
Tests for the v1-basic track of price-tracking-service (Python).

v1 is the plain PriceHistoryStore: current/min/max price, percentage change,
empty-store Nones. The v2/v3 classes that used to live in this file moved to
test_price_tracking_service_v2.py and test_price_tracking_service_v3.py.
Every class reloads the v1 modules with a purge loader so the version under
test is always v1-basic.
"""
import importlib
import os
import sys
import unittest

V1_PATH = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v1-basic'))
PRICE_MODULES = ['domain', 'price_tracker', 'dispatcher', 'price_service',
                 'price_collector', 'ring_buffer']


def load_v1():
    while V1_PATH in sys.path:
        sys.path.remove(V1_PATH)
    sys.path.insert(0, V1_PATH)
    for name in PRICE_MODULES:
        sys.modules.pop(name, None)
    domain = importlib.import_module('domain')
    tracker = importlib.import_module('price_tracker')
    return domain, tracker


class TestV1StoreAndQueryCurrent(unittest.TestCase):
    def setUp(self):
        self.domain, self.tracker = load_v1()

    def test_current_price_is_the_latest_tick(self):
        store = self.tracker.PriceHistoryStore()
        store.add_price_tick("p1", "m1", self.domain.PriceRecord(1000, 1500, True))
        store.add_price_tick("p1", "m1", self.domain.PriceRecord(1005, 1200, True))
        self.assertEqual(store.get_current_price("p1", "m1"), 1200)

    def test_current_price_uses_the_timestamp_not_the_insert_order(self):
        # An older tick added after a newer one does not become current.
        store = self.tracker.PriceHistoryStore()
        store.add_price_tick("p1", "m1", self.domain.PriceRecord(1005, 1200, True))
        store.add_price_tick("p1", "m1", self.domain.PriceRecord(1000, 1500, True))
        self.assertEqual(store.get_current_price("p1", "m1"), 1200)


class TestV1MinMaxPrice(unittest.TestCase):
    def setUp(self):
        self.domain, self.tracker = load_v1()

    def test_min_and_max_over_the_history(self):
        store = self.tracker.PriceHistoryStore()
        store.add_price_tick("p1", "m1", self.domain.PriceRecord(1000, 1500, True))
        store.add_price_tick("p1", "m1", self.domain.PriceRecord(1005, 1200, True))
        store.add_price_tick("p1", "m1", self.domain.PriceRecord(1010, 1800, True))
        self.assertEqual(store.get_min_price("p1", "m1"), 1200)
        self.assertEqual(store.get_max_price("p1", "m1"), 1800)


class TestV1PercentageChange(unittest.TestCase):
    def setUp(self):
        self.domain, self.tracker = load_v1()

    def test_rise_and_drop(self):
        store = self.tracker.PriceHistoryStore()
        store.add_price_tick("p1", "m1", self.domain.PriceRecord(1000, 1000, True))
        store.add_price_tick("p1", "m1", self.domain.PriceRecord(1005, 1500, True))
        store.add_price_tick("p1", "m1", self.domain.PriceRecord(1010, 800, True))

        change = store.get_percentage_change("p1", "m1", 1000, 1005)
        self.assertEqual(change, 50.0)  # (1500 - 1000) / 1000

        change_drop = store.get_percentage_change("p1", "m1", 1000, 1010)
        self.assertEqual(change_drop, -20.0)  # (800 - 1000) / 1000

    def test_zero_start_price_returns_zero(self):
        # Pinned as current behavior: a zero start price returns 0.0
        # instead of raising ZeroDivisionError.
        store = self.tracker.PriceHistoryStore()
        store.add_price_tick("p1", "m1", self.domain.PriceRecord(1000, 0, True))
        store.add_price_tick("p1", "m1", self.domain.PriceRecord(1005, 500, True))
        self.assertEqual(store.get_percentage_change("p1", "m1", 1000, 1005), 0.0)


class TestV1EmptyStore(unittest.TestCase):
    def setUp(self):
        self.domain, self.tracker = load_v1()

    def test_unknown_product_reads_return_none(self):
        store = self.tracker.PriceHistoryStore()
        self.assertIsNone(store.get_current_price("p2", "m2"))
        self.assertIsNone(store.get_min_price("p2", "m2"))
        self.assertIsNone(store.get_percentage_change("p2", "m2", 0, 100))

    def test_v1_has_no_alerting(self):
        # Pinned as current behavior: v1 is storage only - no PriceService,
        # dispatcher or subscriptions (those arrive in v2).
        self.assertFalse(hasattr(self.tracker, 'PriceService'))
        self.assertNotIn('dispatcher', sys.modules)


if __name__ == '__main__':
    unittest.main()
