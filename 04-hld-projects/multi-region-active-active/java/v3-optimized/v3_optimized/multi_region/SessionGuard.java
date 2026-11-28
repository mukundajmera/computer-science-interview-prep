package v3_optimized.multi_region;

import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import v2_extended.multi_region.HybridLogicalClock;
import v2_extended.multi_region.Record;

/**
 * v3 optimization 3: read-your-writes for a traveling session
 * (FOLLOW-UPS.md #1).
 *
 * A user who writes in the US and hops to the EU mid-session must not
 * lose their own writes to replication lag. The guard tracks the keys
 * the session has written (plus a monotonic watermark of its latest
 * write); when the session attaches in a new region, attach() catches
 * that region up by read-repairing the source's CURRENT record for
 * every written key - the same records async replication would
 * eventually deliver, pulled synchronously at the moment consistency is
 * required.
 *
 * Read-your-writes means seeing the session's write OR a newer value
 * for the same key: the store keeps only the LWW winner per key, so
 * when another writer overwrites the session's key after the session's
 * last write, attach() delivers that newer record rather than nothing.
 * Filtering by the watermark instead would strand the key entirely,
 * since the newer record sits above the watermark. The repair never
 * invents data and never rolls anything back: only records the source
 * actually holds for the session's own keys are applied, through the
 * normal replication merge, so quarantine and LWW rules still hold.
 */
public class SessionGuard {

    private final Map<String, HybridLogicalClock> watermarks = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> writtenKeys = new ConcurrentHashMap<>();

    /** Record one of the session's writes (watermark stays monotonic). */
    public void noteWrite(String sessionId, String key, HybridLogicalClock clock) {
        synchronized (watermarks) {
            HybridLogicalClock current = watermarks.get(sessionId);
            if (current == null || clock.compareTo(current) > 0) {
                watermarks.put(sessionId, clock.cloneClock());
            }
        }
        writtenKeys.computeIfAbsent(sessionId, k -> ConcurrentHashMap.newKeySet()).add(key);
    }

    public HybridLogicalClock watermark(String sessionId) {
        HybridLogicalClock current = watermarks.get(sessionId);
        return current == null ? null : current.cloneClock();
    }

    /**
     * Catch targetDb up on every key the session has written. Applies
     * the source's current record for each written key, whatever its
     * HLC: read-your-writes is satisfied by the session's own write or
     * any newer value for the same key, and the source store only ever
     * holds the LWW winner for a key. Returns the number of records
     * applied. A session with no recorded writes needs no catch-up.
     */
    public int attach(String sessionId, RegionDatabaseV3 sourceDb, RegionDatabaseV3 targetDb) {
        Set<String> keys = writtenKeys.get(sessionId);
        if (keys == null) {
            return 0;
        }
        int applied = 0;
        for (String key : new ArrayList<>(keys)) {
            Record record = sourceDb.read(key);
            if (record == null) {
                continue;
            }
            Record before = targetDb.read(key);
            targetDb.applyReplication(record);
            if (targetDb.read(key) != before) {
                applied++;
            }
        }
        return applied;
    }
}
