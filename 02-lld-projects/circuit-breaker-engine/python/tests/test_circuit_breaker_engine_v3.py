"""Unit tests for Circuit Breaker Engine v3-optimized (bulkhead, registry, listeners).

Compatible with both ``python3 -m unittest discover`` and ``python3 -m pytest``.
The clock is injected, so time moves by arithmetic and nothing sleeps.
"""

import importlib
import os
import sys
import threading
import unittest
from typing import List

V3_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "v3-optimized"))
if V3_DIR not in sys.path:
    sys.path.insert(0, V3_DIR)

# The v3 modules carry the _v3 suffix, so they never collide with the v1 modules
# the v1 test imports, or the v2 modules the v2 test imports, in one interpreter.
backoff_policy_v3 = importlib.import_module("backoff_policy_v3")
bulkhead_v3 = importlib.import_module("bulkhead_v3")
circuit_breaker_config_v3 = importlib.import_module("circuit_breaker_config_v3")
circuit_breaker_v3 = importlib.import_module("circuit_breaker_v3")
circuit_breaker_listener_v3 = importlib.import_module("circuit_breaker_listener_v3")
circuit_breaker_listener_v3 = importlib.import_module("circuit_breaker_listener_v3")
circuit_breaker_registry_v3 = importlib.import_module("circuit_breaker_registry_v3")
clock_v3 = importlib.import_module("clock_v3")
execution_wrapper_v3 = importlib.import_module("execution_wrapper_v3")
sleeper_v3 = importlib.import_module("sleeper_v3")

BackoffPolicy = backoff_policy_v3.BackoffPolicy
Bulkhead = bulkhead_v3.Bulkhead
BulkheadFullError = bulkhead_v3.BulkheadFullError
CircuitBreakerConfig = circuit_breaker_config_v3.CircuitBreakerConfig
CircuitBreakerListener = circuit_breaker_listener_v3.CircuitBreakerListener
CircuitBreakerListener = circuit_breaker_listener_v3.CircuitBreakerListener
CircuitBreakerRegistry = circuit_breaker_registry_v3.CircuitBreakerRegistry
ExecutionWrapper = execution_wrapper_v3.ExecutionWrapper


class FakeClock(clock_v3.Clock):
    def __init__(self, now_ms: int = 1000) -> None:
        self.now_ms = now_ms

    def current_time_millis(self) -> int:
        return self.now_ms


