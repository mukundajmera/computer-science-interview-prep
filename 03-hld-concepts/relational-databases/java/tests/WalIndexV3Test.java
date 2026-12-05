package tests;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import v3_optimized.WalIndex;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class WalIndexV3Test {

    private WalIndex filled() {
        WalIndex idx = new WalIndex();
        for (int k : new int[]{5, 1, 3}) {
            idx.put(k, "v" + k);
        }
        return idx;
    }

    private List<String> dump(WalIndex idx, int from, int to) {
        List<String> out = new ArrayList<>();
        for (Map.Entry<Integer, String> e : idx.rangeScan(from, to)) {
            out.add(e.getKey() + "=" + e.getValue());
        }
        return out;
    }

    private WalIndex recoverFrom(WalIndex idx) {
        WalIndex.CrashState c = idx.crashState();
        return WalIndex.recover(c.snapshot, c.snapshotLsn, c.log);
    }

    @Test
    public void testPutLogsAndNumbersLsnFromOne() {
        WalIndex idx = new WalIndex();
        assertEquals(1L, idx.put(7, "a"));
        assertEquals(2L, idx.put(8, "b"));
        assertEquals(2, idx.logCopy().size());
        WalIndex.Record r = WalIndex.decodeRecord(idx.logCopy().get(0));
        assertEquals(1L, r.lsn);
        assertEquals("P", r.op);
        assertEquals(7, r.key);
        assertEquals("a", r.value);
        assertEquals(2L, idx.lastLsn());
    }

    @Test
    public void testGetAndRangeScanSortedAndInclusive() {
        WalIndex idx = filled();
        assertEquals("v3", idx.get(3));
        assertNull(idx.get(4));
        assertEquals(Arrays.asList("1=v1", "3=v3", "5=v5"), dump(idx, 1, 5));
        assertEquals(Arrays.asList("3=v3"), dump(idx, 2, 4));
        assertTrue(idx.rangeScan(5, 1).isEmpty());
        assertEquals(3, idx.size());
    }

    @Test
    public void testUpdateInPlaceKeepsOneKey() {
        WalIndex idx = filled();
        idx.put(3, "new");
        assertEquals("new", idx.get(3));
        assertEquals(3, idx.size());
    }

    @Test
    public void testDeleteReturnsExactBoolAndLogsOnlyRealDeletes() {
        WalIndex idx = filled();
        assertFalse(idx.delete(9));
        assertEquals(3, idx.logCopy().size());
        assertTrue(idx.delete(3));
        assertEquals(4, idx.logCopy().size());
        WalIndex.Record r = WalIndex.decodeRecord(idx.logCopy().get(3));
        assertEquals(4L, r.lsn);
        assertEquals("D", r.op);
        assertEquals(3, r.key);
        assertNull(idx.get(3));
        assertEquals(Arrays.asList("1=v1", "5=v5"), dump(idx, 0, 9));
    }

    @Test
    public void testRecoverFromLogOnlyMatchesLiveState() {
        WalIndex idx = filled();
        idx.delete(1);
        idx.put(5, "five");
        WalIndex back = recoverFrom(idx);
        assertEquals(dump(idx, 0, 99), dump(back, 0, 99));
        assertEquals(5L, back.lastLsn());
        assertEquals(6L, back.put(2, "x"));
    }

    @Test
    public void testCheckpointTruncatesLogAndRecoveryUsesSnapshotPlusTail() {
        WalIndex idx = filled();
        assertEquals(3L, idx.checkpoint());
        assertTrue(idx.logCopy().isEmpty());
        assertEquals(3, idx.snapshotCopy().size());
        idx.put(9, "nine");
        idx.delete(1);
        WalIndex.CrashState c = idx.crashState();
        assertEquals(3L, c.snapshotLsn);
        assertEquals(2, c.log.size());
        WalIndex back = recoverFrom(idx);
        assertEquals(Arrays.asList("3=v3", "5=v5", "9=nine"), dump(back, 0, 99));
        assertEquals(5L, back.lastLsn());
    }

    @Test
    public void testRecoveryStopsAtTornRecord() {
        WalIndex idx = filled();
        WalIndex.CrashState c = idx.crashState();
        String bad = c.log.get(1);
        c.log.set(1, bad.substring(0, bad.length() - 1) + (bad.endsWith("0") ? "1" : "0"));
        WalIndex back = WalIndex.recover(c.snapshot, c.snapshotLsn, c.log);
        assertEquals(Arrays.asList("5=v5"), dump(back, 0, 99));
        assertEquals(1L, back.lastLsn());
        assertEquals(1, back.logCopy().size());
    }

    @Test
    public void testRecoveryStopsAtLsnGap() {
        WalIndex idx = filled();
        WalIndex.CrashState c = idx.crashState();
        List<String> gapped = Arrays.asList(c.log.get(0), c.log.get(2));
        WalIndex back = WalIndex.recover(c.snapshot, c.snapshotLsn, gapped);
        assertEquals(Arrays.asList("5=v5"), dump(back, 0, 99));
        assertEquals(1L, back.lastLsn());
    }

    @Test
    public void testRecoverySkipsRecordsAlreadyInSnapshot() {
        WalIndex idx = filled();
        idx.checkpoint();
        idx.put(7, "seven");
        WalIndex.CrashState c = idx.crashState();
        List<String> stale = new ArrayList<>();
        stale.add(WalIndex.encodeRecord(1, "D", 1, ""));
        stale.addAll(c.log);
        WalIndex back = WalIndex.recover(c.snapshot, c.snapshotLsn, stale);
        assertEquals("v1", back.get(1));
        assertEquals("seven", back.get(7));
        assertEquals(4L, back.lastLsn());
    }

    @Test
    public void testReplayIsIdempotent() {
        WalIndex idx = filled();
        idx.delete(3);
        WalIndex.CrashState c = idx.crashState();
        List<String> twice = new ArrayList<>(c.log);
        twice.addAll(c.log);
        WalIndex once = WalIndex.recover(c.snapshot, c.snapshotLsn, c.log);
        WalIndex dbl = WalIndex.recover(c.snapshot, c.snapshotLsn, twice);
        assertEquals(dump(once, 0, 99), dump(dbl, 0, 99));
        assertEquals(once.lastLsn(), dbl.lastLsn());
    }

    private String withCrc(String body) {
        return body + "|" + crcOf(body);
    }

    private String crcOf(String body) {
        java.util.zip.CRC32 c = new java.util.zip.CRC32();
        c.update(body.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return String.format("%08x", c.getValue());
    }

    @Test
    public void testDecodeRejectsDamagedRecords() {
        String good = WalIndex.encodeRecord(1, "P", 4, "h|i\n");
        WalIndex.Record r = WalIndex.decodeRecord(good);
        assertEquals("h|i\n", r.value);
        assertEquals(4, r.key);
        assertNull(WalIndex.decodeRecord(""));
        assertNull(WalIndex.decodeRecord("garbage"));
        assertNull(WalIndex.decodeRecord(withCrc("1|X|4|00")));
        assertNull(WalIndex.decodeRecord(withCrc("1|P|4")));
        assertNull(WalIndex.decodeRecord(withCrc("x|P|4|00")));
        assertNull(WalIndex.decodeRecord(withCrc("1|P|4|zz")));
        assertNull(WalIndex.decodeRecord(withCrc("1|P|4|0")));
        assertNotNull(WalIndex.decodeRecord(withCrc("1|D|4|")));
    }

    @Test
    public void testUnicodeValueRoundTripsThroughLog() {
        WalIndex idx = new WalIndex();
        idx.put(1, "caf\u00e9");
        assertEquals("caf\u00e9", recoverFrom(idx).get(1));
    }

    @Test
    public void testCrashStateIsACopy() {
        WalIndex idx = filled();
        WalIndex.CrashState c = idx.crashState();
        c.log.clear();
        c.snapshot.put(99, "x");
        assertEquals(3, idx.logCopy().size());
        assertTrue(idx.snapshotCopy().isEmpty());
    }

    @Test
    public void testRecordFormatIsPinnedWithExactCrc() {
        assertEquals("1|P|7|61|dff4f38f", WalIndex.encodeRecord(1, "P", 7, "a"));
        assertEquals("a", WalIndex.decodeRecord("1|P|7|61|dff4f38f").value);
        assertNull(WalIndex.decodeRecord("1|P|7|61|dff4f38e"));
    }

    @Test
    public void testSinglePointRangeScanReturnsTheKey() {
        assertEquals(Arrays.asList("3=v3"), dump(filled(), 3, 3));
    }

    @Test
    public void testRecoveredIndexKeepsSnapshotStateForTheNextCrash() {
        WalIndex idx = filled();
        idx.checkpoint();
        idx.put(9, "nine");
        WalIndex.CrashState c = idx.crashState();
        WalIndex back = WalIndex.recover(c.snapshot, c.snapshotLsn, c.log);
        assertEquals(c.snapshot, back.snapshotCopy());
        WalIndex.CrashState again = back.crashState();
        assertEquals(3L, again.snapshotLsn);
        assertEquals(c.log, again.log);
    }

    @Test
    public void testRecordAtExactlyTheSnapshotLsnIsSkippedNotReplayed() {
        WalIndex idx = filled();
        idx.checkpoint();
        idx.put(7, "seven");
        WalIndex.CrashState c = idx.crashState();
        List<String> log = new ArrayList<>();
        log.add(WalIndex.encodeRecord(3, "D", 3, ""));
        log.addAll(c.log);
        WalIndex back = WalIndex.recover(c.snapshot, c.snapshotLsn, log);
        assertEquals("v3", back.get(3));
        assertEquals("seven", back.get(7));
        assertEquals(4L, back.lastLsn());
    }

    private String rec(long lsn, int key, String value) {
        return WalIndex.encodeRecord(lsn, "P", key, value);
    }

    @Test
    public void testDuplicateOrRegressingLsnStopsRecovery() {
        List<String> log = Arrays.asList(rec(1, 1, "a"), rec(2, 2, "b"), rec(2, 2, "DUP"), rec(3, 3, "c"));
        WalIndex back = WalIndex.recover(new TreeMap<Integer, String>(), 0, log);
        assertEquals(Arrays.asList("1=a", "2=b"), dump(back, 0, 99));
        assertEquals(2L, back.lastLsn());
        assertEquals(2, back.logCopy().size());
    }

    @Test
    public void testOutOfOrderLsnStopsRecoveryAtTheFirstGap() {
        List<String> log = Arrays.asList(rec(1, 1, "a"), rec(3, 3, "c"), rec(2, 2, "b"));
        WalIndex back = WalIndex.recover(new TreeMap<Integer, String>(), 0, log);
        assertEquals(Arrays.asList("1=a"), dump(back, 0, 99));
        assertEquals(1L, back.lastLsn());
    }

    @Test
    public void testValidRecordAfterATornOneIsNotReplayed() {
        String good2 = rec(2, 2, "b");
        String torn = good2.substring(0, good2.length() - 1) + "x";
        List<String> log = Arrays.asList(rec(1, 1, "a"), torn, good2);
        WalIndex back = WalIndex.recover(new TreeMap<Integer, String>(), 0, log);
        assertEquals(Arrays.asList("1=a"), dump(back, 0, 99));
        assertEquals(1L, back.lastLsn());
    }

    @Test
    public void testCrcIsZeroPaddedToEightHexDigits() {
        assertEquals("1|P|17|61|0f1d31b8", rec(1, 17, "a"));
        assertEquals("a", WalIndex.decodeRecord("1|P|17|61|0f1d31b8").value);
        assertNull(WalIndex.decodeRecord("1|P|17|61|f1d31b8"));
    }

    @Test
    public void testValueHexIsLowercaseAndCoversLongValues() {
        assertEquals("c2ab", rec(1, 1, "\u00ab").split("\\|")[3]);
        WalIndex idx = new WalIndex();
        idx.put(1, "abcdefghij");
        assertEquals("abcdefghij", recoverFrom(idx).get(1));
    }

    @Test
    public void testCheckpointSnapshotDoesNotAliasLiveData() {
        WalIndex idx = filled();
        idx.checkpoint();
        idx.put(9, "n");
        assertFalse(idx.snapshotCopy().containsKey(9));
        idx.delete(1);
        assertEquals("v1", idx.snapshotCopy().get(1));
    }

    @Test
    public void testRecoverDoesNotAliasTheCallersSnapshot() {
        TreeMap<Integer, String> snap = new TreeMap<>();
        snap.put(1, "a");
        WalIndex back = WalIndex.recover(snap, 5, new ArrayList<String>());
        snap.put(2, "b");
        snap.put(1, "changed");
        assertEquals("a", back.snapshotCopy().get(1));
        assertEquals(1, back.snapshotCopy().size());
        back.put(9, "z");
        assertEquals(2, snap.size());
        assertEquals("changed", snap.get(1));
    }

    @Test
    public void testLogCopyAndSnapshotCopyAreDefensiveCopies() {
        WalIndex idx = filled();
        idx.checkpoint();
        idx.put(9, "n");
        List<String> log = idx.logCopy();
        log.clear();
        TreeMap<Integer, String> snap = idx.snapshotCopy();
        snap.clear();
        assertEquals(1, idx.logCopy().size());
        assertEquals(3, idx.snapshotCopy().size());
    }

    @Test
    public void testDeleteRecordCarriesAnEmptyValue() {
        WalIndex idx = filled();
        idx.delete(3);
        List<String> log = idx.logCopy();
        assertEquals("", WalIndex.decodeRecord(log.get(log.size() - 1)).value);
    }

    @Test
    public void testReplayingADeleteForAnUnknownKeyIsHarmless() {
        List<String> log = Arrays.asList(WalIndex.encodeRecord(1, "D", 42, ""));
        WalIndex back = WalIndex.recover(new TreeMap<Integer, String>(), 0, log);
        assertEquals(1L, back.lastLsn());
        assertEquals(0, back.size());
    }
}
