import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Bounded worker pool for executing due jobs concurrently.
 */
public class WorkerPool {
    private final int maxWorkers;
    private final ExecutorService executor;
    private volatile boolean shutdown = false;

    public WorkerPool(int maxWorkers) {
        if (maxWorkers <= 0) {
            throw new IllegalArgumentException("maxWorkers must be positive");
        }
        this.maxWorkers = maxWorkers;
        this.executor = Executors.newFixedThreadPool(maxWorkers);
    }

    public Future<?> submit(Runnable task) {
        if (shutdown) {
            throw new IllegalStateException("WorkerPool is shut down");
        }
        return executor.submit(task);
    }

    public <V> Future<V> submit(Callable<V> task) {
        if (shutdown) {
            throw new IllegalStateException("WorkerPool is shut down");
        }
        return executor.submit(task);
    }

    public void shutdown() {
        shutdown = true;
        executor.shutdown();
        try {
            executor.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public String describe() {
        return "WorkerPool:maxWorkers=" + maxWorkers + ",shutdown=" + shutdown;
    }
}
