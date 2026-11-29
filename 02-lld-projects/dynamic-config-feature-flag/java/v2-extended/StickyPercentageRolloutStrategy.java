import java.util.Arrays;
import java.util.List;

/**
 * Percentage rollout over the first available sticky identifier (v2, FOLLOW-UPS.md #4).
 *
 * <p>Identifier priority: {@code context.getUserId()}, then the {@code "deviceId"}
 * attribute, then the {@code "sessionId"} attribute; the first non-empty string wins.
 * With no identifier at all, {@link #evaluate} returns {@code null} so the caller falls
 * back to its default. Bucket assignment delegates to v1
 * {@link PercentageRolloutStrategy#computeBucket}, so bucketing stays byte-identical
 * to v1 (and to the Python implementation) for any given identifier string.
 *
 * <p>Time Complexity: O(L) in length of flagKey + identifier (practically O(1)).
 * <br>Space Complexity: O(1).
 */
public final class StickyPercentageRolloutStrategy implements EvaluationStrategy {

    /** Default attribute fallback order after userId. */
    public static final List<String> DEFAULT_IDENTIFIER_ATTRIBUTES =
            List.of("deviceId", "sessionId");

    private final String flagKey;
    private final int rolloutPercentage;
    private final List<String> identifierAttributes;

    public StickyPercentageRolloutStrategy(String flagKey, int rolloutPercentage) {
        this(flagKey, rolloutPercentage, DEFAULT_IDENTIFIER_ATTRIBUTES);
    }

    public StickyPercentageRolloutStrategy(String flagKey, int rolloutPercentage,
                                           List<String> identifierAttributes) {
        if (flagKey == null || flagKey.isBlank()) {
            throw new IllegalArgumentException("flagKey must be non-empty");
        }
        if (rolloutPercentage < 0 || rolloutPercentage > 100) {
            throw new IllegalArgumentException("rolloutPercentage must be between 0 and 100");
        }
        if (identifierAttributes == null || identifierAttributes.isEmpty()) {
            throw new IllegalArgumentException("identifierAttributes must be non-empty");
        }
        for (String attribute : identifierAttributes) {
            if (attribute == null || attribute.isBlank()) {
                throw new IllegalArgumentException("identifier attribute names must be non-empty");
            }
        }
        this.flagKey = flagKey;
        this.rolloutPercentage = rolloutPercentage;
        this.identifierAttributes = List.copyOf(identifierAttributes);
    }

    public String getFlagKey() {
        return flagKey;
    }

    public int getRolloutPercentage() {
        return rolloutPercentage;
    }

    public List<String> getIdentifierAttributes() {
        return identifierAttributes;
    }

    /**
     * The sticky identifier for this context, or {@code null} when anonymous with no
     * device/session id: userId first, then the configured attributes in order.
     */
    public String resolveIdentifier(EvaluationContext context) {
        if (context == null) {
            return null;
        }
        String userId = context.getUserId();
        if (userId != null && !userId.isEmpty()) {
            return userId;
        }
        for (String attribute : identifierAttributes) {
            String value = context.getString(attribute);
            if (value != null && !value.isEmpty()) {
                return value;
            }
        }
        return null;
    }

    @Override
    public Boolean evaluate(EvaluationContext context) {
        // Identifier first: anonymous contexts fall back to the caller's
        // default even at 0% or 100% (same order as Python and v1).
        String identifier = resolveIdentifier(context);
        if (identifier == null) {
            return null;
        }
        return PercentageRolloutStrategy.computeBucket(flagKey, identifier) < rolloutPercentage;
    }

    @Override
    public String getStrategyName() {
        return "STICKY_PERCENTAGE_ROLLOUT";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof StickyPercentageRolloutStrategy)) {
            return false;
        }
        StickyPercentageRolloutStrategy other = (StickyPercentageRolloutStrategy) o;
        return rolloutPercentage == other.rolloutPercentage
                && flagKey.equals(other.flagKey)
                && identifierAttributes.equals(other.identifierAttributes);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(new Object[]{flagKey, rolloutPercentage, identifierAttributes});
    }

    @Override
    public String toString() {
        return "StickyPercentageRolloutStrategy{flagKey='" + flagKey
                + "', rolloutPercentage=" + rolloutPercentage
                + ", identifierAttributes=" + identifierAttributes + "}";
    }
}
