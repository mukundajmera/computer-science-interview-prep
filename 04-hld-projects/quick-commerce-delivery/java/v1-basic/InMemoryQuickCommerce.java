import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * In-memory v1 collaborators for quick-commerce delivery: dark-store
 * center resolution by distance, atomic inventory reservation, and
 * idempotent order storage. Same semantics as the Python v1.
 */
public final class InMemoryQuickCommerce {

    private InMemoryQuickCommerce() {}

    /** Great-circle distance in kilometers (haversine). */
    public static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * r * Math.asin(Math.sqrt(a));
    }

    /** ETA in minutes at an assumed 30 km/h rider speed, minimum 1. */
    public static int etaMinutes(double distanceKmValue) {
        return Math.max(1, (int) Math.round(distanceKmValue / 30.0 * 60.0));
    }

    /** Dark-store registry; resolve returns nearest centers first. */
    public static final class CenterResolver implements AvailabilityService.NearbyCenterResolver {
        private final Map<String, double[]> centers = new HashMap<>();  // id -> [lat, lng]

        public synchronized void addCenter(String centerId, double lat, double lng) {
            centers.put(centerId, new double[] {lat, lng});
        }

        @Override
        public synchronized List<String> resolve(double lat, double lng, int limit) {
            List<Map.Entry<String, double[]>> entries = new ArrayList<>(centers.entrySet());
            entries.sort(Comparator
                    .comparingDouble((Map.Entry<String, double[]> e)
                            -> distanceKm(lat, lng, e.getValue()[0], e.getValue()[1]))
                    .thenComparing(Map.Entry::getKey));
            List<String> out = new ArrayList<>();
            for (Map.Entry<String, double[]> e : entries) {
                if (out.size() >= Math.max(limit, 0)) break;
                out.add(e.getKey());
            }
            return out;
        }

        public synchronized Optional<double[]> locationOf(String centerId) {
            double[] loc = centers.get(centerId);
            return loc == null ? Optional.empty() : Optional.of(loc);
        }
    }

    /** Per-center stock with atomic all-or-nothing reservation. */
    public static final class Inventory implements AvailabilityService.InventoryRepository {
        private final Map<String, Map<String, Integer>> stock = new HashMap<>();  // center -> item -> qty
        private final CenterResolver centers;

        public Inventory(CenterResolver centers) {
            this.centers = centers;
        }

        public synchronized void setStock(String centerId, String itemId, int qty) {
            stock.computeIfAbsent(centerId, k -> new HashMap<>()).put(itemId, qty);
        }

        /** Substring match on item id; eta from the requesting center's own distance of 0. */
        public synchronized List<AvailabilityService.AvailabilityItem> query(
                String centerId, String query, int page, int pageSize) {
            return queryFrom(centerId, query, page, pageSize, null, null);
        }

        /** Query with a shopper location so the eta reflects the real distance. */
        public synchronized List<AvailabilityService.AvailabilityItem> queryFrom(
                String centerId, String query, int page, int pageSize,
                Double shopperLat, Double shopperLng) {
            Map<String, Integer> centerStock = stock.getOrDefault(centerId, Map.of());
            int eta = 1;
            if (shopperLat != null && shopperLng != null) {
                Optional<double[]> loc = centers.locationOf(centerId);
                if (loc.isPresent()) {
                    eta = etaMinutes(distanceKm(shopperLat, shopperLng, loc.get()[0], loc.get()[1]));
                }
            }
            List<String> matching = new ArrayList<>();
            for (String itemId : centerStock.keySet()) {
                if (itemId.contains(query)) matching.add(itemId);
            }
            matching.sort(String::compareTo);
            List<AvailabilityService.AvailabilityItem> out = new ArrayList<>();
            int from = Math.max(0, (Math.max(page, 1) - 1) * Math.max(pageSize, 1));
            for (int i = from; i < matching.size() && out.size() < pageSize; i++) {
                String itemId = matching.get(i);
                out.add(new AvailabilityService.AvailabilityItem(
                        itemId, centerId, centerStock.get(itemId), eta));
            }
            return out;
        }

        /** Decrement every line iff all are in stock at this center; otherwise no-op. */
        @Override
        public synchronized boolean reserve(String centerId, List<AvailabilityService.OrderLine> lines) {
            Map<String, Integer> centerStock = stock.get(centerId);
            if (centerStock == null) return false;
            for (AvailabilityService.OrderLine line : lines) {
                if (line.getQty() <= 0
                        || centerStock.getOrDefault(line.getItemId(), 0) < line.getQty()) {
                    return false;
                }
            }
            for (AvailabilityService.OrderLine line : lines) {
                centerStock.merge(line.getItemId(), -line.getQty(), Integer::sum);
            }
            return true;
        }

        public synchronized int available(String centerId, String itemId) {
            return stock.getOrDefault(centerId, Map.of()).getOrDefault(itemId, 0);
        }
    }

    /** Idempotent order store, insertion-ordered for batching. */
    public static final class Orders implements AvailabilityService.OrderRepository {
        private final Map<String, String> byIdempotencyKey = new HashMap<>();
        private final LinkedHashMap<String, OrderRecord> byId = new LinkedHashMap<>();

        @Override
        public synchronized String create(String userId, String centerId,
                List<AvailabilityService.OrderLine> lines, String idempotencyKey,
                Instant createdAt) {
            String prior = byIdempotencyKey.get(idempotencyKey);
            if (prior != null) return prior;
            String orderId = UUID.randomUUID().toString();
            byId.put(orderId, new OrderRecord(orderId, userId, centerId,
                    new ArrayList<>(lines), createdAt));
            byIdempotencyKey.put(idempotencyKey, orderId);
            return orderId;
        }

        @Override
        public synchronized Optional<String> findByIdempotencyKey(String idempotencyKey) {
            return Optional.ofNullable(byIdempotencyKey.get(idempotencyKey));
        }

        public synchronized Optional<OrderRecord> get(String orderId) {
            return Optional.ofNullable(byId.get(orderId));
        }

        /** Orders at a center not yet assigned to a batch, oldest first. */
        public synchronized List<OrderRecord> unassignedAt(String centerId) {
            List<OrderRecord> out = new ArrayList<>();
            for (OrderRecord record : byId.values()) {
                if (record.centerId.equals(centerId) && !record.assigned) out.add(record);
            }
            return out;
        }
    }

    /** A stored order. */
    public static final class OrderRecord {
        public final String orderId;
        public final String userId;
        public final String centerId;
        public final List<AvailabilityService.OrderLine> lines;
        public final Instant createdAt;
        boolean assigned;

        OrderRecord(String orderId, String userId, String centerId,
                    List<AvailabilityService.OrderLine> lines, Instant createdAt) {
            this.orderId = orderId;
            this.userId = userId;
            this.centerId = centerId;
            this.lines = lines;
            this.createdAt = createdAt;
        }
    }
}
