package v2_extended;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class WorkerIdPoolTest {

    @Test
    public void testAcquireAndReleaseFlow() {
        WorkerIdPool pool = new WorkerIdPool(10);
        int id = pool.acquire();
        
        Assertions.assertEquals(0, id);
        Assertions.assertEquals(1, pool.leasedCount());
        Assertions.assertTrue(pool.isLeased(0));
        
        pool.release(0);
        Assertions.assertEquals(0, pool.leasedCount());
        Assertions.assertFalse(pool.isLeased(0));
    }

    @Test
    public void testExhaustionThrowsException() {
        WorkerIdPool pool = new WorkerIdPool(0);
        pool.acquire();
        
        Assertions.assertThrows(WorkerIdPoolExhaustedException.class, () -> {
            pool.acquire();
        });
    }

    @Test
    public void testReleaseNonLeasedIdThrowsException() {
        WorkerIdPool pool = new WorkerIdPool(5);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            pool.release(1);
        });
    }
}
