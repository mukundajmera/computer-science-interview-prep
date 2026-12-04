import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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

// Tests for the key-value-store-lsm v3-optimized track: compile with java/v3-optimized (default package).
public class LSMStoreV3Test {

    private String dir = "test_lsm_data_java_v3";

    @BeforeEach
    public void setUp() { deleteTree(new File(dir)); }

    @AfterEach
    public void tearDown() { deleteTree(new File(dir)); }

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

    private LSMStore threeFlushes() {
        LSMStore store = new LSMStore(dir, 2);
        store.put("a", "old");
        store.put("b", "1");
        ageSstables();
        store.put("a", "new");
        store.put("c", "1");
        ageSstables();
        return store;
    }

    @Test
    public void twoSstablesAreKeptAndTheThirdTriggersAMerge() throws Exception {
        LSMStore store = threeFlushes();
        assertEquals(2, sstNames().size());
        store.delete("b");
        store.put("d", "1");
        List<String> names = sstNames();
        assertEquals(1, names.size());
        assertTrue(names.get(0).endsWith("_compacted.sst"));
        assertEquals("a=new\nb=<TOMBSTONE>\nc=1\nd=1\n", read(names.get(0)));
    }

    @Test
    public void valuesSurviveTheMergeAndAReopen() {
        LSMStore store = threeFlushes();
        store.delete("b");
        store.put("d", "1");
        for (LSMStore s : new LSMStore[] {store, new LSMStore(dir, 2)}) {
            assertEquals("new", s.get("a"));
            assertNull(s.get("b"));
            assertEquals("1", s.get("c"));
            assertEquals("1", s.get("d"));
        }
    }

    @Test
    public void bloomCollisionsStillReadCorrectly() {
        // "ab" and "ba" have the same character sum, so the same filter bit; the file scan decides.
        LSMStore store = new LSMStore(dir, 2);
        store.put("ab", "1");
        store.put("zz", "2");
        assertNull(store.get("ba"));
        assertEquals("1", store.get("ab"));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void aZeroedBloomFilterHidesAStoredKey() throws Exception {
        // Pinned as current behavior: get() trusts the in-memory filter, so a wrong filter means a lost read.
        LSMStore store = new LSMStore(dir, 2);
        store.put("a", "1");
        store.put("b", "2");
        assertEquals("1", store.get("a"));
        java.lang.reflect.Field f = LSMStore.class.getDeclaredField("bloomFilters");
        f.setAccessible(true);
        java.util.Map<File, Long> filters = (java.util.Map<File, Long>) f.get(store);
        for (File sst : new ArrayList<>(filters.keySet())) filters.put(sst, 0L);
        assertNull(store.get("a"));
    }

    @Test
    public void flushCrashKeepsTheWalAndReopeningFlushesTheSameDataAgain() {
        LSMStore store = new LSMStore(dir, 2);
        store.put("a", "1");
        store.flushCrashPoint = () -> { throw new RuntimeException("Flush failed"); };
        RuntimeException e = assertThrows(RuntimeException.class, () -> store.put("b", "2"));
        assertEquals("Flush failed", e.getMessage());
        assertEquals(1, sstNames().size()); // the sstable was written before the hook ran
        assertTrue(new File(dir, "wal.log").exists());
        LSMStore reopened = new LSMStore(dir, 2);
        // Pinned as current behavior: recovery replays the WAL and flushes it again, so the same two keys
        // now sit in two sstables.
        assertEquals(2, sstNames().size());
        assertEquals("1", reopened.get("a"));
        assertEquals("2", reopened.get("b"));
    }

    @Test
    public void appendCrashFiresBeforeTheWalWriteAndLosesNothingEarlier() {
        LSMStore store = new LSMStore(dir, 5);
        store.put("a", "1");
        store.appendCrashPoint = () -> { throw new RuntimeException("Append failed"); };
        assertThrows(RuntimeException.class, () -> store.put("b", "2"));
        assertNull(store.get("b"));
        LSMStore reopened = new LSMStore(dir, 5);
        assertEquals("1", reopened.get("a"));
        assertNull(reopened.get("b"));
    }

    @Test
    public void walReplayAndDeleteWorkAsInV2() throws Exception {
        LSMStore store = new LSMStore(dir, 10);
        store.put("a", "x=y");
        store.put("b", "2");
        store.delete("b");
        appendWal("garbage line\n");
        LSMStore reopened = new LSMStore(dir, 10);
        assertEquals("x=y", reopened.get("a"));
        assertNull(reopened.get("b"));
    }
}
