import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

/**
 * Authoritative flag store with a gapless global change sequence (v2, FOLLOW-UPS.md #1).
 *
 * <p>Keeps one authoritative copy of every flag (via a v1 {@link ConfigurationStore})
 * plus a global monotonically increasing change sequence; every publish or removal
 * appends a change record (removals are tombstones). {@link SyncedFeatureFlagManager}
 * instances pull {@link #changesSince(long)} in sequence order and converge.
 *
 * <p>Cross-language: identical change-sequence, tombstone and watermark semantics as
 * the Python v2-extended CentralConfigurationStore.
 */
public final class CentralConfigurationStore {

    /** One entry of the central change log; {@link #getFlag()} is null for a removal. */
    public static final class FlagChange {
        private final long sequence;
        private final String flagKey;
        private final FeatureFlag flag;
        private final boolean removed;

        private FlagChange(long sequence, String flagKey, FeatureFlag flag, boolean removed) {
            this.sequence = sequence;
            this.flagKey = flagKey;
            this.flag = flag;
            this.removed = removed;
        }

        public long getSequence() { return sequence; }
        public String getFlagKey() { return flagKey; }
        public FeatureFlag getFlag() { return flag; }
        public boolean isRemoved() { return removed; }
    }

    private final ConfigurationStore store;
    private final Object lock = new Object();
    private long sequence = 0;
    private final List<FlagChange> changes = new ArrayList<>();

    public CentralConfigurationStore() {
        this(Clock.systemUTC());
    }

    public CentralConfigurationStore(Clock clock) {
        this.store = new ConfigurationStore(clock);
    }

    /**
     * Creates or replaces a flag and appends a change record. The store
     * mutation and the sequence/log append run inside ONE critical
     * section (round-1 review fix): the change log can never disagree
     * with the store's final state, so synced replicas converge. A
     * publish that changes nothing appends no record.
     */
    public FeatureFlag publish(String flagKey, EvaluationStrategy strategy) {
        synchronized (lock) {
            ConfigurationStore.UpdateResult outcome = store.putFlag(flagKey, strategy);
            if (outcome.isChanged()) {
                sequence++;
                changes.add(new FlagChange(sequence, flagKey, outcome.getCurrentFlag(), false));
            }
            return outcome.getCurrentFlag();
        }
    }

    /**
     * Removes a flag and appends a tombstone; false when the flag was
     * absent. Mutation and tombstone append share one critical section.
     */
    public boolean remove(String flagKey) {
        synchronized (lock) {
            FeatureFlag removed = store.removeFlag(flagKey);
            if (removed == null) {
                return false;
            }
            sequence++;
            changes.add(new FlagChange(sequence, flagKey, null, true));
            return true;
        }
    }

    /** The authoritative flag record, or null. */
    public FeatureFlag getFlag(String flagKey) {
        return store.getFlag(flagKey);
    }

    /** The latest change sequence (0 when nothing was published). */
    public long currentSequence() {
        synchronized (lock) {
            return sequence;
        }
    }

    /** All changes with sequence &gt; watermark, in sequence order. */
    public List<FlagChange> changesSince(long watermark) {
        List<FlagChange> result = new ArrayList<>();
        synchronized (lock) {
            for (FlagChange change : changes) {
                if (change.getSequence() > watermark) {
                    result.add(change);
                }
            }
        }
        return result;
    }
}
