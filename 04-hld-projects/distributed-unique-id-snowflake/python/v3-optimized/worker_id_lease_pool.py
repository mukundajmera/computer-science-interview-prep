"""Worker-ID lease pool with TTL, heartbeat and fencing (v3 item 3).

Extends v2's lease-pool design (FOLLOW-UPS.md #3, ZooKeeper ephemeral
nodes) with the part the follow-up leaves as an exercise: the SESSION
EXPIRY. v2's pool reclaims an ID only on an explicit release, so a node
that dies without releasing holds its ID forever. v3 leases expire after
lease_ttl_millis unless the holder heartbeats; an expired ID is reclaimed
for a replacement node; and a monotonically increasing fencing token per
ID rejects any stale holder that acts ON THE POOL after losing its
lease - the split brain where two nodes believe they own the same worker
ID and emit colliding IDs (PITFALLS.md #2). Note the boundary: fencing is
enforced at pool operations (acquire/heartbeat/release); the ID generator
itself does not re-check the lease on every next_id, so a holder is
expected to stop generating when its heartbeat raises StaleLeaseError.
"""
import threading

from exceptions import StaleLeaseError, WorkerIdPoolExhaustedError


class Lease:
    """A held worker ID. fencing_token increases with every (re)issue of
    the same ID: a holder can detect it lost the lease, and the pool
    rejects stale tokens."""

    def __init__(self, worker_id: int, fencing_token: int):
        self.worker_id = worker_id
        self.fencing_token = fencing_token

    def __repr__(self):
        return f"Lease(worker_id={self.worker_id}, fencing_token={self.fencing_token})"


class WorkerIdLeasePool:
    def __init__(self, max_worker_id: int = 1023, lease_ttl_millis: int = 10_000,
                 clock=None):
        if max_worker_id < 0:
            raise ValueError("max_worker_id can't be less than 0")
        if lease_ttl_millis <= 0:
            raise ValueError("lease_ttl_millis must be positive")
        self.max_worker_id = max_worker_id
        self.lease_ttl_millis = lease_ttl_millis
        self._clock = clock  # injectable, milliseconds; None -> real time
        self._lock = threading.Lock()
        # worker_id -> [fencing_token, expiry_ms]
        self._leases = {}
        self._next_token = 0

    def _now(self) -> int:
        if self._clock is not None:
            return self._clock()
        import time
        return int(time.time() * 1000)

    def _reclaim_expired(self, now: int) -> None:
        for worker_id, (_, expiry) in list(self._leases.items()):
            if now >= expiry:
                # Session expired (the node died without releasing): the ID
                # returns to the pool for a replacement node.
                del self._leases[worker_id]

    def acquire(self) -> Lease:
        """Claims the lowest worker ID with no live lease. Raises
        WorkerIdPoolExhaustedError when every ID is leased."""
        with self._lock:
            now = self._now()
            self._reclaim_expired(now)
            for worker_id in range(self.max_worker_id + 1):
                if worker_id not in self._leases:
                    self._next_token += 1
                    self._leases[worker_id] = [
                        self._next_token, now + self.lease_ttl_millis]
                    return Lease(worker_id, self._next_token)
            raise WorkerIdPoolExhaustedError(
                f"All {self.max_worker_id + 1} worker IDs are leased")

    def _check_holder(self, lease: Lease) -> list:
        current = self._leases.get(lease.worker_id)
        if current is None or current[0] != lease.fencing_token:
            # The lease expired (or was never ours): another node may hold
            # this ID now. Acting anyway risks duplicate IDs, so refuse.
            raise StaleLeaseError(
                f"Lease for worker ID {lease.worker_id} with fencing token "
                f"{lease.fencing_token} is no longer current")
        return current

    def heartbeat(self, lease: Lease) -> None:
        """Renews a live lease. A stale token raises StaleLeaseError - the
        caller must stop generating IDs and re-acquire."""
        with self._lock:
            self._reclaim_expired(self._now())
            current = self._check_holder(lease)
            current[1] = self._now() + self.lease_ttl_millis

    def release(self, lease: Lease) -> None:
        """Returns the ID to the pool. Only the current holder may release
        (a stale holder must not free a replacement's lease)."""
        with self._lock:
            self._reclaim_expired(self._now())
            self._check_holder(lease)
            del self._leases[lease.worker_id]

    def is_leased(self, worker_id: int) -> bool:
        with self._lock:
            self._reclaim_expired(self._now())
            return worker_id in self._leases

    def leased_count(self) -> int:
        with self._lock:
            self._reclaim_expired(self._now())
            return len(self._leases)
