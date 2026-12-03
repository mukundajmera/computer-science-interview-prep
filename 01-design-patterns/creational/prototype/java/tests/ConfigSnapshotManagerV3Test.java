import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import prototype.v3.ConfigSnapshotManagerDemo.*;

class ConfigSnapshotManagerV3Test {

    private ConfigurationManager newManager() {
        return new ConfigurationManager(Map.of("env", "staging"), Map.of("pool", 10));
    }

    @Test
    @DisplayName("Initial snapshot is version 1 with empty history")
    void testInitialState() {
        ConfigurationManager manager = newManager();
        assertEquals(1, manager.getCurrent().getVersion());
        assertEquals("staging", manager.getCurrent().getProperty("env"));
        assertEquals(Integer.valueOf(10), manager.getCurrent().getLimit("pool"));
        assertEquals(0, manager.getHistoryDepth());
    }

    @Test
    @DisplayName("Missing keys return null")
    void testMissingKeys() {
        ConfigurationManager manager = newManager();
        assertNull(manager.getCurrent().getProperty("nope"));
        assertNull(manager.getCurrent().getLimit("nope"));
    }

    @Test
    @DisplayName("Commit bumps version and records history")
    void testCommit() {
        ConfigurationManager manager = newManager();
        manager.commitUpdate(d -> d.setProperty("env", "prod"));
        assertEquals(2, manager.getCurrent().getVersion());
        assertEquals("prod", manager.getCurrent().getProperty("env"));
        assertEquals(1, manager.getHistoryDepth());
    }

    @Test
    @DisplayName("Draft does not mutate its source snapshot")
    void testDraftIsolation() {
        ConfigSnapshot snap = new ConfigSnapshot(1, Map.of("a", "1"), Map.of("n", 1));
        ConfigSnapshot draft = snap.createDraft(2);
        draft.setProperty("a", "2");
        draft.setLimit("n", 9);
        assertEquals("1", snap.getProperty("a"));
        assertEquals(Integer.valueOf(1), snap.getLimit("n"));
        assertEquals(2, draft.getVersion());
    }

    @Test
    @DisplayName("Snapshot copies its input maps and exposes read-only views")
    void testCopiesAndReadOnlyViews() {
        Map<String, String> props = new HashMap<>();
        props.put("a", "1");
        ConfigSnapshot snap = new ConfigSnapshot(1, props, new HashMap<>());
        props.put("a", "changed");
        assertEquals("1", snap.getProperty("a"));
        assertThrows(UnsupportedOperationException.class, () -> snap.getProperties().put("x", "y"));
    }

    @Test
    @DisplayName("Rollback walks back through history and then reports false")
    void testRollbackChain() {
        ConfigurationManager manager = newManager();
        manager.commitUpdate(d -> d.setLimit("pool", 99));
        manager.commitUpdate(d -> d.setLimit("pool", 200));
        assertEquals(2, manager.getHistoryDepth());
        assertTrue(manager.rollback());
        assertEquals(Integer.valueOf(99), manager.getCurrent().getLimit("pool"));
        assertTrue(manager.rollback());
        assertEquals(Integer.valueOf(10), manager.getCurrent().getLimit("pool"));
        assertEquals(1, manager.getCurrent().getVersion());
        assertFalse(manager.rollback());
    }

    @Test
    @DisplayName("Rollback with no commits leaves state unchanged")
    void testRollbackWithoutCommits() {
        ConfigurationManager manager = newManager();
        ConfigSnapshot before = manager.getCurrent();
        assertFalse(manager.rollback());
        assertSame(before, manager.getCurrent());
    }
}
