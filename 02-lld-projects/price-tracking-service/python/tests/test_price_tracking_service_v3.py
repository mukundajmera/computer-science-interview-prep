"""
Tests for the v3-optimized track of price-tracking-service (Python).

v3 keeps the v2 service surface (PriceService, RateLimitedDispatcher,
PriceCollector) and adds the OptimizedPriceTracker over a PriceRingBuffer:
deduplication of identical consecutive ticks, a bounded moving-average
window, and an all-time low that survives eviction. Every class reloads the
v3 modules with a purge loader so the version under test is always
v3-optimized (the old mixed file imported v2 first and silently rebound the
v3 names to the cached v2 modules).
"""
import importlib
import os
import sys
import threading
import unittest

V3_PATH = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized'))
PRICE_MODULES = ['domain', 'price_tracker', 'dispatcher', 'price_service',
                 'price_collector', 'ring_buffer']


def load_v3():
    while V3_PATH in sys.path:
        sys.path.remove(V3_PATH)
    sys.path.insert(0, V3_PATH)
    for name in PRICE_MODULES:
        sys.modules.pop(name, None)
    return (importlib.import_module('domain'),
            importlib.import_module('dispatcher'),
            importlib.import_module('price_service'),
            importlib.import_module('price_collector'),
            importlib.import_module('ring_buffer'))


class MockAdapter:
    def __init__(self):
        self.sent_messages = []

    def send(self, user_id, message):
        self.sent_messages.append((user_id, message))


class MockClock:
    def __init__(self, time_sec):
        self.time_sec = time_sec

    def now_sec(self):
        return self.time_sec

    def advance(self, seconds):
        self.time_sec += seconds


class MockTransport:
    def fetch_price(self, product_id, merchant_id):
        if product_id == "missing":
            return None
        return 1500


class V3TestCase(unittest.TestCase):
    def setUp(self):
        (self.domain, self.dispatcher, self.service,
         self.collector, self.buffer) = load_v3()

    def make_service(self, retention_seconds=3600, rate_limit_window_sec=60):
        self.clock = MockClock(1000000)
        self.adapter = MockAdapter()
        dispatcher = self.dispatcher.RateLimitedDispatcher(
            {self.domain.Channel.EMAIL: self.adapter}, self.clock,
            rate_limit_window_sec=rate_limit_window_sec)
        store = self.service.OptimizedPriceHistoryStore(
            retention_seconds=retention_seconds, clock=self.clock)
        return self.service.PriceService(store, dispatcher), store


class TestV3IntegratedThresholdAlertAndUnsubscribe(V3TestCase):
    def test_crossing_alerting_is_exactly_once_per_crossing(self):
        service, store = self.make_service()

        sub = self.domain.PriceAlertSubscription(
            "sub1", "u1", "p1", threshold_price=1000,
            channel=self.domain.Channel.EMAIL)
        service.subscribe(sub)

        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 1200, True))
        self.assertEqual(len(self.adapter.sent_messages), 0)

        self.clock.advance(10)
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 900, True))
        self.assertEqual(len(self.adapter.sent_messages), 1)

        self.clock.advance(70)  # past the rate limit
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 800, True))
        self.assertEqual(len(self.adapter.sent_messages), 1)

        self.clock.advance(10)
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 1100, True))
        self.assertEqual(len(self.adapter.sent_messages), 1)

        self.clock.advance(10)
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 950, True))
        self.assertEqual(len(self.adapter.sent_messages), 2)

        service.unsubscribe("sub1")
        self.clock.advance(10)
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 850, True))
        self.assertEqual(len(self.adapter.sent_messages), 2)


class TestV3IntegratedOutOfOrderTimestampsAndRetention(V3TestCase):
    def test_older_tick_rejected_and_old_history_cleaned(self):
        service, store = self.make_service()

        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 1200, True))
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec() - 100, 900, True))
        self.assertEqual(store.get_current_price("p1", "m1"), 1200)

        self.clock.advance(7200)
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 1100, True))

        self.assertEqual(len(store.get_history("p1", "m1")), 1)
        self.assertEqual(store.get_current_price("p1", "m1"), 1100)


class TestV3IntegratedPriceCollector(V3TestCase):
    def test_poll_stores_fetched_prices_and_skips_missing(self):
        service, store = self.make_service()

        collector = self.collector.PriceCollector(
            price_service=service,
            product_ids=["p1", "missing"],
            merchant_ids=["m1"],
            transport=MockTransport(),
            clock=self.clock)

        collector.poll()

        self.assertEqual(store.get_current_price("p1", "m1"), 1500)
        self.assertIsNone(store.get_current_price("missing", "m1"))


class TestV3IntegratedPercentageDropAlert(V3TestCase):
    def test_drop_measured_against_a_record_at_least_24h_old(self):
        service, store = self.make_service(retention_seconds=48 * 3600)

        sub = self.domain.PriceAlertSubscription(
            "sub2", "u2", "p2", percentage_drop=20.0,
            channel=self.domain.Channel.EMAIL)
        service.subscribe(sub)

        old_time = self.clock.now_sec() - (25 * 60 * 60)  # 25 hours ago
        service.on_price_update("p2", "m2", self.domain.PriceRecord(old_time, 1000, True))

        service.on_price_update("p2", "m2", self.domain.PriceRecord(self.clock.now_sec(), 900, True))
        self.assertEqual(len(self.adapter.sent_messages), 0)

        self.clock.advance(1)
        service.on_price_update("p2", "m2", self.domain.PriceRecord(self.clock.now_sec(), 700, True))
        self.assertEqual(len(self.adapter.sent_messages), 1)


