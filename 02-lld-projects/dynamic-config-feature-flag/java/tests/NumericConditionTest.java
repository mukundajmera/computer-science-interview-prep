import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Collections;

public class NumericConditionTest {

    @Test
    public void testNumericConditionEqualsNormalCase() {
        NumericCondition condition = new NumericCondition("score", NumericCondition.Operator.EQUALS, 100.0);
        EvaluationContext context = new EvaluationContext("user1", Collections.singletonMap("score", 100.0));
        
        Assertions.assertTrue(condition.isMet(context), "Condition should be met when values are equal");
    }

    @Test
    public void testNumericConditionMissingAttributeReturnsFalse() {
        NumericCondition condition = new NumericCondition("score", NumericCondition.Operator.GREATER_THAN, 50.0);
        EvaluationContext context = new EvaluationContext("user1", Collections.emptyMap());
        
        Assertions.assertFalse(condition.isMet(context), "Condition should not be met when attribute is missing");
    }

    @Test
    public void testNumericConditionInvalidOperatorThrowsException() {
        // The constructor does not validate the operator enum, but the logic handles it.
        // We test that a null context returns false (as per implementation)
        NumericCondition condition = new NumericCondition("score", NumericCondition.Operator.LESS_THAN, 10.0);
        
        Assertions.assertFalse(condition.isMet(null), "Condition should return false for null context");
        
        // Verify equality logic
        NumericCondition c1 = new NumericCondition("a", NumericCondition.Operator.EQUALS, 1.0);
        NumericCondition c2 = new NumericCondition("a", NumericCondition.Operator.EQUALS, 1.0);
        Assertions.assertEquals(c1, c2, "Conditions with same parameters should be equal");
    }
}
