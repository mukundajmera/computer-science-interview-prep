import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class ShardManagerTest {

    @Test
    public void testShardAssignmentIsDeterministic() {
        ShardManager sm = new ShardManager(4);
        String jobId = "test-job-123";
        
        int shard1 = sm.shardFor(jobId);
        int shard2 = sm.shardFor(jobId);
        
        Assertions.assertEquals(shard1, shard2, "Shard assignment must be deterministic for the same jobId");
    }

    @Test
    public void testEmptyJobIdThrowsException() {
        ShardManager sm = new ShardManager(8);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            sm.shardFor("");
        }, "Empty jobId should throw IllegalArgumentException");
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            sm.shardFor(null);
        }, "Null jobId should throw IllegalArgumentException");
    }

    @Test
    public void testAssignShardsDistributesEvenly() {
        ShardManager sm = new ShardManager(4);
        List<String> nodes = Arrays.asList("node-a", "node-b");
        
        Map<String, List<Integer>> assignments = sm.assignShards(nodes);
        
        Assertions.assertEquals(2, assignments.size());
        Assertions.assertEquals(2, assignments.get("node-a").size());
        Assertions.assertEquals(2, assignments.get("node-b").size());
        Assertions.assertEquals("ShardManager:numShards=4", sm.describe());
    }
}
