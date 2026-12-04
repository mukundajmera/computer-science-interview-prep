"""Tests for the v2-realistic CircuitBreaker: failure threshold, OPEN
short-circuiting, half-open probing, and recovery."""

import os
import sys
import time

import pytest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-realistic'))

from circuit_breaker import CircuitBreaker, State


def boom():
    raise RuntimeError("service down")


def test_failures_below_threshold_stay_closed():
    cb = CircuitBreaker("svc", failure_threshold=3, open_duration_seconds=30)
    calls = []

    def action():
        calls.append(1)
        raise RuntimeError("x")

    assert cb.call(action, lambda: "fb") == "fb"
    assert cb.call(action, lambda: "fb") == "fb"
    assert cb.state == State.CLOSED
    assert len(calls) == 2  # every call still reaches the action


def test_opens_at_threshold_and_short_circuits():
    cb = CircuitBreaker("svc", failure_threshold=3, open_duration_seconds=30)
    calls = []

    def action():
        calls.append(1)
        raise RuntimeError("x")

    for _ in range(3):
        assert cb.call(action, lambda: "fb") == "fb"
    assert cb.state == State.OPEN
    # OPEN: the action is never invoked, fallback is returned immediately.
    assert cb.call(action, lambda: "fb") == "fb"
    assert cb.call(action, lambda: "fb") == "fb"
    assert len(calls) == 3
    assert cb.state == State.OPEN


def test_closed_success_does_not_reset_failure_count():
    # Pinned as current behavior: the failure count is CUMULATIVE across
    # successes while CLOSED (only a HALF_OPEN success resets it). With
    # threshold 3: fail, succeed, fail, fail -> OPEN.
    cb = CircuitBreaker("svc", failure_threshold=3, open_duration_seconds=30)
    cb.call(boom, lambda: "fb")
    assert cb.call(lambda: "ok", lambda: "fb") == "ok"
    cb.call(boom, lambda: "fb")
    assert cb.state == State.CLOSED
    cb.call(boom, lambda: "fb")
    assert cb.state == State.OPEN


def test_half_open_after_duration_then_recovers_on_success():
    cb = CircuitBreaker("svc", failure_threshold=2, open_duration_seconds=0.1)
    cb.call(boom, lambda: "fb")
    cb.call(boom, lambda: "fb")
    assert cb.state == State.OPEN
    time.sleep(0.15)
    # Next call goes through as HALF_OPEN and a success closes the circuit.
    assert cb.call(lambda: "live", lambda: "fb") == "live"
    assert cb.state == State.CLOSED
    # Failure count was reset: one new failure does not reopen.
    cb.call(boom, lambda: "fb")
    assert cb.state == State.CLOSED


def test_half_open_failure_reopens():
    cb = CircuitBreaker("svc", failure_threshold=2, open_duration_seconds=0.1)
    cb.call(boom, lambda: "fb")
    cb.call(boom, lambda: "fb")
    assert cb.state == State.OPEN
    time.sleep(0.15)
    assert cb.call(boom, lambda: "fb") == "fb"  # probe fails
    assert cb.state == State.OPEN
    # And it short-circuits again until the next window.
    assert cb.call(lambda: "live", lambda: "fb") == "fb"
    assert cb.state == State.OPEN
