import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.zip.CRC32;

/**
 * Hash and range partitioning with write salting for hot keys.
 *
 * <p>v2 let one heavy key be pinned to a single partition. v3 adds salting: a hot key is marked
 * with a fan-out K, its writes spread over K salted sub-keys ({@code key#0} to {@code key#K-1}),
 * and a read goes to every partition those sub-keys use.
 */
public class DataPartitioner {
    private final int partitionCount;
    private final Map<String, Integer> pins = new HashMap<>();
    private final Map<String, Integer> fanouts = new HashMap<>();

    public DataPartitioner(int partitionCount) {
        if (partitionCount <= 0) {
            throw new IllegalArgumentException("partitionCount must be > 0");
        }
        this.partitionCount = partitionCount;
    }

    public int hashPartition(String key) {
        if (key == null) {
            throw new IllegalArgumentException("key must be a string");
        }
        CRC32 checksum = new CRC32();
        checksum.update(key.getBytes(StandardCharsets.UTF_8));
        return (int) (checksum.getValue() % partitionCount);
    }

    /** Sends {@code key} to {@code partition} from now on, whatever its hash says. */
    public void pin(String key, int partition) {
        if (key == null) {
            throw new IllegalArgumentException("key must be a string");
        }
        if (partition < 0 || partition >= partitionCount) {
            throw new IllegalArgumentException("partition out of range");
        }
        if (fanouts.containsKey(key)) {
            throw new IllegalArgumentException("key is spread");
        }
        pins.put(key, partition);
    }

    /** Removes a pin. Returns true when the key was pinned. */
    public boolean unpin(String key) {
        return pins.remove(key) != null;
    }

    public int pinnedCount() {
        return pins.size();
    }

    /** The pinned partition when there is one, else the hash partition. */
    public int route(String key) {
        if (key == null) {
            throw new IllegalArgumentException("key must be a string");
        }
        Integer pinned = pins.get(key);
        return pinned != null ? pinned : hashPartition(key);
    }

    /** Marks {@code key} hot: its writes use {@code fanout} salted sub-keys. A pinned key cannot be spread. */
    public void spread(String key, int fanout) {
        if (key == null) {
            throw new IllegalArgumentException("key must be a string");
        }
        if (fanout < 2) {
            throw new IllegalArgumentException("fanout must be at least 2");
        }
        if (pins.containsKey(key)) {
            throw new IllegalArgumentException("key is pinned");
        }
        fanouts.put(key, fanout);
    }

    /** Stops salting a key. Returns true when it was spread. */
    public boolean unspread(String key) {
        return fanouts.remove(key) != null;
    }

    public int hotKeyCount() {
        return fanouts.size();
    }

    /** Partition for one write. A hot key uses sub-key {@code salt mod fanout}; others use {@link #route}. */
    public int writePartition(String key, long salt) {
        Integer fanout = key == null ? null : fanouts.get(key);
        if (fanout == null) {
            return route(key);
        }
        return hashPartition(key + "#" + Math.floorMod(salt, (long) fanout));
    }

    /** Every partition a read must visit, sorted and without repeats. */
    public List<Integer> readPartitions(String key) {
        Integer fanout = key == null ? null : fanouts.get(key);
        if (fanout == null) {
            List<Integer> single = new ArrayList<>();
            single.add(route(key));
            return single;
        }
        TreeSet<Integer> partitions = new TreeSet<>();
        for (int i = 0; i < fanout; i++) {
            partitions.add(hashPartition(key + "#" + i));
        }
        return new ArrayList<>(partitions);
    }

    public int rangePartition(int value, List<IntRange> ranges) {
        if (ranges == null || ranges.isEmpty()) {
            throw new IllegalArgumentException("ranges must not be empty");
        }
        int previousEnd = 0;
        boolean hasPrevious = false;
        for (IntRange range : ranges) {
            if (range == null || range.start() > range.end()) {
                throw new IllegalArgumentException("range boundaries are invalid");
            }
            if (hasPrevious && range.start() <= previousEnd) {
                throw new IllegalArgumentException("ranges must be ordered and non-overlapping");
            }
            previousEnd = range.end();
            hasPrevious = true;
        }
        for (int i = 0; i < ranges.size(); i++) {
            IntRange range = ranges.get(i);
            if (value >= range.start() && value <= range.end()) {
                return i;
            }
        }
        throw new IllegalArgumentException("value outside configured ranges");
    }

    public static final class IntRange {
        private final int start;
        private final int end;

        public IntRange(int start, int end) {
            this.start = start;
            this.end = end;
        }

        public int start() {
            return start;
        }

        public int end() {
            return end;
        }
    }
}
