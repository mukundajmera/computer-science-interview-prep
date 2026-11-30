package lock.v1;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class LockV1Test {

    @Test
    public void testAcquireFreeLock() {
        assertTrue(new LockV1().acquire());
    }

    @Test
    public void testSecondAcquireFailsWhileHeld() {
        LockV1 lock = new LockV1();
        assertTrue(lock.acquire());
        assertFalse(lock.acquire());
    }

    @Test
    public void testAcquireAfterRelease() {
        LockV1 lock = new LockV1();
        lock.acquire();
        lock.release();
        assertTrue(lock.acquire());
    }

    @Test
    public void testRepeatedCycles() {
        LockV1 lock = new LockV1();
        for (int i = 0; i < 3; i++) {
            assertTrue(lock.acquire());
            lock.release();
        }
    }
}
