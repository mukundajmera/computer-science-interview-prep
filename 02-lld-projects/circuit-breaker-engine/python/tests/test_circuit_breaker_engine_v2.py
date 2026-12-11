"""Unit tests for Circuit Breaker Engine v2-extended (backoff retry and fallback chain).

Compatible with both ``python3 -m unittest discover`` and ``python3 -m pytest``.
Every wait is recorded instead of taken and the random source is a constant, so
the whole class runs deterministically without sleeping.
"""

import importlib
import os
import sys
import unittest
from typing import List

V2_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "v2-extended"))
if V2_DIR not in sys.path:
    sys.path.insert(0, V2_DIR)

# The v2 modules carry the _v2 suffix, so they never collide with the v1 modules
# the v1 test imports from ../v1-basic in the same interpreter.
backoff_policy_v2 = importlib.import_module("backoff_policy_v2")
circuit_breaker_v2 = importlib.import_module("circuit_breaker_v2")
circuit_breaker_config_v2 = importlib.import_module("circuit_breaker_config_v2")
clock_v2 = importlib.import_module("clock_v2")
exceptions_v2 = importlib.import_module("exceptions_v2")
execution_wrapper_v2 = importlib.import_module("execution_wrapper_v2")
fallback_chain_v2 = importlib.import_module("fallback_chain_v2")
sleeper_v2 = importlib.import_module("sleeper_v2")

BackoffPolicy = backoff_policy_v2.BackoffPolicy
CircuitBreaker = circuit_breaker_v2.CircuitBreaker
CircuitBreakerConfig = circuit_breaker_config_v2.CircuitBreakerConfig
CircuitBreakerOpenException = exceptions_v2.CircuitBreakerOpenException
ExecutionWrapper = execution_wrapper_v2.ExecutionWrapper
FallbackChain = fallback_chain_v2.FallbackChain
FallbackExhaustedError = fallback_chain_v2.FallbackExhaustedError


class FakeClock(clock_v2.Clock):
    """Fake millisecond clock so no test depends on wall-clock time."""

    def __init__(self, now_ms: int = 1000) -> None:
        self.now_ms = now_ms

    def current_time_millis(self) -> int:
        return self.now_ms


