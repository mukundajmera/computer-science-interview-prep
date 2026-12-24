package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class WorkerIdLeasePoolTest {

    @Test
    public void testAcquireAndHeartbeatSuccess() {
        long[] time = {1000L};
        WorkerIdLeasePool pool = new WorkerIdLeasePool(1, 5000L, () -> time[0]);

        WorkerIdLeasePool.Lease lease = pool.acquire();
        Assertions.assertEquals(0L, lease.workerId);
        Assertions.assertEquals(1L, lease.fencingToken);
        Assertions.assertEquals(1, pool.leasedCount());

        time[0] = 2000L;
        pool.heartbeat(lease);
        Assertions.assertEquals(1, pool.leasedCount());
    }

    @Test
    public void testReclaimExpiredLease() {
        long[] time = {1000L};
        WorkerIdLeasePool pool = new WorkerIdLeasePool(0, 1000L, () -> time[0]);

        pool.acquire();
        Assertions.assertTrue(pool.isLeased(0L));

        // Advance time past TTL (1000 + 1000 = 2000)
        time[0] = 2001L;
        
        // Should be reclaimed automatically on next operation
        Assertions.assertFalse(pool.isLeased(0L));
        Assertions.assertEquals(0, pool.leasedCount());
    }

    @Test
    public void testStaleLeaseRejection() {
        long[] time = {1000L};
        WorkerIdLeasePool pool = new WorkerIdLeasePool(0, 1000L, () -> time[0]);

        WorkerIdLeasePool.Lease lease = pool.acquire();
        
        // Advance time to expire lease
        time[0] = 2001L;
        
        // Re-acquire to get a new token for the same ID
        pool.acquire();
        
        // Attempting to heartbeat with the old token should fail
        Assertions.assertThrows(StaleLeaseException.class, () -> {
            pool.heartbeat(lease);
        });
    }
}
