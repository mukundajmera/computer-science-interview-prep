import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.FileWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class KeyValueStoreLsmV2Test {

    private String testDir = "test_kvlsm_data";
    private String dir = testDir;

    @BeforeEach
    public void setUp() {
        cleanDir(new File(testDir));
    }

    @AfterEach
    public void tearDown() {
        cleanDir(new File(testDir));
    }

    private void cleanDir(File dir) {
        if (dir.exists()) {
            try {
                Files.walk(dir.toPath())
                        .sorted(Comparator.reverseOrder())
                        .map(Path::toFile)
                        .forEach(File::delete);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @Test
    public void testBasicPutAndGet() {
        KeyValueStoreLsm store = new KeyValueStoreLsm(testDir, 2);
        store.put("key1", "val1");
        assertEquals("val1", store.get("key1"));
    }

    @Test
    public void testUpdateKey() {
        KeyValueStoreLsm store = new KeyValueStoreLsm(testDir, 2);
        store.put("key1", "val1");
        store.put("key1", "val2");
        assertEquals("val2", store.get("key1"));
    }

    @Test
    public void testFlush() {
        KeyValueStoreLsm store = new KeyValueStoreLsm(testDir, 2);
        store.put("key1", "val1");
        store.put("key2", "val2"); // Threshold reached, flushes
        store.put("key3", "val3");

        assertEquals("val1", store.get("key1"));
        assertEquals("val2", store.get("key2"));
        assertEquals("val3", store.get("key3"));
    }

    @Test
    public void testDelete() {
        KeyValueStoreLsm store = new KeyValueStoreLsm(testDir, 2);
        store.put("key1", "val1");
        store.delete("key1");
        assertNull(store.get("key1"));
    }

    private static void deleteTree(File dir) {
        if (!dir.exists()) return;
        try {
            Files.walk(dir.toPath()).sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private List<String> sstNames() {
        String[] names = new File(dir).list((d, n) -> n.endsWith(".sst"));
        List<String> out = new ArrayList<>(Arrays.asList(names == null ? new String[0] : names));
        Collections.sort(out);
        return out;
    }

    /** Give every sstable a distinct, increasing modified time in name order so a reopen sorts them predictably. */
    private void ageSstables() {
        long t = 1_000_000_000_000L;
        List<File> files = new ArrayList<>();
        for (String n : sstNames()) files.add(new File(dir, n));
        files.sort(Comparator.comparingLong(File::lastModified).thenComparing(File::getName));
        for (File f : files) { f.setLastModified(t); t += 1000; }
    }

    private String read(String name) throws Exception {
        return new String(Files.readAllBytes(new File(dir, name).toPath()), "UTF-8");
    }

    private void appendWal(String text) throws Exception {
        try (FileWriter fw = new FileWriter(new File(dir, "wal.log"), true)) { fw.write(text); }
    }

    @Test
    public void reachingTheThresholdFlushesASortedSstableAndClearsTheWal() throws Exception {
        KeyValueStoreLsm store = new KeyValueStoreLsm(dir, 2);
        store.put("b", "2");
        assertTrue(new File(dir, "wal.log").exists());
        store.put("a", "1");
        assertEquals(1, sstNames().size());
        assertEquals("a=1\nb=2\n", read(sstNames().get(0)));
        assertFalse(new File(dir, "wal.log").exists());
        assertEquals("1", store.get("a"));
        assertEquals("2", store.get("b"));
    }

    @Test
    public void newestSstableWinsAlsoAfterReopening() {
        KeyValueStoreLsm store = new KeyValueStoreLsm(dir, 2);
        store.put("a", "old");
        store.put("b", "1");
        ageSstables();
        store.put("a", "new");
        store.put("c", "1");
        ageSstables();
        assertEquals("new", store.get("a"));
        KeyValueStoreLsm reopened = new KeyValueStoreLsm(dir, 2);
        assertEquals("new", reopened.get("a"));
        assertEquals("1", reopened.get("b"));
        assertEquals("1", reopened.get("c"));
    }

    @Test
    public void tombstoneInANewerSstableHidesAnOlderValue() throws Exception {
        KeyValueStoreLsm store = new KeyValueStoreLsm(dir, 2);
        store.put("a", "1");
        store.put("b", "1");
        store.delete("a");
        store.put("c", "1");
        ageSstables();
        assertNull(store.get("a"));
        assertNull(new KeyValueStoreLsm(dir, 2).get("a"));
        boolean found = false;
        for (String n : sstNames()) found |= read(n).contains("a=<TOMBSTONE>\n");
        assertTrue(found);
    }

    @Test
    public void v2NeverCompactsSstablesPileUp() {
        // Pinned as current behavior: v3 merges at the third sstable; v2 keeps every file.
        KeyValueStoreLsm store = new KeyValueStoreLsm(dir, 2);
        for (int i = 0; i < 8; i++) store.put("k" + i, "v");
        assertEquals(4, sstNames().size());
        for (String n : sstNames()) assertFalse(n.endsWith("_compacted.sst"));
    }

    @Test
    public void unflushedWritesAndDeletesAreReplayedFromTheWal() {
        KeyValueStoreLsm store = new KeyValueStoreLsm(dir, 10);
        store.put("a", "1");
        store.put("b", "2");
        store.delete("b");
        KeyValueStoreLsm reopened = new KeyValueStoreLsm(dir, 10);
        assertEquals("1", reopened.get("a"));
        assertNull(reopened.get("b"));
    }

    @Test
    public void recoverySkipsLinesWithoutEqualsAndKeepsEqualsInValues() throws Exception {
        KeyValueStoreLsm store = new KeyValueStoreLsm(dir, 10);
        store.put("a", "x=y");
        appendWal("garbage line\n");
        appendWal("b=2\n");
        KeyValueStoreLsm reopened = new KeyValueStoreLsm(dir, 10);
        assertEquals("x=y", reopened.get("a"));
        assertEquals("2", reopened.get("b"));
    }

    @Test
    public void aKeyContainingEqualsIsMisreadAfterRecovery() {
        // Pinned as current behavior: the file format is key=value, so key "a=b" comes back as key "a".
        KeyValueStoreLsm store = new KeyValueStoreLsm(dir, 10);
        store.put("a=b", "v");
        assertEquals("v", store.get("a=b"));
        KeyValueStoreLsm reopened = new KeyValueStoreLsm(dir, 10);
        assertNull(reopened.get("a=b"));
        assertEquals("b=v", reopened.get("a"));
    }

    @Test
    public void v2HasNoCrashHooks() {
        // Pinned as current behavior: v1 has flushCrashPoint and walCrashPoint fields; v2 and v3 differ.
        assertThrows(NoSuchFieldException.class, () -> KeyValueStoreLsm.class.getField("flushCrashPoint"));
        assertThrows(NoSuchFieldException.class, () -> KeyValueStoreLsm.class.getField("walCrashPoint"));
    }

    @Test
    public void aDeletedSstableIsSwallowedAndTheKeyReadsAsMissing() {
        // Pinned as current behavior: Java prints the IOException and returns null; Python v2 raises FileNotFoundError.
        KeyValueStoreLsm store = new KeyValueStoreLsm(dir, 2);
        store.put("a", "1");
        store.put("b", "2");
        new File(dir, sstNames().get(0)).delete();
        assertNull(store.get("a"));
    }
}
