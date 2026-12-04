"""Tests for the v2-realistic TimeSeriesMetrics: windowed aggregation stats,
p99 index behavior, window expiry, and unknown metrics."""

import os
import sys
import time

import pytest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-realistic'))

from time_series_metrics import TimeSeriesMetrics


def test_stats_over_recorded_values():
    m = TimeSeriesMetrics(window_size_seconds=60)
    for v in (10.0, 20.0, 30.0):
        m.record("latency", v)
    stats = m.get_stats("latency")
    assert stats.count == 3
    assert stats.min == 10.0
    assert stats.max == 30.0
    assert stats.avg == 20.0
    # Pinned as current behavior: p99 is values[int(count * 0.99)], which for
    # small counts is the last (max) sample.
    assert stats.p99 == 30.0


def test_p99_index_pin_on_100_samples():
    m = TimeSeriesMetrics(window_size_seconds=60)
    for v in range(1, 101):
        m.record("m", float(v))
    stats = m.get_stats("m")
    # Pinned as current behavior: int(100 * 0.99) == 99, the last element:
    # p99 equals the max.
    assert stats.p99 == 100.0
    assert stats.count == 100


def test_stats_sort_values_regardless_of_insertion_order():
    m = TimeSeriesMetrics(window_size_seconds=60)
    for v in (30.0, 10.0, 20.0):
        m.record("latency", v)
    stats = m.get_stats("latency")
    assert stats.min == 10.0
    assert stats.max == 30.0
    assert stats.p99 == 30.0  # small-count p99 is the max


def test_window_expiry_drops_old_samples():
    m = TimeSeriesMetrics(window_size_seconds=0.05)
    m.record("m", 1.0)
    assert m.get_stats("m").count == 1
    time.sleep(0.08)
    stats = m.get_stats("m")
    assert stats.count == 0
    assert (stats.min, stats.max, stats.avg, stats.p99) == (0, 0, 0, 0)
    # A fresh recording starts a new window.
    m.record("m", 5.0)
    assert m.get_stats("m").count == 1
    assert m.get_stats("m").avg == 5.0


def test_unknown_metric_returns_zero_stats():
    m = TimeSeriesMetrics(window_size_seconds=60)
    stats = m.get_stats("never-recorded")
    assert (stats.count, stats.min, stats.max, stats.avg, stats.p99) == (0, 0, 0, 0, 0)


def test_metrics_are_independent_per_name():
    m = TimeSeriesMetrics(window_size_seconds=60)
    m.record("a", 1.0)
    m.record("b", 100.0)
    m.record("b", 200.0)
    assert m.get_stats("a").count == 1
    assert m.get_stats("b").count == 2
    assert m.get_stats("b").avg == 150.0
