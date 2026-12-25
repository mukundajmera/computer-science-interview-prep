"""DeadLetterQueue for job-scheduler (v3-optimized)."""

from dataclasses import dataclass
import threading
from typing import Any, Dict, List, Optional


@dataclass(frozen=True)
class DeadLetterEntry:
    job_id: str
    reason: str
    failed_at_ms: int
    attempts: int
    payload: Any = None


class DeadLetterQueue:
    """Thread-safe dead-letter queue for permanently failed jobs."""

    def __init__(self, max_size: int = 1000) -> None:
        if max_size <= 0:
            raise ValueError("max_size must be positive")
        self.max_size = max_size
        self._lock = threading.Lock()
        self._entries: Dict[str, DeadLetterEntry] = {}

    def enqueue(
        self,
        job_id: str,
        reason: str,
        failed_at_ms: int,
        attempts: int = 1,
        payload: Any = None,
    ) -> bool:
        with self._lock:
            if job_id not in self._entries and len(self._entries) >= self.max_size:
                return False
            self._entries[job_id] = DeadLetterEntry(
                job_id=job_id,
                reason=reason,
                failed_at_ms=failed_at_ms,
                attempts=attempts,
                payload=payload,
            )
            return True

    def get(self, job_id: str) -> Optional[DeadLetterEntry]:
        with self._lock:
            return self._entries.get(job_id)

    def list_entries(self) -> List[DeadLetterEntry]:
        with self._lock:
            return list(self._entries.values())

    def drain(self) -> List[DeadLetterEntry]:
        with self._lock:
            items = list(self._entries.values())
            self._entries.clear()
            return items

    def size(self) -> int:
        with self._lock:
            return len(self._entries)

    def describe(self) -> str:
        return f"DeadLetterQueue:size={self.size()},max_size={self.max_size}"
