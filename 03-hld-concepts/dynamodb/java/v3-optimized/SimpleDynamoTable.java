package v3optimized;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Interview-scale DynamoDB table model with PK/SK, conditional writes and an asynchronous GSI.
 *
 * <p>v2 adds {@code putItemIf}: {@code expected == null} means the item must not exist yet, a map
 * means it must exist with those attribute values. v3 makes the GSI eventually consistent, as
 * DynamoDB's is. Writes and deletes reach the base table at once but queue an index update, and
 * {@code queryGsi} only sees what {@code applyGsiUpdates} has applied. Updates apply oldest first,
 * so {@code applyGsiUpdates(1)} moves the index one write forward. A GSI defined on a table that
 * already has items starts out with those items.
 */
public class SimpleDynamoTable {
    public static final class Item {
        public final String partitionKey;
        public final String sortKey;
        public final Map<String, Object> attributes;

        public Item(String partitionKey, String sortKey, Map<String, Object> attributes) {
            this.partitionKey = partitionKey;
            this.sortKey = sortKey;
            this.attributes = attributes;
        }
    }

    public static final class GsiDefinition {
        public final String name;
        public final String partitionAttr;
        public final String sortAttr;

        public GsiDefinition(String name, String partitionAttr, String sortAttr) {
            this.name = name;
            this.partitionAttr = partitionAttr;
            this.sortAttr = sortAttr;
        }
    }

    private final Map<String, Map<String, Item>> table = new HashMap<>();
    private final Map<String, GsiDefinition> indexes = new HashMap<>();
    private final Map<String, Map<String, Item>> gsiItems = new HashMap<>();
    private final java.util.ArrayDeque<Object[]> gsiPending = new java.util.ArrayDeque<>();

    public void defineGsi(String name, String partitionAttr, String sortAttr) {
        indexes.put(name, new GsiDefinition(name, partitionAttr, sortAttr));
        Map<String, Item> applied = new HashMap<>();
        for (Map<String, Item> partition : table.values()) {
            for (Item item : partition.values()) {
                applied.put(gsiKey(item.partitionKey, item.sortKey), item);
            }
        }
        gsiItems.put(name, applied);
    }

    /** How many writes the index has not seen yet. */
    public int pendingGsiUpdates() {
        return gsiPending.size();
    }

    /** Applies queued index updates, oldest first, up to maxUpdates. Returns how many were applied. */
    public int applyGsiUpdates(int maxUpdates) {
        int count = Math.min(maxUpdates, gsiPending.size());
        for (int i = 0; i < count; i++) {
            Object[] update = gsiPending.removeFirst();
            String key = (String) update[0];
            for (Map<String, Item> applied : gsiItems.values()) {
                if (update[1] == null) {
                    applied.remove(key);
                } else {
                    applied.put(key, (Item) update[1]);
                }
            }
        }
        return count;
    }

    /** Applies every queued index update. */
    public int applyGsiUpdates() {
        return applyGsiUpdates(Integer.MAX_VALUE);
    }

    private static String gsiKey(String partitionKey, String sortKey) {
        return partitionKey.length() + ":" + partitionKey + sortKey;
    }

    public void putItem(String partitionKey, String sortKey, Map<String, Object> attributes) {
        Item item = new Item(partitionKey, sortKey, new HashMap<>(attributes));
        table.computeIfAbsent(partitionKey, ignored -> new HashMap<>()).put(sortKey, item);
        gsiPending.addLast(new Object[] {gsiKey(partitionKey, sortKey), item});
    }

    public boolean putItemIf(String partitionKey, String sortKey, Map<String, Object> attributes,
                             Map<String, Object> expected) {
        Item current = getItem(partitionKey, sortKey);
        if (expected == null) {
            if (current != null) {
                return false;
            }
        } else {
            if (current == null) {
                return false;
            }
            for (Map.Entry<String, Object> condition : expected.entrySet()) {
                if (!current.attributes.containsKey(condition.getKey())
                        || !java.util.Objects.equals(current.attributes.get(condition.getKey()), condition.getValue())) {
                    return false;
                }
            }
        }
        putItem(partitionKey, sortKey, attributes);
        return true;
    }

    public Item getItem(String partitionKey, String sortKey) {
        Map<String, Item> partition = table.get(partitionKey);
        if (partition == null) {
            return null;
        }
        return partition.get(sortKey);
    }

    public boolean deleteItem(String partitionKey, String sortKey) {
        Map<String, Item> partition = table.get(partitionKey);
        if (partition == null) {
            return false;
        }
        boolean removed = partition.remove(sortKey) != null;
        if (removed) {
            gsiPending.addLast(new Object[] {gsiKey(partitionKey, sortKey), null});
        }
        return removed;
    }

    public List<Item> query(String partitionKey) {
        return sortBySortKey(new ArrayList<>(table.getOrDefault(partitionKey, Collections.emptyMap()).values()));
    }

    public List<Item> queryRange(String partitionKey, String fromSortKey, String toSortKey) {
        List<Item> items = new ArrayList<>();
        for (Item item : query(partitionKey)) {
            if (item.sortKey.compareTo(fromSortKey) >= 0 && item.sortKey.compareTo(toSortKey) <= 0) {
                items.add(item);
            }
        }
        return items;
    }

    public List<Item> queryGsi(String indexName, String partitionValue) {
        GsiDefinition definition = indexes.get(indexName);
        if (definition == null) {
            return new ArrayList<>();
        }
        List<Item> results = new ArrayList<>();
        for (Item item : gsiItems.get(indexName).values()) {
            Object gsiPk = item.attributes.get(definition.partitionAttr);
            if (partitionValue.equals(gsiPk)) {
                results.add(item);
            }
        }
        if (definition.sortAttr != null) {
            results.sort(Comparator.comparing(item -> String.valueOf(item.attributes.getOrDefault(definition.sortAttr, ""))));
        }
        return results;
    }

    public List<Item> scan(int limit, int offset) {
        List<Item> allItems = new ArrayList<>();
        for (Map<String, Item> partition : table.values()) {
            allItems.addAll(partition.values());
        }
        allItems = sortBySortKey(allItems);
        int start = Math.min(offset, allItems.size());
        int end = Math.min(start + limit, allItems.size());
        return new ArrayList<>(allItems.subList(start, end));
    }

    private List<Item> sortBySortKey(List<Item> items) {
        items.sort(Comparator.comparing(item -> item.sortKey));
        return items;
    }
}
