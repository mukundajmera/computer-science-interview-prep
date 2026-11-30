"""v3-optimized flag store: lock-free snapshot reads over copy-on-write
flag sets, with a versioned watch list.

Reads take no lock: a reader grabs the current immutable FlagSet with one
reference load (atomic under the GIL) and evaluates against it, so a
writer can never block or tear a read. Writes are copy-on-write under a
single writer lock: copy the dict, apply the change, publish a new
FlagSet with the next version, and append a versioned change record.
Watchers hold a watermark and poll the change log, so a slow watcher
never stalls writers and a reconnected watcher catches up from its
version.
"""

import os
import sys
import threading
from types import MappingProxyType
from typing import Callable, Dict, List, Optional

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v1-basic'))

from configuration_store import FeatureFlag
from evaluation_context import EvaluationContext
from evaluation_strategy import EvaluationStrategy


class FlagChange:
    """One recorded change; the version identifies the FlagSet it produced."""

    def __init__(self, version: int, flag_key: str, flag: FeatureFlag, removed: bool):
        self.version = version
        self.flag_key = flag_key
        self.flag = flag
        self.removed = removed


class FlagSet:
    """An immutable, point-in-time view of the whole flag set."""

    def __init__(self, version: int, flags: Dict[str, FeatureFlag]):
        self.version = version
        self._flags = MappingProxyType(dict(flags))

    def get_flag(self, flag_key: str) -> Optional[FeatureFlag]:
        """Lock-free read path: the mapping is immutable and fully published."""
        return self._flags.get(flag_key)

    def evaluate(self, flag_key: str, context: Optional[EvaluationContext], default_value: bool) -> bool:
        flag = self._flags.get(flag_key)
        if flag is None:
            return default_value
        return flag.strategy.evaluate(context)

    def as_map(self):
        """Read-only view; mutating it raises TypeError."""
        return self._flags

    def size(self) -> int:
        return len(self._flags)


class SnapshotFlagStore:
    def __init__(self, clock: Callable[[], int] = None):
        self._current = FlagSet(0, {})
        self._writer_lock = threading.Lock()
        self._change_log: List[FlagChange] = []
        self._watchers: Dict[str, int] = {}
        self._clock = clock or (lambda: 0)
        self._tick = 0

    def snapshot(self) -> FlagSet:
        """Lock-free read: one reference load, no lock, no copy."""
        return self._current

    def set_flag(self, flag_key: str, strategy: EvaluationStrategy) -> FeatureFlag:
        if flag_key is None or strategy is None:
            raise ValueError("flag_key and strategy are required")
        with self._writer_lock:
            version = self._current.version + 1
            self._tick += 1
            flag = FeatureFlag(flag_key, strategy, version, self._clock() + self._tick)
            next_flags = dict(self._current.as_map())
            next_flags[flag_key] = flag
            self._current = FlagSet(version, next_flags)
            self._change_log.append(FlagChange(version, flag_key, flag, False))
            return flag

    def remove_flag(self, flag_key: str) -> bool:
        with self._writer_lock:
            if flag_key not in self._current.as_map():
                return False
            version = self._current.version + 1
            next_flags = dict(self._current.as_map())
            removed = next_flags.pop(flag_key)
            self._current = FlagSet(version, next_flags)
            self._change_log.append(FlagChange(version, flag_key, removed, True))
            return True

    def register_watch(self, watcher_id: str, after_version: int) -> None:
        """Register a watcher at the current version (or a chosen watermark)."""
        with self._writer_lock:
            self._watchers[watcher_id] = after_version

    def poll(self, watcher_id: str) -> List[FlagChange]:
        """Versioned watch list: every change with version above the watcher's
        watermark, in order; the watermark advances to the newest version
        seen. A watcher that lags misses nothing."""
        with self._writer_lock:
            if watcher_id not in self._watchers:
                raise ValueError(f"unknown watcher: {watcher_id}")
            watermark = self._watchers[watcher_id]
            out = [c for c in self._change_log if c.version > watermark]
            if out:
                self._watchers[watcher_id] = max(c.version for c in out)
            return out

    def current_version(self) -> int:
        return self._current.version
