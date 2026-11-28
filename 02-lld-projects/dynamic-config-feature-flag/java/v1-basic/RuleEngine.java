/**
 * Stateless rule engine that evaluates composite {@link Condition} trees against an {@link EvaluationContext}.
 *
 * <p>Time Complexity: O(n) in the number of condition nodes in the tree (with short-circuiting).
 * Space Complexity: O(d) where d is the nesting depth of logical conditions.
 */
public final class RuleEngine {

    /**
     * Evaluates a root condition against the provided context.
     *
     * @param rootCondition root of the condition tree
     * @param context       caller evaluation context
     * @return {@code true} if the condition is met, {@code false} if not met or if inputs are null
     */
    public boolean evaluate(Condition rootCondition, EvaluationContext context) {
        if (rootCondition == null || context == null) {
            return false;
        }
        return rootCondition.isMet(context);
    }
}
