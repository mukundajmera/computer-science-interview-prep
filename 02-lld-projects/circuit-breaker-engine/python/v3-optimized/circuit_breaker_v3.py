"""State-pattern context and thread-safe proxy protecting downstream calls."""

import threading
from typing import Callable, Optional, TypeVar

from circuit_breaker_config_v3 import CircuitBreakerConfig
from circuit_breaker_state_v3 import (
    CircuitBreakerState,
    ClosedState,
    HalfOpenState,
    OpenState,
)
from circuit_breaker_listener_v3 import CircuitBreakerListener
from clock_v3 import Clock, SystemClock
from exceptions_v3 import CircuitBreakerOpenException

T = TypeVar("T")


class CircuitBreaker:
    """Thread-safe circuit breaker context with compare-and-set state transitions.

    Downstream callables execute outside the state lock so slow I/O never
    serializes concurrent callers.
    """

    def __init__(
        self,
        config: CircuitBreakerConfig,
        clock: Optional[Clock] = None,
        name: str = "default",
        listener: Optional[CircuitBreakerListener] = None,
    ) -> None:
        if config is None:
            raise ValueError("config must not be None")
        self._config = config
        self._clock: Clock = clock if clock is not None else SystemClock()
        self._state_lock = threading.Lock()
        self._state: CircuitBreakerState = ClosedState(self._config, self._clock)
        self._name = name if name else "default"
        self._listener: CircuitBreakerListener = (
            listener if listener is not None else CircuitBreakerListener.noop()
        )

    @property
    def name(self) -> str:
        """Return the registry name of this breaker."""
        return self._name

    def _notify_transition(self, from_state: str, to_state: str) -> None:
        try:
            self._listener.on_state_change(self._name, from_state, to_state)
        except Exception:
            # A broken observer must not break the call path it is observing.
            pass

    def execute(self, action: Callable[[], T]) -> T:
        """Execute ``action`` if permitted and record the outcome on the admitting state.

        Time Complexity: O(1) overhead outside ``action``
        Space Complexity: O(1)

        Raises:
            CircuitBreakerOpenException: If OPEN or HALF-OPEN permits are exhausted.
            Exception: Original exception raised by ``action``.
        """
        if action is None:
            raise ValueError("action must not be None")

        acquired_state = self._acquire_state_for_execution()
        if acquired_state is None:
            raise CircuitBreakerOpenException(
                "Circuit breaker is {} and rejecting calls".format(self.get_state_name())
            )

        try:
            result = action()
            acquired_state.on_success(self)
            return result
        except Exception as exc:
            acquired_state.on_error(exc, self)
            raise

    def transition_to(
        self,
        expected_current_state: CircuitBreakerState,
        new_state: CircuitBreakerState,
    ) -> bool:
        """Atomically swap state only if ``expected_current_state`` is still active.

        Time Complexity: O(1)
        """
        with self._state_lock:
            if self._state is expected_current_state:
                self._state = new_state
                moved = True
            else:
                moved = False
        if moved:
            self._notify_transition(
                expected_current_state.get_state_name(), new_state.get_state_name()
            )
        return moved

    def get_state(self) -> CircuitBreakerState:
        """Return active state, lazily promoting an expired OpenState without consuming a permit.

        Time Complexity: O(1)
        """
        with self._state_lock:
            current = self._state
            if isinstance(current, OpenState) and current.is_timeout_expired():
                half_open = HalfOpenState(self._config, self._clock, initial_permits_consumed=0)
                self._state = half_open
                promoted_from = current.get_state_name()
                promoted_to = half_open.get_state_name()
            else:
                promoted_from = None
                promoted_to = None
                half_open = current
        if promoted_from is not None:
            self._notify_transition(promoted_from, promoted_to)
        return half_open

    def get_state_name(self) -> str:
        """Return canonical state name: CLOSED, OPEN, or HALF_OPEN."""
        return self.get_state().get_state_name()

    def get_consecutive_failure_count(self) -> int:
        """Return consecutive failure count when CLOSED, or 0 otherwise."""
        current = self.get_state()
        if isinstance(current, ClosedState):
            return current.consecutive_failure_count
        return 0

    @property
    def config(self) -> CircuitBreakerConfig:
        return self._config

    @property
    def clock(self) -> Clock:
        return self._clock

    def _acquire_state_for_execution(self) -> Optional[CircuitBreakerState]:
        promoted_from = None
        promoted_to = None
        acquired = None
        with self._state_lock:
            current = self._state
            if isinstance(current, OpenState):
                if not current.is_timeout_expired():
                    return None
                next_half_open = HalfOpenState(
                    self._config, self._clock, initial_permits_consumed=1
                )
                self._state = next_half_open
                promoted_from = current.get_state_name()
                promoted_to = next_half_open.get_state_name()
                acquired = next_half_open
            elif current.acquire_permission(self):
                acquired = current
            else:
                return None
        if promoted_from is not None:
            self._notify_transition(promoted_from, promoted_to)
        return acquired
