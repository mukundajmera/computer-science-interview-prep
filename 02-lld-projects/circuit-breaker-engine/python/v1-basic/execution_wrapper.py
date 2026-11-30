"""Decorator composing CircuitBreaker, RetryStrategy, and optional FallbackStrategy."""

from typing import Callable, Optional, TypeVar

from circuit_breaker import CircuitBreaker
from fallback_strategy import FallbackStrategy
from retry_strategy import RetryStrategy

T = TypeVar("T")


class ExecutionWrapper:
    """Composes CircuitBreaker with RetryStrategy and optional FallbackStrategy.

    Execution order:
      1. CircuitBreaker checks admission (fails fast if OPEN, skipping retries).
      2. RetryStrategy executes the callable up to ``1 + max_retries`` times.
      3. Only if all retries fail does CircuitBreaker record one failure.
      4. If CircuitBreaker rejects or the call fails, FallbackStrategy runs if provided.
    """

    def __init__(
        self,
        circuit_breaker: CircuitBreaker,
        retry_strategy: Optional[RetryStrategy] = None,
    ) -> None:
        if circuit_breaker is None:
            raise ValueError("circuit_breaker must not be None")
        self._circuit_breaker = circuit_breaker
        self._retry_strategy: RetryStrategy = (
            retry_strategy if retry_strategy is not None else RetryStrategy.none()
        )

    def execute(
        self,
        action: Callable[[], T],
        fallback: Optional[FallbackStrategy[T]] = None,
    ) -> T:
        """Execute ``action`` through the breaker, retry policy, and optional fallback.

        Time Complexity: O(attempts) overhead outside ``action``
        Space Complexity: O(1)
        """
        if action is None:
            raise ValueError("action must not be None")
        try:
            return self._circuit_breaker.execute(
                lambda: self._retry_strategy.execute(action)
            )
        except Exception as exc:
            if fallback is not None:
                return fallback.execute(exc)
            raise

    @property
    def circuit_breaker(self) -> CircuitBreaker:
        return self._circuit_breaker

    @property
    def retry_strategy(self) -> RetryStrategy:
        return self._retry_strategy
