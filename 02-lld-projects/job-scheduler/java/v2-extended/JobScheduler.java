import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

/**
 * Extended JobScheduler with pluggable triggers, priorities, retries, and metrics.
 */
public class JobScheduler {
    private static final class ScheduledJob {
        final String jobId;
        final Runnable action;
        final Trigger trigger;
        final int priority;
        final RetryPolicy retryPolicy;
        int attempts = 0;
        String status = "SCHEDULED";

        ScheduledJob(String jobId, Runnable action, Trigger trigger, int priority, RetryPolicy retryPolicy) {
            this.jobId = jobId;
            this.action = action;
            this.trigger = trigger;
            this.priority = priority;
            this.retryPolicy = retryPolicy;
        }
    }

    private final PriorityJobQueue<ScheduledJob> queue;
    private final WorkerPool workerPool;
    private final SchedulerMetrics metrics;
    private final RetryPolicy defaultRetryPolicy;
    private final Map<String, ScheduledJob> jobs = new HashMap<>();

    public JobScheduler() {
        this(4, 1000, new ExponentialBackoffPolicy());
    }

    public JobScheduler(int maxWorkers, int queueCapacity, RetryPolicy defaultRetryPolicy) {
        this.queue = new PriorityJobQueue<>(queueCapacity);
        this.workerPool = new WorkerPool(maxWorkers);
        this.metrics = new SchedulerMetrics();
        this.defaultRetryPolicy = defaultRetryPolicy != null ? defaultRetryPolicy : new ExponentialBackoffPolicy();
    }

    public synchronized boolean schedule(String jobId, Runnable action, Trigger trigger, int priority, RetryPolicy retryPolicy, long nowMs) {
        Long nextRun = trigger.nextFireTime(nowMs - 1);
        if (nextRun == null) {
            return false;
        }
        ScheduledJob job = new ScheduledJob(
                jobId,
                action,
                trigger,
                priority,
                retryPolicy != null ? retryPolicy : defaultRetryPolicy
        );
        if (!queue.push(jobId, nextRun, priority, job)) {
            return false;
        }
        jobs.put(jobId, job);
        metrics.recordSubmitted();
        return true;
    }

    public synchronized boolean cancel(String jobId) {
        ScheduledJob job = jobs.get(jobId);
        if (job == null || "SUCCEEDED".equals(job.status) || "FAILED".equals(job.status) || "CANCELLED".equals(job.status)) {
            return false;
        }
        job.status = "CANCELLED";
        queue.cancel(jobId);
        metrics.recordCancelled();
        return true;
    }

    public int runDue(long nowMs) {
        int executed = 0;
        List<Future<?>> futures = new ArrayList<>();
        while (true) {
            PriorityJobQueue.QueuedEntry<ScheduledJob> entry = queue.popDue(nowMs);
            if (entry == null) {
                break;
            }
            ScheduledJob job = entry.payload;
            synchronized (this) {
                if ("CANCELLED".equals(job.status)) {
                    continue;
                }
            }
            executed++;
            futures.add(workerPool.submit(() -> executeJob(job, nowMs)));
        }
        for (Future<?> f : futures) {
            try {
                f.get();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (ExecutionException ignored) {
            }
        }
        return executed;
    }

    private void executeJob(ScheduledJob job, long nowMs) {
        synchronized (this) {
            if ("CANCELLED".equals(job.status)) {
                return;
            }
            job.status = "RUNNING";
        }
        try {
            job.action.run();
            synchronized (this) {
                metrics.recordSucceeded();
                Long nextRun = job.trigger.isRecurring() ? job.trigger.nextFireTime(nowMs) : null;
                if (nextRun != null && !"CANCELLED".equals(job.status)) {
                    job.attempts = 0;
                    job.status = "SCHEDULED";
                    queue.push(job.jobId, nextRun, job.priority, job);
                } else {
                    job.status = "SUCCEEDED";
                }
            }
        } catch (RuntimeException ex) {
            synchronized (this) {
                job.attempts++;
                if (job.retryPolicy.shouldRetry(job.attempts)) {
                    long delay = job.retryPolicy.nextDelayMs(job.attempts);
                    job.status = "RETRYING";
                    metrics.recordRetried();
                    queue.push(job.jobId, nowMs + delay, job.priority, job);
                } else {
                    job.status = "FAILED";
                    metrics.recordFailed();
                }
            }
        }
    }

    public synchronized String getStatus(String jobId) {
        ScheduledJob job = jobs.get(jobId);
        return job != null ? job.status : null;
    }

    public SchedulerMetrics getMetrics() {
        return metrics;
    }

    public void stop() {
        workerPool.shutdown();
    }

    public String describe() {
        return "JobScheduler:[" + queue.describe() + ", " + metrics.describe() + "]";
    }
}
