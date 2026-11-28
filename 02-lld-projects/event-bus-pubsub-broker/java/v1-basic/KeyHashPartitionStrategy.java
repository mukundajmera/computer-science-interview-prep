import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

/**
 * Routes keyed messages deterministically using unsigned CRC-32 over UTF-8 key bytes,
 * falling back to round-robin when {@code key} is {@code null}.
 *
 * <p>Using {@link CRC32} on UTF-8 bytes rather than {@link String#hashCode()} guarantees
 * identical partition assignments across Java and Python runtimes.
 *
 * <p>Time Complexity: O(K) where K is the UTF-8 byte length of {@code key}; O(1) when null.
 * Space Complexity: O(K) for UTF-8 encoding of {@code key}.
 */
public class KeyHashPartitionStrategy implements PartitionStrategy {

    private final RoundRobinPartitionStrategy fallbackStrategy;

    public KeyHashPartitionStrategy() {
        this.fallbackStrategy = new RoundRobinPartitionStrategy();
    }

    @Override
    public int selectPartition(String key, int partitionCount) {
        if (partitionCount < 1) {
            throw new IllegalArgumentException("Partition count must be at least 1");
        }
        if (key == null) {
            return fallbackStrategy.selectPartition(null, partitionCount);
        }
        CRC32 crc32 = new CRC32();
        crc32.update(key.getBytes(StandardCharsets.UTF_8));
        return (int) (crc32.getValue() % partitionCount);
    }
}
