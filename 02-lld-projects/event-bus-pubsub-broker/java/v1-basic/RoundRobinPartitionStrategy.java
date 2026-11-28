import java.util.concurrent.atomic.AtomicLong;

/**
 * Distributes messages evenly across partitions in round-robin order, ignoring the key.
 *
 * <p>Uses an {@link AtomicLong} sequence counter with {@link Math#floorMod(long, int)} so
 * concurrent publishers advance lock-free without negative index wraparound.
 *
 * <p>Time Complexity: O(1) per selection.
 * Space Complexity: O(1).
 */
public class RoundRobinPartitionStrategy implements PartitionStrategy {

    private final AtomicLong counter = new AtomicLong(0);

    @Override
    public int selectPartition(String key, int partitionCount) {
        if (partitionCount < 1) {
            throw new IllegalArgumentException("Partition count must be at least 1");
        }
        long index = counter.getAndIncrement();
        return Math.floorMod(index, partitionCount);
    }
}
