import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Objects;

/**
 * Deterministic percentage rollout strategy backed by SHA-256 hashing.
 *
 * <p>Bucket assignment is computed identically across languages as:
 * {@code bucket = uint32_big_endian(SHA-256(flagKey + ":" + userId)[0..3]) % 100}.
 * A user is enabled when {@code bucket < rolloutPercentage}.
 *
 * <p>Time Complexity: O(L) where L is the combined length of flagKey and userId (practically O(1)).
 * Space Complexity: O(1).
 */
public final class PercentageRolloutStrategy implements EvaluationStrategy {

    private final String flagKey;
    private final int rolloutPercentage;

    /**
     * Creates a percentage rollout strategy.
     *
     * @param flagKey           flag identifier salted into the hash so rollouts are independent across flags
     * @param rolloutPercentage integer percentage in {@code [0, 100]}
     * @throws IllegalArgumentException if flagKey is null/blank or percentage is outside {@code [0, 100]}
     */
    public PercentageRolloutStrategy(String flagKey, int rolloutPercentage) {
        if (flagKey == null || flagKey.trim().isEmpty()) {
            throw new IllegalArgumentException("Flag key must be non-empty");
        }
        if (rolloutPercentage < 0 || rolloutPercentage > 100) {
            throw new IllegalArgumentException("Rollout percentage must be between 0 and 100");
        }
        this.flagKey = flagKey;
        this.rolloutPercentage = rolloutPercentage;
    }

    public String getFlagKey() {
        return flagKey;
    }

    public int getRolloutPercentage() {
        return rolloutPercentage;
    }

    /**
     * Computes a deterministic bucket in {@code [0, 99]} from SHA-256 of {@code flagKey + ":" + userId}.
     *
     * @param flagKey the feature flag key
     * @param userId  the user identifier
     * @return deterministic bucket in {@code [0, 99]}
     */
    public static int computeBucket(String flagKey, String userId) {
        Objects.requireNonNull(flagKey, "Flag key cannot be null");
        Objects.requireNonNull(userId, "User ID cannot be null");
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((flagKey + ":" + userId).getBytes(StandardCharsets.UTF_8));
            long unsignedInt = ((hash[0] & 0xFFL) << 24)
                    | ((hash[1] & 0xFFL) << 16)
                    | ((hash[2] & 0xFFL) << 8)
                    | (hash[3] & 0xFFL);
            return (int) (unsignedInt % 100L);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }

    @Override
    public Boolean evaluate(EvaluationContext context) {
        if (context == null || context.getUserId() == null) {
            return null;
        }
        return Boolean.valueOf(computeBucket(flagKey, context.getUserId()) < rolloutPercentage);
    }

    @Override
    public String getStrategyName() {
        return "PERCENTAGE_ROLLOUT";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PercentageRolloutStrategy)) {
            return false;
        }
        PercentageRolloutStrategy that = (PercentageRolloutStrategy) o;
        return rolloutPercentage == that.rolloutPercentage
                && Objects.equals(flagKey, that.flagKey);
    }

    @Override
    public int hashCode() {
        return Objects.hash(flagKey, rolloutPercentage);
    }

    @Override
    public String toString() {
        return "PercentageRolloutStrategy{flagKey='" + flagKey + "', rolloutPercentage=" + rolloutPercentage + "}";
    }
}
