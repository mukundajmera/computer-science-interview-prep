"""Unit and concurrency tests for Circuit Breaker Engine v1-basic.

Compatible with both ``python3 -m unittest discover`` and ``python3 -m pytest``.
Uses an injectable fake clock so every test executes deterministically without sleeping.
"""

from concurrent.futures import ThreadPoolExecutor
import os
import sys
import threading
import unittest
from typing import List

sys.path.insert(
    0,
    os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "v1-basic")),
)

from circuit_breaker import CircuitBreaker
from circuit_breaker_config import CircuitBreakerConfig
from clock import Clock
from exceptions import CircuitBreakerOpenException
from execution_wrapper import ExecutionWrapper
from fallback_strategy import FallbackStrategy
from retry_strategy import RetryStrategy


class FakeClock(Clock):
    """Thread-safe fake millisecond clock for deterministic tests."""

    def __init__(self, initial_millis: int = 1000) -> None:
        self._lock = threading.Lock()
        self._now = initial_millis

    def current_time_millis(self) -> int:
        with self._lock:
            return self._now

    def advance_millis(self, delta_millis: int) -> None:
        with self._lock:
            self._now += delta_millis


class TestCircuitBreakerEngine(unittest.TestCase):
    """Behavior-identical test suite matching Java CircuitBreakerEngineTest."""

    def setUp(self) -> None:
        self.clock = FakeClock(1000)

    def _trip_circuit(self, cb: CircuitBreaker, failures: int) -> None:
        def boom() -> str:
            raise RuntimeError("trip")

        for _ in range(failures):
            with self.assertRaises(RuntimeError):
                cb.execute(boom)

    def test_starts_closed(self) -> None:
        cb = CircuitBreaker(CircuitBreakerConfig(3, 5000), self.clock)
        self.assertEqual("CLOSED", cb.get_state_name())
        self.assertEqual(0, cb.get_consecutive_failure_count())

    def test_consecutive_failures_below_threshold_stay_closed(self) -> None:
        cb = CircuitBreaker(CircuitBreakerConfig(3, 5000), self.clock)

        def boom() -> str:
            raise RuntimeError("boom")

        for _ in range(2):
            with self.assertRaises(RuntimeError):
                cb.execute(boom)

        self.assertEqual("CLOSED", cb.get_state_name())
        self.assertEqual(2, cb.get_consecutive_failure_count())

    def test_success_resets_failure_count(self) -> None:
        cb = CircuitBreaker(CircuitBreakerConfig(3, 5000), self.clock)

        def boom() -> str:
            raise RuntimeError("fail")

        with self.assertRaises(RuntimeError):
            cb.execute(boom)
        with self.assertRaises(RuntimeError):
            cb.execute(boom)
        self.assertEqual(2, cb.get_consecutive_failure_count())

        self.assertEqual("ok", cb.execute(lambda: "ok"))
        self.assertEqual("CLOSED", cb.get_state_name())
        self.assertEqual(0, cb.get_consecutive_failure_count())

    def test_reaching_threshold_opens_circuit(self) -> None:
        cb = CircuitBreaker(CircuitBreakerConfig(3, 5000), self.clock)
        self._trip_circuit(cb, 3)
        self.assertEqual("OPEN", cb.get_state_name())

    def test_open_rejects_fast_with_exception(self) -> None:
        cb = CircuitBreaker(CircuitBreakerConfig(2, 5000), self.clock)
        self._trip_circuit(cb, 2)

        invoked = [0]

        def action() -> str:
            invoked[0] += 1
            return "never"

        with self.assertRaises(CircuitBreakerOpenException):
            cb.execute(action)
        self.assertEqual(0, invoked[0])

    def test_open_with_fallback_returns_fallback(self) -> None:
        cb = CircuitBreaker(CircuitBreakerConfig(2, 5000), self.clock)
        self._trip_circuit(cb, 2)

        wrapper = ExecutionWrapper(cb)
        invoked = [0]

        def action() -> str:
            invoked[0] += 1
            return "primary"

        fallback = FallbackStrategy.from_callable(
            lambda cause: "fallback:" + type(cause).__name__
        )
        result = wrapper.execute(action, fallback)

        self.assertEqual("fallback:CircuitBreakerOpenException", result)
        self.assertEqual(0, invoked[0])

    def test_reset_timeout_moves_to_half_open_using_fake_clock(self) -> None:
        cb = CircuitBreaker(CircuitBreakerConfig(2, 5000), self.clock)
        self._trip_circuit(cb, 2)
        self.assertEqual("OPEN", cb.get_state_name())

        self.clock.advance_millis(4999)
        self.assertEqual("OPEN", cb.get_state_name())

        self.clock.advance_millis(1)
        self.assertEqual("HALF_OPEN", cb.get_state_name())

    def test_half_open_success_closes_circuit(self) -> None:
        cb = CircuitBreaker(CircuitBreakerConfig(2, 5000), self.clock)
        self._trip_circuit(cb, 2)
        self.clock.advance_millis(5000)

        self.assertEqual("recovered", cb.execute(lambda: "recovered"))
        self.assertEqual("CLOSED", cb.get_state_name())
        self.assertEqual(0, cb.get_consecutive_failure_count())

    def test_half_open_failure_reopens_and_restarts_timer(self) -> None:
        cb = CircuitBreaker(CircuitBreakerConfig(2, 5000), self.clock)
        self._trip_circuit(cb, 2)

        self.clock.advance_millis(5000)

        def fail_probe() -> str:
            raise RuntimeError("still unhealthy")

        with self.assertRaises(RuntimeError):
            cb.execute(fail_probe)
        self.assertEqual("OPEN", cb.get_state_name())

        self.clock.advance_millis(4999)
        self.assertEqual("OPEN", cb.get_state_name())

        self.clock.advance_millis(1)
        self.assertEqual("HALF_OPEN", cb.get_state_name())

    def test_limited_permitted_calls_in_half_open(self) -> None:
        cb = CircuitBreaker(CircuitBreakerConfig(2, 5000, 2), self.clock)
        self._trip_circuit(cb, 2)
        self.clock.advance_millis(5000)

        both_started = threading.Barrier(3)
        release_probes = threading.Event()

        def probe(label: str) -> str:
            both_started.wait(timeout=0.5)
            release_probes.wait(timeout=0.5)
            return label

        with ThreadPoolExecutor(max_workers=2) as pool:
            f1 = pool.submit(cb.execute, lambda: probe("probe-1"))
            f2 = pool.submit(cb.execute, lambda: probe("probe-2"))
            both_started.wait(timeout=0.5)

            with self.assertRaises(CircuitBreakerOpenException):
                cb.execute(lambda: "probe-3")

            release_probes.set()
            self.assertEqual("probe-1", f1.result(timeout=0.5))
            self.assertEqual("probe-2", f2.result(timeout=0.5))
            self.assertEqual("CLOSED", cb.get_state_name())

    def test_retries_happen_before_failure_is_recorded(self) -> None:
        cb = CircuitBreaker(CircuitBreakerConfig(2, 5000), self.clock)
        wrapper = ExecutionWrapper(cb, RetryStrategy.fixed(2))

        attempts = [0]

        def flaky() -> str:
            attempts[0] += 1
            if attempts[0] < 3:
                raise RuntimeError("transient")
            return "eventual-ok"

        self.assertEqual("eventual-ok", wrapper.execute(flaky))
        self.assertEqual(3, attempts[0])
        self.assertEqual(0, cb.get_consecutive_failure_count())
        self.assertEqual("CLOSED", cb.get_state_name())

        failing_attempts = [0]

        def always_fail() -> str:
            failing_attempts[0] += 1
            raise RuntimeError("persistent")

        with self.assertRaises(RuntimeError):
            wrapper.execute(always_fail)
        self.assertEqual(3, failing_attempts[0])
        self.assertEqual(1, cb.get_consecutive_failure_count())
        self.assertEqual("CLOSED", cb.get_state_name())

    def test_concurrent_calls_from_8_threads_keep_counts_consistent(self) -> None:
        threads = 8
        failures_per_thread = 5
        total_failures = threads * failures_per_thread
        cb = CircuitBreaker(
            CircuitBreakerConfig(total_failures + 1, 5000), self.clock
        )
        start_gate = threading.Event()

        def worker() -> None:
            start_gate.wait(timeout=0.5)
            for _ in range(failures_per_thread):
                try:
                    cb.execute(lambda: (_ for _ in ()).throw(RuntimeError("concurrent-fail")))
                except RuntimeError:
                    pass

        with ThreadPoolExecutor(max_workers=threads) as pool:
            futures = [pool.submit(worker) for _ in range(threads)]
            start_gate.set()
            for fut in futures:
                fut.result(timeout=0.5)

        self.assertEqual("CLOSED", cb.get_state_name())
        self.assertEqual(total_failures, cb.get_consecutive_failure_count())

        def trip_fail() -> str:
            raise RuntimeError("trip-fail")

        with self.assertRaises(RuntimeError):
            cb.execute(trip_fail)
        self.assertEqual("OPEN", cb.get_state_name())

    def test_concurrent_half_open_admits_only_configured_permits(self) -> None:
        threads = 8
        cb = CircuitBreaker(CircuitBreakerConfig(2, 5000, 1), self.clock)
        self._trip_circuit(cb, 2)
        self.clock.advance_millis(5000)

        start_gate = threading.Event()
        probe_in_flight = threading.Event()
        release_probe = threading.Event()
        count_lock = threading.Lock()
        admitted = [0]
        rejected = [0]
        rejected_done = threading.Event()

        def worker() -> None:
            start_gate.wait(timeout=0.5)
            try:
                def probe() -> str:
                    with count_lock:
                        admitted[0] += 1
                    probe_in_flight.set()
                    release_probe.wait(timeout=0.5)
                    return "ok"

                cb.execute(probe)
            except CircuitBreakerOpenException:
                with count_lock:
                    rejected[0] += 1
                    if rejected[0] == threads - 1:
                        rejected_done.set()

        with ThreadPoolExecutor(max_workers=threads) as pool:
            futures: List = [pool.submit(worker) for _ in range(threads)]
            start_gate.set()
            self.assertTrue(probe_in_flight.wait(timeout=0.5))
            rejected_done.wait(timeout=0.3)
            release_probe.set()
            for fut in futures:
                fut.result(timeout=0.5)

        self.assertEqual(1, admitted[0])
        self.assertEqual(threads - 1, rejected[0])
        self.assertEqual("CLOSED", cb.get_state_name())

    def test_invalid_config_rejected(self) -> None:
        with self.assertRaises(ValueError):
            CircuitBreakerConfig(0, 1000)
        with self.assertRaises(ValueError):
            CircuitBreakerConfig(1, 0)
        with self.assertRaises(ValueError):
            CircuitBreakerConfig(1, 1000, 0)
        with self.assertRaises(ValueError):
            RetryStrategy.fixed(-1)


if __name__ == "__main__":
    unittest.main()
