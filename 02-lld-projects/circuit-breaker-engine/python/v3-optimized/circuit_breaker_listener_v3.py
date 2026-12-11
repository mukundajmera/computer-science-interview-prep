"""Listener contract for breaker state changes."""

from abc import ABC, abstractmethod


class CircuitBreakerListener(ABC):
    """Receives state changes from one or more named breakers.

    A breaker that only exposes ``get_state_name()`` makes every observer poll,
    and a poll can miss a state that opened and closed again between two reads. A
    listener is told about the transition itself, which is what a metrics counter,
    a log line or an alert needs.

    Callbacks run on the thread that caused the transition, inside the breaker's
    transition path. An implementation must therefore be quick and must not call
    back into the same breaker; a listener that blocks slows every caller that
    trips the breaker.
    """

    @abstractmethod
    def on_state_change(self, breaker_name: str, from_state: str, to_state: str) -> None:
        """Handle one transition."""

    @staticmethod
    def noop() -> "CircuitBreakerListener":
        """Return a listener that ignores every event."""
        return _NoopListener()

    @staticmethod
    def of(function) -> "CircuitBreakerListener":
        """Adapt a plain ``function(name, from_state, to_state)`` to a listener."""
        if function is None:
            raise ValueError("function must not be None")
        return _FunctionListener(function)


class _NoopListener(CircuitBreakerListener):
    def on_state_change(self, breaker_name: str, from_state: str, to_state: str) -> None:
        return None


class _FunctionListener(CircuitBreakerListener):
    def __init__(self, function) -> None:
        self._function = function

    def on_state_change(self, breaker_name: str, from_state: str, to_state: str) -> None:
        self._function(breaker_name, from_state, to_state)