class TestCircuitBreakerEngineV3(unittest.TestCase):
    def setUp(self) -> None:
        self.clock = FakeClock()
        self.registry = CircuitBreakerRegistry(CircuitBreakerConfig(2, 5000), self.clock)

    def test_loaded_modules_are_the_v3_sources(self) -> None:
        self.assertTrue(
            circuit_breaker_registry_v3.__file__.endswith(
                os.path.join("v3-optimized", "circuit_breaker_registry_v3.py")
            )
        )
        self.assertTrue(
            bulkhead_v3.__file__.endswith(os.path.join("v3-optimized", "bulkhead_v3.py"))
        )

    def test_registry_returns_the_same_breaker_per_name(self) -> None:
        first = self.registry.get("payments")
        second = self.registry.get("payments")
        other = self.registry.get("search")

        self.assertIs(first, second, "the same name must give the same breaker")
        self.assertIsNot(first, other, "a different name must give a different breaker")
        self.assertEqual(len(self.registry.names), 2)
        self.assertEqual(first.name, "payments")

    def test_breakers_are_isolated_per_name(self) -> None:
        payments = self.registry.get("payments")
        search = self.registry.get("search")

        for _ in range(2):
            with self.assertRaises(RuntimeError):
                payments.execute(self._failing())

        self.assertEqual(payments.get_state_name(), "OPEN")
        self.assertEqual(search.get_state_name(), "CLOSED", "one dependency must not open another")
        self.assertEqual(search.get_consecutive_failure_count(), 0)

    def test_listener_gets_the_closed_to_open_transition(self) -> None:
        events: List[str] = []
        self.registry.add_listener(
            CircuitBreakerListener.of(
                lambda name, from_state, to_state: events.append(
                    "%s:%s->%s" % (name, from_state, to_state)
                )
            )
        )
        payments = self.registry.get("payments")

        for _ in range(2):
            with self.assertRaises(RuntimeError):
                payments.execute(self._failing())

        self.assertEqual(events, ["payments:CLOSED->OPEN"])

    def test_listener_gets_the_open_to_half_open_promotion(self) -> None:
        events: List[str] = []
        self.registry.add_listener(
            CircuitBreakerListener.of(
                lambda name, from_state, to_state: events.append(
                    "%s:%s->%s" % (name, from_state, to_state)
                )
            )
        )
        payments = self.registry.get("payments")

        for _ in range(2):
            with self.assertRaises(RuntimeError):
                payments.execute(self._failing())
        self.clock.now_ms += 5000

        self.assertEqual(payments.get_state_name(), "HALF_OPEN")
        self.assertEqual(events, ["payments:CLOSED->OPEN", "payments:OPEN->HALF_OPEN"])

    def test_removed_listener_stops_receiving(self) -> None:
        events: List[str] = []
        listener = CircuitBreakerListener.of(
            lambda name, from_state, to_state: events.append("%s:%s" % (name, to_state))
        )
        self.registry.add_listener(listener)
        payments = self.registry.get("payments")
        self.registry.remove_listener(listener)

        for _ in range(2):
            with self.assertRaises(RuntimeError):
                payments.execute(self._failing())

        self.assertEqual(payments.get_state_name(), "OPEN")
        self.assertEqual(events, [], "a removed listener must not be called")
        self.assertEqual(self.registry.listener_count, 0)

    def test_broken_listener_does_not_break_the_call_path(self) -> None:
        def broken(name, from_state, to_state):
            raise RuntimeError("listener is broken")

        self.registry.add_listener(CircuitBreakerListener.of(broken))
        events: List[str] = []
        self.registry.add_listener(
            CircuitBreakerListener.of(lambda name, from_state, to_state: events.append(name))
        )
        payments = self.registry.get("payments")

        for _ in range(2):
            with self.assertRaises(RuntimeError):
                payments.execute(self._failing())

        self.assertEqual(payments.get_state_name(), "OPEN")
        self.assertEqual(events, ["payments"], "a broken listener must not stop the next one")

    def test_bulkhead_rejects_when_full_and_is_not_a_breaker_failure(self) -> None:
        search = self.registry.get("search")
        bulkhead = Bulkhead(1)
        wrapper = ExecutionWrapper(search, BackoffPolicy.of(10, 40), sleeper_v3.no_sleeper(), 3, bulkhead)

        self.assertTrue(bulkhead.try_acquire(), "the test holds the only slot")

        with self.assertRaises(BulkheadFullError) as caught:
            wrapper.execute(lambda: "never runs")

        self.assertEqual(caught.exception.max_concurrent, 1)
        self.assertEqual(bulkhead.rejected_count, 1)
        self.assertEqual(search.get_state_name(), "CLOSED", "a rejection must not move the breaker")
        self.assertEqual(search.get_consecutive_failure_count(), 0)

        bulkhead.release()
        self.assertEqual(wrapper.execute(lambda: "ok"), "ok")

    def test_bulkhead_slot_is_released_after_success_and_after_failure(self) -> None:
        payments = self.registry.get("payments")
        bulkhead = Bulkhead(1)
        wrapper = ExecutionWrapper(payments, BackoffPolicy.of(10, 40), sleeper_v3.no_sleeper(), 1, bulkhead)

        self.assertEqual(wrapper.execute(lambda: "ok"), "ok")
        self.assertEqual(bulkhead.in_flight, 0, "a successful call must give the slot back")

        with self.assertRaises(RuntimeError):
            wrapper.execute(self._failing())
        self.assertEqual(bulkhead.in_flight, 0, "a failed call must give the slot back too")
        self.assertEqual(bulkhead.admitted_count, 2)

    def test_bulkhead_never_exceeds_its_limit_under_concurrency(self) -> None:
        bulkhead = Bulkhead(2)
        peak = {"value": 0}
        completed = {"value": 0}
        lock = threading.Lock()

        def worker():
            for _ in range(50):
                if bulkhead.try_acquire():
                    with lock:
                        peak["value"] = max(peak["value"], bulkhead.in_flight)
                        completed["value"] += 1
                    bulkhead.release()

        threads = [threading.Thread(target=worker) for _ in range(8)]
        for thread in threads:
            thread.start()
        for thread in threads:
            thread.join(5.0)

        self.assertLessEqual(peak["value"], 2, "in-flight calls must never exceed the limit")
        self.assertEqual(
            completed["value"] + bulkhead.rejected_count, 8 * 50,
            "every attempt was either admitted or rejected, never lost",
        )
        self.assertEqual(bulkhead.in_flight, 0)

    def test_direct_breaker_swallows_a_throwing_listener(self) -> None:
        direct = circuit_breaker_v3.CircuitBreaker(
            CircuitBreakerConfig(1, 5000),
            self.clock,
            name="direct",
            listener=CircuitBreakerListener.of(
                lambda name, from_state, to_state: (_ for _ in ()).throw(
                    RuntimeError("listener is broken")
                )
            ),
        )

        with self.assertRaises(RuntimeError) as caught:
            direct.execute(self._failing())

        self.assertEqual(str(caught.exception), "downstream is down",
                         "the call must surface the downstream failure, not the listener's")
        self.assertEqual(direct.get_state_name(), "OPEN", "the transition still happened")

    def test_bad_arguments_are_rejected(self) -> None:
        with self.assertRaises(ValueError):
            Bulkhead(0)
        with self.assertRaises(ValueError):
            self.registry.get(" ")
        with self.assertRaises(ValueError):
            self.registry.get(None)
        with self.assertRaises(ValueError):
            self.registry.add_listener(None)
        with self.assertRaises(ValueError):
            CircuitBreakerRegistry(None, self.clock)
        with self.assertRaises(RuntimeError):
            Bulkhead(1).release()

    @staticmethod
    def _failing():
        def action():
            raise RuntimeError("downstream is down")

        return action


if __name__ == "__main__":
    unittest.main()
