/**
 * Strategy contract for evaluating a feature flag against a caller's {@link EvaluationContext}.
 *
 * <p>Implementations must be immutable and thread-safe so {@link ConfigurationStore} can
 * swap flag configurations atomically without locking readers.
 */
public interface EvaluationStrategy {

    /**
     * Evaluates the flag for the given context.
     *
     * @param context caller attributes; may be {@code null}
     * @return {@code Boolean.TRUE} or {@code Boolean.FALSE} when evaluation succeeds,
     *         or {@code null} when required context is missing so the caller's default applies
     */
    Boolean evaluate(EvaluationContext context);

    /**
     * Returns a short human-readable identifier for this strategy type.
     *
     * @return strategy name
     */
    String getStrategyName();
}
