"""FixedIntervalTrigger for job-scheduler (v2-extended)."""

from typing import Optional
from trigger import Trigger


class FixedIntervalTrigger(Trigger):
    """Trigger that fires repeatedly at a fixed interval."""

    def __init__(self, start_at_ms: int, interval_ms: int) -> None:
        if start_at_ms < 0:
            raise ValueError("start_at_ms must be non-negative")
        if interval_ms <= 0:
            raise ValueError("interval_ms must be positive")
        self.start_at_ms = start_at_ms
        self.interval_ms = interval_ms

    def next_fire_time(self, after_ms: int) -> Optional[int]:
        if after_ms < self.start_at_ms:
            return self.start_at_ms
        elapsed = after_ms - self.start_at_ms
        steps = (elapsed // self.interval_ms) + 1
        return self.start_at_ms + steps * self.interval_ms

    def is_recurring(self) -> bool:
        return True

    def describe(self) -> str:
        return f"FixedIntervalTrigger:start={self.start_at_ms},interval={self.interval_ms}"
