"""Ordered fallback chain and the error raised when every step fails."""

from typing import Callable, Generic, List, Optional, Tuple, TypeVar, Union

from fallback_strategy_v2 import FallbackStrategy

T = TypeVar("T")


class _CallableFallback(FallbackStrategy[T]):
    """Adapts a plain callable to the FallbackStrategy contract."""

    def __init__(self, function: Callable[[Optional[BaseException]], T]) -> None:
        self._function = function

    def execute(self, cause: Optional[BaseException]) -> T:
        return self._function(cause)


class FallbackExhaustedError(RuntimeError):
    """Raised when every strategy in a chain either was tried and failed, or there was none.

    Carries the names of the strategies that were tried and the exceptions they
    raised, so a log line says which degraded paths are broken rather than only
    that the request failed.
    """

    def __init__(
        self,
        message: str,
        cause: Optional[BaseException],
        attempted: Optional[List[str]] = None,
        fallback_failures: Optional[List[BaseException]] = None,
    ) -> None:
        super().__init__(message)
        self.cause = cause
        self.attempted: List[str] = list(attempted or [])
        self.fallback_failures: List[BaseException] = list(fallback_failures or [])


class FallbackChain(Generic[T]):
    """Tries fallback strategies in order and returns the first value produced.

    v1 took a single fallback, so the degraded path had one step: if that step
    was the thing that was down, the request failed with a fallback error and the
    original cause was lost. A chain makes the degradation explicit: try the
    cache, then the static default, then give up. A strategy that raises is
    treated as a failed step and the next one runs, so one broken degraded path
    does not take the others with it.

    Time Complexity: O(S) for S strategies.
    Space Complexity: O(S).
    """

    def __init__(
        self,
        steps: Optional[List[Tuple[str, Union[FallbackStrategy[T], Callable[[Optional[BaseException]], T]]]]] = None,
    ) -> None:
        self._steps: List[Tuple[str, FallbackStrategy[T]]] = []
        for name, strategy in steps or []:
            self.then(name, strategy)

    def then(
        self,
        name: str,
        strategy: Union[FallbackStrategy[T], Callable[[Optional[BaseException]], T]],
    ) -> "FallbackChain[T]":
        """Append a named step and return this chain, so calls can be chained.

        A step may be a ``FallbackStrategy`` or any callable that takes the cause
        and returns a value; a plain function is adapted for you.
        """
        if not name or not name.strip():
            raise ValueError("fallback name must not be empty")
        if strategy is None:
            raise ValueError("fallback strategy must not be None")
        step = strategy if hasattr(strategy, "execute") else _CallableFallback(strategy)
        self._steps.append((name.strip(), step))
        return self

    @classmethod
    def empty(cls) -> "FallbackChain[T]":
        """Return a chain with no steps: every failure is reported as exhausted."""
        return cls()

    def execute(self, cause: Optional[BaseException]) -> T:
        """Run the strategies in order and return the first value produced."""
        attempted: List[str] = []
        failures: List[BaseException] = []
        for name, strategy in self._steps:
            attempted.append(name)
            try:
                return strategy.execute(cause)
            except Exception as exc:  # a broken degraded path must not stop the next one
                failures.append(exc)
        raise FallbackExhaustedError(
            "all {0} fallbacks failed: {1}".format(len(attempted), attempted),
            cause,
            attempted,
            failures,
        )

    @property
    def names(self) -> List[str]:
        return [name for name, _ in self._steps]

    def __len__(self) -> int:
        return len(self._steps)

    def __bool__(self) -> bool:
        return bool(self._steps)


# Kept so a caller that only needs a callable can pass one.
FallbackCallable = Callable[[Optional[BaseException]], T]
