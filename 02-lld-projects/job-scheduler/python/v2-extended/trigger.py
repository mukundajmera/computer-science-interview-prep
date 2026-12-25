"""Trigger interface for job-scheduler (v2-extended)."""

from abc import ABC, abstractmethod
from typing import Optional


class Trigger(ABC):
    """Determines when a scheduled job should fire next."""

    @abstractmethod
    def next_fire_time(self, after_ms: int) -> Optional[int]:
        """Return the next fire timestamp in epoch ms strictly after after_ms, or None."""

    @abstractmethod
    def is_recurring(self) -> bool:
        """Return True if this trigger can fire more than once."""

    def describe(self) -> str:
        return f"Trigger:{self.__class__.__name__}"
