/**
 * Observer notified whenever a subscribed feature flag's configuration changes.
 */
@FunctionalInterface
public interface FlagObserver {

    /**
     * Invoked after a flag is created or updated with a differing strategy.
     *
     * @param flagKey the updated flag's key
     * @param oldFlag previous flag state, or {@code null} when newly created
     * @param newFlag newly active immutable flag state
     */
    void onUpdate(String flagKey, FeatureFlag oldFlag, FeatureFlag newFlag);
}
