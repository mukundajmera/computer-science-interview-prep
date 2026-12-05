"""Tumbling-window sums with checkpoints and per-window event-id dedup."""

import copy
from dataclasses import dataclass
from typing import Any, Dict, List, Tuple


@dataclass(frozen=True)
class WindowTotal:
    start: int
    end: int
    count: int
    total: float


class CheckpointedAggregator:
    """Tumbling windows that survive a restart.

    `snapshot()` copies the window state, the watermark and the ids of events already counted.
    After a crash, `restore()` that snapshot and replay the source from the snapshot position:
    events whose id was already counted are ignored, so each event affects a window once.
    This gives the same totals as a run with no crash only when no watermark advance happens between the
    snapshot and the replay: restore() rewinds the watermark, and the late check runs before the dedup check,
    so replayed events can be classified differently from the first time.
    Ids are kept only while some window that holds them is open.
    """

    def __init__(self, window_size: int, allowed_lateness: int = 0):
        if window_size <= 0:
            raise ValueError("window_size must be positive")
        if allowed_lateness < 0:
            raise ValueError("allowed_lateness must not be negative")
        self.window_size = window_size
        self.allowed_lateness = allowed_lateness
        self.watermark = None
        self.windows: Dict[int, List[float]] = {}  # start -> [count, total]
        self.seen: Dict[int, set] = {}  # start -> ids counted in that window

    def process_event(self, event_id: str, timestamp: int, value: float) -> str:
        """Returns 'counted', 'duplicate' or 'late'."""
        if self.watermark is not None and timestamp < self.watermark - self.allowed_lateness:
            return "late"
        start = (timestamp // self.window_size) * self.window_size
        ids = self.seen.setdefault(start, set())
        if event_id in ids:
            return "duplicate"
        ids.add(event_id)
        state = self.windows.setdefault(start, [0, 0.0])
        state[0] += 1
        state[1] += float(value)
        return "counted"

    def advance_watermark(self, new_watermark: int) -> List[WindowTotal]:
        if self.watermark is not None and new_watermark <= self.watermark:
            return []
        self.watermark = new_watermark
        closed = []
        for start in sorted(self.windows):
            end = start + self.window_size
            if new_watermark >= end + self.allowed_lateness:
                count, total = self.windows[start]
                closed.append(WindowTotal(start, end, count, total))
        for result in closed:
            del self.windows[result.start]
            del self.seen[result.start]
        return closed

    def snapshot(self) -> Dict[str, Any]:
        return copy.deepcopy({"watermark": self.watermark, "windows": self.windows, "seen": self.seen})

    def restore(self, snapshot: Dict[str, Any]) -> None:
        state = copy.deepcopy(snapshot)
        self.watermark = state["watermark"]
        self.windows = state["windows"]
        self.seen = state["seen"]
