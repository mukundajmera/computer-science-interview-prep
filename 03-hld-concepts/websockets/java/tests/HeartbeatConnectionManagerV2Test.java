import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

public class HeartbeatConnectionManagerV2Test {
    @Test
    public void idleClientIsEvictedExactlyAtTheTimeout() {
        HeartbeatConnectionManager m = new HeartbeatConnectionManager(30);
        m.connect("r", "u1", 0);
        assertEquals(List.of(), m.evictStale(29));
        assertEquals(List.of("u1"), m.broadcastTargets("r"));
        assertEquals(List.of("u1"), m.evictStale(30));
        assertEquals(List.of(), m.broadcastTargets("r"));
        assertEquals(0, m.connectedCount());
    }

    @Test
    public void heartbeatKeepsAClientAliveAndReturnsTrue() {
        HeartbeatConnectionManager m = new HeartbeatConnectionManager(30);
        m.connect("r", "u1", 0);
        m.connect("r", "u2", 0);
        assertTrue(m.heartbeat("u1", 20));
        assertEquals(List.of("u2"), m.evictStale(35));
        assertEquals(List.of("u1"), m.broadcastTargets("r"));
        assertEquals(List.of(), m.evictStale(49));
        assertEquals(List.of("u1"), m.evictStale(50));
    }

    @Test
    public void heartbeatForUnknownClientReturnsFalseAndAddsNothing() {
        HeartbeatConnectionManager m = new HeartbeatConnectionManager(30);
        assertFalse(m.heartbeat("ghost", 5));
        assertEquals(0, m.connectedCount());
    }

    @Test
    public void anOlderHeartbeatNeverMovesLastSeenBackwards() {
        HeartbeatConnectionManager m = new HeartbeatConnectionManager(10);
        m.connect("r", "u1", 50);
        m.heartbeat("u1", 40);
        assertEquals(List.of(), m.evictStale(59));
        assertEquals(List.of("u1"), m.evictStale(60));
    }

    @Test
    public void evictionRemovesTheClientFromEveryRoomAndSortsIds() {
        HeartbeatConnectionManager m = new HeartbeatConnectionManager(10);
        m.connect("a", "u2", 0);
        m.connect("b", "u2", 0);
        m.connect("a", "u1", 0);
        m.connect("a", "u3", 8);
        assertEquals(List.of("u1", "u2"), m.evictStale(10));
        assertEquals(List.of("u3"), m.broadcastTargets("a"));
        assertEquals(List.of(), m.broadcastTargets("b"));
    }

    @Test
    public void clientInTwoRoomsStaysTrackedUntilItLeavesBoth() {
        HeartbeatConnectionManager m = new HeartbeatConnectionManager(10);
        m.connect("a", "u1", 0);
        m.connect("b", "u1", 0);
        m.disconnect("a", "u1");
        assertEquals(1, m.connectedCount());
        m.disconnect("b", "u1");
        assertEquals(0, m.connectedCount());
    }

    @Test
    public void duplicateConnectRefreshesLastSeenWithoutDuplicating() {
        HeartbeatConnectionManager m = new HeartbeatConnectionManager(10);
        m.connect("r", "u1", 0);
        m.connect("r", "u1", 8);
        assertEquals(List.of("u1"), m.broadcastTargets("r"));
        assertEquals(List.of(), m.evictStale(17));
        assertEquals(List.of("u1"), m.evictStale(18));
    }

    @Test
    public void broadcastTargetsIsASnapshot() {
        HeartbeatConnectionManager m = new HeartbeatConnectionManager(10);
        m.connect("r", "u1", 0);
        List<String> targets = m.broadcastTargets("r");
        m.disconnect("r", "u1");
        assertEquals(List.of("u1"), targets);
        assertEquals(List.of(), m.broadcastTargets("r"));
    }

    @Test
    public void timeoutMustBePositive() {
        for (long bad : new long[] {0, -1}) {
            Exception e = assertThrows(IllegalArgumentException.class, () -> new HeartbeatConnectionManager(bad));
            assertEquals("timeout must be positive", e.getMessage());
        }
    }

    @Test
    public void disconnectOfAnUnknownRoomOrClientChangesNothing() {
        HeartbeatConnectionManager m = new HeartbeatConnectionManager(10);
        m.disconnect("nowhere", "u1");
        m.connect("r", "u1", 0);
        m.disconnect("r", "ghost");
        m.disconnect("other", "u1");
        assertEquals(List.of("u1"), m.broadcastTargets("r"));
        assertEquals(1, m.connectedCount());
    }

    @Test
    public void evictedIdsAreSortedWhateverTheMapOrder() {
        HeartbeatConnectionManager m = new HeartbeatConnectionManager(10);
        String[] ids = {"zeta", "Alpha", "mid", "b9", "a10", "a2", "Q", "yy", "k"};
        for (String id : ids) {
            m.connect("r", id, 0);
        }
        assertEquals(List.of("Alpha", "Q", "a10", "a2", "b9", "k", "mid", "yy", "zeta"), m.evictStale(10));
    }

    @Test
    public void connectedCountCountsClientsNotRooms() {
        HeartbeatConnectionManager m = new HeartbeatConnectionManager(10);
        m.connect("r", "u1", 0);
        m.connect("r", "u2", 0);
        assertEquals(2, m.connectedCount());
        HeartbeatConnectionManager m2 = new HeartbeatConnectionManager(10);
        m2.connect("a", "u1", 0);
        m2.connect("b", "u1", 0);
        assertEquals(1, m2.connectedCount());
    }

    @Test
    public void timeoutOfOneIsAccepted() {
        HeartbeatConnectionManager m = new HeartbeatConnectionManager(1);
        m.connect("r", "u1", 5);
        assertEquals(List.of(), m.evictStale(5));
        assertEquals(List.of("u1"), m.evictStale(6));
    }

    @Test
    public void knownBehaviorConnectWithAnOlderTimeMovesLastSeenBackwards() {
        // Unlike heartbeat(), connect() assigns the time it is given.
        HeartbeatConnectionManager m = new HeartbeatConnectionManager(10);
        m.connect("r", "u1", 50);
        m.connect("r", "u1", 0);
        assertEquals(List.of(), m.evictStale(9));
        assertEquals(List.of("u1"), m.evictStale(10));
    }
}
