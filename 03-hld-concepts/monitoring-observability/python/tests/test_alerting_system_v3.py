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
