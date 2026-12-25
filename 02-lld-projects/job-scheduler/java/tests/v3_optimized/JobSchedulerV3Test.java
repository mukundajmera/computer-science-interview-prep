import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

public class JobSchedulerV3Test {
    @Test
    void v3DistributedComponentsWorkTogether() {
        ShardManager shards = new ShardManager(8);
        String owner1 = shards.ownerFor("job-1", Arrays.asList("node-b", "node-a"));
        String owner2 = shards.ownerFor("job-1", Arrays.asList("node-a", "node-b"));
        assertEquals(owner1, owner2);
        Map<String, List<Integer>> assignments = shards.assignShards(Arrays.asList("node-a", "node-b"));
        assertEquals(8, assignments.get("node-a").size() + assignments.get("node-b").size());

        IdempotencyStore idem = new IdempotencyStore();
        assertTrue(idem.tryAcquire("run-1", 10L));
        assertFalse(idem.tryAcquire("run-1", 11L));
        idem.markCompleted("run-1", "done");
        assertTrue(idem.isCompleted("run-1"));
        assertEquals("done", idem.getResult("run-1"));

        LeaseManager leases = new LeaseManager();
        assertTrue(leases.acquireLease("job-1", "w1", 100L, 50L));
        assertFalse(leases.acquireLease("job-1", "w2", 120L, 50L));
        assertTrue(leases.renewLease("job-1", "w1", 120L, 50L));
        assertEquals("w1", leases.getHolder("job-1", 160L));

        DeadLetterQueue dlq = new DeadLetterQueue();
        RecoveryManager recovery = new RecoveryManager(leases, dlq, 1);
        assertEquals(Arrays.asList("job-1"), recovery.recoverExpired(200L));
        assertTrue(leases.acquireLease("job-1", "w2", 200L, 10L));
        assertTrue(recovery.recoverExpired(250L).isEmpty());
        assertEquals(1, dlq.size());
        assertEquals("lease_expired_max_recoveries", dlq.get("job-1").reason);
    }
}
