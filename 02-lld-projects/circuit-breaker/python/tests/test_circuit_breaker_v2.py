"""Tests for the circuit-breaker v2-extended track (sliding window, half-open permits, generations)."""
import importlib.util
import os
import sys
import threading
import time

import pytest

_FOLDER = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "v2-extended")
_NAMES = ("config", "circuit_breaker_state", "exceptions", "bucket", "circuit_breaker")


def _load():
    """Import the track's modules under their bare names, then restore sys.modules."""
    saved = {n: sys.modules.pop(n) for n in _NAMES if n in sys.modules}
    sys.path.insert(0, _FOLDER)
    try:
        spec = importlib.util.spec_from_file_location("circuit_breaker_v2_under_test", os.path.join(_FOLDER, "circuit_breaker.py"))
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


def test_monotonic_state_transitions_and_half_open_probes():

    virtual_time = [1000000.0]
    def clock_stub():
        return virtual_time[0]

    config = CircuitBreakerConfig(50, 4, 1000, 2, 50, 1000)
    cb = CircuitBreaker(config, clock=clock_stub)

    def fail_call():
        raise RuntimeError("Fail")

    for _ in range(4):
        try:
            cb.execute(fail_call)
        except Exception:
            pass

    assert cb.state == CircuitBreakerState.OPEN

    # Elapse enough time for OPEN -> HALF_OPEN
    virtual_time[0] += 1100.0

    executed_in_half_open = 0
    rejected_by_half_open = 0
    lock = threading.Lock()
    
    start_event = threading.Event()
    
    def slow_fail_call():
        nonlocal executed_in_half_open
        with lock:
            executed_in_half_open += 1
        time.sleep(0.5)
        raise RuntimeError("Fail")

    def run_thread():
        nonlocal rejected_by_half_open
        start_event.wait()
        try:
            cb.execute(slow_fail_call)
        except CircuitBreakerOpenException:
            with lock:
                rejected_by_half_open += 1
        except Exception:
            pass

    threads = [threading.Thread(target=run_thread) for _ in range(8)]
    for t in threads:
        t.start()
        
    start_event.set()
    
    for t in threads:
        t.join()

    assert executed_in_half_open == 2
    assert rejected_by_half_open == 6
    assert cb.state == CircuitBreakerState.OPEN

def test_stale_closed_callback_does_not_affect_open_state():

    virtual_time = [1000000.0]
    def clock_stub():
        return virtual_time[0]

    config = CircuitBreakerConfig(50, 4, 1000, 2, 50, 1000)
    cb = CircuitBreaker(config, clock=clock_stub)

    slow_call_started = threading.Event()
    fast_failures_finished = threading.Event()

    def slow_call():
        slow_call_started.set()
        fast_failures_finished.wait()
        return "Slow Success"

    def run_slow():
        try:
            cb.execute(slow_call)
        except Exception:
            pass

    slow_thread = threading.Thread(target=run_slow)
    slow_thread.start()

    slow_call_started.wait()

    def fail_call():
        raise RuntimeError("Fail")

    for _ in range(4):
        try:
            cb.execute(fail_call)
        except Exception:
            pass

    assert cb.state == CircuitBreakerState.OPEN

    fast_failures_finished.set()
    slow_thread.join()

    # The slow success should not have transitioned the state or reset metrics for the new OPEN generation
    assert cb.state == CircuitBreakerState.OPEN


def make(window=4, threshold=50, wait=1000, permits=2, clock=None):
    clock = clock or Clock()
    return CircuitBreaker(CircuitBreakerConfig(threshold, window, wait, permits, 50, 1000), clock=clock), clock


def test_v2_stays_closed_on_successes():
    cb, _ = make()
    for _ in range(10):
        assert cb.execute(lambda: "ok") == "ok"
    assert cb.state == CircuitBreakerState.CLOSED


def test_v2_opens_and_rejects_without_calling_the_function():
    cb, _ = make()
    trip(cb)
    assert cb.state == CircuitBreakerState.OPEN
    calls = []
    with pytest.raises(CircuitBreakerOpenException):
        cb.execute(lambda: calls.append(1))
    assert calls == []


def test_v2_fallback_handles_open_and_failures():
    cb, _ = make()
    assert cb.execute(fail, fallback=lambda e: "fb") == "fb"
    trip(cb)
    assert cb.execute(lambda: "never", fallback=lambda e: type(e).__name__) == "CircuitBreakerOpenException"


def test_v2_half_open_success_closes_and_resets_window():
    cb, clock = make()
    trip(cb)
    clock.now += 1000.0
    assert cb.execute(lambda: "probe") == "probe"
    assert cb.state == CircuitBreakerState.CLOSED
    assert cb._calculate_failure_rate() == 0


def test_v2_half_open_failure_reopens():
    cb, clock = make()
    trip(cb)
    clock.now += 1000.0
    with pytest.raises(RuntimeError):
        cb.execute(fail)
    assert cb.state == CircuitBreakerState.OPEN
    with pytest.raises(CircuitBreakerOpenException):
        cb.execute(lambda: "x")


def test_v2_wait_boundary_is_inclusive():
    cb, clock = make()
    trip(cb)
    clock.now += 999.0
    with pytest.raises(CircuitBreakerOpenException):
        cb.execute(lambda: "x")
    clock.now += 1.0
    assert cb.execute(lambda: "x") == "x"


def test_v2_half_open_permit_limit_without_threads():
    cb, clock = make(permits=1)
    trip(cb)
    clock.now += 1000.0
    cb._check_state()
    with pytest.raises(CircuitBreakerOpenException) as info:
        cb._check_state()
    assert "No permits left" in str(info.value)


def test_v2_failure_rate_ignores_buckets_outside_the_window():
    cb, clock = make(window=4, threshold=100)
    cb.execute(lambda: "ok")
    clock.now += 10000.0
    cb.execute(lambda: "ok")
    assert cb._calculate_failure_rate() == 0
    assert len(cb.buckets) == 4


def test_v2_opens_on_the_first_failure_with_no_minimum_calls():
    # Pinned as current behavior: one failed call is a 100 percent failure rate, so a 50 percent threshold trips at once.
    cb, _ = make()
    with pytest.raises(RuntimeError):
        cb.execute(fail)
    assert cb.state == CircuitBreakerState.OPEN


def test_v2_open_exceptions_are_not_counted_as_failures():
    cb, clock = make(threshold=100)
    cb.execute(lambda: "ok")
    cb.execute(lambda: (_ for _ in ()).throw(CircuitBreakerOpenException("inner")), fallback=lambda e: None)
    assert cb._calculate_failure_rate() == 0
