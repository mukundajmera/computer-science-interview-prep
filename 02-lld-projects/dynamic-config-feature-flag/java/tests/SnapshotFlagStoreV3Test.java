import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SnapshotFlagStoreV3Test {

    private SnapshotFlagStore store;
    private EvaluationContext context;

    @BeforeEach
    void setUp() {
        store = new SnapshotFlagStore();
        context = new EvaluationContext("user-1");
    }

    @Test
    void snapshotIsLockFreePointInTimeView() {
        store.setFlag("a", new BooleanStrategy(true));
        SnapshotFlagStore.FlagSet before = store.snapshot();
        store.setFlag("b", new BooleanStrategy(true));
        // The taken snapshot is a stable point-in-time view: it never sees the later write.
        assertNull(before.getFlag("b"));
        assertEquals(1, before.size());
        assertNotNull(store.snapshot().getFlag("b"));
    }

    @Test
    void snapshotMapIsImmutable() {
        store.setFlag("a", new BooleanStrategy(true));
        assertThrows(UnsupportedOperationException.class,
                () -> store.snapshot().asMap().put("x", null));
    }

    @Test
    void versionsBumpMonotonicallyPerWrite() {
        store.setFlag("a", new BooleanStrategy(true));
        store.setFlag("a", new BooleanStrategy(false));
        store.setFlag("b", new BooleanStrategy(true));
        assertEquals(3, store.currentVersion());
        assertEquals(2, store.snapshot().getFlag("a").getVersion());
    }

    @Test
    void watcherPollsChangesSinceWatermarkInOrder() {
        store.registerWatch("w1", store.currentVersion());
        store.setFlag("a", new BooleanStrategy(true));
        store.setFlag("b", new BooleanStrategy(false));
        List<SnapshotFlagStore.FlagChange> changes = store.poll("w1");
        assertEquals(2, changes.size());
        assertEquals("a", changes.get(0).getFlagKey());
        assertEquals("b", changes.get(1).getFlagKey());
        assertTrue(store.poll("w1").isEmpty()); // watermark advanced
    }

    @Test
    void watcherWatermarksAreIndependent() {
        store.setFlag("a", new BooleanStrategy(true));
        store.registerWatch("early", 0);
        store.registerWatch("late", store.currentVersion());
        store.setFlag("b", new BooleanStrategy(true));
        assertEquals(2, store.poll("early").size()); // sees both writes
        assertEquals(1, store.poll("late").size());  // sees only b
    }

    @Test
    void removalIsAVersionedChange() {
        store.setFlag("a", new BooleanStrategy(true));
        store.registerWatch("w", 0);
        assertTrue(store.removeFlag("a"));
        assertFalse(store.removeFlag("a")); // already gone
        List<SnapshotFlagStore.FlagChange> changes = store.poll("w");
        assertEquals(2, changes.size());
        assertTrue(changes.get(1).isRemoved());
        assertTrue(store.snapshot().evaluate("a", context, false) == false); // default on missing
    }

    @Test
    void evaluateReadsThroughSnapshot() {
        store.setFlag("on", new BooleanStrategy(true));
        store.setFlag("off", new BooleanStrategy(false));
        SnapshotFlagStore.FlagSet snap = store.snapshot();
        assertTrue(snap.evaluate("on", context, false));
        assertFalse(snap.evaluate("off", context, true));
        assertTrue(snap.evaluate("missing", context, true)); // default
    }

    @Test
    void concurrentReadersSeeConsistentSnapshots() throws InterruptedException {
        store.setFlag("a", new BooleanStrategy(true));
        Thread[] readers = new Thread[8];
        boolean[] ok = {true};
        for (int i = 0; i < readers.length; i++) {
            readers[i] = new Thread(() -> {
                for (int j = 0; j < 1000; j++) {
                    SnapshotFlagStore.FlagSet snap = store.snapshot();
                    if (snap.getVersion() >= 1 && !snap.evaluate("a", context, false)) {
                        ok[0] = false; // a versioned snapshot must be self-consistent
                    }
                }
            });
            readers[i].start();
        }
        Thread writer = new Thread(() -> {
            for (int j = 0; j < 50; j++) store.setFlag("w" + j, new BooleanStrategy(true));
        });
        writer.start();
        writer.join();
        for (Thread r : readers) r.join();
        assertTrue(ok[0]);
        assertEquals(51, store.currentVersion());
    }
}
