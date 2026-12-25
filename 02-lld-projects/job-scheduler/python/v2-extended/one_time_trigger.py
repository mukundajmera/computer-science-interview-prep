"""OneTimeTrigger for job-scheduler (v2-extended)."""

from typing import Optional
from trigger import Trigger


class OneTimeTrigger(Trigger):
    """Trigger that fires once at a fixed timestamp."""

    def __init__(self, fire_at_ms: int) -> None:
        if fire_at_ms < 0:
            raise ValueError("fire_at_ms must be non-negative")
        self.fire_at_ms = fire_at_ms

    def next_fire_time(self, after_ms: int) -> Optional[int]:
        if after_ms < self.fire_at_ms:
            return self.fire_at_ms
        return None

    def is_recurring(self) -> bool:
        return False

    def describe(self) -> str:
        return f"OneTimeTrigger:fire_at_ms={self.fire_at_ms}"
