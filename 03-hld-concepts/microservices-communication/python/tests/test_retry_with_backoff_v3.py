"""Tests for the v3-production RetryWithBackoff: attempt budget, final
RuntimeError, and the exponential delay schedule (with jitter disabled)."""

import os
import sys
import time

import pytest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-production'))

from retry_with_backoff import RetryWithBackoff


def test_succeeds_after_transient_failures():
    retry = RetryWithBackoff(max_retries=3, initial_delay_ms=1, jitter_factor=0.0)
    attempts = []

    def flaky():
        attempts.append(1)
        if len(attempts) < 3:
            raise RuntimeError("transient")
        return "ok"

    assert retry.execute(flaky) == "ok"
    assert len(attempts) == 3


def test_exhausts_attempts_and_raises_runtime_error():
    retry = RetryWithBackoff(max_retries=3, initial_delay_ms=1, jitter_factor=0.0)
    attempts = []

    def always_fail():
        attempts.append(1)
        raise ValueError("nope")

    with pytest.raises(RuntimeError, match="All retries failed"):
        retry.execute(always_fail)
    assert len(attempts) == 3


def test_max_retries_one_means_single_attempt():
    retry = RetryWithBackoff(max_retries=1, initial_delay_ms=1, jitter_factor=0.0)
    attempts = []

    def always_fail():
        attempts.append(1)
        raise ValueError("nope")

    with pytest.raises(RuntimeError):
        retry.execute(always_fail)
    assert len(attempts) == 1


def test_jitter_applies_before_the_cap(monkeypatch):
    # random() == 1.0 with jitter_factor 0.5: raw sleep 10 + 5 = 15, capped 12.
    monkeypatch.setattr("random.random", lambda: 1.0)
    sleeps = []
    monkeypatch.setattr(time, "sleep", lambda s: sleeps.append(s))
    retry = RetryWithBackoff(max_retries=2, initial_delay_ms=10,
                             multiplier=2.0, max_delay_ms=12, jitter_factor=0.5)

    def always_fail():
        raise ValueError("nope")

    with pytest.raises(RuntimeError):
        retry.execute(always_fail)
    assert sleeps == [0.012]


def test_zero_jitter_factor_still_uses_plain_delay(monkeypatch):
    # random() == 0.0: no jitter, sleep is exactly the delay when under cap.
    monkeypatch.setattr("random.random", lambda: 0.0)
    sleeps = []
    monkeypatch.setattr(time, "sleep", lambda s: sleeps.append(s))
    retry = RetryWithBackoff(max_retries=2, initial_delay_ms=10,
                             multiplier=2.0, max_delay_ms=5000, jitter_factor=0.5)

    def always_fail():
        raise ValueError("nope")

    with pytest.raises(RuntimeError):
        retry.execute(always_fail)
    assert sleeps == [0.010]


def test_exponential_schedule_with_cap_and_no_sleep_after_final_attempt(monkeypatch):
    sleeps = []
    monkeypatch.setattr(time, "sleep", lambda s: sleeps.append(s))
    # jitter 0 makes the schedule deterministic; cap at 25ms.
    retry = RetryWithBackoff(max_retries=4, initial_delay_ms=10,
                             multiplier=2.0, max_delay_ms=25, jitter_factor=0.0)

    def always_fail():
        raise ValueError("nope")

    with pytest.raises(RuntimeError):
        retry.execute(always_fail)
    # Sleeps happen only between attempts (3 for 4 attempts): 10, 20, capped 25.
    assert sleeps == [0.010, 0.020, 0.025]
