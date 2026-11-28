import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Targeting strategy that enables a feature only for an explicit set of user IDs.
 *
 * <p>Uses an unmodifiable {@link HashSet} for O(1) average lookup and safe lock-free reads.
 * Time Complexity: O(1) average per evaluation.
 * Space Complexity: O(u) where u is the number of allowlisted users.
 */
public final class AllowlistStrategy implements EvaluationStrategy {

    private final Set<String> allowedUserIds;

    public AllowlistStrategy(Collection<String> allowedUserIds) {
        Objects.requireNonNull(allowedUserIds, "Allowed user IDs collection cannot be null");
        this.allowedUserIds = Collections.unmodifiableSet(new HashSet<>(allowedUserIds));
    }

    public Set<String> getAllowedUserIds() {
        return allowedUserIds;
    }

    @Override
    public Boolean evaluate(EvaluationContext context) {
        if (context == null || context.getUserId() == null) {
            return null;
        }
        return Boolean.valueOf(allowedUserIds.contains(context.getUserId()));
    }

    @Override
    public String getStrategyName() {
        return "ALLOWLIST";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof AllowlistStrategy)) {
            return false;
        }
        AllowlistStrategy that = (AllowlistStrategy) o;
        return Objects.equals(allowedUserIds, that.allowedUserIds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(allowedUserIds);
    }

    @Override
    public String toString() {
        return "AllowlistStrategy{size=" + allowedUserIds.size() + "}";
    }
}
