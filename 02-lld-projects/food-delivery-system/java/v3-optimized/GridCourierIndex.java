package v3_optimized;

import v1_basic.models.Courier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v3 item 2 (FOLLOW-UPS): geo-indexed courier lookup.
 *
 * Courier positions are bucketed into a uniform grid. nearest() scans
 * only the (2 * rings + 1)^2 cells around the query point, so the
 * candidate set is bounded by the search rings instead of growing with
 * the fleet. This is the LLD stand-in for the geospatial index
 * (geohash/quadtree) a real matching service would run.
 */
public class GridCourierIndex {
    private final double cellSize;
    private final int rings;
    private final Map<String, List<Courier>> cells = new HashMap<>();
    private final Map<String, Courier> byId = new HashMap<>();

    public GridCourierIndex(double cellSize, int rings) {
        if (cellSize <= 0) {
            throw new IllegalArgumentException("cellSize must be > 0");
        }
        if (rings < 0) {
            throw new IllegalArgumentException("rings must be >= 0");
        }
        this.cellSize = cellSize;
        this.rings = rings;
    }

    private String cellKey(double latitude, double longitude) {
        long cx = (long) Math.floor(latitude / cellSize);
        long cy = (long) Math.floor(longitude / cellSize);
        return cx + ":" + cy;
    }

    public void register(Courier courier) {
        unregister(courier.getId());
        byId.put(courier.getId(), courier);
        cells.computeIfAbsent(cellKey(courier.getLatitude(), courier.getLongitude()),
                key -> new ArrayList<>()).add(courier);
    }

    public void unregister(String courierId) {
        Courier existing = byId.remove(courierId);
        if (existing != null) {
            List<Courier> bucket = cells.get(cellKey(existing.getLatitude(), existing.getLongitude()));
            if (bucket != null) {
                bucket.removeIf(courier -> courier.getId().equals(courierId));
            }
        }
    }

    /** Courier ids in the cells within the search rings of the point. */
    public List<Courier> candidates(double latitude, double longitude) {
        long cx = (long) Math.floor(latitude / cellSize);
        long cy = (long) Math.floor(longitude / cellSize);
        List<Courier> found = new ArrayList<>();
        for (long dx = -rings; dx <= rings; dx++) {
            for (long dy = -rings; dy <= rings; dy++) {
                List<Courier> bucket = cells.get((cx + dx) + ":" + (cy + dy));
                if (bucket != null) {
                    found.addAll(bucket);
                }
            }
        }
        return found;
    }

    /** Nearest available courier inside the bounded candidate set. */
    public Courier nearest(double latitude, double longitude) {
        Courier best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Courier courier : candidates(latitude, longitude)) {
            if (!courier.isAvailable()) {
                continue;
            }
            double distance = Math.pow(courier.getLatitude() - latitude, 2)
                    + Math.pow(courier.getLongitude() - longitude, 2);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = courier;
            }
        }
        return best;
    }

    /** Coarse zone label used to batch nearby customers. */
    public String zoneOf(double latitude, double longitude) {
        return cellKey(latitude, longitude);
    }
}
