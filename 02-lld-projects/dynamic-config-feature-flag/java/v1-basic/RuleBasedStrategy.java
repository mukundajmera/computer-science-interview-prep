import java.util.Objects;

/**
 * Strategy that delegates evaluation to a {@link RuleEngine} using a composite {@link Condition}.
 *
 * <p>Time Complexity: O(n) where n is the number of condition nodes (short-circuited).
 * Space Complexity: O(d) where d is the nesting depth of conditions.
 */
public final class RuleBasedStrategy implements EvaluationStrategy {

    private final Condition condition;
    private final RuleEngine ruleEngine;

    public RuleBasedStrategy(Condition condition) {
        this(condition, new RuleEngine());
    }

    public RuleBasedStrategy(Condition condition, RuleEngine ruleEngine) {
        this.condition = Objects.requireNonNull(condition, "Condition cannot be null");
        this.ruleEngine = Objects.requireNonNull(ruleEngine, "RuleEngine cannot be null");
    }

    public Condition getCondition() {
        return condition;
    }

    @Override
    public Boolean evaluate(EvaluationContext context) {
        if (context == null) {
            return null;
        }
        return Boolean.valueOf(ruleEngine.evaluate(condition, context));
    }

    @Override
    public String getStrategyName() {
        return "RULE_BASED";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof RuleBasedStrategy)) {
            return false;
        }
        RuleBasedStrategy that = (RuleBasedStrategy) o;
        return Objects.equals(condition, that.condition);
    }

    @Override
    public int hashCode() {
        return Objects.hash(condition);
    }

    @Override
    public String toString() {
        return "RuleBasedStrategy{condition=" + condition + "}";
    }
}
