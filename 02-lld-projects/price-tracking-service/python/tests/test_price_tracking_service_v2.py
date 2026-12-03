"""
Tests for the v2-extended track of price-tracking-service (Python).

v2 adds the PriceService (threshold and percentage-drop alert subscriptions
with exactly-once-per-crossing state), the RateLimitedDispatcher with
ChannelAdapters, retention cleanup in InMemoryPriceHistoryStore, and the
PriceCollector polling loop. Every class reloads the v2 modules with a purge
loader so the version under test is always v2-extended.
"""
import importlib
import os
import sys
import unittest

V2_PATH = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-extended'))
PRICE_MODULES = ['domain', 'price_tracker', 'dispatcher', 'price_service',
                 'price_collector', 'ring_buffer']


def load_v2():
    while V2_PATH in sys.path:
        sys.path.remove(V2_PATH)
    sys.path.insert(0, V2_PATH)
    for name in PRICE_MODULES:
        sys.modules.pop(name, None)
    return (importlib.import_module('domain'),
            importlib.import_module('dispatcher'),
            importlib.import_module('price_service'),
            importlib.import_module('price_collector'))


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


class V2TestCase(unittest.TestCase):
    def setUp(self):
        self.domain, self.dispatcher, self.service, self.collector = load_v2()

    def make_service(self, retention_seconds=3600, rate_limit_window_sec=60):
        self.clock = MockClock(1000000)
        self.adapter = MockAdapter()
        dispatcher = self.dispatcher.RateLimitedDispatcher(
            {self.domain.Channel.EMAIL: self.adapter}, self.clock,
            rate_limit_window_sec=rate_limit_window_sec)
        store = self.service.InMemoryPriceHistoryStore(
            retention_seconds=retention_seconds, clock=self.clock)
        return self.service.PriceService(store, dispatcher), store


class TestV2ThresholdAlertAndUnsubscribe(V2TestCase):
    def test_crossing_alerting_is_exactly_once_per_crossing(self):
        service, store = self.make_service()

        sub = self.domain.PriceAlertSubscription(
            "sub1", "u1", "p1", threshold_price=1000,
            channel=self.domain.Channel.EMAIL)
        service.subscribe(sub)

        # Initial price above threshold.
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 1200, True))
        self.assertEqual(len(self.adapter.sent_messages), 0)

        # Price drops below threshold - triggers an alert.
        self.clock.advance(10)
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 900, True))
        self.assertEqual(len(self.adapter.sent_messages), 1)

        # Price stays below threshold - no new alert (crossing logic).
        self.clock.advance(70)  # past the rate limit
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 800, True))
        self.assertEqual(len(self.adapter.sent_messages), 1)

        # Price goes above threshold.
        self.clock.advance(10)
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 1100, True))
        self.assertEqual(len(self.adapter.sent_messages), 1)

        # Price drops below threshold again - triggers a second alert.
        self.clock.advance(10)
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 950, True))
        self.assertEqual(len(self.adapter.sent_messages), 2)

        # Unsubscribe: further drops send nothing.
        service.unsubscribe("sub1")
        self.clock.advance(10)
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 850, True))
        self.assertEqual(len(self.adapter.sent_messages), 2)

    def test_price_exactly_at_the_threshold_does_not_alert(self):
        # Pinned as current behavior: the threshold check is strictly <,
        # so a price equal to the threshold is not a crossing.
        service, store = self.make_service()
        sub = self.domain.PriceAlertSubscription(
            "sub6", "u6", "p6", threshold_price=1000,
            channel=self.domain.Channel.EMAIL)
        service.subscribe(sub)

        service.on_price_update("p6", "m6", self.domain.PriceRecord(self.clock.now_sec(), 1000, True))
        self.assertEqual(len(self.adapter.sent_messages), 0)


class TestV2OutOfOrderTimestampsAndRetention(V2TestCase):
    def test_older_tick_rejected_and_old_history_cleaned(self):
        service, store = self.make_service()

        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 1200, True))

        # Out-of-order timestamp (earlier than the newest record).
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec() - 100, 900, True))
        self.assertEqual(store.get_current_price("p1", "m1"), 1200)

        # Fast forward 2 hours, past the 1-hour retention.
        self.clock.advance(7200)
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 1100, True))

        self.assertEqual(len(store.get_history("p1", "m1")), 1)
        self.assertEqual(store.get_current_price("p1", "m1"), 1100)

    def test_record_exactly_at_the_retention_cutoff_is_kept(self):
        # Pinned as current behavior: cleanup keeps records with
        # timestamp >= now - retention, so a record exactly at the cutoff
        # survives.
        service, store = self.make_service()
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 1200, True))
        self.clock.advance(3600)  # old record now exactly at the cutoff
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 1100, True))
        self.assertEqual(len(store.get_history("p1", "m1")), 2)


