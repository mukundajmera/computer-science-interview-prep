"""LeaseManager for job-scheduler (v3-optimized)."""

from dataclasses import dataclass
import threading
from typing import Dict, List, Optional


@dataclass
class Lease:
    job_id: str
    owner_id: str
    expires_at_ms: int


class LeaseManager:
    """Thread-safe lease manager for exclusive job execution ownership."""

    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._leases: Dict[str, Lease] = {}

    def acquire_lease(self, job_id: str, owner_id: str, now_ms: int, ttl_ms: int) -> bool:
        if ttl_ms <= 0:
            raise ValueError("ttl_ms must be positive")
        with self._lock:
            existing = self._leases.get(job_id)
            if existing is not None and existing.expires_at_ms > now_ms and existing.owner_id != owner_id:
                return False
            self._leases[job_id] = Lease(job_id=job_id, owner_id=owner_id, expires_at_ms=now_ms + ttl_ms)
            return True

    def renew_lease(self, job_id: str, owner_id: str, now_ms: int, ttl_ms: int) -> bool:
        if ttl_ms <= 0:
            raise ValueError("ttl_ms must be positive")
        with self._lock:
            existing = self._leases.get(job_id)
            if existing is None or existing.owner_id != owner_id or existing.expires_at_ms <= now_ms:
                return False
            existing.expires_at_ms = now_ms + ttl_ms
            return True

    def release_lease(self, job_id: str, owner_id: str) -> bool:
        with self._lock:
            existing = self._leases.get(job_id)
            if existing is None or existing.owner_id != owner_id:
                return False
            del self._leases[job_id]
            return True

    def get_holder(self, job_id: str, now_ms: int) -> Optional[str]:
        with self._lock:
            existing = self._leases.get(job_id)
            if existing is None or existing.expires_at_ms <= now_ms:
                return None
            return existing.owner_id

    def expired_leases(self, now_ms: int) -> List[Lease]:
        with self._lock:
            return [lease for lease in self._leases.values() if lease.expires_at_ms <= now_ms]

    def remove_expired(self, now_ms: int) -> List[str]:
        with self._lock:
            expired_ids = [jid for jid, lease in self._leases.items() if lease.expires_at_ms <= now_ms]
            for jid in expired_ids:
                del self._leases[jid]
            return expired_ids

    def describe(self) -> str:
        with self._lock:
            return f"LeaseManager:active_leases={len(self._leases)}"
