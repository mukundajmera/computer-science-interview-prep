import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Bounded write buffer with a slow-down signal before it fills.
 * offer() returns "accepted", "slow_down" or "rejected". Once the size reaches highMark the buffer enters
 * slow mode: new writes are still accepted but the producer is told to slow down, and a full buffer rejects.
 * Slow mode ends only when takeBatch() drains the size to lowMark or less, so the signal does not flip on
 * and off around one size. Single-threaded, so tests are deterministic.
 */
public class BackpressureBuffer<T> {
    private final int capacity;
    private final int highMark;
    private final int lowMark;
    private final Deque<T> items = new ArrayDeque<>();
    private boolean slow = false;
    private long rejected = 0;

    public BackpressureBuffer(int capacity, int highMark, int lowMark) {
        if (!(0 <= lowMark && lowMark < highMark && highMark <= capacity)) {
            throw new IllegalArgumentException("marks must satisfy 0 <= low_mark < high_mark <= capacity");
        }
        this.capacity = capacity;
        this.highMark = highMark;
        this.lowMark = lowMark;
    }

    public String offer(T item) {
        if (items.size() >= capacity) {
            rejected++;
            return "rejected";
        }
        items.addLast(item);
        if (items.size() >= highMark) {
            slow = true;
        }
        return slow ? "slow_down" : "accepted";
    }

    public List<T> takeBatch(int maxItems) {
        if (maxItems <= 0) {
            throw new IllegalArgumentException("max_items must be positive");
        }
        List<T> batch = new ArrayList<>();
        while (!items.isEmpty() && batch.size() < maxItems) {
            batch.add(items.removeFirst());
        }
        if (items.size() <= lowMark) {
            slow = false;
        }
        return batch;
    }

    public boolean isSlow() {
        return slow;
    }

    public int size() {
        return items.size();
    }

    public long rejectedCount() {
        return rejected;
    }
}
