"""Tests for the v2-only features: typed alerts, rate-limit windows,
per-sink error isolation, and per-rule statistics (AT-095).

These fail on the old v2 (a copy of v1): no AlertType, no Alert history,
no max_alerts_per_window, no get_rule_stats.
"""
import sys
import os

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-extended')))
for module_name in ["models", "engine"]:
    sys.modules.pop(module_name, None)

from models import (Tick, AlertRule, AlertType, PriceCondition, Operator, Sink)
from engine import AlertEngine


class MockSink(Sink):
    def __init__(self):
        self.alerts = []

    def send(self, rule, tick):
        self.alerts.append((rule.rule_id, tick.price))


class FailingSink(Sink):
    def send(self, rule, tick):
        raise RuntimeError("sink down")


def _price_rule(rule_id="r1", symbol="AAPL", threshold=100.0, cooldown_ms=0,
                sinks=None, **kwargs):
    return AlertRule(rule_id, symbol,
                     PriceCondition(threshold, Operator.GREATER_THAN),
                     cooldown_ms, sinks if sinks is not None else [MockSink()],
                     **kwargs)


def test_typed_alert_recorded_in_history():
    engine = AlertEngine()
    sink = MockSink()
    rule = _price_rule(sinks=[sink], alert_type=AlertType.PRICE_THRESHOLD)
    engine.add_rule(rule)

    engine.process_tick(Tick("AAPL", 120.0, 100, 1000))

    history = engine.get_alert_history("r1")
    assert len(history) == 1
    alert = history[0]
    assert alert.alert_id == "r1-1"
    assert alert.alert_type == AlertType.PRICE_THRESHOLD
    assert alert.price == 120.0
    assert "PRICE_THRESHOLD" in alert.message()


def test_rate_limit_window_suppresses_excess_alerts():
    engine = AlertEngine()
    sink = MockSink()
    rule = _price_rule(sinks=[sink], max_alerts_per_window=2, window_ms=10000)
    engine.add_rule(rule)

    engine.process_tick(Tick("AAPL", 120.0, 100, 1000))  # 1st: fires
    engine.process_tick(Tick("AAPL", 121.0, 100, 2000))  # 2nd: fires
    engine.process_tick(Tick("AAPL", 122.0, 100, 3000))  # 3rd: suppressed
    assert len(sink.alerts) == 2

    # After the window slides past the first two, a new alert fires again.
    engine.process_tick(Tick("AAPL", 123.0, 100, 13000))
    assert len(sink.alerts) == 3

    stats = engine.get_rule_stats("r1")
    assert stats.trigger_count == 3
    assert stats.suppressed_count == 1
    assert stats.last_trigger_time == 13000


def test_cooldown_still_suppresses_and_counts():
    engine = AlertEngine()
    sink = MockSink()
    rule = _price_rule(sinks=[sink], cooldown_ms=5000)
    engine.add_rule(rule)

    engine.process_tick(Tick("AAPL", 120.0, 100, 1000))  # fires
    engine.process_tick(Tick("AAPL", 121.0, 100, 2000))  # inside cooldown
    engine.process_tick(Tick("AAPL", 122.0, 100, 7000))  # outside cooldown
    assert len(sink.alerts) == 2
    assert engine.get_rule_stats("r1").suppressed_count == 1


def test_failing_sink_does_not_block_others():
    engine = AlertEngine()
    good_sink = MockSink()
    rule = _price_rule(sinks=[FailingSink(), good_sink])
    engine.add_rule(rule)

    engine.process_tick(Tick("AAPL", 120.0, 100, 1000))

    assert len(good_sink.alerts) == 1
    stats = engine.get_rule_stats("r1")
    assert stats.trigger_count == 1
    assert stats.sink_failures == 1


def test_default_rule_has_composite_type_and_no_rate_limit():
    engine = AlertEngine()
    sink = MockSink()
    rule = _price_rule(sinks=[sink])  # v1 constructor shape
    engine.add_rule(rule)

    engine.process_tick(Tick("AAPL", 120.0, 100, 1000))
    assert rule.alert_type == AlertType.COMPOSITE
    assert engine.get_alert_history("r1")[0].alert_type == AlertType.COMPOSITE
