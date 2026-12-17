import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class RuleBasedStrategyTest {

    @Test
    public void testEvaluateReturnsTrueWhenConditionIsMet() {
        Condition condition = new StringCondition("role", StringCondition.Operator.EQUALS, "admin");
        RuleBasedStrategy strategy = new RuleBasedStrategy(condition);
        EvaluationContext context = EvaluationContext.builder("user1")
                .attribute("role", "admin")
                .build();

        Boolean result = strategy.evaluate(context);
        Assertions.assertEquals(Boolean.TRUE, result);
        Assertions.assertEquals("RULE_BASED", strategy.getStrategyName());
    }

    @Test
    public void testEvaluateReturnsNullForNullContext() {
        Condition condition = new StringCondition("role", StringCondition.Operator.EQUALS, "admin");
        RuleBasedStrategy strategy = new RuleBasedStrategy(condition);

        Boolean result = strategy.evaluate(null);
        Assertions.assertNull(result);
    }

    @Test
    public void testConstructorRejectsNullCondition() {
        Assertions.assertThrows(NullPointerException.class, () -> {
            new RuleBasedStrategy(null);
        });
    }
}
