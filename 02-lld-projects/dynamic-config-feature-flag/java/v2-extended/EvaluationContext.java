import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable data transfer object carrying user and request attributes for flag evaluation.
 *
 * <p>Time Complexity: O(1) for attribute lookups; O(k) to defensively copy k attributes on creation.
 * Space Complexity: O(k) where k is the number of attributes.
 */
public final class EvaluationContext {

    private final String userId;
    private final Map<String, Object> attributes;

    /**
     * Creates an evaluation context with only a user identifier.
     *
     * @param userId the user identifier, may be {@code null} for anonymous requests
     */
    public EvaluationContext(String userId) {
        this(userId, Collections.emptyMap());
    }

    /**
     * Creates an evaluation context with a user identifier and arbitrary attributes.
     *
     * @param userId     the user identifier, may be {@code null}
     * @param attributes key-value attributes used by rule conditions
     */
    public EvaluationContext(String userId, Map<String, Object> attributes) {
        this.userId = userId;
        Map<String, Object> copy = new HashMap<>();
        if (attributes != null) {
            copy.putAll(attributes);
        }
        if (userId != null && !copy.containsKey("userId")) {
            copy.put("userId", userId);
        }
        this.attributes = Collections.unmodifiableMap(copy);
    }

    public String getUserId() {
        return userId;
    }

    public Object getAttribute(String key) {
        return key == null ? null : attributes.get(key);
    }

    public String getString(String key) {
        Object value = getAttribute(key);
        return value instanceof String ? (String) value : null;
    }

    public Double getNumber(String key) {
        Object value = getAttribute(key);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        return null;
    }

    public Boolean getBoolean(String key) {
        Object value = getAttribute(key);
        return value instanceof Boolean ? (Boolean) value : null;
    }

    public boolean hasAttribute(String key) {
        return key != null && attributes.containsKey(key);
    }

    public Map<String, Object> getAttributes() {
        return attributes;
    }

    public static Builder builder(String userId) {
        return new Builder(userId);
    }

    /**
     * Fluent builder for constructing immutable {@link EvaluationContext} instances.
     */
    public static final class Builder {
        private final String userId;
        private final Map<String, Object> attributes = new HashMap<>();

        private Builder(String userId) {
            this.userId = userId;
        }

        public Builder attribute(String key, Object value) {
            Objects.requireNonNull(key, "Attribute key cannot be null");
            attributes.put(key, value);
            return this;
        }

        public EvaluationContext build() {
            return new EvaluationContext(userId, attributes);
        }
    }
}
