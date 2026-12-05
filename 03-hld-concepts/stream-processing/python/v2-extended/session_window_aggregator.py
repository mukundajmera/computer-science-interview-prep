"""Session windows: a session grows while events keep arriving within `gap` of each other."""

from dataclasses import dataclass
from typing import Dict, List


@dataclass(frozen=True)
class SessionResult:
    key: str
    start: int
    end: int  # exclusive: last event time + gap
    count: int
    total: float


class SessionWindowAggregator:
    """Per-key sessions. An event at time t covers [t, t + gap). Overlapping sessions merge.

    A session closes once the watermark reaches end + allowed_lateness. An event older than
    watermark - allowed_lateness is dropped, the same rule as the v1 sliding windows.
    """

    def __init__(self, gap: int, allowed_lateness: int = 0):
        if gap <= 0:
            raise ValueError("gap must be positive")
        if allowed_lateness < 0:
            raise ValueError("allowed_lateness must not be negative")
        self.gap = gap
        self.allowed_lateness = allowed_lateness
        self.watermark = None
        self.sessions: Dict[str, List[list]] = {}  # key -> [[start, last_ts, count, total], ...] by start

    def process_event(self, key: str, timestamp: int, value: float = 1.0) -> bool:
        """Returns False when the event is dropped as too late."""
        if self.watermark is not None and timestamp < self.watermark - self.allowed_lateness:
            return False
        sessions = self.sessions.setdefault(key, [])
        merged = [timestamp, timestamp, 1, float(value)]
        keep = []
        for s in sessions:
            overlaps = timestamp < s[1] + self.gap and timestamp + self.gap > s[0]
            if overlaps:
                merged = [min(merged[0], s[0]), max(merged[1], s[1]), merged[2] + s[2], merged[3] + s[3]]
            else:
                keep.append(s)
        keep.append(merged)
        keep.sort(key=lambda s: s[0])
        self.sessions[key] = keep
        return True

    def advance_watermark(self, new_watermark: int) -> List[SessionResult]:
        if self.watermark is not None and new_watermark <= self.watermark:
            return []
        self.watermark = new_watermark
        results = []
        for key in list(self.sessions):
            open_sessions = []
            for s in self.sessions[key]:
                end = s[1] + self.gap
                if new_watermark >= end + self.allowed_lateness:
                    results.append(SessionResult(key, s[0], end, s[2], s[3]))
                else:
                    open_sessions.append(s)
            if open_sessions:
                self.sessions[key] = open_sessions
            else:
                del self.sessions[key]
        return sorted(results, key=lambda r: (r.start, r.key))

    def open_session_count(self) -> int:
        return sum(len(v) for v in self.sessions.values())