class TestV2PriceCollector(V2TestCase):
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


class TestV2PercentageDropAlert(V2TestCase):
    def test_drop_measured_against_a_record_at_least_24h_old(self):
        service, store = self.make_service(retention_seconds=48 * 3600)

        sub = self.domain.PriceAlertSubscription(
            "sub2", "u2", "p2", percentage_drop=20.0,
            channel=self.domain.Channel.EMAIL)
        service.subscribe(sub)

        old_time = self.clock.now_sec() - (25 * 60 * 60)  # 25 hours ago
        service.on_price_update("p2", "m2", self.domain.PriceRecord(old_time, 1000, True))

        # 10% drop does not trigger.
        service.on_price_update("p2", "m2", self.domain.PriceRecord(self.clock.now_sec(), 900, True))
        self.assertEqual(len(self.adapter.sent_messages), 0)

        # 30% drop from the 25h-old record triggers.
        self.clock.advance(1)
        service.on_price_update("p2", "m2", self.domain.PriceRecord(self.clock.now_sec(), 700, True))
        self.assertEqual(len(self.adapter.sent_messages), 1)

    def test_exact_percentage_boundary_triggers(self):
        # Pinned as current behavior: the drop check is >=, so a drop of
        # exactly percentage_drop triggers.
        service, store = self.make_service(retention_seconds=48 * 3600)

        sub = self.domain.PriceAlertSubscription(
            "sub5", "u5", "p5", percentage_drop=50.0,
            channel=self.domain.Channel.EMAIL)
        service.subscribe(sub)

        old_time = self.clock.now_sec() - (25 * 60 * 60)
        service.on_price_update("p5", "m5", self.domain.PriceRecord(old_time, 1000, True))
        self.clock.advance(1)
        service.on_price_update("p5", "m5", self.domain.PriceRecord(self.clock.now_sec(), 500, True))
        self.assertEqual(len(self.adapter.sent_messages), 1)


class TestV2RateLimiting(V2TestCase):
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

    def test_dispatch_at_exactly_the_window_boundary_is_allowed(self):
        # Pinned as current behavior: the rate-limit check is
        # (now - last_sent) < window, so a send exactly window seconds after
        # the last one goes through.
        self.clock = MockClock(1000000)
        self.adapter = MockAdapter()
        dispatcher = self.dispatcher.RateLimitedDispatcher(
            {self.domain.Channel.EMAIL: self.adapter}, self.clock,
            rate_limit_window_sec=60)

        self.assertTrue(dispatcher.dispatch("sub3", "u3", self.domain.Channel.EMAIL, "msg1"))
        self.clock.advance(60)
        self.assertTrue(dispatcher.dispatch("sub3", "u3", self.domain.Channel.EMAIL, "msg2"))
        self.assertEqual(len(self.adapter.sent_messages), 2)


class TestV2UnsupportedChannel(V2TestCase):
    def test_dispatch_without_a_registered_adapter_fails(self):
        self.clock = MockClock(1000000)
        self.adapter = MockAdapter()
        dispatcher = self.dispatcher.RateLimitedDispatcher(
            {self.domain.Channel.EMAIL: self.adapter}, self.clock,
            rate_limit_window_sec=60)

        # SMS has no registered adapter.
        self.assertFalse(dispatcher.dispatch("sub4", "u4", self.domain.Channel.SMS, "msg"))

    def test_failed_dispatch_does_not_consume_the_rate_limit(self):
        # Pinned as current behavior: _last_sent is only written after a
        # successful send, so an unsupported channel does not rate-limit a
        # later supported one on the same subscription id.
        self.clock = MockClock(1000000)
        self.adapter = MockAdapter()
        dispatcher = self.dispatcher.RateLimitedDispatcher(
            {self.domain.Channel.EMAIL: self.adapter}, self.clock,
            rate_limit_window_sec=60)

        self.assertFalse(dispatcher.dispatch("sub4", "u4", self.domain.Channel.SMS, "msg"))
        self.assertTrue(dispatcher.dispatch("sub4", "u4", self.domain.Channel.EMAIL, "msg"))


class TestV2NoDeduplication(V2TestCase):
    def test_identical_consecutive_ticks_are_both_stored(self):
        # Pinned as current behavior: v2 appends every accepted tick;
        # deduplication only arrives in v3.
        service, store = self.make_service()
        record = self.domain.PriceRecord(self.clock.now_sec(), 1500, True)
        service.on_price_update("p1", "m1", record)
        service.on_price_update("p1", "m1", self.domain.PriceRecord(self.clock.now_sec(), 1500, True))
        self.assertEqual(len(store.get_history("p1", "m1")), 2)


if __name__ == '__main__':
    unittest.main()
