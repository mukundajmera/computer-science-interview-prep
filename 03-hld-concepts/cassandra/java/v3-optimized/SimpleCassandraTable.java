import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Cassandra table model v3: v2 plus tombstone garbage collection (compaction with gc grace).
 *
 * <p>v2 keeps every tombstone forever, so heavy deletes make a partition slower to scan. v3 adds
 * {@code compact}, which drops tombstones older than the gc grace period. The grace period exists
 * because a tombstone that is dropped too early cannot hide a late old write any more, so that
 * write brings the row back.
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

    /** Drops tombstones that are at least {@code gcGrace} old at time {@code now}. Returns how many. */
    public int compact(long now, long gcGrace) {
        if (now < 0 || gcGrace < 0) {
            throw new IllegalArgumentException("now and gcGrace must not be negative");
        }
        int purged = 0;
        for (java.util.Iterator<Map.Entry<String, TreeMap<Long, Cell>>> partitionIt = partitions.entrySet().iterator();
                partitionIt.hasNext();) {
            TreeMap<Long, Cell> partition = partitionIt.next().getValue();
            for (java.util.Iterator<Cell> cellIt = partition.values().iterator(); cellIt.hasNext();) {
                Cell cell = cellIt.next();
                if (cell.columns == null && now - cell.timestamp >= gcGrace) {
                    cellIt.remove();
                    purged++;
                }
            }
            if (partition.isEmpty()) {
                partitionIt.remove();
            }
        }
        return purged;
    }

    public static void main(String[] args) {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("user-1", 1, Collections.<String, Object>singletonMap("event", "login"), 10);
        table.delete("user-1", 1, 20);
        System.out.println("tombstones before compact: " + table.tombstoneCount("user-1"));
        System.out.println("purged at now=100, grace=50: " + table.compact(100, 50));
        System.out.println("late old write applied after purge: "
                + table.upsert("user-1", 1, Collections.<String, Object>singletonMap("event", "stale"), 15));
    }
}
