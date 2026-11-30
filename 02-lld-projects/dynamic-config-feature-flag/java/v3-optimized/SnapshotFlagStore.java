import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * v3-optimized flag store: lock-free snapshot reads over copy-on-write
 * flag sets, with a versioned watch list.
 *
 * Reads take no lock: a reader grabs the current immutable FlagSet with
 * one atomic reference load and evaluates against it, so a writer can
 * never block or tear a read. Writes are copy-on-write under a single
 * writer lock: copy the map, apply the change, publish a new FlagSet
 * with the next version, and append a versioned change record. Watchers
 * hold a watermark and poll the change log, so a slow watcher never
 * stalls writers and a reconnected watcher catches up from its version.
 */
public final class SnapshotFlagStore {

    /** One recorded change; the version identifies the FlagSet it produced. */
    public static final class FlagChange {
        private final long version;
        private final String flagKey;
        private final FeatureFlag flag;
        private final boolean removed;

        private FlagChange(long version, String flagKey, FeatureFlag flag, boolean removed) {
            this.version = version;
            this.flagKey = flagKey;
            this.flag = flag;
            this.removed = removed;
        }

        public long getVersion() { return version; }
        public String getFlagKey() { return flagKey; }
        public FeatureFlag getFlag() { return flag; }
        public boolean isRemoved() { return removed; }
    }

    /** An immutable, point-in-time view of the whole flag set. */
    public static final class FlagSet {
        private final long version;
        private final Map<String, FeatureFlag> flags;

        private FlagSet(long version, Map<String, FeatureFlag> flags) {
            this.version = version;
            this.flags = Collections.unmodifiableMap(new HashMap<>(flags));
        }

        public long getVersion() { return version; }

        /** Lock-free read path: the map is immutable and fully published. */
        public FeatureFlag getFlag(String flagKey) {
            return flags.get(flagKey);
        }

        public boolean evaluate(String flagKey, EvaluationContext context, boolean defaultValue) {
            FeatureFlag flag = flags.get(flagKey);
            if (flag == null) {
                return defaultValue;
            }
            return flag.getStrategy().evaluate(context);
        }

        /** Throws UnsupportedOperationException if mutated: snapshots are immutable. */
        public Map<String, FeatureFlag> asMap() {
            return flags;
        }

        public int size() { return flags.size(); }
    }

    private final AtomicReference<FlagSet> current = new AtomicReference<>(new FlagSet(0, new HashMap<>()));
    private final Object writerLock = new Object();
    private final List<FlagChange> changeLog = new ArrayList<>();
    private final Map<String, Long> watchers = new HashMap<>();
    private long clockMillis;

    /** Lock-free read: one atomic load, no lock, no copy. */
    public FlagSet snapshot() {
        return current.get();
    }

    public FeatureFlag setFlag(String flagKey, EvaluationStrategy strategy) {
        Objects.requireNonNull(flagKey, "flagKey");
        Objects.requireNonNull(strategy, "strategy");
        synchronized (writerLock) {
            long version = current.get().getVersion() + 1;
            FeatureFlag flag = new FeatureFlag(flagKey, strategy, version, ++clockMillis);
            Map<String, FeatureFlag> next = new HashMap<>(current.get().flags);
            next.put(flagKey, flag);
            current.set(new FlagSet(version, next));
            changeLog.add(new FlagChange(version, flagKey, flag, false));
            return flag;
        }
    }

    public boolean removeFlag(String flagKey) {
        synchronized (writerLock) {
            if (!current.get().flags.containsKey(flagKey)) {
                return false;
            }
            long version = current.get().getVersion() + 1;
            Map<String, FeatureFlag> next = new HashMap<>(current.get().flags);
            FeatureFlag removed = next.remove(flagKey);
            current.set(new FlagSet(version, next));
            changeLog.add(new FlagChange(version, flagKey, removed, true));
            return true;
        }
    }

    /** Register a watcher at the current version (or a chosen watermark). */
    public void registerWatch(String watcherId, long afterVersion) {
        synchronized (writerLock) {
            watchers.put(watcherId, afterVersion);
        }
    }

    /**
     * Versioned watch list: every change with version above the watcher's
     * watermark, in order; the watermark advances to the newest version
     * seen. A watcher that lags misses nothing.
     */
    public List<FlagChange> poll(String watcherId) {
        synchronized (writerLock) {
            Long watermark = watchers.get(watcherId);
            if (watermark == null) {
                throw new IllegalStateException("unknown watcher: " + watcherId);
            }
            List<FlagChange> out = new ArrayList<>();
            long newest = watermark;
            for (FlagChange change : changeLog) {
                if (change.getVersion() > watermark) {
                    out.add(change);
                    newest = Math.max(newest, change.getVersion());
                }
            }
            watchers.put(watcherId, newest);
            return out;
        }
    }

    public long currentVersion() {
        return current.get().getVersion();
    }
}
