import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

public class ZkLockV2Test {
    private static ZkLock lock(SimZk zk, String path, String session) {
        return new ZkLock(zk, path, session);
    }

    @Test
    public void firstWaiterHoldsTheLockAtOnce() {
        SimZk zk = new SimZk();
        ZkLock a = lock(zk, "/lock", "s1");
        assertTrue(a.acquire());
        assertTrue(a.isHeld());
        assertEquals("/lock/l_0000000000", a.node());
    }

    @Test
    public void waitersGetTheLockInQueueOrder() {
        SimZk zk = new SimZk();
        ZkLock a = lock(zk, "/lock", "s1");
        ZkLock b = lock(zk, "/lock", "s2");
        ZkLock c = lock(zk, "/lock", "s3");
        assertTrue(a.acquire());
        assertFalse(b.acquire());
        assertFalse(c.acquire());
        a.release();
        assertFalse(a.isHeld());
        assertTrue(b.isHeld());
        assertFalse(c.isHeld());
        b.release();
        assertFalse(b.isHeld());
        assertTrue(c.isHeld());
    }

    @Test
    public void eachWaiterWatchesOnlyItsPredecessor() {
        SimZk zk = new SimZk();
        ZkLock a = lock(zk, "/lock", "s1");
        ZkLock b = lock(zk, "/lock", "s2");
        ZkLock c = lock(zk, "/lock", "s3");
        a.acquire();
        b.acquire();
        c.acquire();
        assertEquals(Map.of("/lock/l_0000000000", 1, "/lock/l_0000000001", 1), zk.watchCounts());
    }

    @Test
    public void aWaiterThatLeavesTheMiddlePassesTheWatchToItsSuccessor() {
        SimZk zk = new SimZk();
        ZkLock a = lock(zk, "/lock", "s1");
        ZkLock b = lock(zk, "/lock", "s2");
        ZkLock c = lock(zk, "/lock", "s3");
        a.acquire();
        b.acquire();
        c.acquire();
        b.release();
        assertTrue(a.isHeld());
        assertFalse(c.isHeld());
        // b's old watch on a stays registered but is dead: it must not revive b when a releases.
        assertEquals(Map.of("/lock/l_0000000000", 2), zk.watchCounts());
        a.release();
        assertFalse(b.isHeld());
        assertNull(b.node());
        assertTrue(c.isHeld());
        assertEquals(List.of("l_0000000002"), zk.children("/lock"));
    }

    @Test
    public void holderSessionExpiryHandsTheLockOn() {
        SimZk zk = new SimZk();
        ZkLock a = lock(zk, "/lock", "s1");
        ZkLock b = lock(zk, "/lock", "s2");
        a.acquire();
        b.acquire();
        zk.expire("s1");
        assertTrue(b.isHeld());
        assertEquals(List.of("l_0000000001"), zk.children("/lock"));
    }

    @Test
    public void releaseIsSafeTwiceAndReacquireGoesToTheBack() {
        SimZk zk = new SimZk();
        ZkLock a = lock(zk, "/lock", "s1");
        ZkLock b = lock(zk, "/lock", "s2");
        a.acquire();
        b.acquire();
        a.release();
        a.release();
        assertNull(a.node());
        assertFalse(a.acquire());
        assertEquals("/lock/l_0000000002", a.node());
        assertTrue(b.isHeld());
        b.release();
        assertTrue(a.isHeld());
    }

    @Test
    public void acquireTwiceIsRejectedAndKeepsTheFirstNode() {
        SimZk zk = new SimZk();
        ZkLock a = lock(zk, "/lock", "s1");
        a.acquire();
        Exception e = assertThrows(IllegalStateException.class, a::acquire);
        assertEquals("already acquiring or holding", e.getMessage());
        assertEquals(List.of("l_0000000000"), zk.children("/lock"));
    }

    @Test
    public void twoPathsDoNotShareAQueue() {
        SimZk zk = new SimZk();
        ZkLock x = lock(zk, "/x", "s1");
        ZkLock y = lock(zk, "/y", "s1");
        assertTrue(x.acquire());
        assertTrue(y.acquire());
        assertEquals("/x/l_0000000000", x.node());
        assertEquals("/y/l_0000000000", y.node());
    }

    @Test
    public void simZkCreateRulesAndPerParentSequences() {
        SimZk zk = new SimZk();
        zk.create("/p");
        zk.create("/q");
        assertEquals("/p/n_0000000000", zk.create("/p/n_", null, true));
        assertEquals("/p/n_0000000001", zk.create("/p/n_", null, true));
        assertEquals("/q/n_0000000000", zk.create("/q/n_", null, true));
        Exception e = assertThrows(IllegalArgumentException.class, () -> zk.create("/missing/x"));
        assertEquals("parent does not exist", e.getMessage());
        e = assertThrows(IllegalArgumentException.class, () -> zk.create("/p"));
        assertEquals("node already exists", e.getMessage());
    }

    @Test
    public void simZkChildrenAreSortedDirectNamesOnly() {
        SimZk zk = new SimZk();
        zk.create("/p");
        zk.create("/p/b");
        zk.create("/p/a");
        zk.create("/p/a/deep");
        zk.create("/pp");
        assertEquals(List.of("a", "b"), zk.children("/p"));
        assertEquals(List.of("p", "pp"), zk.children("/"));
    }

    @Test
    public void simZkWatchesFireOnceAndExpireDeletesInPathOrder() {
        SimZk zk = new SimZk();
        zk.create("/p");
        zk.create("/p/b", "s", false);
        zk.create("/p/a", "s", false);
        zk.create("/p/c", "other", false);
        StringBuilder seen = new StringBuilder();
        zk.exists("/p/a", () -> seen.append("a"));
        zk.exists("/p/b", () -> seen.append("b"));
        zk.expire("s");
        assertEquals("ab", seen.toString());
        assertEquals(List.of("c"), zk.children("/p"));
        zk.create("/p/a");
        zk.delete("/p/a");
        assertEquals("ab", seen.toString());
    }

    @Test
    public void childrenIgnoreOddPathsAndNamesThatOnlySharePrefix() {
        SimZk zk = new SimZk();
        zk.create("/p");
        zk.create("/p/");
        zk.create("/p//x");
        zk.create("/pab");
        assertEquals(List.of(), zk.children("/p"));
        assertEquals(List.of("p", "pab"), zk.children("/"));
    }

    @Test
    public void existsOnAMissingPathIsFalseAndStillRegistersTheWatch() {
        SimZk zk = new SimZk();
        assertFalse(zk.exists("/nope", null));
        assertEquals(Map.of(), zk.watchCounts());
        assertFalse(zk.exists("/nope", () -> { }));
        assertEquals(Map.of("/nope", 1), zk.watchCounts());
        assertTrue(zk.exists("/", null));
    }

    @Test
    public void watchesOnOnePathFireInRegistrationOrder() {
        SimZk zk = new SimZk();
        zk.create("/p");
        zk.create("/p/a");
        java.util.List<Integer> order = new java.util.ArrayList<>();
        zk.exists("/p/a", () -> order.add(1));
        zk.exists("/p/a", () -> order.add(2));
        zk.exists("/p/a", () -> order.add(3));
        zk.delete("/p/a");
        assertEquals(List.of(1, 2, 3), order);
    }
}
