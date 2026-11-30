package lock.v3;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class LockV3Test {

    @Test
    public void testAcquireReturnsPositiveFencingToken() {
        assertTrue(new LockV3().acquire() > 0);
    }

    @Test
    public void testTokensIncreaseAcrossHolders() {
        LockV3 lock = new LockV3();
        int t1 = lock.acquire();
        lock.release();
        int t2 = lock.acquire();
        assertTrue(t2 > t1);
    }

    @Test
    public void testSecondAcquireWhileHeldReturnsZero() {
        LockV3 lock = new LockV3();
        lock.acquire();
        assertEquals(0, lock.acquire());
    }

    @Test
    public void testResourceRejectsStaleToken() {
        LockV3 lock = new LockV3();
        LockV3.Resource resource = new LockV3.Resource();
        int t1 = lock.acquire();
        lock.release();
        int t2 = lock.acquire();
        assertTrue(resource.write(t2, "val2"));
        assertFalse(resource.write(t1, "val1"));  // stale holder rejected
    }
}
