"""Tests for the circuit-breaker v3-optimized track (slow-call rate, immutable state info)."""
import importlib.util
import os
import sys
import threading
import time

import pytest

_FOLDER = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "v3-optimized")
_NAMES = ("config", "circuit_breaker_state", "exceptions", "bucket", "circuit_breaker")


def _load():
    """Import the track's modules under their bare names, then restore sys.modules."""
    saved = {n: sys.modules.pop(n) for n in _NAMES if n in sys.modules}
    sys.path.insert(0, _FOLDER)
    try:
        spec = importlib.util.spec_from_file_location("circuit_breaker_v3_under_test", os.path.join(_FOLDER, "circuit_breaker.py"))
        module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        mine = {n: sys.modules[n] for n in _NAMES if n in sys.modules}
    finally:
        sys.path.remove(_FOLDER)
        for n in _NAMES:
            sys.modules.pop(n, None)
        sys.modules.update(saved)
    return module, mine


_CB_MODULE, _MODS = _load()
CircuitBreaker = _CB_MODULE.CircuitBreaker
CircuitBreakerConfig = _MODS["config"].CircuitBreakerConfig
CircuitBreakerState = _MODS["circuit_breaker_state"].CircuitBreakerState
CircuitBreakerOpenException = _MODS["exceptions"].CircuitBreakerOpenException


class Clock:
    def __init__(self, start=1000000.0):
        self.now = start

    def __call__(self):
        return self.now


def fail():
    raise RuntimeError("Fail")


def trip(cb):
    for _ in range(4):
        try:
            cb.execute(fail)
        except Exception:
            pass


def make(window=4, threshold=50, wait=1000, permits=2, slow_rate=50, slow_ms=1000):
    clock = Clock()
    cfg = CircuitBreakerConfig(threshold, window, wait, permits, slow_rate, slow_ms)
    return CircuitBreaker(cfg, clock=clock), clock


def slow_call(clock, ms):
    def call():
        clock.now += ms
        return "slow"
    return call


def test_v3_slow_calls_open_the_breaker_without_failures():
    cb, clock = make(threshold=100, slow_rate=50, slow_ms=500)
    assert cb.execute(slow_call(clock, 600)) == "slow"
    assert cb.state == CircuitBreakerState.OPEN


def test_v3_fast_calls_do_not_count_as_slow():
    cb, clock = make(threshold=100, slow_rate=50, slow_ms=500)
    for _ in range(5):
        cb.execute(slow_call(clock, 100))
    assert cb.state == CircuitBreakerState.CLOSED


def test_v3_call_exactly_at_the_slow_threshold_is_not_slow():
    cb, clock = make(threshold=100, slow_rate=50, slow_ms=500)
    cb.execute(slow_call(clock, 500))
    assert cb.state == CircuitBreakerState.CLOSED


def test_v3_slow_rate_is_computed_over_all_calls():
    cb, clock = make(threshold=100, slow_rate=50, slow_ms=500)
    cb.execute(lambda: "fast")
    cb.execute(lambda: "fast")
    cb.execute(lambda: "fast")
    cb.execute(slow_call(clock, 600))
    # 1 slow of 4 calls = 25 percent, below 50
    assert cb.state == CircuitBreakerState.CLOSED
    cb.execute(slow_call(clock, 600))
    cb.execute(slow_call(clock, 600))
    # 3 slow of 6 calls = 50 percent
    assert cb.state == CircuitBreakerState.OPEN


def test_v3_failures_still_open_the_breaker_and_fallback_runs():
    cb, clock = make()
    trip(cb)
    assert cb.state == CircuitBreakerState.OPEN
    assert cb.execute(lambda: "x", fallback=lambda e: "fb") == "fb"


def test_v3_half_open_success_closes_and_failure_reopens():
    cb, clock = make()
    trip(cb)
    clock.now += 1000.0
    assert cb.execute(lambda: "probe") == "probe"
    assert cb.state == CircuitBreakerState.CLOSED
    trip(cb)
    clock.now += 1000.0
    with pytest.raises(RuntimeError):
        cb.execute(fail)
    assert cb.state == CircuitBreakerState.OPEN


def test_v3_generation_increases_on_each_transition():
    cb, clock = make()
    assert cb.state_info.generation == 0
    trip(cb)
    opened = cb.state_info.generation
    assert opened >= 1
    clock.now += 1000.0
    cb.execute(lambda: "probe")
    assert cb.state_info.generation > opened


def test_v3_state_property_reads_the_current_state_info():
    cb, _ = make()
    assert cb.state is cb.state_info.state
    trip(cb)
    assert cb.state is cb.state_info.state == CircuitBreakerState.OPEN


def test_v3_default_clock_is_monotonic_milliseconds():
    cb = CircuitBreaker(CircuitBreakerConfig(50, 4, 1000, 2, 50, 1000))
    first = cb.clock()
    second = cb.clock()
    assert second >= first
    assert abs(first - time.monotonic() * 1000.0) < 5000.0


def test_v3_half_open_permit_limit():
    cb, clock = make(permits=1)
    trip(cb)
    clock.now += 1000.0
    cb._check_state()
    with pytest.raises(CircuitBreakerOpenException):
        cb._check_state()
