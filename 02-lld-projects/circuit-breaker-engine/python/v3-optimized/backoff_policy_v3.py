"""Exponential backoff with capped jitter."""

import random as _random
from typing import Callable, Optional


class BackoffPolicy:
    """Delay schedule for retries: exponential growth, capped, plus bounded jitter.

    For retry number ``n`` (the first retry is 1) the delay is::

        exponential = min(base_delay_ms * 2 ** (n - 1), max_delay_ms)
        jitter      = floor(random * jitter_ratio * exponential)
        delay       = exponential + jitter

    So the delay never exceeds ``max_delay_ms * (1 + jitter_ratio)``, and the
    jitter is proportional to the current delay rather than a fixed window. The
    point of the jitter is that clients that failed at the same moment do not come
    back in lockstep: a fixed schedule synchronises retries, and a synchronised
    retry is a second wave aimed at the service that just fell over.

    The random source is injectable, so a test pins the exact delays: a callable
    that returns the same value every time gives a deterministic run, and
    production uses ``random.random``.

    Time Complexity: O(1) per delay.
    Space Complexity: O(1).
    """

    def __init__(
        self,
        base_delay_ms: int,
        max_delay_ms: int,
        jitter_ratio: float = 0.0,
        random_source: Optional[Callable[[], float]] = None,
    ) -> None:
        if base_delay_ms < 1:
            raise ValueError("base_delay_ms must be >= 1")
        if max_delay_ms < base_delay_ms:
            raise ValueError("max_delay_ms must be >= base_delay_ms")
        if jitter_ratio < 0.0 or jitter_ratio > 1.0:
            raise ValueError("jitter_ratio must be between 0 and 1")
        self._base_delay_ms = base_delay_ms
        self._max_delay_ms = max_delay_ms
        self._jitter_ratio = float(jitter_ratio)
        self._random: Callable[[], float] = (
            random_source if random_source is not None else _random.random
        )

    @classmethod
    def of(cls, base_delay_ms: int, max_delay_ms: int) -> "BackoffPolicy":
        """Return a policy with no jitter."""
        return cls(base_delay_ms, max_delay_ms, 0.0, lambda: 0.0)

    def delay_ms(self, retry_number: int) -> int:
        """Return the delay to take before retry number ``retry_number`` (1-based)."""
        exponential = self.exponential_delay_ms(retry_number)
        jitter = int(self._sample() * self._jitter_ratio * exponential)
        return exponential + jitter

    def exponential_delay_ms(self, retry_number: int) -> int:
        """Return the delay before jitter, capped at ``max_delay_ms``."""
        if retry_number < 1:
            raise ValueError("retry_number must be >= 1")
        shift = retry_number - 1
        if shift >= 62:
            return self._max_delay_ms
        raw = self._base_delay_ms << shift
        return min(raw, self._max_delay_ms)

    def _sample(self) -> float:
        value = float(self._random())
        if value < 0.0:
            return 0.0
        return min(value, 1.0)

    @property
    def base_delay_ms(self) -> int:
        return self._base_delay_ms

    @property
    def max_delay_ms(self) -> int:
        return self._max_delay_ms

    @property
    def jitter_ratio(self) -> float:
        return self._jitter_ratio
