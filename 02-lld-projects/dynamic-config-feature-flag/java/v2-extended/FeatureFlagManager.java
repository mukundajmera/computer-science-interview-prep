import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Singleton facade for evaluating, updating, and observing feature flags.
 *
 * <p>Reads are lock-free against {@link ConfigurationStore}. Observer lists use
 * {@link CopyOnWriteArrayList} so listeners can safely subscribe or unsubscribe
 * during notification dispatch without {@code ConcurrentModificationException}.
 *
 * <p>Time Complexity: O(1) for Boolean/Allowlist/Percentage evaluations; O(n) for rule trees.
 * Space Complexity: O(f + s) where f is flags and s is observer subscriptions.
 */
public final class FeatureFlagManager {

    private static volatile FeatureFlagManager instance;

    private final ConfigurationStore store;
    private final ConcurrentHashMap<String, CopyOnWriteArrayList<FlagObserver>> observers;

    private FeatureFlagManager(Clock clock) {
        this.store = new ConfigurationStore(clock);
        this.observers = new ConcurrentHashMap<>();
    }

    /**
     * Returns the singleton manager using {@link Clock#systemUTC()} if not yet initialized.
     */
    public static FeatureFlagManager getInstance() {
        return getInstance(Clock.systemUTC());
    }

    /**
     * Returns the singleton manager, initializing it with the provided {@link Clock} on first call.
     *
     * @param clock injectable clock for deterministic timestamps
     * @return the singleton {@link FeatureFlagManager}
     */
    public static FeatureFlagManager getInstance(Clock clock) {
        Objects.requireNonNull(clock, "Clock cannot be null");
        FeatureFlagManager current = instance;
        if (current == null) {
            synchronized (FeatureFlagManager.class) {
                current = instance;
                if (current == null) {
                    current = new FeatureFlagManager(clock);
                    instance = current;
                }
            }
        }
        return current;
    }

    /**
     * Resets the singleton instance so unit tests start with isolated state.
     */
    public static void resetInstance() {
        synchronized (FeatureFlagManager.class) {
            instance = null;
        }
    }

    /**
     * Replaces the clock used to timestamp subsequent flag updates.
     */
    public void setClock(Clock clock) {
        store.setClock(clock);
    }

    /**
     * Evaluates a feature flag for the given context, falling back to {@code defaultValue}
     * if the flag does not exist, required context attributes are missing, or evaluation fails.
     *
     * @param flagKey      unique flag identifier
     * @param context      user/request context; may be {@code null}
     * @param defaultValue fallback value returned when the flag cannot be evaluated
     * @return evaluated boolean flag state or {@code defaultValue}
     */
    public boolean evaluate(String flagKey, EvaluationContext context, boolean defaultValue) {
        if (flagKey == null || flagKey.trim().isEmpty()) {
            return defaultValue;
        }
        FeatureFlag flag = store.getFlag(flagKey);
        if (flag == null) {
            return defaultValue;
        }
        try {
            Boolean result = flag.getStrategy().evaluate(context);
            return result != null ? result.booleanValue() : defaultValue;
        } catch (RuntimeException e) {
            return defaultValue;
        }
    }

    /**
     * Atomically creates or updates a flag and notifies subscribed observers when configuration changes.
     *
     * @param flagKey  unique flag identifier
     * @param strategy new immutable evaluation strategy
     * @return the active {@link FeatureFlag} record after the update
     */
    public FeatureFlag updateFlag(String flagKey, EvaluationStrategy strategy) {
        ConfigurationStore.UpdateResult result = store.putFlag(flagKey, strategy);
        if (result.isChanged()) {
            notifyObservers(flagKey, result.getPreviousFlag(), result.getCurrentFlag());
        }
        return result.getCurrentFlag();
    }

    /**
     * Registers an observer for configuration changes on {@code flagKey}.
     */
    public void subscribe(String flagKey, FlagObserver observer) {
        if (flagKey == null || flagKey.trim().isEmpty()) {
            throw new IllegalArgumentException("Flag key must be non-empty");
        }
        Objects.requireNonNull(observer, "Observer cannot be null");
        observers.computeIfAbsent(flagKey, k -> new CopyOnWriteArrayList<>()).addIfAbsent(observer);
    }

    /**
     * Unregisters an observer from {@code flagKey}.
     */
    public void unsubscribe(String flagKey, FlagObserver observer) {
        if (flagKey == null || observer == null) {
            return;
        }
        List<FlagObserver> list = observers.get(flagKey);
        if (list != null) {
            list.remove(observer);
        }
    }

    /**
     * Returns the stored immutable {@link FeatureFlag} metadata, or {@code null} if absent.
     */
    public FeatureFlag getFlag(String flagKey) {
        return store.getFlag(flagKey);
    }

    private void notifyObservers(String flagKey, FeatureFlag oldFlag, FeatureFlag newFlag) {
        List<FlagObserver> flagObservers = observers.get(flagKey);
        if (flagObservers == null) {
            return;
        }
        for (FlagObserver observer : flagObservers) {
            observer.onUpdate(flagKey, oldFlag, newFlag);
        }
    }
}
