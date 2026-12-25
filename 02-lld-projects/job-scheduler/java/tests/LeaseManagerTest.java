import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class LeaseManagerTest {

    @Test
    public void testAcquireAndReleaseLease() {
        LeaseManager manager = new LeaseManager();
        String jobId = "job-1";
        String owner = "worker-1";
        
        boolean acquired = manager.acquireLease(jobId, owner, 100L, 50L);
        Assertions.assertTrue(acquired, "Lease should be acquired successfully");
        
        String holder = manager.getHolder(jobId, 120L);
        Assertions.assertEquals(owner, holder, "Holder should match the owner");
        
        boolean released = manager.releaseLease(jobId, owner);
        Assertions.assertTrue(released, "Lease should be released successfully");
        
        String holderAfter = manager.getHolder(jobId, 120L);
        Assertions.assertNull(holderAfter, "Holder should be null after release");
    }

    @Test
    public void testAcquireLeaseWithInvalidTtlThrowsException() {
        LeaseManager manager = new LeaseManager();
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            manager.acquireLease("job-1", "worker-1", 100L, 0L);
        }, "Should throw exception for non-positive TTL");
    }

    @Test
    public void testRemoveExpiredLeases() {
        LeaseManager manager = new LeaseManager();
        manager.acquireLease("job-1", "worker-1", 100L, 50L); // Expires at 150
        manager.acquireLease("job-2", "worker-2", 100L, 20L); // Expires at 120
        
        List<String> expired = manager.removeExpired(130L);
        
        Assertions.assertEquals(1, expired.size(), "Only one lease should be expired at 130ms");
        Assertions.assertEquals("job-2", expired.get(0), "job-2 should be the expired one");
        Assertions.assertEquals("LeaseManager:activeLeases=1", manager.describe(), "Manager should have 1 active lease remaining");
    }
}
