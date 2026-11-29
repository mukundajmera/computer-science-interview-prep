import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Local, syncable view over a {@link CentralConfigurationStore} (v2, FOLLOW-UPS.md #1).
 *
 * <p>Maintains a LOCAL copy (its own v1 {@link ConfigurationStore} and observer map)
 * and pulls central changes after its watermark in sequence order, so many processes
 * converge on the central state and removals propagate: a tombstone removes the flag
 * locally and notifies observers with {@code newFlag == null}. Evaluation mirrors the
 * v1 manager's semantics exactly (missing/blank flag or strategy fallback -> default).
 *
 * <p>Cross-language: identical behavior as the Python v2-extended
 * SyncedFeatureFlagManager.
 */
public final class SyncedFeatureFlagManager {

    private final CentralConfigurationStore central;
    private final ConfigurationStore store;
    private final Map<String, List<FlagObserver>> observers = new HashMap<>();
    private final Object observerLock = new Object();
    private long watermark = 0;

    public SyncedFeatureFlagManager(CentralConfigurationStore central) {
        this(central, Clock.systemUTC());
    }

    public SyncedFeatureFlagManager(CentralConfigurationStore central, Clock clock) {
        this.central = Objects.requireNonNull(central, "central cannot be null");
        this.store = new ConfigurationStore(clock);
    }

    /** Publishes to the central store and immediately syncs locally. */
    public FeatureFlag publish(String flagKey, EvaluationStrategy strategy) {
        FeatureFlag flag = central.publish(flagKey, strategy);
        sync();
        return flag;
    }

    /** Removes from the central store and immediately syncs locally. */
    public boolean remove(String flagKey) {
        boolean removed = central.remove(flagKey);
        if (removed) {
            sync();
        }
        return removed;
    }

    /**
     * Applies central changes after the watermark; returns how many.
     * Serialized: concurrent sync() calls cannot interleave watermark
     * advancement with observer notification.
     */
    public synchronized int sync() {
        List<CentralConfigurationStore.FlagChange> pending = central.changesSince(watermark);
        int applied = 0;
        for (CentralConfigurationStore.FlagChange change : pending) {
            if (change.isRemoved()) {
                FeatureFlag oldFlag = store.removeFlag(change.getFlagKey());
                if (oldFlag != null) {
                    notifyObservers(change.getFlagKey(), oldFlag, null);
                }
            } else {
                ConfigurationStore.UpdateResult outcome =
                        store.putFlag(change.getFlagKey(), change.getFlag().getStrategy());
                if (outcome.isChanged()) {
                    notifyObservers(change.getFlagKey(),
                            outcome.getPreviousFlag(), outcome.getCurrentFlag());
                }
            }
            watermark = change.getSequence();
            applied++;
        }
        return applied;
    }

    /** Evaluates against the LOCAL copy (same semantics as the v1 manager). */
    public boolean evaluate(String flagKey, EvaluationContext context, boolean defaultValue) {
        if (flagKey == null || flagKey.isBlank()) {
            return defaultValue;
        }
        FeatureFlag flag = store.getFlag(flagKey);
        if (flag == null) {
            return defaultValue;
        }
        try {
            Boolean result = flag.getStrategy().evaluate(context);
            return result == null ? defaultValue : result;
        } catch (RuntimeException e) {
            return defaultValue;
        }
    }

    /** Registers a local observer for flagKey. */
    public void subscribe(String flagKey, FlagObserver observer) {
        if (flagKey == null || flagKey.isBlank()) {
            throw new IllegalArgumentException("flagKey must be non-empty");
        }
        Objects.requireNonNull(observer, "observer cannot be null");
        synchronized (observerLock) {
            List<FlagObserver> listeners = observers.computeIfAbsent(flagKey, k -> new ArrayList<>());
            if (!listeners.contains(observer)) {
                listeners.add(observer);
            }
        }
    }

    /** Unregisters a local observer from flagKey. */
    public void unsubscribe(String flagKey, FlagObserver observer) {
        if (flagKey == null || observer == null) {
            return;
        }
        synchronized (observerLock) {
            List<FlagObserver> listeners = observers.get(flagKey);
            if (listeners != null) {
                listeners.remove(observer);
            }
        }
    }

    /** The flag in the LOCAL copy, or null. */
    public FeatureFlag getFlag(String flagKey) {
        return store.getFlag(flagKey);
    }

    /** The central change sequence this manager has applied up to. */
    public synchronized long getWatermark() {
        return watermark;
    }

    private void notifyObservers(String flagKey, FeatureFlag oldFlag, FeatureFlag newFlag) {
        List<FlagObserver> snapshot;
        synchronized (observerLock) {
            snapshot = new ArrayList<>(observers.getOrDefault(flagKey, List.of()));
        }
        for (FlagObserver observer : snapshot) {
            observer.onUpdate(flagKey, oldFlag, newFlag);
        }
    }
}
