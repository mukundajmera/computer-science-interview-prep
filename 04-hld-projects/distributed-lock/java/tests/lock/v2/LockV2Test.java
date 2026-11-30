package lock.v2;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class LockV2Test {

    @Test
    public void testAcquireFreeLock() {
        assertTrue(new LockV2().acquire());
    }

    @Test
    public void testSecondAcquireFailsWhileHeld() {
        LockV2 lock = new LockV2();
        assertTrue(lock.acquire());
        assertFalse(lock.acquire());
    }

    @Test
    public void testAcquireAfterRelease() {
        LockV2 lock = new LockV2();
        lock.acquire();
        lock.release();
        assertTrue(lock.acquire());
    }

    @Test
    public void testExpiredLockCanBeReacquired() throws InterruptedException {
        LockV2 lock = new LockV2();
        assertTrue(lock.acquire());
        Thread.sleep(1100);  // past the 1000 ms lease
        assertTrue(lock.acquire());  // expired lease is taken over without release
    }
}
