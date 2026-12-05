package v3_optimized;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.CRC32;

/**
 * Index with a write-ahead log (WAL), v3: durability and crash recovery.
 *
 * Every put/delete first appends one record "lsn|op|key|hex(value)|crc" to the
 * log, then changes the in-memory index. checkpoint() snapshots the state and
 * truncates the log. recover() rebuilds an index from a snapshot plus a log and
 * stops at the first torn (bad checksum) or out-of-sequence record. The "disk"
 * is a list of strings so tests are deterministic. Keys are ints, values strings.
 */
public class WalIndex {
    public static final String PUT = "P";
    public static final String DELETE = "D";

    /** A decoded log record. */
    public static class Record {
        public final long lsn;
        public final String op;
        public final int key;
        public final String value;

        Record(long lsn, String op, int key, String value) {
            this.lsn = lsn;
            this.op = op;
            this.key = key;
            this.value = value;
        }
    }

    /** What survives a crash: snapshot, its LSN and the log. */
    public static class CrashState {
        public final TreeMap<Integer, String> snapshot;
        public final long snapshotLsn;
        public final List<String> log;

        CrashState(TreeMap<Integer, String> snapshot, long snapshotLsn, List<String> log) {
            this.snapshot = snapshot;
            this.snapshotLsn = snapshotLsn;
            this.log = log;
        }
    }

    private TreeMap<Integer, String> data = new TreeMap<>();
    private List<String> log = new ArrayList<>();
    private TreeMap<Integer, String> snapshot = new TreeMap<>();
    private long snapshotLsn = 0;
    private long lastLsn = 0;

    static String crc(String body) {
        CRC32 crc = new CRC32();
        crc.update(body.getBytes(StandardCharsets.UTF_8));
        return String.format("%08x", crc.getValue());
    }

    static String hex(String value) {
        StringBuilder sb = new StringBuilder();
        for (byte b : value.getBytes(StandardCharsets.UTF_8)) {
            sb.append(String.format("%02x", b & 0xff));
        }
        return sb.toString();
    }

    static String unhex(String text) {
        if (text.length() % 2 != 0) {
            throw new NumberFormatException("odd hex");
        }
        byte[] out = new byte[text.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(text.substring(2 * i, 2 * i + 2), 16);
        }
        return new String(out, StandardCharsets.UTF_8);
    }

    public static String encodeRecord(long lsn, String op, int key, String value) {
        String body = lsn + "|" + op + "|" + key + "|" + hex(value);
        return body + "|" + crc(body);
    }

    /** Returns the record, or null when it is damaged. */
    public static Record decodeRecord(String line) {
        int cut = line.lastIndexOf('|');
        if (cut < 0 || !line.substring(cut + 1).equals(crc(line.substring(0, cut)))) {
            return null;
        }
        String[] parts = line.substring(0, cut).split("\\|", -1);
        if (parts.length != 4 || !(parts[1].equals(PUT) || parts[1].equals(DELETE))) {
            return null;
        }
        try {
            return new Record(Long.parseLong(parts[0]), parts[1], Integer.parseInt(parts[2]), unhex(parts[3]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ---- reads ----

    public String get(int key) {
        return data.get(key);
    }

    public List<Map.Entry<Integer, String>> rangeScan(int startKey, int endKey) {
        List<Map.Entry<Integer, String>> out = new ArrayList<>();
        if (startKey > endKey) {
            return out;
        }
        for (Map.Entry<Integer, String> e : data.subMap(startKey, true, endKey, true).entrySet()) {
            out.add(new java.util.AbstractMap.SimpleEntry<>(e.getKey(), e.getValue()));
        }
        return out;
    }

    public int size() {
        return data.size();
    }

    public long lastLsn() {
        return lastLsn;
    }

    public List<String> logCopy() {
        return new ArrayList<>(log);
    }

    public TreeMap<Integer, String> snapshotCopy() {
        return new TreeMap<>(snapshot);
    }

    // ---- writes: log first, then apply ----

    public long put(int key, String value) {
        return write(PUT, key, value);
    }

    public boolean delete(int key) {
        if (!data.containsKey(key)) {
            return false;
        }
        write(DELETE, key, "");
        return true;
    }

    private long write(String op, int key, String value) {
        long lsn = lastLsn + 1;
        log.add(encodeRecord(lsn, op, key, value));
        lastLsn = lsn;
        apply(op, key, value);
        return lsn;
    }

    private void apply(String op, int key, String value) {
        if (op.equals(PUT)) {
            data.put(key, value);
        } else {
            data.remove(key);
        }
    }

    // ---- checkpoint and recovery ----

    public long checkpoint() {
        snapshot = new TreeMap<>(data);
        snapshotLsn = lastLsn;
        log = new ArrayList<>();
        return snapshotLsn;
    }

    public CrashState crashState() {
        return new CrashState(new TreeMap<>(snapshot), snapshotLsn, new ArrayList<>(log));
    }

    public static WalIndex recover(TreeMap<Integer, String> snap, long snapLsn, List<String> logLines) {
        WalIndex index = new WalIndex();
        index.data = new TreeMap<>(snap);
        index.snapshot = new TreeMap<>(snap);
        index.snapshotLsn = snapLsn;
        index.lastLsn = snapLsn;
        for (String line : logLines) {
            Record r = decodeRecord(line);
            if (r == null) {
                break;
            }
            if (r.lsn <= snapLsn) {
                continue; // already inside the snapshot
            }
            if (r.lsn != index.lastLsn + 1) {
                break; // gap: later records cannot be trusted
            }
            index.apply(r.op, r.key, r.value);
            index.lastLsn = r.lsn;
            index.log.add(line);
        }
        return index;
    }
}
