package v3_optimized;

import v2_extended.OrderV2;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * v3 item 3: bounded dispatch queue (back-pressure).
 *
 * Pending orders are capped. Past capacity, offer() returns false and
 * counts the rejection instead of letting the backlog grow without
 * bound, so overload surfaces as an explicit answer the caller can
 * retry or shed.
 */
public class BoundedOrderQueueV3 {
    private final int capacity;
    private final Deque<OrderV2> queue = new ArrayDeque<>();
    private int rejected = 0;

    public BoundedOrderQueueV3(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be >= 1");
        }
        this.capacity = capacity;
    }

    public boolean offer(OrderV2 order) {
        if (queue.size() >= capacity) {
            rejected++;
            return false;
        }
        queue.addLast(order);
        return true;
    }

    public OrderV2 poll() {
        return queue.pollFirst();
    }

    /** Returns an order to the head for a dispatch retry; still bounded. */
    public boolean pushFront(OrderV2 order) {
        if (queue.size() >= capacity) {
            rejected++;
            return false;
        }
        queue.addFirst(order);
        return true;
    }

    public int size() {
        return queue.size();
    }

    public int getRejectedCount() {
        return rejected;
    }
}
