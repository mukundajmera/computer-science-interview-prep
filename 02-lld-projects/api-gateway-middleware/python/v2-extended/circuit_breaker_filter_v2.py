"""Circuit breaker middleware filter protecting flaky backend handlers."""

from enum import Enum
import threading
import time
from typing import Callable, Optional

from context_v2 import HttpContext
from filter_chain_v2 import Filter, FilterChain


def _default_clock_ms() -> int:
    return int(time.time() * 1000)


class CircuitState(Enum):
    """Lifecycle states for the middleware circuit breaker."""

    CLOSED = "CLOSED"
    OPEN = "OPEN"
    HALF_OPEN = "HALF_OPEN"


class CircuitBreakerFilter(Filter):
    """Stateful middleware filter that trips to OPEN after N consecutive failures.

    Treats HTTP 5xx responses and uncaught downstream exceptions as failures.
    When OPEN, short-circuits requests with HTTP 503 Service Unavailable until
    ``open_duration_ms`` elapses on the injected clock, then allows a HALF_OPEN
    probe request.

    Thread Safety: State transitions and counters are guarded by a lock while
    downstream execution runs outside the lock.

    Time Complexity: O(1) per request.
    Space Complexity: O(1).
    """

    DEFAULT_OPEN_DURATION_MS = 30000

    def __init__(
        self,
        failure_threshold: int,
        open_duration_ms: int = DEFAULT_OPEN_DURATION_MS,
        clock: Optional[Callable[[], int]] = None,
    ) -> None:
        if failure_threshold <= 0:
            raise ValueError("failure_threshold must be positive")
        if open_duration_ms <= 0:
            raise ValueError("open_duration_ms must be positive")
        self._failure_threshold: int = failure_threshold
        self._open_duration_ms: int = open_duration_ms
        self._clock: Callable[[], int] = clock if clock is not None else _default_clock_ms
        self._lock = threading.Lock()
        self._state: CircuitState = CircuitState.CLOSED
        self._consecutive_failures: int = 0
        self._opened_at_ms: int = 0

    def do_filter(self, context: HttpContext, chain: FilterChain) -> None:
        with self._lock:
            if self._state == CircuitState.OPEN:
                now = self._clock()
                if now - self._opened_at_ms >= self._open_duration_ms:
                    self._state = CircuitState.HALF_OPEN
                else:
                    context.response.status_code = 503
                    context.response.set_header("Content-Type", "application/json")
                    context.response.body = (
                        '{"error":"Service Unavailable","status":503,'
                        '"message":"Circuit breaker is OPEN"}'
                    )
                    return

        try:
            chain.do_filter(context)
            if context.response.status_code >= 500:
                self._record_failure()
            else:
                self._record_success()
        except Exception:
            self._record_failure()
            raise

    def _record_failure(self) -> None:
        with self._lock:
            self._consecutive_failures += 1
            if (
                self._state == CircuitState.HALF_OPEN
                or self._consecutive_failures >= self._failure_threshold
            ):
                self._state = CircuitState.OPEN
                self._opened_at_ms = self._clock()

    def _record_success(self) -> None:
        with self._lock:
            self._consecutive_failures = 0
            self._state = CircuitState.CLOSED

    @property
    def state(self) -> CircuitState:
        with self._lock:
            return self._state

    @property
    def consecutive_failures(self) -> int:
        with self._lock:
            return self._consecutive_failures
