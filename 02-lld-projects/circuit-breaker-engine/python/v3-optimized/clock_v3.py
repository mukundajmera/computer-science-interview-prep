"""Injectable time source for deterministic circuit breaker timeout evaluation."""

from abc import ABC, abstractmethod
import time


class Clock(ABC):
    """Abstract millisecond clock decoupled from wall-clock time."""

    @abstractmethod
    def current_time_millis(self) -> int:
        """Return the current timestamp in milliseconds.

        Time Complexity: O(1)
        Space Complexity: O(1)
        """


class SystemClock(Clock):
    """Default clock backed by wall-clock epoch milliseconds."""

    def current_time_millis(self) -> int:
        """Return current epoch time in milliseconds.

        Time Complexity: O(1)
        Space Complexity: O(1)
        """
        return int(time.time() * 1000)
