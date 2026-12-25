"""Demo entry point for job-scheduler (v3-optimized)."""

from dead_letter_queue import DeadLetterQueue
from idempotency_store import IdempotencyStore
from job_scheduler import JobScheduler
from lease_manager import LeaseManager
from recovery_manager import RecoveryManager
from shard_manager import ShardManager


def main() -> None:
    scheduler = JobScheduler()
    shards = ShardManager(num_shards=8)
    leases = LeaseManager()
    dlq = DeadLetterQueue()
    recovery = RecoveryManager(leases, dlq, max_recoveries=1)
    idem = IdempotencyStore()

    owner = shards.owner_for("job-alpha", ["worker-1", "worker-2"])
    if idem.try_acquire("job-alpha:run1", now_ms=100):
        if leases.acquire_lease("job-alpha", owner, now_ms=100, ttl_ms=50):
            idem.mark_completed("job-alpha:run1", "ok")
            leases.release_lease("job-alpha", owner)

    leases.acquire_lease("job-beta", "worker-1", now_ms=100, ttl_ms=20)
    requeued = recovery.recover_expired(now_ms=150)

    print("Owner:", owner)
    print("Requeued:", requeued)
    print(scheduler.describe())
    print(shards.describe(), leases.describe(), recovery.describe(), idem.describe(), dlq.describe())
    scheduler.executor.stop()


if __name__ == "__main__":
    main()
