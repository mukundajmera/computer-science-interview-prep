import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

public class ConfigWatcherV3Test {
    private static ConfigWatcher watch(SimZk zk, String path, List<String> events) {
        return new ConfigWatcher(zk, path, (data, version) -> events.add(data + ":" + version));
    }

    @Test
    public void startReportsTheCurrentValueAndEveryLaterUpdateInOrder() {
        SimZk zk = new SimZk();
        zk.create("/config", "a");
        List<String> events = new ArrayList<>();
        ConfigWatcher w = watch(zk, "/config", events);
        w.start();
        zk.set("/config", "b");
        zk.set("/config", "c");
        zk.set("/config", "d");
        assertEquals(List.of("a:0", "b:1", "c:2", "d:3"), events);
        assertEquals("d", w.lastData());
        assertEquals(Integer.valueOf(3), w.lastVersion());
    }

    @Test
    public void refreshWithoutAChangeReportsNothing() {
        SimZk zk = new SimZk();
        zk.create("/config", "a");
        List<String> events = new ArrayList<>();
        ConfigWatcher w = watch(zk, "/config", events);
        w.start();
        w.refresh();
        w.refresh();
        assertEquals(List.of("a:0"), events);
        zk.set("/config", "b");
        assertEquals(List.of("a:0", "b:1"), events);
    }

    @Test
    public void deleteReportsNullAndRecreateIsNoticed() {
        SimZk zk = new SimZk();
        zk.create("/config", "a");
        List<String> events = new ArrayList<>();
        watch(zk, "/config", events).start();
        zk.delete("/config");
        zk.create("/config", "z");
        assertEquals(List.of("a:0", "null:-1", "z:0"), events);
    }

    @Test
    public void startingOnAMissingNodeWaitsForItToAppear() {
        SimZk zk = new SimZk();
        List<String> events = new ArrayList<>();
        watch(zk, "/config", events).start();
        assertEquals(List.of("null:-1"), events);
        zk.create("/config", "x");
        assertEquals(List.of("null:-1", "x:0"), events);
    }

    @Test
    public void sessionExpiryOfAnEphemeralConfigNodeIsReported() {
        SimZk zk = new SimZk();
        zk.create("/config", "a", "s");
        List<String> events = new ArrayList<>();
        watch(zk, "/config", events).start();
        zk.expire("s");
        assertEquals(List.of("a:0", "null:-1"), events);
    }

    @Test
    public void stopEndsNotificationsAndStartResumesWithTheCurrentValue() {
        SimZk zk = new SimZk();
        zk.create("/config", "a");
        List<String> events = new ArrayList<>();
        ConfigWatcher w = watch(zk, "/config", events);
        w.start();
        w.stop();
        zk.set("/config", "b");
        assertEquals(List.of("a:0"), events);
        w.refresh();
        assertEquals(List.of("a:0"), events);
        w.start();
        assertEquals(List.of("a:0", "b:1"), events);
    }

    @Test
    public void startTwiceIsRejected() {
        SimZk zk = new SimZk();
        zk.create("/config", "a");
        ConfigWatcher w = watch(zk, "/config", new ArrayList<>());
        w.start();
        Exception e = assertThrows(IllegalStateException.class, w::start);
        assertEquals("already started", e.getMessage());
    }

    @Test
    public void watchersOnDifferentPathsDoNotInterfere() {
        SimZk zk = new SimZk();
        zk.create("/a", "1");
        zk.create("/b", "2");
        List<String> ea = new ArrayList<>();
        List<String> eb = new ArrayList<>();
        watch(zk, "/a", ea).start();
        watch(zk, "/b", eb).start();
        zk.set("/a", "3");
        assertEquals(List.of("1:0", "3:1"), ea);
        assertEquals(List.of("2:0"), eb);
    }

    @Test
    public void simZkRules() {
        SimZk zk = new SimZk();
        assertNull(zk.get("/missing", null));
        zk.create("/n", "x");
        assertEquals("x", zk.get("/n", null).data);
        assertEquals(0, zk.get("/n", null).version);
        assertEquals(1, zk.set("/n", "y"));
        assertEquals(2, zk.set("/n", "z"));
        assertEquals("z", zk.get("/n", null).data);
        assertEquals(2, zk.get("/n", null).version);
        Exception e = assertThrows(IllegalArgumentException.class, () -> zk.create("/n", "q"));
        assertEquals("node already exists", e.getMessage());
        e = assertThrows(IllegalArgumentException.class, () -> zk.set("/missing", "v"));
        assertEquals("node does not exist", e.getMessage());
    }

    @Test
    public void expireDeletesASessionsNodesInSortedPathOrder() {
        SimZk zk = new SimZk();
        List<String> order = new ArrayList<>();
        for (String path : new String[] {"/node-9", "/node-10", "/node-2"}) {
            zk.create(path, "x", "s1");
            zk.get(path, () -> order.add(path));
        }
        zk.create("/other", "y", "s2");
        zk.expire("s1");
        assertEquals(List.of("/node-10", "/node-2", "/node-9"), order);
        assertEquals("y", zk.get("/other", null).data);
    }

    @Test
    public void startAfterStopReportsANodeRecreatedAtTheSameVersion() {
        SimZk zk = new SimZk();
        zk.create("/c", "a");
        List<String> events = new ArrayList<>();
        ConfigWatcher w = watch(zk, "/c", events);
        w.start();
        w.stop();
        zk.delete("/c");
        zk.create("/c", "NEW");
        w.start();
        assertEquals(List.of("a:0", "NEW:0"), events);
        assertEquals("NEW", w.lastData());
        assertEquals(Integer.valueOf(0), w.lastVersion());
    }

    @Test
    public void stopClearsTheRememberedValue() {
        SimZk zk = new SimZk();
        zk.create("/c", "a");
        List<String> events = new ArrayList<>();
        ConfigWatcher w = watch(zk, "/c", events);
        assertNull(w.lastData());
        assertNull(w.lastVersion());
        w.start();
        assertEquals("a", w.lastData());
        w.stop();
        assertNull(w.lastData());
        assertNull(w.lastVersion());
        w.start();
        assertEquals(List.of("a:0", "a:0"), events);
    }

    @Test
    public void sameDataAtANewVersionIsStillReported() {
        SimZk zk = new SimZk();
        zk.create("/c", "a");
        List<String> events = new ArrayList<>();
        watch(zk, "/c", events).start();
        zk.set("/c", "a");
        assertEquals(List.of("a:0", "a:1"), events);
    }

    @Test
    public void setKeepsTheOwningSessionSoExpireStillDeletesTheNode() {
        SimZk zk = new SimZk();
        zk.create("/c", "a", "s");
        zk.set("/c", "b");
        zk.expire("s");
        assertNull(zk.get("/c", null));
    }

    @Test
    public void watchesOnOnePathFireInRegistrationOrder() {
        SimZk zk = new SimZk();
        zk.create("/c", "a");
        List<Integer> order = new ArrayList<>();
        zk.get("/c", () -> order.add(1));
        zk.get("/c", () -> order.add(2));
        zk.get("/c", () -> order.add(3));
        zk.set("/c", "b");
        assertEquals(List.of(1, 2, 3), order);
    }
}
