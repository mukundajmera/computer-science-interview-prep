"""Runnable demo for cascading-failure-defense.md.

Each defense the doc describes, as a small deterministic mechanism with
logical latencies (never wall time): timeouts with graceful degradation
to a cached response, bulkheads isolating per-dependency concurrency,
Little's Law capacity math, priority drop queues for load shedding, and
a CoDel-style queue-sojourn monitor against bufferbloat.
"""

from typing import List, Optional, Tuple

FRESH = "fresh"
FALLBACK_CACHE = "fallback-cache"


def serve_with_timeout(latency_ms: int, budget_ms: int, fresh_value: str, cached_value: str) -> Tuple[str, str]:
    """Timeout + graceful degradation: a call that would exceed its
    budget is cut short and answered with the stale cached value instead
    of a hard error."""
    if latency_ms > budget_ms:
        return cached_value, FALLBACK_CACHE
    return fresh_value, FRESH


def littles_law_concurrency(requests_per_second: float, latency_seconds: float) -> float:
    """L = lambda * W: concurrency the system must sustain."""
    return requests_per_second * latency_seconds


class Bulkhead:
    """Per-dependency concurrency limiter: one slow dependency can only
    exhaust its own pool, never a neighbor's."""

    def __init__(self, max_concurrent: int):
        if max_concurrent < 1:
            raise ValueError("max_concurrent must be >= 1")
        self.max_concurrent = max_concurrent
        self.in_flight = 0
        self.rejected = 0

    def try_acquire(self) -> bool:
        if self.in_flight >= self.max_concurrent:
            self.rejected += 1
            return False
        self.in_flight += 1
        return True

    def release(self) -> None:
        if self.in_flight > 0:
            self.in_flight -= 1


class PriorityDropQueue:
    """Load shedding that knows critical from background traffic: when
    the queue is full, the lowest-priority waiting request is dropped
    first; a new low-priority request is shed instead of admitted."""

    def __init__(self, max_size: int):
        if max_size < 1:
            raise ValueError("max_size must be >= 1")
        self.max_size = max_size
        self._queue: List[Tuple[int, str]] = []  # (priority, request_id)

    def offer(self, request_id: str, priority: int) -> Tuple[str, Optional[str]]:
        """Returns (decision, dropped_request_id)."""
        if len(self._queue) < self.max_size:
            self._queue.append((priority, request_id))
            return "enqueued", None
        lowest_priority, lowest_id = min(self._queue)
        if priority > lowest_priority:
            self._queue.remove((lowest_priority, lowest_id))
            self._queue.append((priority, request_id))
            return "enqueued", lowest_id
        return "shed", request_id

    def queued_ids(self) -> List[str]:
        return [request_id for _, request_id in self._queue]


class CoDelMonitor:
    """Controlled Delay: once the minimum sojourn time over a sliding
    window stays above target, start dropping to signal backpressure,
    keeping the queue small and latency low."""

    def __init__(self, target_sojourn_ms: int, window_size: int):
        if target_sojourn_ms < 1 or window_size < 1:
            raise ValueError("target and window must be >= 1")
        self.target_sojourn_ms = target_sojourn_ms
        self.window_size = window_size
        self._window: List[int] = []

    def should_drop(self, sojourn_ms: int) -> bool:
        self._window.append(sojourn_ms)
        if len(self._window) > self.window_size:
            self._window.pop(0)
        if len(self._window) < self.window_size:
            return False
        return min(self._window) > self.target_sojourn_ms


def main() -> None:
    print("slow call:", serve_with_timeout(500, 100, "live recommendations", "yesterday's recommendations"))
    print("fast call:", serve_with_timeout(50, 100, "live recommendations", "yesterday's recommendations"))
    print("Little's Law (100 rps x 50ms):", littles_law_concurrency(100, 0.05))

    payments = Bulkhead(1)
    search = Bulkhead(1)
    print("payments acquire 1:", payments.try_acquire())
    print("payments acquire 2 (shed):", payments.try_acquire())
    print("search still served:", search.try_acquire())

    queue = PriorityDropQueue(2)
    print(queue.offer("sync-job", priority=1))
    print(queue.offer("checkout", priority=9))
    print(queue.offer("analytics", priority=1))
    print(queue.offer("payment", priority=9), "queue now:", queue.queued_ids())

    codel = CoDelMonitor(target_sojourn_ms=50, window_size=3)
    print("CoDel drops for sojourns [10,20,30,80,90,100]:",
          [codel.should_drop(s) for s in [10, 20, 30, 80, 90, 100]])


if __name__ == "__main__":
    main()
