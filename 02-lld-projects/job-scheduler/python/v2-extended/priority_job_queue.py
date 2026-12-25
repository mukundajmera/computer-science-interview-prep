"""PriorityJobQueue for job-scheduler (v2-extended)."""

from dataclasses import dataclass, field
import heapq
import threading
from typing import Any, List, Optional, Tuple


@dataclass(order=True)
class QueuedJob:
    """Priority-ordered wrapper for a scheduled job."""

    next_run_ms: int
    neg_priority: int
    sequence: int
    job_id: str = field(compare=False)
    payload: Any = field(compare=False)


class PriorityJobQueue:
    """Thread-safe bounded min-heap ordered by due time then highest priority."""

    def __init__(self, capacity: int = 1000) -> None:
        if capacity <= 0:
            raise ValueError("capacity must be positive")
        self.capacity = capacity
        self._lock = threading.Lock()
        self._heap: List[QueuedJob] = []
        self._seq = 0
        self._cancelled: set[str] = set()

    def push(self, job_id: str, next_run_ms: int, priority: int, payload: Any) -> bool:
        with self._lock:
            active_size = sum(1 for item in self._heap if item.job_id not in self._cancelled)
            if active_size >= self.capacity:
                return False
            self._cancelled.discard(job_id)
            self._seq += 1
            heapq.heappush(
                self._heap,
                QueuedJob(next_run_ms, -priority, self._seq, job_id, payload),
            )
            return True

    def cancel(self, job_id: str) -> None:
        with self._lock:
            self._cancelled.add(job_id)

    def pop_due(self, now_ms: int) -> Optional[Tuple[str, Any]]:
        with self._lock:
            while self._heap:
                head = self._heap[0]
                if head.job_id in self._cancelled:
                    heapq.heappop(self._heap)
                    continue
                if head.next_run_ms > now_ms:
                    return None
                item = heapq.heappop(self._heap)
                return item.job_id, item.payload
            return None

    def size(self) -> int:
        with self._lock:
            return sum(1 for item in self._heap if item.job_id not in self._cancelled)

    def describe(self) -> str:
        return f"PriorityJobQueue:size={self.size()},capacity={self.capacity}"
