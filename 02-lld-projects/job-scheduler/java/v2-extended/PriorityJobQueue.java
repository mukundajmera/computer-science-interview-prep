import java.util.Comparator;
import java.util.HashSet;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe bounded priority queue ordered by due time then highest priority.
 */
public class PriorityJobQueue<T> {
    public static final class QueuedEntry<T> {
        public final String jobId;
        public final long nextRunMs;
        public final int priority;
        public final long sequence;
        public final T payload;

        QueuedEntry(String jobId, long nextRunMs, int priority, long sequence, T payload) {
            this.jobId = jobId;
            this.nextRunMs = nextRunMs;
            this.priority = priority;
            this.sequence = sequence;
            this.payload = payload;
        }
    }

    private final int capacity;
    private final AtomicLong seq = new AtomicLong();
    private final Set<String> cancelled = new HashSet<>();
    private final PriorityQueue<QueuedEntry<T>> heap = new PriorityQueue<>(
            Comparator.<QueuedEntry<T>>comparingLong(e -> e.nextRunMs)
                    .thenComparingInt(e -> -e.priority)
                    .thenComparingLong(e -> e.sequence)
    );

    public PriorityJobQueue(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        this.capacity = capacity;
    }

    public synchronized boolean push(String jobId, long nextRunMs, int priority, T payload) {
        int active = 0;
        for (QueuedEntry<T> item : heap) {
            if (!cancelled.contains(item.jobId)) {
                active++;
            }
        }
        if (active >= capacity) {
            return false;
        }
        cancelled.remove(jobId);
        heap.offer(new QueuedEntry<>(jobId, nextRunMs, priority, seq.incrementAndGet(), payload));
        return true;
    }

    public synchronized void cancel(String jobId) {
        cancelled.add(jobId);
    }

    public synchronized QueuedEntry<T> popDue(long nowMs) {
        while (!heap.isEmpty()) {
            QueuedEntry<T> head = heap.peek();
            if (cancelled.contains(head.jobId)) {
                heap.poll();
                continue;
            }
            if (head.nextRunMs > nowMs) {
                return null;
            }
            return heap.poll();
        }
        return null;
    }

    public synchronized int size() {
        int count = 0;
        for (QueuedEntry<T> item : heap) {
            if (!cancelled.contains(item.jobId)) {
                count++;
            }
        }
        return count;
    }

    public String describe() {
        return "PriorityJobQueue:size=" + size() + ",capacity=" + capacity;
    }
}
