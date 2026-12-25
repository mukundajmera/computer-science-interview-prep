"""IdempotencyStore for job-scheduler (v3-optimized)."""

from dataclasses import dataclass
import threading
from typing import Any, Dict, Optional


@dataclass
class ExecutionRecord:
    execution_key: str
    completed: bool = False
    result: Any = None
    created_at_ms: int = 0


class IdempotencyStore:
    """Thread-safe store preventing duplicate execution of the same job run."""

    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._records: Dict[str, ExecutionRecord] = {}

    def try_acquire(self, execution_key: str, now_ms: int = 0) -> bool:
        with self._lock:
            if execution_key in self._records:
                return False
            self._records[execution_key] = ExecutionRecord(
                execution_key=execution_key,
                completed=False,
                created_at_ms=now_ms,
            )
            return True

    def mark_completed(self, execution_key: str, result: Any = None) -> None:
        with self._lock:
            record = self._records.get(execution_key)
            if record is None:
                record = ExecutionRecord(execution_key=execution_key)
                self._records[execution_key] = record
            record.completed = True
            record.result = result

    def is_completed(self, execution_key: str) -> bool:
        with self._lock:
            record = self._records.get(execution_key)
            return bool(record and record.completed)

    def get_result(self, execution_key: str) -> Optional[Any]:
        with self._lock:
            record = self._records.get(execution_key)
            return record.result if record and record.completed else None

    def size(self) -> int:
        with self._lock:
            return len(self._records)

    def describe(self) -> str:
        return f"IdempotencyStore:entries={self.size()}"
