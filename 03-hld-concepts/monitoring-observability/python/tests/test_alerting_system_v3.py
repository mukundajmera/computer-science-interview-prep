"""Tests for the v3-production AlertingSystem (+ CardinalityGuard and
AlertWindowEvaluator): rule evaluation against live stats, comparators,
handler fan-out, and series-cardinality capping. The check loop is driven
synchronously via _check_rules() to avoid sleeping."""

import os
import sys

import pytest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-production'))

from alerting_system import (AlertRule, AlertingSystem, Comparator, Severity,
                             SimpleMetrics)
from alert_window_evaluator import AlertWindowEvaluator
from cardinality_guard import CardinalityGuard


def make_system():
    metrics = SimpleMetrics()
    system = AlertingSystem(metrics)
    fired = []
    system.add_handler(fired.append)
    return metrics, system, fired


def test_rule_fires_when_threshold_crossed():
    metrics, system, fired = make_system()
    system.add_rule(AlertRule(
        name="HighLatency", metric_name="latency", value_type="avg",
        comparator=Comparator.GREATER_THAN, threshold=100.0,
        severity=Severity.WARNING))
    metrics.record("latency", 50.0)
    system._check_rules()
    assert fired == []
    metrics.record("latency", 250.0)  # avg now 150 > 100
    system._check_rules()
    assert len(fired) == 1
    alert = fired[0]
    assert alert.rule_name == "HighLatency"
    assert alert.severity == Severity.WARNING
    assert "latency" in alert.message and "avg" in alert.message


def test_value_types_and_less_than_comparator():
    metrics, system, fired = make_system()
    system.add_rule(AlertRule(
        name="TooQuiet", metric_name="jobs", value_type="count",
        comparator=Comparator.LESS_THAN, threshold=2.0,
        severity=Severity.CRITICAL))
    system._check_rules()
    assert len(fired) == 1  # count 0 < 2
    assert fired[0].severity == Severity.CRITICAL
    metrics.record("jobs", 1.0)
    metrics.record("jobs", 1.0)
    system._check_rules()
    assert len(fired) == 1  # count 2 is not < 2: no new alert


def test_max_value_type_and_multiple_handlers():
    metrics, system, fired = make_system()
    also_fired = []
    system.add_handler(also_fired.append)
    system.add_rule(AlertRule(
        name="Spike", metric_name="cpu", value_type="max",
        comparator=Comparator.GREATER_THAN, threshold=90.0,
        severity=Severity.CRITICAL))
    metrics.record("cpu", 10.0)
    metrics.record("cpu", 95.0)
    metrics.record("cpu", 20.0)
    system._check_rules()
    assert len(fired) == 1
    assert also_fired == fired  # every handler gets every alert


def test_greater_than_boundary_does_not_fire_at_exact_threshold():
    metrics, system, fired = make_system()
    system.add_rule(AlertRule(
        name="Boundary", metric_name="latency", value_type="avg",
        comparator=Comparator.GREATER_THAN, threshold=100.0,
        severity=Severity.WARNING))
    metrics.record("latency", 100.0)
    system._check_rules()
    assert fired == []  # avg 100.0 is not > 100.0


def test_p99_value_type_uses_p99_not_avg():
    metrics, system, fired = make_system()
    system.add_rule(AlertRule(
        name="TailLatency", metric_name="latency", value_type="p99",
        comparator=Comparator.GREATER_THAN, threshold=99.5,
        severity=Severity.WARNING))
    for v in range(1, 101):
        metrics.record("latency", float(v))
    system._check_rules()
    # p99 = sorted[99] = 100 > 99.5 fires; the avg (50.5) or an off-by-one
    # p99 index (99) would both stay silent.
    assert len(fired) == 1
    assert "p99" in fired[0].message


def test_unknown_value_type_falls_back_to_avg():
    # Pinned as current behavior: an unrecognized value_type silently falls
    # back to avg (the dict.get default in _get_value_for_type).
    metrics, system, fired = make_system()
    system.add_rule(AlertRule(
        name="BogusHigh", metric_name="latency", value_type="bogus",
        comparator=Comparator.GREATER_THAN, threshold=50.0,
        severity=Severity.INFO))
    system.add_rule(AlertRule(
        name="BogusLow", metric_name="latency", value_type="bogus",
        comparator=Comparator.GREATER_THAN, threshold=30.0,
        severity=Severity.INFO))
    for v in (10.0, 10.0, 10.0, 100.0):  # avg 32.5, max/p99 100, count 4
        metrics.record("latency", v)
    system._check_rules()
    # avg 32.5 crosses only the 30.0 rule. A max/p99 fallback would fire
    # both rules; a zero fallback would fire neither.
    assert [a.rule_name for a in fired] == ["BogusLow"]


def test_no_dedup_or_for_duration_refires_each_check():
    # Pinned as current behavior: there is no for-duration or dedup
    # suppression - every check whose condition holds fires a fresh alert.
    metrics, system, fired = make_system()
    system.add_rule(AlertRule(
        name="High", metric_name="latency", value_type="avg",
        comparator=Comparator.GREATER_THAN, threshold=100.0,
        severity=Severity.WARNING))
    metrics.record("latency", 200.0)
    system._check_rules()
    system._check_rules()
    assert len(fired) == 2
    assert fired[0].rule_name == fired[1].rule_name == "High"


def test_alert_window_evaluator_and_cardinality_guard():
    evaluator = AlertWindowEvaluator()
    assert evaluator.should_fire(150.0, 100.0)
    assert not evaluator.should_fire(100.0, 100.0)  # strict >

    guard = CardinalityGuard(max_series=2)
    assert guard.accept("a")
    assert guard.accept("b")
    assert not guard.accept("c")  # cap reached
    assert guard.accept("a")  # known series always accepted
    assert not guard.accept("d")
