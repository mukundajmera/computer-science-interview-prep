import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Hot-key salting: a key that gets too many writes is spread over several partitions.
 * The first hotThreshold writes of a key go to hash(key) % partitions. Write number hotThreshold + 1
 * turns the key hot. From then on its writes rotate over saltCount salted names (key#0, key#1, ...),
 * and each name hashes to a partition. A key stays hot once it is hot, because its older writes still sit
 * on the base partition. Reads of a hot key must visit every partition it may use.
 * The hash is FNV-1a over UTF-8 bytes, so the same key maps to the same partition in every run and language.
 */
public class SaltedRouter {
    private final int partitions;
    private final int hotThreshold;
    private final int saltCount;
    private final Map<String, Long> writes = new HashMap<>();

    public SaltedRouter(int partitions, int hotThreshold, int saltCount) {
        if (partitions <= 0) {
            throw new IllegalArgumentException("partitions must be positive");
        }
        if (hotThreshold <= 0) {
            throw new IllegalArgumentException("hot_threshold must be positive");
        }
        if (saltCount < 2) {
            throw new IllegalArgumentException("salt_count must be at least 2");
        }
        this.partitions = partitions;
        this.hotThreshold = hotThreshold;
        this.saltCount = saltCount;
    }

    public static long fnv1a(String text) {
        long value = 2166136261L;
        for (byte b : text.getBytes(StandardCharsets.UTF_8)) {
            value = ((value ^ (b & 0xFF)) * 16777619L) & 0xFFFFFFFFL;
        }
        return value;
    }

    private int partition(String name) {
        return (int) (fnv1a(name) % partitions);
    }

    /** Count one write of key and return the partition that should take it. */
    public int route(String key) {
        long count = writes.getOrDefault(key, 0L) + 1;
        writes.put(key, count);
        if (count <= hotThreshold) {
            return partition(key);
        }
        long salt = (count - hotThreshold - 1) % saltCount;
        return partition(key + "#" + salt);
    }

    public boolean isHot(String key) {
        return writes.getOrDefault(key, 0L) > hotThreshold;
    }

    /** Partitions that may hold writes of key, sorted and without duplicates. */
    public List<Integer> readPartitions(String key) {
        TreeSet<Integer> found = new TreeSet<>();
        found.add(partition(key));
        if (isHot(key)) {
            for (int salt = 0; salt < saltCount; salt++) {
                found.add(partition(key + "#" + salt));
            }
        }
        return new ArrayList<>(found);
    }
}
