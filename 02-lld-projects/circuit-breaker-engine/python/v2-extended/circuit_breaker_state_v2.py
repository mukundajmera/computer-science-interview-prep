"""State-pattern hierarchy for CircuitBreaker: ClosedState, OpenState, HalfOpenState."""

from abc import ABC, abstractmethod
import threading
from typing import TYPE_CHECKING

from circuit_breaker_config_v2 import CircuitBreakerConfig
from clock_v2 import Clock

if TYPE_CHECKING:
    from circuit_breaker_v2 import CircuitBreaker


class CircuitBreakerState(ABC):
    """State contract encapsulating admission and result handling."""

    @abstractmethod
    def acquire_permission(self, context: "CircuitBreaker") -> bool:
        """Attempt to acquire permission to execute a call.

        Time Complexity: O(1)
        Space Complexity: O(1)
        """

    @abstractmethod
    def on_success(self, context: "CircuitBreaker") -> None:
        """Record a successful execution admitted by this state."""

    @abstractmethod
    def on_error(self, error: Exception, context: "CircuitBreaker") -> None:
        """Record a failed execution admitted by this state."""

    @abstractmethod
    def get_state_name(self) -> str:
        """Return canonical state label: CLOSED, OPEN, or HALF_OPEN."""


class ClosedState(CircuitBreakerState):
    """Normal state permitting all calls and tracking consecutive failures under a fine-grained lock."""

    def __init__(self, config: CircuitBreakerConfig, clock: Clock) -> None:
        self._config = config
        self._clock = clock
        self._lock = threading.Lock()
        self._consecutive_failures = 0

    def acquire_permission(self, context: "CircuitBreaker") -> bool:
        """Always admits calls while CLOSED. Time Complexity: O(1)."""
        return True

    def on_success(self, context: "CircuitBreaker") -> None:
        """Reset consecutive failure streak to zero. Time Complexity: O(1)."""
        with self._lock:
            self._consecutive_failures = 0

    def on_error(self, error: Exception, context: "CircuitBreaker") -> None:
        """Increment consecutive failures atomically and trip to OPEN at threshold.

        Time Complexity: O(1)
        """
        should_open = False
        with self._lock:
            self._consecutive_failures += 1
            if self._consecutive_failures >= self._config.failure_threshold:
                should_open = True
        if should_open:
            context.transition_to(self, OpenState(self._config, self._clock))

    @property
    def consecutive_failure_count(self) -> int:
        """Return current consecutive failure count."""
        with self._lock:
            return self._consecutive_failures

    def get_state_name(self) -> str:
        return "CLOSED"


class OpenState(CircuitBreakerState):
    """Tripped state rejecting calls fast until reset_timeout_ms elapses on the injected clock."""

    def __init__(self, config: CircuitBreakerConfig, clock: Clock) -> None:
        self._config = config
        self._clock = clock
        self._opened_at_millis = clock.current_time_millis()

    def is_timeout_expired(self) -> bool:
        """Return True if elapsed time since opening is at least reset_timeout_ms.

        Time Complexity: O(1)
        """
        return (self._clock.current_time_millis() - self._opened_at_millis) >= self._config.reset_timeout_ms

    @property
    def opened_at_millis(self) -> int:
        return self._opened_at_millis

    def acquire_permission(self, context: "CircuitBreaker") -> bool:
        """Fail fast before timeout expiry; atomically transition to HALF-OPEN once expired.

        Time Complexity: O(1)
        """
        if not self.is_timeout_expired():
            return False
        next_state = HalfOpenState(self._config, self._clock, initial_permits_consumed=1)
        return context.transition_to(self, next_state)

    def on_success(self, context: "CircuitBreaker") -> None:
        """No-op: calls do not execute directly under OpenState."""

    def on_error(self, error: Exception, context: "CircuitBreaker") -> None:
        """No-op: calls do not execute directly under OpenState."""

    def get_state_name(self) -> str:
        return "OPEN"


class HalfOpenState(CircuitBreakerState):
    """Recovery probe state bounding concurrent test calls with a locked permit counter."""

    def __init__(
        self,
        config: CircuitBreakerConfig,
        clock: Clock,
        initial_permits_consumed: int = 0,
    ) -> None:
        self._config = config
        self._clock = clock
        self._lock = threading.Lock()
        self._remaining_permits = max(0, config.permitted_calls_in_half_open - initial_permits_consumed)

    def acquire_permission(self, context: "CircuitBreaker") -> bool:
        """Atomically consume one probe permit if available. Time Complexity: O(1)."""
        with self._lock:
            if self._remaining_permits <= 0:
                return False
            self._remaining_permits -= 1
            return True

    def on_success(self, context: "CircuitBreaker") -> None:
        """Probe succeeded: transition back to CLOSED. Time Complexity: O(1)."""
        context.transition_to(self, ClosedState(self._config, self._clock))

    def on_error(self, error: Exception, context: "CircuitBreaker") -> None:
        """Probe failed: reopen circuit and restart reset timer. Time Complexity: O(1)."""
        context.transition_to(self, OpenState(self._config, self._clock))

    @property
    def remaining_permits(self) -> int:
        with self._lock:
            return self._remaining_permits

    def get_state_name(self) -> str:
        return "HALF_OPEN"
