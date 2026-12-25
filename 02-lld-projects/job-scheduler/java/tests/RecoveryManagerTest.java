import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class RecoveryManagerTest {

    @Test
    public void testRecoverExpiredSuccessfully() {
        LeaseManager leaseManager = new LeaseManager();
        DeadLetterQueue dlq = new DeadLetterQueue();
        RecoveryManager recoveryManager = new RecoveryManager(leaseManager, dlq, 1);

        // Setup: acquire a lease and let it expire
        leaseManager.acquireLease("job-1", "worker-1", 100L, 50L);
        
        // Act: recover at time 151
        List<String> recovered = recoveryManager.recoverExpired(151L);

        Assertions.assertEquals(1, recovered.size());
        Assertions.assertEquals("job-1", recovered.get(0));
        Assertions.assertEquals(1, recoveryManager.getRecoveryCount("job-1"));
    }

    @Test
    public void testRecoverExpiredEdgeCaseNoExpiredJobs() {
        LeaseManager leaseManager = new LeaseManager();
        DeadLetterQueue dlq = new DeadLetterQueue();
        RecoveryManager recoveryManager = new RecoveryManager(leaseManager, dlq, 1);

        // Act: recover when no leases exist
        List<String> recovered = recoveryManager.recoverExpired(100L);

        Assertions.assertEquals(0, recovered.size());
        Assertions.assertEquals(0, recoveryManager.getRecoveryCount("any-job"));
    }

    @Test
    public void testRecoverExpiredRejectionWhenMaxRecoveriesExceeded() {
        LeaseManager leaseManager = new LeaseManager();
        DeadLetterQueue dlq = new DeadLetterQueue();
        // Allow 0 recoveries (immediate move to DLQ)
        RecoveryManager recoveryManager = new RecoveryManager(leaseManager, dlq, 0);

        leaseManager.acquireLease("job-1", "worker-1", 100L, 50L);
        
        // Act: recover at time 151
        List<String> recovered = recoveryManager.recoverExpired(151L);

        Assertions.assertEquals(0, recovered.size());
        Assertions.assertEquals(1, dlq.size());
        Assertions.assertEquals(1, recoveryManager.getRecoveryCount("job-1"));
    }

    @Test
    public void testConstructorValidation() {
        LeaseManager leaseManager = new LeaseManager();
        DeadLetterQueue dlq = new DeadLetterQueue();
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new RecoveryManager(leaseManager, dlq, -1);
        });
    }
}
