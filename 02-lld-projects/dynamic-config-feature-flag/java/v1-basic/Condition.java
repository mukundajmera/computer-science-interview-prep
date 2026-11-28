/**
 * Composite condition node evaluated against an {@link EvaluationContext}.
 */
public interface Condition {

    /**
     * Evaluates whether this condition is satisfied by the provided context.
     *
     * @param context user and request attributes
     * @return {@code true} if the condition holds, {@code false} otherwise
     */
    boolean isMet(EvaluationContext context);
}
