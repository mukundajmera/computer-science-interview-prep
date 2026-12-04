import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Cassandra table model v2: deletes are tombstones, and the newest write timestamp wins.
 *
 * <p>v1 removes a row in place. In Cassandra a delete is a write: it stores a tombstone with a
 * timestamp, and when two writes for the same cell meet, the one with the newer timestamp wins.
 * v2 models that, so a late-arriving old write can no longer bring back a row that a newer delete
 * already hid.
 */
public class SimpleCassandraTable {
    public static final class Row {
        public final String partitionKey;
        public final long clusteringKey;
        public final Map<String, Object> columns;
        public final long timestamp;

        public Row(String partitionKey, long clusteringKey, Map<String, Object> columns, long timestamp) {
            this.partitionKey = partitionKey;
            this.clusteringKey = clusteringKey;
            this.columns = columns;
            this.timestamp = timestamp;
        }
    }

    private static final class Cell {
        private final long timestamp;
        private final Map<String, Object> columns; // null marks a tombstone

        private Cell(long timestamp, Map<String, Object> columns) {
            this.timestamp = timestamp;
            this.columns = columns;
        }
    }

    private final Map<String, TreeMap<Long, Cell>> partitions = new HashMap<>();

    /** Blank means only whitespace, the same set Python's str.strip() removes (including U+0085 and no-break spaces). */
    private static boolean isBlank(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (!(Character.isWhitespace(c) || Character.isSpaceChar(c) || c == '\u0085')) {
                return false;
            }
        }
        return true;
    }

    private static void checkCell(String partitionKey, long timestamp) {
        if (partitionKey == null || isBlank(partitionKey)) {
            throw new IllegalArgumentException("partitionKey must be a non-blank string");
        }
        if (timestamp < 0) {
            throw new IllegalArgumentException("timestamp must not be negative");
        }
    }

    /** Stores a row. Returns false when a cell with a timestamp at or after this one already exists. */
    public boolean upsert(String partitionKey, long clusteringKey, Map<String, Object> columns, long timestamp) {
        checkCell(partitionKey, timestamp);
        if (columns == null) {
            throw new IllegalArgumentException("columns must not be null");
        }
        TreeMap<Long, Cell> partition = partitions.computeIfAbsent(partitionKey, ignored -> new TreeMap<>());
        Cell existing = partition.get(clusteringKey);
        if (existing != null && existing.timestamp >= timestamp) {
            return false;
        }
        partition.put(clusteringKey, new Cell(timestamp, new HashMap<>(columns)));
        return true;
    }

    /**
     * Writes a tombstone. Returns true when it hid a live row. A tombstone wins a timestamp tie, as in
     * Cassandra. A delete of a missing row still stores the tombstone, because the delete must also
     * cover writes that arrive later with an older timestamp.
     */
    public boolean delete(String partitionKey, long clusteringKey, long timestamp) {
        checkCell(partitionKey, timestamp);
        TreeMap<Long, Cell> partition = partitions.computeIfAbsent(partitionKey, ignored -> new TreeMap<>());
        Cell existing = partition.get(clusteringKey);
        if (existing != null && existing.timestamp > timestamp) {
            return false;
        }
        partition.put(clusteringKey, new Cell(timestamp, null));
        return existing != null && existing.columns != null;
    }

    public Row get(String partitionKey, long clusteringKey) {
        TreeMap<Long, Cell> partition = partitions.get(partitionKey);
        Cell cell = partition == null ? null : partition.get(clusteringKey);
        if (cell == null || cell.columns == null) {
            return null;
        }
        return new Row(partitionKey, clusteringKey, new HashMap<>(cell.columns), cell.timestamp);
    }

    public List<Row> queryPartition(String partitionKey) {
        List<Row> rows = new ArrayList<>();
        TreeMap<Long, Cell> partition = partitions.get(partitionKey);
        if (partition == null) {
            return rows;
        }
        for (Long clusteringKey : partition.keySet()) {
            Row row = get(partitionKey, clusteringKey);
            if (row != null) {
                rows.add(row);
            }
        }
        return rows;
    }

    public List<Row> queryRange(String partitionKey, long fromInclusive, long toInclusive) {
        List<Row> rows = new ArrayList<>();
        for (Row row : queryPartition(partitionKey)) {
            if (row.clusteringKey >= fromInclusive && row.clusteringKey <= toInclusive) {
                rows.add(row);
            }
        }
        return rows;
    }

    public int partitionSize(String partitionKey) {
        return queryPartition(partitionKey).size();
    }

    public int tombstoneCount(String partitionKey) {
        TreeMap<Long, Cell> partition = partitions.get(partitionKey);
        if (partition == null) {
            return 0;
        }
        int count = 0;
        for (Cell cell : partition.values()) {
            if (cell.columns == null) {
                count++;
            }
        }
        return count;
    }

    public static void main(String[] args) {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("user-1", 1, Collections.<String, Object>singletonMap("event", "login"), 10);
        table.delete("user-1", 1, 20);
        System.out.println("late old write applied: "
                + table.upsert("user-1", 1, Collections.<String, Object>singletonMap("event", "stale"), 15));
        System.out.println("rows: " + table.queryPartition("user-1").size()
                + " tombstones: " + table.tombstoneCount("user-1"));
    }
}
