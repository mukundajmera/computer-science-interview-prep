"""Thread-safe in-memory ConfigurationStore holding immutable FeatureFlag records."""

from dataclasses import dataclass
import threading
import time
from typing import Callable, Dict, FrozenSet, Optional

from evaluation_strategy import EvaluationStrategy


@dataclass(frozen=True)
class FeatureFlag:
    """Immutable feature flag record swapped atomically on updates."""

    key: str
    strategy: EvaluationStrategy
    version: int
    updated_at_millis: int

    def has_same_configuration(self, other: Optional["FeatureFlag"]) -> bool:
        if other is None:
            return False
        return self.key == other.key and self.strategy == other.strategy


@dataclass(frozen=True)
class UpdateResult:
    """Outcome of an atomic put_flag operation in ConfigurationStore."""

    previous_flag: Optional[FeatureFlag]
    current_flag: FeatureFlag
    changed: bool


def default_clock_millis() -> int:
    """Return current UTC epoch time in milliseconds."""
    return int(time.time() * 1000)


class ConfigurationStore:
    """Thread-safe store for immutable FeatureFlag definitions.

    Reads perform a lock-free dict lookup; writes synchronize on an internal lock
    to compute monotonic version numbers and swap immutable references atomically.

    Time Complexity: O(1) average for get, put, and remove.
    Space Complexity: O(f) where f is the number of stored flags.
    """

    def __init__(self, clock: Optional[Callable[[], int]] = None) -> None:
        self._flags: Dict[str, FeatureFlag] = {}
        self._write_lock = threading.Lock()
        self._clock: Callable[[], int] = clock if clock is not None else default_clock_millis

    def set_clock(self, clock: Callable[[], int]) -> None:
        if clock is None:
            raise ValueError("clock cannot be None")
        self._clock = clock

    def get_flag(self, flag_key: Optional[str]) -> Optional[FeatureFlag]:
        if flag_key is None:
            return None
        return self._flags.get(flag_key)

    def contains_flag(self, flag_key: Optional[str]) -> bool:
        return flag_key is not None and flag_key in self._flags

    def get_all_flag_keys(self) -> FrozenSet[str]:
        return frozenset(self._flags.keys())

    def size(self) -> int:
        return len(self._flags)

    def put_flag(self, flag_key: str, strategy: EvaluationStrategy) -> UpdateResult:
        """Atomically insert or replace a flag configuration."""
        if not flag_key or not flag_key.strip():
            raise ValueError("flag_key must be non-empty")
        if strategy is None:
            raise ValueError("strategy cannot be None")

        with self._write_lock:
            existing = self._flags.get(flag_key)
            if existing is not None and existing.strategy == strategy:
                return UpdateResult(previous_flag=existing, current_flag=existing, changed=False)
            next_version = 1 if existing is None else existing.version + 1
            updated = FeatureFlag(
                key=flag_key,
                strategy=strategy,
                version=next_version,
                updated_at_millis=int(self._clock()),
            )
            self._flags[flag_key] = updated
            return UpdateResult(previous_flag=existing, current_flag=updated, changed=True)

    def remove_flag(self, flag_key: Optional[str]) -> Optional[FeatureFlag]:
        if flag_key is None:
            return None
        with self._write_lock:
            return self._flags.pop(flag_key, None)

    def clear(self) -> None:
        with self._write_lock:
            self._flags.clear()
