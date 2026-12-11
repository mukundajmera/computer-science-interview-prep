"""Bulkhead: a hard cap on concurrent calls, with rejections counted separately."""

import threading


class BulkheadFullError(RuntimeError):
    """Raised when a call is rejected because every bulkhead slot is taken.

    Deliberately not a ``CircuitBreakerOpenException``: the breaker did not decide
    this, the call never reached the dependency, and the caller should retry later
    rather than treat the dependency as unhealthy.
    """

    def __init__(self, message: str, max_concurrent: int) -> None:
        super().__init__(message)
        self.max_concurrent = max_concurrent


class Bulkhead:
    """Limits how many calls may be in flight at once.

    A circuit breaker answers "is this dependency healthy?" after the fact. A
    bulkhead answers a different question before the fact: "is this caller allowed
    to take another slot right now?" The point is to stop one slow dependency from
    consuming every thread the process has. With a breaker alone, a hundred
    requests arrive, all pass the breaker because it is still CLOSED, and all block
    on a dependency that has stopped answering. With a bulkhead in front, the
    hundred-and-first call is rejected in constant time instead.

    A rejection is not a failure of the dependency: the call never reached it.
    ``rejected_count`` is therefore counted separately from breaker failures, and a
    rejection must never move the breaker toward OPEN.

    Time Complexity: O(1) per acquire and release.
    Space Complexity: O(1).
    """

    def __init__(self, max_concurrent: int) -> None:
        if max_concurrent < 1:
            raise ValueError("max_concurrent must be >= 1")
        self._max_concurrent = int(max_concurrent)
        self._in_flight = 0
        self._rejected = 0
        self._admitted = 0
        self._lock = threading.Lock()

    def try_acquire(self) -> bool:
        """Take a slot if one is free; the caller must call ``release`` when done."""
        with self._lock:
            if self._in_flight >= self._max_concurrent:
                self._rejected += 1
                return False
            self._in_flight += 1
            self._admitted += 1
            return True

    def release(self) -> None:
        """Return a slot. Safe once per successful ``try_acquire``."""
        with self._lock:
            if self._in_flight == 0:
                raise RuntimeError("release without a matching acquire")
            self._in_flight -= 1

    @property
    def in_flight(self) -> int:
        with self._lock:
            return self._in_flight

    @property
    def admitted_count(self) -> int:
        with self._lock:
            return self._admitted

    @property
    def rejected_count(self) -> int:
        with self._lock:
            return self._rejected

    @property
    def max_concurrent(self) -> int:
        return self._max_concurrent
