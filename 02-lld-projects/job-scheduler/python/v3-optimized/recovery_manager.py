"""RecoveryManager for job-scheduler (v3-optimized)."""

import threading
from typing import Dict, List, Optional

from dead_letter_queue import DeadLetterQueue
from lease_manager import LeaseManager


class RecoveryManager:
    """Recovers jobs whose worker leases expired, routing excess failures to DLQ."""

    def __init__(
        self,
        lease_manager: LeaseManager,
        dlq: Optional[DeadLetterQueue] = None,
        max_recoveries: int = 2,
    ) -> None:
        if max_recoveries < 0:
            raise ValueError("max_recoveries must be non-negative")
        self.lease_manager = lease_manager
        self.dlq = dlq or DeadLetterQueue()
        self.max_recoveries = max_recoveries
        self._lock = threading.Lock()
        self._recovery_counts: Dict[str, int] = {}

    def recover_expired(self, now_ms: int) -> List[str]:
        expired_ids = self.lease_manager.remove_expired(now_ms)
        requeued: List[str] = []
        with self._lock:
            for job_id in expired_ids:
                count = self._recovery_counts.get(job_id, 0) + 1
                self._recovery_counts[job_id] = count
                if count <= self.max_recoveries:
                    requeued.append(job_id)
                else:
                    self.dlq.enqueue(
                        job_id=job_id,
                        reason="lease_expired_max_recoveries",
                        failed_at_ms=now_ms,
                        attempts=count,
                    )
        return requeued

    def recovery_count(self, job_id: str) -> int:
        with self._lock:
            return self._recovery_counts.get(job_id, 0)

    def describe(self) -> str:
        return (
            f"RecoveryManager:max_recoveries={self.max_recoveries},"
            f"dlq_size={self.dlq.size()}"
        )
