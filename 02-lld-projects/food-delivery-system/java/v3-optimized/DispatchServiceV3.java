package v3_optimized;

import v1_basic.models.Courier;
import v2_extended.OrderV2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v3 dispatch: wires the bounded queue, the grid index and batching
 * together.
 *
 * submit() enqueues behind the bounded queue. dispatchNext() pops the
 * oldest order, reuses an open batch for the same route when one has
 * room, and otherwise starts a new batch with the nearest available
 * courier from the grid index. Orders are only consumed once a courier
 * exists for them: with no courier in range the order goes back to the
 * head of the queue.
 */
public class DispatchServiceV3 {
    private final GridCourierIndex index;
    private final BoundedOrderQueueV3 queue;
    private final double customerRadius;
    private final int batchMaxOrders;
    private final List<DeliveryBatchV3> openBatches = new ArrayList<>();
    private final Map<String, Courier> batchCouriers = new HashMap<>();
    private int batchSequence = 0;

    public DispatchServiceV3(GridCourierIndex index, int queueCapacity,
                             double customerRadius, int batchMaxOrders) {
        this.index = index;
        this.queue = new BoundedOrderQueueV3(queueCapacity);
        this.customerRadius = customerRadius;
        this.batchMaxOrders = batchMaxOrders;
    }

    public boolean submit(OrderV2 order) {
        return queue.offer(order);
    }

    public BoundedOrderQueueV3 getQueue() {
        return queue;
    }

    /** Dispatches the oldest queued order, or null when idle or starved. */
    public synchronized DeliveryBatchV3 dispatchNext() {
        OrderV2 order = queue.poll();
        if (order == null) {
            return null;
        }

        for (DeliveryBatchV3 batch : openBatches) {
            if (batch.add(order)) {
                return batch;
            }
        }

        Courier courier = index.nearest(order.getRestaurantLatitude(),
                order.getRestaurantLongitude());
        if (courier == null) {
            queue.pushFront(order);
            return null;
        }

        batchSequence++;
        DeliveryBatchV3 batch = new DeliveryBatchV3("B" + batchSequence,
                order.getRestaurantLatitude(), order.getRestaurantLongitude(),
                customerRadius, batchMaxOrders);
        batch.add(order);
        batch.assignCourier(courier);
        batchCouriers.put(batch.getId(), courier);
        openBatches.add(batch);
        return batch;
    }

    /** Frees the courier once the batch has fully delivered. */
    public synchronized void closeBatch(DeliveryBatchV3 batch) {
        if (!batch.isComplete()) {
            throw new IllegalStateException("Batch " + batch.getId() + " is not complete.");
        }
        openBatches.remove(batch);
        Courier courier = batchCouriers.remove(batch.getId());
        if (courier != null) {
            courier.setAvailable(true);
        }
    }
}
