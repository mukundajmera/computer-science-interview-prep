"""JobScheduler for job-scheduler (v2-extended)."""

from dataclasses import dataclass
import threading
from typing import Callable, Dict, Optional

from exponential_backoff_policy import ExponentialBackoffPolicy
from priority_job_queue import PriorityJobQueue
from retry_policy import RetryPolicy
from scheduler_metrics import SchedulerMetrics
from trigger import Trigger
from worker_pool import WorkerPool


@dataclass
class ScheduledJob:
    job_id: str
    action: Callable[[], None]
    trigger: Trigger
    priority: int
    retry_policy: RetryPolicy
    attempts: int = 0
    status: str = "SCHEDULED"


class JobScheduler:
    """Extended job scheduler with pluggable triggers, priorities, retries, and metrics."""

    def __init__(
        self,
        max_workers: int = 4,
        queue_capacity: int = 1000,
        default_retry_policy: Optional[RetryPolicy] = None,
    ) -> None:
        self.queue = PriorityJobQueue(capacity=queue_capacity)
        self.worker_pool = WorkerPool(max_workers=max_workers)
        self.metrics = SchedulerMetrics()
        self.default_retry_policy = default_retry_policy or ExponentialBackoffPolicy()
        self._lock = threading.Lock()
        self._jobs: Dict[str, ScheduledJob] = {}

    def schedule(
        self,
        job_id: str,
        action: Callable[[], None],
        trigger: Trigger,
        priority: int = 0,
        retry_policy: Optional[RetryPolicy] = None,
        now_ms: int = 0,
    ) -> bool:
        next_run = trigger.next_fire_time(now_ms - 1)
        if next_run is None:
            return False
        job = ScheduledJob(
            job_id=job_id,
            action=action,
            trigger=trigger,
            priority=priority,
            retry_policy=retry_policy or self.default_retry_policy,
        )
        with self._lock:
            if not self.queue.push(job_id, next_run, priority, job):
                return False
            self._jobs[job_id] = job
            self.metrics.record_submitted()
        return True

    def cancel(self, job_id: str) -> bool:
        with self._lock:
            job = self._jobs.get(job_id)
            if job is None or job.status in ("SUCCEEDED", "FAILED", "CANCELLED"):
                return False
            job.status = "CANCELLED"
            self.queue.cancel(job_id)
            self.metrics.record_cancelled()
            return True

    def run_due(self, now_ms: int) -> int:
        """Execute all jobs due at or before now_ms and return count executed."""
        executed = 0
        futures = []
        while True:
            popped = self.queue.pop_due(now_ms)
            if popped is None:
                break
            _, job = popped
            if job.status == "CANCELLED":
                continue
            executed += 1
            futures.append(self.worker_pool.submit(lambda j=job: self._execute(j, now_ms)))
        for fut in futures:
            fut.result()
        return executed

    def _execute(self, job: ScheduledJob, now_ms: int) -> None:
        with self._lock:
            if job.status == "CANCELLED":
                return
            job.status = "RUNNING"
        try:
            job.action()
            with self._lock:
                self.metrics.record_succeeded()
                next_run = job.trigger.next_fire_time(now_ms) if job.trigger.is_recurring() else None
                if next_run is not None and job.status != "CANCELLED":
                    job.attempts = 0
                    job.status = "SCHEDULED"
                    self.queue.push(job.job_id, next_run, job.priority, job)
                else:
                    job.status = "SUCCEEDED"
        except Exception:
            with self._lock:
                job.attempts += 1
                if job.retry_policy.should_retry(job.attempts):
                    delay = job.retry_policy.next_delay_ms(job.attempts)
                    job.status = "RETRYING"
                    self.metrics.record_retried()
                    self.queue.push(job.job_id, now_ms + delay, job.priority, job)
                else:
                    job.status = "FAILED"
                    self.metrics.record_failed()

    def get_status(self, job_id: str) -> Optional[str]:
        with self._lock:
            job = self._jobs.get(job_id)
            return job.status if job else None

    def stop(self) -> None:
        self.worker_pool.shutdown(wait=True)

    def describe(self) -> str:
        return f"JobScheduler:[{self.queue.describe()}, {self.metrics.describe()}]"