class TestV3IntegratedRateLimiting(V3TestCase):
    def test_second_dispatch_within_the_window_is_dropped(self):
        self.clock = MockClock(1000000)
        self.adapter = MockAdapter()
        dispatcher = self.dispatcher.RateLimitedDispatcher(
            {self.domain.Channel.EMAIL: self.adapter}, self.clock,
            rate_limit_window_sec=60)

        self.assertTrue(dispatcher.dispatch("sub3", "u3", self.domain.Channel.EMAIL, "msg1"))
        self.assertEqual(len(self.adapter.sent_messages), 1)

        self.assertFalse(dispatcher.dispatch("sub3", "u3", self.domain.Channel.EMAIL, "msg2"))
        self.assertEqual(len(self.adapter.sent_messages), 1)


class TestV3IntegratedUnsupportedChannel(V3TestCase):
    def test_dispatch_without_a_registered_adapter_fails(self):
        self.clock = MockClock(1000000)
        self.adapter = MockAdapter()
        dispatcher = self.dispatcher.RateLimitedDispatcher(
            {self.domain.Channel.EMAIL: self.adapter}, self.clock,
            rate_limit_window_sec=60)

        self.assertFalse(dispatcher.dispatch("sub4", "u4", self.domain.Channel.SMS, "msg"))


class TestV3Deduplication(V3TestCase):
    def test_identical_consecutive_tick_rejected_by_the_tracker(self):
        tracker = self.buffer.OptimizedPriceTracker(window_size=10)
        self.assertTrue(tracker.add_tick("p1", "m1", self.domain.PriceRecord(1000, 500, True)))
        self.assertFalse(tracker.add_tick("p1", "m1", self.domain.PriceRecord(1000, 500, True)))  # duplicate

        stats = tracker.get_stats("p1", "m1")
        self.assertEqual(stats["moving_average"], 500.0)

    def test_store_does_not_append_a_duplicate_tick(self):
        # Pinned as current behavior: v3 dedups identical consecutive ticks
        # (v2 stores both).
        service, store = self.make_service()
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 1500, True))
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 1500, True))
        self.assertEqual(len(store.get_history("p1", "m1")), 1)

    def test_same_price_at_a_new_timestamp_is_not_a_duplicate(self):
        tracker = self.buffer.OptimizedPriceTracker(window_size=10)
        self.assertTrue(tracker.add_tick("p1", "m1", self.domain.PriceRecord(1000, 500, True)))
        self.assertTrue(tracker.add_tick("p1", "m1", self.domain.PriceRecord(1001, 500, True)))
        stats = tracker.get_stats("p1", "m1")
        self.assertEqual(stats["moving_average"], 500.0)


class TestV3MovingAverageAndWindow(V3TestCase):
    def test_window_eviction_updates_the_moving_average(self):
        tracker = self.buffer.OptimizedPriceTracker(window_size=2)
        tracker.add_tick("p1", "m1", self.domain.PriceRecord(1000, 100, True))
        tracker.add_tick("p1", "m1", self.domain.PriceRecord(1001, 200, True))

        stats = tracker.get_stats("p1", "m1")
        self.assertEqual(stats["moving_average"], 150.0)

        # Push out the oldest.
        tracker.add_tick("p1", "m1", self.domain.PriceRecord(1002, 300, True))
        stats = tracker.get_stats("p1", "m1")
        self.assertEqual(stats["moving_average"], 250.0)  # (200 + 300) / 2

    def test_stats_for_an_unknown_product_are_none(self):
        tracker = self.buffer.OptimizedPriceTracker(window_size=10)
        stats = tracker.get_stats("p9", "m9")
        self.assertIsNone(stats["moving_average"])
        self.assertIsNone(stats["all_time_low"])
        self.assertIsNone(stats["current_price"])


class TestV3AllTimeLow(V3TestCase):
    def test_all_time_low_survives_window_eviction(self):
        tracker = self.buffer.OptimizedPriceTracker(window_size=2)
        tracker.add_tick("p1", "m1", self.domain.PriceRecord(1000, 500, True))
        tracker.add_tick("p1", "m1", self.domain.PriceRecord(1001, 200, True))
        tracker.add_tick("p1", "m1", self.domain.PriceRecord(1002, 800, True))

        stats = tracker.get_stats("p1", "m1")
        self.assertEqual(stats["all_time_low"], 200)


class TestV3ThreadSafety(V3TestCase):
    def test_concurrent_adds_keep_the_all_time_low(self):
        tracker = self.buffer.OptimizedPriceTracker(window_size=1000)

        def worker():
            for i in range(100):
                tracker.add_tick("p1", "m1", self.domain.PriceRecord(i, i * 10, True))

        threads = [threading.Thread(target=worker) for _ in range(10)]
        for t in threads:
            t.start()
        for t in threads:
            t.join()

        stats = tracker.get_stats("p1", "m1")
        self.assertEqual(stats["all_time_low"], 0)


if __name__ == '__main__':
    unittest.main()
