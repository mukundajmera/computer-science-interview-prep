"""Versioned central flag store with sync to local managers (v2, FOLLOW-UPS #1).

CentralConfigurationStore keeps one authoritative copy of every flag
plus a gapless global change sequence; every publish or removal appends
a change record (removals are tombstones). SyncedFeatureFlagManager
maintains a LOCAL copy (its own ConfigurationStore and observer map)
and pulls changes_since(watermark) in sequence order, so many processes
converge on the central state and removals propagate.

Cross-language: identical change-sequence, tombstone and watermark
semantics as the Java v2-extended CentralConfigurationStore /
SyncedFeatureFlagManager.
"""
import threading
from dataclasses import dataclass
from typing import Callable, Dict, List, Optional

from configuration_store import ConfigurationStore, FeatureFlag, default_clock_millis
from evaluation_context import EvaluationContext
from evaluation_strategy import EvaluationStrategy
from flag_observer import FlagObserver


@dataclass(frozen=True)
class FlagChange:
    """One entry of the central change log; flag is None for a removal."""

    sequence: int
    flag_key: str
    flag: Optional[FeatureFlag]
    removed: bool


class CentralConfigurationStore:
    """Authoritative flag store with a gapless global change sequence."""

    def __init__(self, clock: Optional[Callable[[], int]] = None) -> None:
        self._store = ConfigurationStore(clock=clock)
        self._lock = threading.Lock()
        self._sequence = 0
        self._changes: List[FlagChange] = []

    def publish(self, flag_key: str, strategy: EvaluationStrategy) -> FeatureFlag:
        """Create or replace a flag and append a change record.

        The store mutation and the sequence/log append run inside ONE
        critical section (round-1 review fix): the change log can never
        disagree with the store's final state, so synced replicas
        converge. A publish that changes nothing appends no record.
        """
        with self._lock:
            outcome = self._store.put_flag(flag_key, strategy)
            if outcome.changed:
                self._sequence += 1
                self._changes.append(FlagChange(
                    sequence=self._sequence,
                    flag_key=flag_key,
                    flag=outcome.current_flag,
                    removed=False,
                ))
            return outcome.current_flag

    def remove(self, flag_key: str) -> bool:
        """Remove a flag and append a tombstone; False when absent.
        Mutation and tombstone append share one critical section."""
        with self._lock:
            removed = self._store.remove_flag(flag_key)
            if removed is None:
                return False
            self._sequence += 1
            self._changes.append(FlagChange(
                sequence=self._sequence,
                flag_key=flag_key,
                flag=None,
                removed=True,
            ))
            return True

    def get_flag(self, flag_key: Optional[str]) -> Optional[FeatureFlag]:
        return self._store.get_flag(flag_key)

    def current_sequence(self) -> int:
        """The latest change sequence (0 when nothing was published)."""
        with self._lock:
            return self._sequence

    def changes_since(self, watermark: int) -> List[FlagChange]:
        """All changes with sequence > watermark, in sequence order."""
        with self._lock:
            return [c for c in self._changes if c.sequence > watermark]


class SyncedFeatureFlagManager:
    """Local, syncable view over a CentralConfigurationStore.

    Evaluation and observers run entirely against the local copy;
    sync() applies every central change after the local watermark in
    sequence order (including tombstones, which remove the flag locally
    and notify observers with new_flag=None).
    """

    def __init__(
        self,
        central: CentralConfigurationStore,
        clock: Optional[Callable[[], int]] = None,
    ) -> None:
        if central is None:
            raise ValueError("central cannot be None")
        self._central = central
        self._store = ConfigurationStore(clock=clock)
        self._observers: Dict[str, List[FlagObserver]] = {}
        self._observer_lock = threading.Lock()
        self._sync_lock = threading.Lock()
        self._watermark = 0

    def publish(self, flag_key: str, strategy: EvaluationStrategy) -> FeatureFlag:
        """Publish to the central store and immediately sync locally."""
        flag = self._central.publish(flag_key, strategy)
        self.sync()
        return flag

    def remove(self, flag_key: str) -> bool:
        """Remove from the central store and immediately sync locally."""
        removed = self._central.remove(flag_key)
        if removed:
            self.sync()
        return removed

    def sync(self) -> int:
        """Apply central changes after the watermark; returns how many.
        Serialized: concurrent sync() calls cannot interleave watermark
        advancement with observer notification."""
        with self._sync_lock:
            changes = self._central.changes_since(self._watermark)
            applied = 0
            for change in changes:
                if change.removed:
                    old_flag = self._store.remove_flag(change.flag_key)
                    if old_flag is not None:
                        self._notify_observers(change.flag_key, old_flag, None)
                else:
                    outcome = self._store.put_flag(change.flag_key, change.flag.strategy)
                    if outcome.changed:
                        self._notify_observers(
                            change.flag_key, outcome.previous_flag, outcome.current_flag)
                self._watermark = change.sequence
                applied += 1
            return applied

    def evaluate(
        self,
        flag_key: Optional[str],
        context: Optional[EvaluationContext],
        default_value: bool,
    ) -> bool:
        """Evaluate against the LOCAL copy (same semantics as v1)."""
        if not flag_key or not flag_key.strip():
            return default_value
        flag = self._store.get_flag(flag_key)
        if flag is None:
            return default_value
        try:
            result = flag.strategy.evaluate(context)
            return default_value if result is None else bool(result)
        except Exception:
            return default_value

    def subscribe(self, flag_key: str, observer: FlagObserver) -> None:
        """Register a local observer for flag_key."""
        if not flag_key or not flag_key.strip():
            raise ValueError("flag_key must be non-empty")
        if observer is None:
            raise ValueError("observer cannot be None")
        with self._observer_lock:
            listeners = self._observers.setdefault(flag_key, [])
            if observer not in listeners:
                listeners.append(observer)

    def unsubscribe(self, flag_key: Optional[str], observer: Optional[FlagObserver]) -> None:
        if not flag_key or observer is None:
            return
        with self._observer_lock:
            listeners = self._observers.get(flag_key)
            if listeners and observer in listeners:
                listeners.remove(observer)

    def get_flag(self, flag_key: Optional[str]) -> Optional[FeatureFlag]:
        """The flag in the LOCAL copy, if present."""
        return self._store.get_flag(flag_key)

    @property
    def watermark(self) -> int:
        return self._watermark

    def _notify_observers(
        self,
        flag_key: str,
        old_flag: Optional[FeatureFlag],
        new_flag: Optional[FeatureFlag],
    ) -> None:
        with self._observer_lock:
            listeners = tuple(self._observers.get(flag_key, ()))
        for observer in listeners:
            observer.on_update(flag_key, old_flag, new_flag)
