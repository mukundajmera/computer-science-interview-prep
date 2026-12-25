import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.CRC32;

/**
 * Partitions job IDs deterministically across virtual shards and worker nodes (v3-optimized).
 */
public class ShardManager {
    private final int numShards;

    public ShardManager() {
        this(16);
    }

    public ShardManager(int numShards) {
        if (numShards <= 0) {
            throw new IllegalArgumentException("numShards must be positive");
        }
        this.numShards = numShards;
    }

    public int shardFor(String jobId) {
        if (jobId == null || jobId.isEmpty()) {
            throw new IllegalArgumentException("jobId must be non-empty");
        }
        CRC32 crc = new CRC32();
        crc.update(jobId.getBytes(StandardCharsets.UTF_8));
        return (int) (crc.getValue() % numShards);
    }

    public Map<String, List<Integer>> assignShards(List<String> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            throw new IllegalArgumentException("nodes must be non-empty");
        }
        List<String> sorted = new ArrayList<>(nodes);
        Collections.sort(sorted);
        Map<String, List<Integer>> assignments = new LinkedHashMap<>();
        for (String node : sorted) {
            assignments.put(node, new ArrayList<>());
        }
        for (int shardId = 0; shardId < numShards; shardId++) {
            String node = sorted.get(shardId % sorted.size());
            assignments.get(node).add(shardId);
        }
        return assignments;
    }

    public String ownerFor(String jobId, List<String> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            throw new IllegalArgumentException("nodes must be non-empty");
        }
        List<String> sorted = new ArrayList<>(nodes);
        Collections.sort(sorted);
        int shardId = shardFor(jobId);
        return sorted.get(shardId % sorted.size());
    }

    public String describe() {
        return "ShardManager:numShards=" + numShards;
    }
}
