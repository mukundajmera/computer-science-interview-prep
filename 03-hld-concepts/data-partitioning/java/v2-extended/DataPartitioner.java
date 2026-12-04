import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.CRC32;

/**
 * Hash and range partitioning with dedicated placement for hot keys.
 *
 * <p>v1 sends every key through the hash. v2 adds a small directory: a key can be pinned to one
 * partition, so a heavy tenant gets an isolated partition while every other key keeps its hash
 * placement.
 */
public class DataPartitioner {
    private final int partitionCount;
    private final Map<String, Integer> pins = new HashMap<>();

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
