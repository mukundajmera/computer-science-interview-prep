import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Order batching and rider assignment for one dark store: free riders
 * each take the oldest unassigned orders, up to their capacity, as one
 * batch; completing a batch frees the rider. Same semantics as the
 * Python v1.
 */
public final class RiderAssignmentService {

    public static final class Rider {
        public final String riderId;
        public final String centerId;
        public final int capacity;  // max orders per batch
        boolean busy;

        public Rider(String riderId, String centerId, int capacity) {
            if (capacity <= 0) throw new IllegalArgumentException("capacity must be > 0");
            this.riderId = riderId;
            this.centerId = centerId;
            this.capacity = capacity;
        }

        public boolean isBusy() { return busy; }
    }

    public static final class Batch {
        public final String batchId;
        public final String riderId;
        public final String centerId;
        public final List<String> orderIds;

        Batch(String batchId, String riderId, String centerId, List<String> orderIds) {
            this.batchId = batchId;
            this.riderId = riderId;
            this.centerId = centerId;
            this.orderIds = orderIds;
        }
    }

    private final InMemoryQuickCommerce.Orders orders;
    // insertion-ordered so assignment order matches the Python dict semantics
    private final Map<String, Rider> riders = new LinkedHashMap<>();
    private final Map<String, Batch> batches = new LinkedHashMap<>();

    public RiderAssignmentService(InMemoryQuickCommerce.Orders orders) {
        this.orders = orders;
    }

    public synchronized void addRider(String riderId, String centerId, int capacity) {
        riders.put(riderId, new Rider(riderId, centerId, capacity));
    }

    /** Greedily hand the oldest unassigned orders to free riders, one batch each. */
    public synchronized List<Batch> assignBatches(String centerId) {
        List<InMemoryQuickCommerce.OrderRecord> pending = orders.unassignedAt(centerId);
        List<Batch> made = new ArrayList<>();
        for (Rider rider : riders.values()) {
            if (pending.isEmpty()) break;
            if (rider.busy || !rider.centerId.equals(centerId)) continue;
            List<String> orderIds = new ArrayList<>();
            while (orderIds.size() < rider.capacity && !pending.isEmpty()) {
                InMemoryQuickCommerce.OrderRecord order = pending.remove(0);
                order.assigned = true;
                orderIds.add(order.orderId);
            }
            rider.busy = true;
            Batch batch = new Batch(UUID.randomUUID().toString(), rider.riderId, centerId, orderIds);
            batches.put(batch.batchId, batch);
            made.add(batch);
        }
        return made;
    }

    /** Mark a batch delivered: its rider becomes free for the next assignment. */
    public synchronized boolean completeBatch(String batchId) {
        Batch batch = batches.remove(batchId);
        if (batch == null) return false;
        Rider rider = riders.get(batch.riderId);
        if (rider != null) rider.busy = false;
        return true;
    }

    public synchronized Optional<Rider> getRider(String riderId) {
        return Optional.ofNullable(riders.get(riderId));
    }

    public synchronized Optional<Batch> getBatch(String batchId) {
        return Optional.ofNullable(batches.get(batchId));
    }
}
