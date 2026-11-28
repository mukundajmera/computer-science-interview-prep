"""Singleton facade for evaluating, updating, and observing feature flags."""

import threading
from typing import Callable, Dict, List, Optional

from configuration_store import ConfigurationStore, FeatureFlag
from evaluation_context import EvaluationContext
from evaluation_strategy import EvaluationStrategy
from flag_observer import FlagObserver


class FeatureFlagManager:
    """Thread-safe Singleton facade for dynamic feature flag evaluation and updates.

    Reads are lock-free against ConfigurationStore. Observer notification iterates
    over a snapshot tuple of subscribers so concurrent subscribe/unsubscribe calls
    during dispatch never raise RuntimeError.

    Time Complexity: O(1) for Boolean/Allowlist/Percentage evaluations; O(n) for rules.
    Space Complexity: O(f + s) where f is flags and s is observer subscriptions.
    """

    _instance: Optional["FeatureFlagManager"] = None
    _instance_lock = threading.Lock()

    def __init__(self, clock: Optional[Callable[[], int]] = None) -> None:
        self._store = ConfigurationStore(clock=clock)
        self._observers: Dict[str, List[FlagObserver]] = {}
        self._observer_lock = threading.Lock()

    @classmethod
    def get_instance(
        cls,
        clock: Optional[Callable[[], int]] = None,
    ) -> "FeatureFlagManager":
        """Return the singleton manager, initializing it with clock on first call."""
        if cls._instance is None:
            with cls._instance_lock:
                if cls._instance is None:
                    cls._instance = cls(clock=clock)
        return cls._instance

    @classmethod
    def reset_instance(cls) -> None:
        """Reset the singleton instance so tests start with isolated state."""
        with cls._instance_lock:
            cls._instance = None

    def set_clock(self, clock: Callable[[], int]) -> None:
        """Replace the clock callable used to timestamp subsequent updates."""
        self._store.set_clock(clock)

    def evaluate(
        self,
        flag_key: Optional[str],
        context: Optional[EvaluationContext],
        default_value: bool,
    ) -> bool:
        """Evaluate flag_key for context, returning default_value on missing flag/context."""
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

    def update_flag(
        self,
        flag_key: str,
        strategy: EvaluationStrategy,
    ) -> FeatureFlag:
        """Atomically create or update a flag and notify observers if configuration changed."""
        outcome = self._store.put_flag(flag_key, strategy)
        if outcome.changed:
            self._notify_observers(flag_key, outcome.previous_flag, outcome.current_flag)
        return outcome.current_flag

    def subscribe(self, flag_key: str, observer: FlagObserver) -> None:
        """Register an observer for updates to flag_key."""
        if not flag_key or not flag_key.strip():
            raise ValueError("flag_key must be non-empty")
        if observer is None:
            raise ValueError("observer cannot be None")
        with self._observer_lock:
            listeners = self._observers.setdefault(flag_key, [])
            if observer not in listeners:
                listeners.append(observer)

    def unsubscribe(self, flag_key: Optional[str], observer: Optional[FlagObserver]) -> None:
        """Unregister an observer from flag_key."""
        if not flag_key or observer is None:
            return
        with self._observer_lock:
            listeners = self._observers.get(flag_key)
            if listeners and observer in listeners:
                listeners.remove(observer)

    def get_flag(self, flag_key: Optional[str]) -> Optional[FeatureFlag]:
        """Return the immutable FeatureFlag record if present."""
        return self._store.get_flag(flag_key)

    def _notify_observers(
        self,
        flag_key: str,
        old_flag: Optional[FeatureFlag],
        new_flag: FeatureFlag,
    ) -> None:
        with self._observer_lock:
            snapshot = tuple(self._observers.get(flag_key, ()))
        for observer in snapshot:
            observer.on_update(flag_key, old_flag, new_flag)
