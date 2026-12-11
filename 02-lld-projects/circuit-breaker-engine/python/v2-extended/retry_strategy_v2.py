"""Strategy contract for retrying transient failures before recording a breaker failure."""

from abc import ABC, abstractmethod
from typing import Callable, Optional, TypeVar

T = TypeVar("T")


class RetryStrategy(ABC):
    """Retries transient failures prior to reporting a failure to CircuitBreaker.

    In v1-basic retries run immediately without sleep for deterministic tests;
    exponential backoff with jitter belongs in v2-extended.
    """

    @abstractmethod
    def execute(self, action: Callable[[], T]) -> T:
        """Execute ``action`` according to this retry policy.

        Time Complexity: O(attempts) where attempts = 1 + max_retries
        Space Complexity: O(1)
        """

    @staticmethod
    def none() -> "RetryStrategy":
        """Return a strategy with zero retries (single attempt)."""
        return FixedRetryStrategy(0)

    @staticmethod
    def fixed(max_retries: int) -> "RetryStrategy":
        """Return a strategy retrying up to ``max_retries`` times after the first attempt."""
        return FixedRetryStrategy(max_retries)


class FixedRetryStrategy(RetryStrategy):
    """Runs an action up to ``1 + max_retries`` times and raises the last error if all fail."""

    def __init__(self, max_retries: int) -> None:
        if max_retries < 0:
            raise ValueError("max_retries must be >= 0")
        self._max_retries = max_retries

    @property
    def max_retries(self) -> int:
        return self._max_retries

    def execute(self, action: Callable[[], T]) -> T:
        if action is None:
            raise ValueError("action must not be None")
        last_error: Optional[Exception] = None
        for _ in range(self._max_retries + 1):
            try:
                return action()
            except Exception as exc:
                last_error = exc
        assert last_error is not None
        raise last_error
