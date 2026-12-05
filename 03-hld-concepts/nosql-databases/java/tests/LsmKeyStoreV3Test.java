import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class LsmKeyStoreV3Test {

    private static final String TEST_DIR = "test_lsm_data_v3";
    private LsmKeyStore store;

    @BeforeEach
    public void setUp() throws IOException {
        cleanUpDir(Paths.get(TEST_DIR));
        store = new LsmKeyStore(3, TEST_DIR);
    }

    @AfterEach
    public void tearDown() throws IOException {
        cleanUpDir(Paths.get(TEST_DIR));
    }

    private void cleanUpDir(Path path) throws IOException {
        if (Files.exists(path)) {
            Files.walk(path)
                 .sorted(Comparator.reverseOrder())
                 .map(Path::toFile)
                 .forEach(File::delete);
        }
    }

    private int tableCount() throws Exception {
        Field field = LsmKeyStore.class.getDeclaredField("ssTables");
        field.setAccessible(true);
        return ((List<?>) field.get(store)).size();
    }

    private List<String> tableFiles() {
        List<String> names = new ArrayList<>();
        for (String name : new File(TEST_DIR).list()) {
            if (name.startsWith("sstable_")) {
                names.add(name);
            }
        }
        Collections.sort(names);
        return names;
    }

    private void fillThreeTables() throws Exception {
        // table 0 (oldest): a, b, c   table 1: a=A2, d, e   table 2: b deleted, f, g
        store.put("a", "1");
        store.put("b", "2");
        store.put("c", "3");
        store.put("a", "A2");
        store.put("d", "4");
        store.put("e", "5");
        store.delete("b");
        store.put("f", "6");
        store.put("g", "7");
        assertEquals(3, tableCount());
    }

    private static List<String> keys(List<Map.Entry<String, String>> entries) {
        List<String> result = new ArrayList<>();
        for (Map.Entry<String, String> e : entries) {
            result.add(e.getKey() + "=" + e.getValue());
        }
        return result;
    }

    @Test
    public void testPutAndGet() throws IOException {
        store.put("key1", "value1");
        store.put("key2", "value2");
        assertEquals("value1", store.get("key1"));
        assertEquals("value2", store.get("key2"));
        assertNull(store.get("missing"));
    }

    @Test
    public void testDelete() throws IOException {
        store.put("key1", "value1");
        store.delete("key1");
        assertNull(store.get("key1"));
    }

    @Test
    public void testSSTableFlush() throws Exception {
        store.put("k1", "v1");
        store.put("k2", "v2");
        store.put("k3", "v3");
        assertEquals(1, tableCount());
        assertEquals("v1", store.get("k1"));
        assertEquals("v3", store.get("k3"));
    }

    @Test
    public void testScan() throws IOException {
        store.put("a", "1");
        store.put("b", "2");
        store.put("c", "3");
        store.put("d", "4");
        store.put("e", "5");
        store.put("c", "33");
        store.delete("d");
        assertEquals(Arrays.asList("b=2", "c=33", "e=5"), keys(store.scan("b", "e")));
    }

    @Test
    public void testWalRecovery() throws IOException {
        String recoveryDir = "test_lsm_recovery_data_v3";
        cleanUpDir(Paths.get(recoveryDir));
        LsmKeyStore s1 = new LsmKeyStore(5, recoveryDir);
        s1.put("r1", "rv1");
        s1.put("r2", "rv2");
        LsmKeyStore s2 = new LsmKeyStore(5, recoveryDir);
        assertEquals("rv1", s2.get("r1"));
        assertEquals("rv2", s2.get("r2"));
        cleanUpDir(Paths.get(recoveryDir));
    }

    @Test
    public void testCompactMergesAllTablesIntoOne() throws Exception {
        fillThreeTables();
        assertEquals(2, store.compact());
        assertEquals(1, tableCount());
    }

    @Test
    public void testCompactKeepsTheNewestValue() throws Exception {
        fillThreeTables();
        store.compact();
        assertEquals("A2", store.get("a"));
        assertEquals("3", store.get("c"));
        assertEquals("7", store.get("g"));
    }

    @Test
    public void testCompactDropsTombstonesAndShadowedValues() throws Exception {
        fillThreeTables();
        store.compact();
        assertNull(store.get("b"));
        List<String> lines = Files.readAllLines(Paths.get(TEST_DIR, "sstable_3.txt"));
        assertEquals(Arrays.asList("a:A2", "c:3", "d:4", "e:5", "f:6", "g:7"), lines);
    }

    @Test
    public void testCompactRemovesTheOldTableFiles() throws Exception {
        fillThreeTables();
        assertEquals(Arrays.asList("sstable_0.txt", "sstable_1.txt", "sstable_2.txt"), tableFiles());
        store.compact();
        assertEquals(Arrays.asList("sstable_3.txt"), tableFiles());
    }

    @Test
    public void testCompactDoesNothingWithFewerThanTwoTables() throws Exception {
        assertEquals(0, store.compact());
        store.put("a", "1");
        store.put("b", "2");
        store.put("c", "3");
        assertEquals(1, tableCount());
        assertEquals(0, store.compact());
        assertEquals(Arrays.asList("sstable_0.txt"), tableFiles());
    }

    @Test
    public void testCompactLeavesTheMemtableInCharge() throws Exception {
        fillThreeTables();
        store.put("a", "newest");
        store.delete("c");
        store.compact();
        assertEquals("newest", store.get("a"));
        assertNull(store.get("c"));
        assertEquals(Arrays.asList("a=newest"), keys(store.scan("a", "c")));
    }

    @Test
    public void testScanIsUnchangedByCompaction() throws Exception {
        fillThreeTables();
        List<String> before = keys(store.scan("a", "z"));
        store.compact();
        assertEquals(before, keys(store.scan("a", "z")));
        assertEquals(Arrays.asList("a=A2", "c=3", "d=4", "e=5", "f=6", "g=7"), before);
    }

    @Test
    public void testCompactEverythingDeletedLeavesAnEmptyTable() throws Exception {
        store.put("a", "1");
        store.put("b", "2");
        store.put("c", "3");
        store.delete("a");
        store.delete("b");
        store.delete("c");
        assertEquals(2, tableCount());
        store.compact();
        assertEquals(1, tableCount());
        assertTrue(Files.readAllLines(Paths.get(TEST_DIR, "sstable_2.txt")).isEmpty());
        assertNull(store.get("a"));
        assertTrue(store.scan("a", "z").isEmpty());
    }

    @Test
    public void testWritesAfterCompactionFlushIntoANewTable() throws Exception {
        fillThreeTables();
        store.compact();
        store.put("x", "1");
        store.put("y", "2");
        store.put("z", "3");
        assertEquals(2, tableCount());
        assertEquals("1", store.get("x"));
        assertEquals("A2", store.get("a"));
        assertEquals(Arrays.asList("sstable_3.txt", "sstable_4.txt"), tableFiles());
    }

    @Test
    public void testScanExcludesMemtableKeysOutsideTheRange() throws IOException {
        store.put("a", "1");
        store.put("b", "2");
        store.put("c", "3");
        store.put("d", "4"); // one char above the range end: compareTo("c") == 1
        store.put("z", "26"); // far above the range end
        assertEquals(Arrays.asList("a=1", "b=2", "c=3"), keys(store.scan("a", "c")));
    }

    @Test
    public void testFlushDeletesTheWalFile() throws IOException {
        store.put("k1", "v1");
        store.put("k2", "v2");
        store.put("k3", "v3");
        assertEquals(1, tableFiles().size());
        assertFalse(Files.exists(Paths.get(TEST_DIR, "wal.log")));
    }

    @Test
    public void testWalRecoveryReplaysDeletes() throws IOException {
        String recoveryDir = "test_lsm_recovery_delete_v3";
        cleanUpDir(Paths.get(recoveryDir));
        LsmKeyStore s1 = new LsmKeyStore(5, recoveryDir);
        s1.put("r1", "rv1");
        s1.delete("r1");
        LsmKeyStore s2 = new LsmKeyStore(5, recoveryDir);
        assertNull(s2.get("r1"));
        cleanUpDir(Paths.get(recoveryDir));
    }

    @Test
    public void testWalRecoverySkipsBlankLines() throws IOException {
        String recoveryDir = "test_lsm_recovery_blank_v3";
        cleanUpDir(Paths.get(recoveryDir));
        Files.createDirectories(Paths.get(recoveryDir));
        Files.write(Paths.get(recoveryDir, "wal.log"), "a:1\n\nb:2\n".getBytes("UTF-8"));
        LsmKeyStore s = new LsmKeyStore(5, recoveryDir);
        assertEquals("1", s.get("a"));
        assertEquals("2", s.get("b"));
        cleanUpDir(Paths.get(recoveryDir));
    }

    @Test
    public void testWalRecoveryFlushesAFullMemtable() throws Exception {
        String recoveryDir = "test_lsm_recovery_full_v3";
        cleanUpDir(Paths.get(recoveryDir));
        Files.createDirectories(Paths.get(recoveryDir));
        Files.write(Paths.get(recoveryDir, "wal.log"), "k0:v\nk1:v\nk2:v\n".getBytes("UTF-8"));
        LsmKeyStore s = new LsmKeyStore(3, recoveryDir);
        assertEquals(1, sstCount(s));
        assertEquals("v", s.get("k0"));
        assertEquals("v", s.get("k2"));
        cleanUpDir(Paths.get(recoveryDir));
    }

    @Test
    public void testWalRecoveryKeepsAPartialMemtableInMemory() throws Exception {
        String recoveryDir = "test_lsm_recovery_partial_v3";
        cleanUpDir(Paths.get(recoveryDir));
        Files.createDirectories(Paths.get(recoveryDir));
        Files.write(Paths.get(recoveryDir, "wal.log"), "k0:v\n".getBytes("UTF-8"));
        LsmKeyStore s = new LsmKeyStore(3, recoveryDir);
        assertEquals(0, sstCount(s));
        assertEquals("v", s.get("k0"));
        cleanUpDir(Paths.get(recoveryDir));
    }

    @Test
    public void testGetFromAMissingSSTableFileReturnsNull() throws IOException {
        store.put("k1", "v1");
        store.put("k2", "v2");
        store.put("k3", "v3");
        Files.delete(Paths.get(TEST_DIR, "sstable_0.txt"));
        assertNull(store.get("k1"));
    }

    @Test
    public void testFlushMemtableWithoutEntriesIsANoop() throws Exception {
        java.lang.reflect.Method flush = LsmKeyStore.class.getDeclaredMethod("flushMemtable");
        flush.setAccessible(true);
        flush.invoke(store);
        assertEquals(0, tableCount());
        assertEquals(Collections.emptyList(), tableFiles());
    }

    @Test
    public void testBloomFalsePositiveInNewerTableDoesNotHideOlderValue() throws Exception {
        // Find a key that collides in the bloom filter of a fixed three-key table.
        String probe = null;
        cleanUpDir(Paths.get(TEST_DIR));
        LsmKeyStore probeStore = new LsmKeyStore(3, TEST_DIR);
        probeStore.put("n1", "x");
        probeStore.put("n2", "x");
        probeStore.put("n3", "x"); // flush: the future newer table's contents
        Object newerTable = latestTable(probeStore);
        for (int i = 0; i < 100000; i++) {
            String candidate = "probe" + i;
            if (mightContain(newerTable, candidate)) {
                probe = candidate;
                break;
            }
        }
        assertNotNull(probe);

        // Rebuild: the older table holds the probe key, the newer table collides on it.
        cleanUpDir(Paths.get(TEST_DIR));
        store = new LsmKeyStore(3, TEST_DIR);
        store.put(probe, "old-value");
        store.put("o1", "x");
        store.put("o2", "x"); // flush: older table containing the probe key
        store.put("n1", "x");
        store.put("n2", "x");
        store.put("n3", "x"); // flush: newer table, same bloom as probed above
        assertEquals("old-value", store.get(probe));
    }

    private Object latestTable(LsmKeyStore s) throws Exception {
        Field field = LsmKeyStore.class.getDeclaredField("ssTables");
        field.setAccessible(true);
        return ((List<?>) field.get(s)).get(0);
    }

    private boolean mightContain(Object table, String key) throws Exception {
        Field bloomField = table.getClass().getDeclaredField("bloomFilter");
        bloomField.setAccessible(true);
        Object bloom = bloomField.get(table);
        java.lang.reflect.Method method = bloom.getClass().getDeclaredMethod("mightContain", String.class);
        method.setAccessible(true);
        return (Boolean) method.invoke(bloom, key);
    }

    private int sstCount(LsmKeyStore s) throws Exception {
        Field field = LsmKeyStore.class.getDeclaredField("ssTables");
        field.setAccessible(true);
        return ((List<?>) field.get(s)).size();
    }
    @Test
    public void testGetCachesSSTableReads() throws Exception {
        fillThreeTables();
        assertEquals("A2", store.get("a"));
        assertEquals(0, store.getCacheHits());
        assertEquals("A2", store.get("a"));
        assertEquals(1, store.getCacheHits());
        assertEquals("3", store.get("c"));
        assertEquals(1, store.getCacheHits());
    }

    @Test
    public void testPutInvalidatesTheCachedKey() throws Exception {
        fillThreeTables();
        assertEquals("A2", store.get("a"));
        store.put("a", "A3");
        store.put("x", "1");
        store.put("y", "2"); // flush carries a=A3 into a new table
        assertEquals("A3", store.get("a"));
        assertEquals(0, store.getCacheHits());
    }

    @Test
    public void testDeleteInvalidatesTheCachedKey() throws Exception {
        fillThreeTables();
        assertEquals("A2", store.get("a"));
        store.delete("a");
        store.put("x", "1");
        store.put("y", "2"); // flush carries the tombstone into a new table
        assertNull(store.get("a"));
        assertNull(store.get("a"));
        assertEquals(1, store.getCacheHits()); // the tombstone is cached as a negative
    }

    @Test
    public void testMemtableWinsOverTheCache() throws Exception {
        fillThreeTables();
        assertEquals("A2", store.get("a")); // now cached
        store.put("a", "newest");
        assertEquals("newest", store.get("a"));
        assertEquals(0, store.getCacheHits()); // served by the memtable, not the cache
    }

    @Test
    public void testCompactClearsTheCache() throws Exception {
        fillThreeTables();
        assertEquals("A2", store.get("a"));
        store.compact();
        assertEquals("A2", store.get("a"));
        assertEquals(0, store.getCacheHits());
    }

    @Test
    public void testDeletedKeysAreCachedAsNegatives() throws Exception {
        fillThreeTables(); // b is deleted in the newest table
        assertNull(store.get("b"));
        assertNull(store.get("b"));
        assertEquals(1, store.getCacheHits());
    }

    @Test
    public void testCacheSurvivesAnUnrelatedWrite() throws Exception {
        fillThreeTables();
        assertEquals("A2", store.get("a"));
        store.put("z", "9");
        assertEquals("A2", store.get("a"));
        assertEquals(1, store.getCacheHits());
    }

    @Test
    public void testEmptyStringValuesAreCached() throws Exception {
        store.put("e", "");
        store.put("f", "1");
        store.put("g", "2");
        assertEquals("", store.get("e"));
        assertEquals("", store.get("e"));
        assertEquals(1, store.getCacheHits());
    }

    @Test
    public void testLruEvictsTheLeastRecentlyUsedKey() throws Exception {
        cleanUpDir(Paths.get(TEST_DIR));
        LsmKeyStore s = new LsmKeyStore(3, TEST_DIR, 2);
        s.put("a", "1");
        s.put("b", "2");
        s.put("c", "3");
        s.put("a", "A2");
        s.put("d", "4");
        s.put("e", "5");
        s.delete("b");
        s.put("f", "6");
        s.put("g", "7");
        s.get("a");
        s.get("c");
        assertEquals(0, s.getCacheHits());
        s.get("a"); // hit; c is now the eldest
        assertEquals(1, s.getCacheHits());
        s.get("d"); // miss; evicts c
        assertEquals(1, s.getCacheHits());
        s.get("c"); // miss again; evicts a
        assertEquals(1, s.getCacheHits());
        s.get("d"); // both survivors are still cached
        s.get("c");
        assertEquals(3, s.getCacheHits());
    }

    @Test
    public void testDefaultCacheCapacityIs100() throws Exception {
        Field field = LsmKeyStore.class.getDeclaredField("cacheCapacity");
        field.setAccessible(true);
        assertEquals(100, field.get(store));
    }

    @Test
    public void testDefaultCapacityHoldsSeveralKeys() throws Exception {
        fillThreeTables(); // store uses the two-arg constructor: default capacity
        store.get("a");
        store.get("c");
        store.get("d");
        store.get("a");
        store.get("c");
        store.get("d");
        assertEquals(3, store.getCacheHits()); // nothing evicted: the default capacity fits all three
    }
}
