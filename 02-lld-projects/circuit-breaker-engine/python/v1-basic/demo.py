"""Runnable demonstration of Circuit Breaker Engine v1-basic (mirrors Java demo)."""

import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from circuit_breaker import CircuitBreaker
from circuit_breaker_config import CircuitBreakerConfig
from clock import Clock
from execution_wrapper import ExecutionWrapper
from fallback_strategy import FallbackStrategy
from retry_strategy import RetryStrategy


class FakeClock(Clock):
    """Mutable millisecond clock for deterministic demos."""

    def __init__(self, initial_millis: int) -> None:
        self._now = initial_millis

    def current_time_millis(self) -> int:
        return self._now

    def advance_millis(self, delta_millis: int) -> None:
        self._now += delta_millis


def main() -> None:
    fake_clock = FakeClock(1000)
    config = CircuitBreakerConfig(
        failure_threshold=3,
        reset_timeout_ms=5000,
        permitted_calls_in_half_open=1,
    )
    breaker = CircuitBreaker(config, fake_clock)
    wrapper = ExecutionWrapper(breaker, RetryStrategy.fixed(1))
    fallback = FallbackStrategy.from_callable(
        lambda cause: "FALLBACK:" + type(cause).__name__
    )

    print("=== Circuit Breaker Engine v1-basic Demo ===")
    print("Initial state: " + breaker.get_state_name())

    flaky_attempts = [0]

    def flaky_call() -> str:
        flaky_attempts[0] += 1
        if flaky_attempts[0] == 1:
            raise RuntimeError("transient glitch")
        return "OK_AFTER_RETRY"

    retry_result = wrapper.execute(flaky_call)
    print(
        "Retry call result: {} | state={} | failures={}".format(
            retry_result,
            breaker.get_state_name(),
            breaker.get_consecutive_failure_count(),
        )
    )

    def failing_call() -> str:
        raise RuntimeError("downstream 503")

    for i in range(1, 4):
        try:
            breaker.execute(failing_call)
        except RuntimeError:
            print(
                "Failure {}: state={} | failures={}".format(
                    i,
                    breaker.get_state_name(),
                    breaker.get_consecutive_failure_count(),
                )
            )

    degraded = wrapper.execute(lambda: "SHOULD_NOT_RUN", fallback)
    print(
        "OPEN with fallback: {} | state={}".format(
            degraded, breaker.get_state_name()
        )
    )

    fake_clock.advance_millis(5000)
    print("After 5000ms timeout: state=" + breaker.get_state_name())

    recovered = breaker.execute(lambda: "RECOVERED")
    print(
        "HALF_OPEN probe result: {} | state={}".format(
            recovered, breaker.get_state_name()
        )
    )


if __name__ == "__main__":
    main()
