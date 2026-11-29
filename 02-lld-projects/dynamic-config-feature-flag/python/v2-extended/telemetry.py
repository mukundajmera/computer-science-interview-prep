"""Evaluation telemetry and lifecycle metadata for feature flags (v2, FOLLOW-UPS #3).

InstrumentedFeatureFlagManager wraps a v1 FeatureFlagManager by
composition and records per-flag evaluation counters (enabled /
disabled / default-fallback / last evaluated) so operators can find
stale flags (always on or always off across enough evaluations) and
expired flags (lifecycle metadata past their expires_at timestamp).

Cross-language: identical counters and stale/expired definitions as the
Java v2-extended InstrumentedFeatureFlagManager.
"""
import threading
from dataclasses import dataclass
from typing import Callable, Dict, List, Optional

from configuration_store import FeatureFlag, default_clock_millis
from evaluation_context import EvaluationContext
from evaluation_strategy import EvaluationStrategy
from feature_flag_manager import FeatureFlagManager
from flag_observer import FlagObserver


@dataclass(frozen=True)
class FlagEvaluationStats:
    """Immutable per-flag evaluation counters."""

    flag_key: str
    evaluations: int
    enabled_count: int
    disabled_count: int
    default_count: int
    last_evaluated_millis: Optional[int]


@dataclass(frozen=True)
class FlagMetadata:
    """Lifecycle metadata for a flag (FOLLOW-UPS #3)."""

    flag_key: str
    owner: str
    expires_at_millis: Optional[int]


class InstrumentedFeatureFlagManager:
    """FeatureFlagManager wrapper that records evaluation telemetry.

    A flag is STALE once it has at least min_evaluations recorded
    evaluations that all resolved the same way: every evaluation enabled
    or every evaluation disabled, with no default-fallbacks mixed in.
    A flag is EXPIRED when its metadata has an expires_at_millis that is
    not in the future.
    """

    def __init__(
        self,
        manager: Optional[FeatureFlagManager] = None,
        clock: Optional[Callable[[], int]] = None,
    ) -> None:
        self._manager = manager if manager is not None else FeatureFlagManager()
        self._clock = clock if clock is not None else default_clock_millis
        self._lock = threading.Lock()
        self._stats: Dict[str, List[int]] = {}
        self._last_evaluated: Dict[str, int] = {}
        self._metadata: Dict[str, FlagMetadata] = {}

    def evaluate(
        self,
        flag_key: Optional[str],
        context: Optional[EvaluationContext],
        default_value: bool,
    ) -> bool:
        """Evaluate with the v1 manager's semantics and record the outcome.

        The strategy is consulted directly (round-1 review fix): a flag
        that EXISTS but whose strategy returns None (e.g. an anonymous
        user on a percentage rollout) is a DEFAULT fallback, not an
        enabled/disabled outcome - otherwise the stale-flag report
        misclassifies it as always-on/always-off.
        """
        flag = self._manager.get_flag(flag_key) if flag_key else None
        fell_back = True
        result = default_value
        if flag is not None:
            try:
                outcome = flag.strategy.evaluate(context)
            except Exception:
                outcome = None
            if outcome is not None:
                fell_back = False
                result = bool(outcome)
        key = flag_key if flag_key else ""
        with self._lock:
            counters = self._stats.setdefault(key, [0, 0, 0, 0])
            counters[0] += 1
            if fell_back:
                counters[3] += 1
            elif result:
                counters[1] += 1
            else:
                counters[2] += 1
            self._last_evaluated[key] = int(self._clock())
        return result

    def stats(self, flag_key: str) -> FlagEvaluationStats:
        """A snapshot of the recorded counters for flag_key."""
        with self._lock:
            counters = self._stats.get(flag_key, [0, 0, 0, 0])
            return FlagEvaluationStats(
                flag_key=flag_key,
                evaluations=counters[0],
                enabled_count=counters[1],
                disabled_count=counters[2],
                default_count=counters[3],
                last_evaluated_millis=self._last_evaluated.get(flag_key),
            )

    def stale_flags(self, min_evaluations: int) -> List[str]:
        """Flag keys at/above min_evaluations that always resolved the
        same way (all enabled or all disabled, no default fallbacks)."""
        if min_evaluations < 1:
            raise ValueError("min_evaluations must be at least 1")
        stale: List[str] = []
        with self._lock:
            for key in sorted(self._stats):
                total, enabled, disabled, defaults = self._stats[key]
                if total < min_evaluations or defaults > 0:
                    continue
                if enabled == total or disabled == total:
                    stale.append(key)
        return stale

    def set_metadata(
        self,
        flag_key: str,
        owner: str,
        expires_at_millis: Optional[int] = None,
    ) -> None:
        """Attach lifecycle metadata (owner, optional expiry) to a flag."""
        if not flag_key or not flag_key.strip():
            raise ValueError("flag_key must be non-empty")
        if not owner or not owner.strip():
            raise ValueError("owner must be non-empty")
        with self._lock:
            self._metadata[flag_key] = FlagMetadata(
                flag_key=flag_key, owner=owner, expires_at_millis=expires_at_millis)

    def metadata(self, flag_key: str) -> Optional[FlagMetadata]:
        """The lifecycle metadata for flag_key, if any."""
        with self._lock:
            return self._metadata.get(flag_key)

    def expired_flags(self, now_millis: Optional[int] = None) -> List[str]:
        """Flag keys whose expiry timestamp is set and not in the future."""
        now = int(self._clock()) if now_millis is None else int(now_millis)
        with self._lock:
            return sorted(
                key for key, meta in self._metadata.items()
                if meta.expires_at_millis is not None and meta.expires_at_millis <= now)

    # Delegated manager surface (composition, not inheritance).
    def update_flag(self, flag_key: str, strategy: EvaluationStrategy) -> FeatureFlag:
        return self._manager.update_flag(flag_key, strategy)

    def subscribe(self, flag_key: str, observer: FlagObserver) -> None:
        self._manager.subscribe(flag_key, observer)

    def unsubscribe(self, flag_key: Optional[str], observer: Optional[FlagObserver]) -> None:
        self._manager.unsubscribe(flag_key, observer)

    def get_flag(self, flag_key: Optional[str]) -> Optional[FeatureFlag]:
        return self._manager.get_flag(flag_key)

    @property
    def manager(self) -> FeatureFlagManager:
        return self._manager
