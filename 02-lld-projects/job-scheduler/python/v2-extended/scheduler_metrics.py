"""SchedulerMetrics for job-scheduler (v2-extended)."""

import threading
from typing import Dict


class SchedulerMetrics:
    """Thread-safe counters for job scheduler observability."""

    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._submitted = 0
        self._succeeded = 0
        self._failed = 0
        self._retried = 0
        self._cancelled = 0

    def record_submitted(self) -> None:
        with self._lock:
            self._submitted += 1

    def record_succeeded(self) -> None:
        with self._lock:
            self._succeeded += 1

    def record_failed(self) -> None:
        with self._lock:
            self._failed += 1

    def record_retried(self) -> None:
        with self._lock:
            self._retried += 1

    def record_cancelled(self) -> None:
        with self._lock:
            self._cancelled += 1

    def snapshot(self) -> Dict[str, int]:
        with self._lock:
            return {
                "submitted": self._submitted,
                "succeeded": self._succeeded,
                "failed": self._failed,
                "retried": self._retried,
                "cancelled": self._cancelled,
            }

    def describe(self) -> str:
        snap = self.snapshot()
        return (
            f"SchedulerMetrics:submitted={snap['submitted']},"
            f"succeeded={snap['succeeded']},failed={snap['failed']},"
            f"retried={snap['retried']},cancelled={snap['cancelled']}"
        )
