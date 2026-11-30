import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Runnable demo for feature-store-architecture.md.
 *
 * An in-memory feature store with the two layers the concept doc describes:
 * an offline store of time-versioned feature values and an online store
 * serving the latest materialized value, plus a point-in-time join that
 * guarantees no data leakage into training examples.
 */
public class FeatureStoreDemo {

    /** In-memory feature store with offline (time-versioned) and online layers. */
    public static class FeatureStore {
        private final Map<String, List<long[]>> timestampsByKey = new HashMap<>();
        private final Map<String, List<Object>> valuesByKey = new HashMap<>();
        private final Map<String, Object> onlineValues = new HashMap<>();
        private final Map<String, Long> onlineTimestamps = new HashMap<>();

        private static String key(String entityId, String feature) {
            return entityId + "|" + feature;
        }

        /** Append a time-versioned value to the offline store. */
        public void ingest(String entityId, String feature, Object value, long timestamp) {
            String k = key(entityId, feature);
            List<long[]> times = timestampsByKey.computeIfAbsent(k, x -> new ArrayList<>());
            List<Object> values = valuesByKey.computeIfAbsent(k, x -> new ArrayList<>());
            int idx = 0;
            while (idx < times.size() && times.get(idx)[0] <= timestamp) {
                idx++;
            }
            times.add(idx, new long[]{timestamp});
            values.add(idx, value);
        }

        /** Latest value at or before {@code timestamp}; null if none exists yet. */
        public Object valueAsOf(String entityId, String feature, long timestamp) {
            String k = key(entityId, feature);
            List<long[]> times = timestampsByKey.get(k);
            if (times == null) {
                return null;
            }
            int idx = -1;
            for (int i = 0; i < times.size(); i++) {
                if (times.get(i)[0] <= timestamp) {
                    idx = i;
                } else {
                    break;
                }
            }
            return idx >= 0 ? valuesByKey.get(k).get(idx) : null;
        }

        /** Copy the latest offline value at {@code asOf} into the online store. */
        public boolean materialize(String entityId, String feature, long asOf) {
            Object value = valueAsOf(entityId, feature, asOf);
            if (value == null) {
                return false;
            }
            String k = key(entityId, feature);
            Long current = onlineTimestamps.get(k);
            if (current == null || asOf >= current) {
                onlineTimestamps.put(k, asOf);
                onlineValues.put(k, value);
            }
            return true;
        }

        /** Low-latency serving read from the online store. */
        public Object getOnline(String entityId, String feature) {
            return onlineValues.get(key(entityId, feature));
        }

        /**
         * For (entityId, feature, eventTime) events, return the feature value
         * as of each event time, never a future value.
         */
        public List<Object> pointInTimeJoin(String[] entityIds, String[] features, long[] eventTimes) {
            List<Object> out = new ArrayList<>();
            for (int i = 0; i < entityIds.length; i++) {
                out.add(valueAsOf(entityIds[i], features[i], eventTimes[i]));
            }
            return out;
        }
    }

    public static void main(String[] args) {
        FeatureStore store = new FeatureStore();
        store.ingest("user-1", "clicks_7d", 5, 10);
        store.ingest("user-1", "clicks_7d", 12, 20);
        store.materialize("user-1", "clicks_7d", 20);
        System.out.println("online clicks_7d: " + store.getOnline("user-1", "clicks_7d"));
        List<Object> joined = store.pointInTimeJoin(
                new String[]{"user-1", "user-1"},
                new String[]{"clicks_7d", "clicks_7d"},
                new long[]{15, 25});
        System.out.println("point-in-time join: " + joined);
    }
}
