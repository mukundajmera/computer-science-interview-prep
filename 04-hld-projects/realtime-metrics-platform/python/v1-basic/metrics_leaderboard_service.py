from dataclasses import dataclass
from typing import List, Protocol


@dataclass(frozen=True)
class LeaderboardEntry:
    actor_id: str
    score: float
    updated_at_ms: int


@dataclass(frozen=True)
class LeaderboardSnapshot:
    leaderboard_id: str
    entries: List[LeaderboardEntry]
    computed_at_ms: int


class LeaderboardProjection(Protocol):
    """Projection contract for ranking materialization."""

    def record_result(
        self, leaderboard_id: str, actor_id: str, score: float, event_timestamp_ms: int
    ) -> None: ...

    def top_k(self, leaderboard_id: str, k: int) -> List[LeaderboardEntry]: ...

    def snapshot(self, leaderboard_id: str, limit: int) -> LeaderboardSnapshot: ...


class MetricsLeaderboardService(Protocol):
    """Service boundary for metrics-to-leaderboard flow."""

    def ingest_point(
        self, metric_name: str, actor_id: str, value: float, timestamp_ms: int
    ) -> None: ...

    def get_snapshot(self, leaderboard_id: str, limit: int) -> LeaderboardSnapshot: ...


import threading
import time
from collections import defaultdict
from typing import Callable, Dict, Optional


@dataclass(frozen=True)
class WindowRollup:
    """Aggregated total for one tumbling window of one metric."""
    metric_name: str
    window_start_ms: int
    window_end_ms: int
    total_value: float
    point_count: int


DEFAULT_WINDOW_MS = 60_000


class InMemoryMetricsLeaderboardService:
    """In-memory v1 core for the realtime metrics platform: an ingest path,
    fixed-size tumbling-window aggregation, and a query API over the
    resulting rollups. Also satisfies the LeaderboardProjection contract,
    so the leaderboard snapshot is materialized from the same rollups.

    Semantics (same as the Java v1):
    - Every ingested point lands in exactly one tumbling window:
      window_start = timestamp_ms - (timestamp_ms % window_size_ms) using
      floor semantics for negative timestamps.
    - Rollups are per (metric, window_start, actor): running sum and count.
    - A leaderboard id IS a metric name in v1 (documented mapping); an
      actor's leaderboard score is the sum over all of that metric's
      windows, ranked score-desc with actor_id-asc tie-break.
    - query_rollups returns per-window totals (summed across actors) for
      windows intersecting [from_ms, to_ms), ordered by window start.
    """

    def __init__(self, window_size_ms: int = DEFAULT_WINDOW_MS,
                 clock_ms: Optional[Callable[[], float]] = None) -> None:
        if window_size_ms <= 0:
            raise ValueError("window size must be > 0")
        self._window_size_ms = window_size_ms
        self._clock_ms = clock_ms or (lambda: time.time() * 1000.0)
        # metric -> window_start -> actor -> [sum, count]
        self._rollups: Dict[str, Dict[int, Dict[str, list]]] = defaultdict(
            lambda: defaultdict(lambda: defaultdict(lambda: [0.0, 0])))
        # metric -> actor -> latest event timestamp seen
        self._last_event_ms: Dict[str, Dict[str, int]] = defaultdict(dict)
        self._lock = threading.Lock()

    # --- ingest path ----------------------------------------------------------
    def ingest_point(self, metric_name: str, actor_id: str, value: float,
                     timestamp_ms: int) -> None:
        with self._lock:
            # Python % is floor-mod, so this matches Java's Math.floorMod
            window_start = timestamp_ms - (timestamp_ms % self._window_size_ms)
            cell = self._rollups[metric_name][window_start][actor_id]
            cell[0] += value
            cell[1] += 1
            latest = self._last_event_ms[metric_name]
            latest[actor_id] = max(latest.get(actor_id, timestamp_ms), timestamp_ms)

    # --- query API over rollups -----------------------------------------------
    def query_rollups(self, metric_name: str, from_ms: int, to_ms: int):
        """Per-window totals for a metric, windows intersecting [from_ms, to_ms), by start."""
        with self._lock:
            out = []
            for start, actors in self._rollups.get(metric_name, {}).items():
                end = start + self._window_size_ms
                if start < to_ms and end > from_ms:
                    total = sum(c[0] for c in actors.values())
                    count = sum(c[1] for c in actors.values())
                    out.append(WindowRollup(metric_name, start, end, total, count))
            out.sort(key=lambda r: r.window_start_ms)
            return out

    def _ranked(self, metric_name: str, limit: int):
        if limit <= 0:
            return []
        with self._lock:
            latest = self._last_event_ms.get(metric_name, {})
            totals: Dict[str, float] = defaultdict(float)
            for window in self._rollups.get(metric_name, {}).values():
                for actor, cell in window.items():
                    totals[actor] += cell[0]
            entries = [LeaderboardEntry(actor, total, latest.get(actor, 0))
                       for actor, total in totals.items()]
            entries.sort(key=lambda e: (-e.score, e.actor_id))
            return entries[:limit]

    # --- MetricsLeaderboardService boundary -----------------------------------
    def get_snapshot(self, leaderboard_id: str, limit: int) -> LeaderboardSnapshot:
        return LeaderboardSnapshot(leaderboard_id, self._ranked(leaderboard_id, limit),
                                   int(self._clock_ms()))

    # --- LeaderboardProjection -------------------------------------------------
    def record_result(self, leaderboard_id: str, actor_id: str, score: float,
                      event_timestamp_ms: int) -> None:
        self.ingest_point(leaderboard_id, actor_id, score, event_timestamp_ms)

    def top_k(self, leaderboard_id: str, k: int):
        return self._ranked(leaderboard_id, k)

    def snapshot(self, leaderboard_id: str, limit: int) -> LeaderboardSnapshot:
        return self.get_snapshot(leaderboard_id, limit)
