"""Strategy contract for degraded fallback responses."""

from abc import ABC, abstractmethod
from typing import Callable, Generic, TypeVar

T = TypeVar("T")


class FallbackStrategy(ABC, Generic[T]):
    """Computes a degraded response when the breaker is OPEN or an action fails."""

    @abstractmethod
    def execute(self, cause: Exception) -> T:
        """Return a fallback value for the given failure cause.

        Time Complexity: depends on implementation (O(1) for constant/cached values)
        """

    @staticmethod
    def constant(value: T) -> "FallbackStrategy[T]":
        """Create a strategy that always returns a fixed value."""
        return _CallableFallbackStrategy(lambda _cause: value)

    @staticmethod
    def from_callable(fn: Callable[[Exception], T]) -> "FallbackStrategy[T]":
        """Wrap a plain callable as a FallbackStrategy."""
        if fn is None:
            raise ValueError("fn must not be None")
        return _CallableFallbackStrategy(fn)


class _CallableFallbackStrategy(FallbackStrategy[T]):
    def __init__(self, fn: Callable[[Exception], T]) -> None:
        self._fn = fn

    def execute(self, cause: Exception) -> T:
        return self._fn(cause)
