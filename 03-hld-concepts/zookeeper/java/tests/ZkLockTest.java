import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class ZkLockTest {

    @Test
    public void testAcquireAndReleaseLock() {
        SimZk zk = new SimZk();
        ZkLock lock = new ZkLock(zk, "/lock", "s1");
        
        boolean acquired = lock.acquire();
        
        Assertions.assertTrue(acquired, "Lock should be acquired immediately when queue is empty");
        Assertions.assertTrue(lock.isHeld(), "Lock should be held");
        
        lock.release();
        Assertions.assertFalse(lock.isHeld(), "Lock should not be held after release");
        Assertions.assertNull(lock.node(), "Node should be null after release");
    }

    @Test
    public void testMultipleWaitersQueueing() {
        SimZk zk = new SimZk();
        ZkLock lock1 = new ZkLock(zk, "/lock", "s1");
        ZkLock lock2 = new ZkLock(zk, "/lock", "s2");
        
        lock1.acquire();
        boolean acquired2 = lock2.acquire();
        
        Assertions.assertFalse(acquired2, "Second lock should not be acquired immediately");
        Assertions.assertFalse(lock2.isHeld(), "Second lock should be waiting");
        
        lock1.release();
        Assertions.assertTrue(lock2.isHeld(), "Second lock should be held after first is released");
    }

    @Test
    public void testDoubleAcquireThrowsException() {
        SimZk zk = new SimZk();
        ZkLock lock = new ZkLock(zk, "/lock", "s1");
        
        lock.acquire();
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            lock.acquire();
        }, "Calling acquire twice on the same instance should throw IllegalStateException");
    }
}