class TestCircuitBreakerEngineV2(unittest.TestCase):
    def setUp(self) -> None:
        self.clock = FakeClock()

    def _breaker(self, failure_threshold: int) -> CircuitBreaker:
        return CircuitBreaker(CircuitBreakerConfig(failure_threshold, 5000), self.clock)

    def test_loaded_modules_are_the_v2_sources(self) -> None:
        self.assertTrue(
            circuit_breaker_v2.__file__.endswith(os.path.join("v2-extended", "circuit_breaker_v2.py"))
        )
        self.assertTrue(
            backoff_policy_v2.__file__.endswith(os.path.join("v2-extended", "backoff_policy_v2.py"))
        )

    def test_backoff_doubles_until_the_cap(self) -> None:
        policy = BackoffPolicy.of(100, 400)

        self.assertEqual(policy.delay_ms(1), 100)
        self.assertEqual(policy.delay_ms(2), 200)
        self.assertEqual(policy.delay_ms(3), 400)
        self.assertEqual(policy.delay_ms(4), 400, "the cap holds no matter how many retries")
        self.assertEqual(policy.delay_ms(60), 400)

    def test_jitter_stays_inside_the_configured_band(self) -> None:
        no_jitter = BackoffPolicy(100, 400, 0.0, lambda: 1.0)
        full_jitter = BackoffPolicy(100, 400, 0.5, lambda: 1.0)
        half_random = BackoffPolicy(100, 400, 0.5, lambda: 0.5)

        self.assertEqual(no_jitter.delay_ms(1), 100, "a zero ratio ignores the random source")
        self.assertEqual(full_jitter.delay_ms(1), 150)
        self.assertEqual(full_jitter.delay_ms(3), 600, "400 capped plus 50% jitter")
        self.assertEqual(half_random.delay_ms(1), 125)
        self.assertEqual(half_random.delay_ms(2), 250)

    def test_retries_stop_when_the_breaker_opens(self) -> None:
        delays: List[int] = []
        breaker = self._breaker(2)
        wrapper = ExecutionWrapper(
            breaker, BackoffPolicy.of(100, 400), sleeper_v2.recording_sleeper(delays), 5
        )
        attempts = {"count": 0}

        def always_fails():
            attempts["count"] += 1
            raise RuntimeError("downstream is down")

        with self.assertRaises(CircuitBreakerOpenException):
            wrapper.execute(always_fails)

        self.assertEqual(attempts["count"], 2, "no attempt may be made once the breaker is OPEN")
        self.assertEqual(len(delays), 1, "only the wait before the second attempt was taken")
        self.assertEqual(breaker.get_state_name(), "OPEN")

    def test_successful_retry_resets_the_failure_count(self) -> None:
        delays: List[int] = []
        breaker = self._breaker(5)
        wrapper = ExecutionWrapper(
            breaker, BackoffPolicy.of(100, 400), sleeper_v2.recording_sleeper(delays), 3
        )
        attempts = {"count": 0}

        def flaky():
            attempts["count"] += 1
            if attempts["count"] == 1:
                raise RuntimeError("transient")
            return "ok"

        self.assertEqual(wrapper.execute(flaky), "ok")
        self.assertEqual(attempts["count"], 2)
        self.assertEqual(delays, [100])
        self.assertEqual(breaker.get_consecutive_failure_count(), 0)
        self.assertEqual(breaker.get_state_name(), "CLOSED")

    def test_fallback_chain_tries_steps_in_order(self) -> None:
        calls: List[str] = []

        def cache(cause):
            calls.append("cache")
            return "cached"

        def default(cause):
            calls.append("default")
            return "default"

        chain = FallbackChain([("cache", cache), ("default", default)])
        wrapper = ExecutionWrapper(
            self._breaker(5), BackoffPolicy.of(100, 400), sleeper_v2.no_sleeper(), 2
        )

        def boom():
            raise RuntimeError("boom")

        self.assertEqual(wrapper.execute(boom, chain), "cached")
        self.assertEqual(calls, ["cache"], "the first answer wins, the rest are not tried")

    def test_fallback_chain_skips_a_step_that_raises(self) -> None:
        def broken(cause):
            raise RuntimeError("cache is down too")

        chain = FallbackChain([("cache", broken), ("static", lambda cause: "static-default")])
        wrapper = ExecutionWrapper(
            self._breaker(5), BackoffPolicy.of(100, 400), sleeper_v2.no_sleeper(), 1
        )

        def boom():
            raise RuntimeError("boom")

        self.assertEqual(wrapper.execute(boom, chain), "static-default")

    def test_fallback_chain_reports_what_it_tried(self) -> None:
        def broken(name):
            def step(cause):
                raise RuntimeError(name + " down")

            return step

        chain = FallbackChain([("cache", broken("cache")), ("static", broken("static"))])

        with self.assertRaises(FallbackExhaustedError) as caught:
            chain.execute(RuntimeError("original"))

        self.assertEqual(caught.exception.attempted, ["cache", "static"])
        self.assertEqual(len(caught.exception.fallback_failures), 2)
        self.assertEqual(str(caught.exception.cause), "original")

    def test_empty_fallback_chain_is_exhausted_immediately(self) -> None:
        with self.assertRaises(FallbackExhaustedError):
            FallbackChain.empty().execute(RuntimeError("x"))

    def test_bad_arguments_are_rejected(self) -> None:
        with self.assertRaises(ValueError):
            BackoffPolicy(0, 100)
        with self.assertRaises(ValueError):
            BackoffPolicy(200, 100)
        with self.assertRaises(ValueError):
            BackoffPolicy(100, 200, 1.5)
        with self.assertRaises(ValueError):
            BackoffPolicy.of(100, 200).delay_ms(0)
        with self.assertRaises(ValueError):
            ExecutionWrapper(self._breaker(1), BackoffPolicy.of(100, 200), sleeper_v2.no_sleeper(), 0)
        with self.assertRaises(ValueError):
            FallbackChain().then(" ", lambda cause: "x")


if __name__ == "__main__":
    unittest.main()
