import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Collections;
import java.util.Arrays;

public class LogicalConditionTest {

    @Test
    public void testAndConditionNormalCase() {
        EvaluationContext context = new EvaluationContext("user1");
        Condition c1 = new StringCondition("attr", StringCondition.Operator.EQUALS, "val");
        Condition c2 = new NumericCondition("num", NumericCondition.Operator.GREATER_THAN, 10.0);
        
        LogicalCondition andCondition = LogicalCondition.and(c1, c2);
        
        EvaluationContext metContext = EvaluationContext.builder("user1")
                .attribute("attr", "val")
                .attribute("num", 15.0)
                .build();
        
        Assertions.assertTrue(andCondition.isMet(metContext));
        Assertions.assertFalse(andCondition.isMet(context));
    }

    @Test
    public void testNotConditionEdgeCase() {
        // NOT requires exactly one child
        Condition c1 = new StringCondition("attr", StringCondition.Operator.EQUALS, "val");
        LogicalCondition notCondition = LogicalCondition.not(c1);
        
        EvaluationContext context = EvaluationContext.builder("user1")
                .attribute("attr", "other")
                .build();
        
        // Should be true because "other" != "val"
        Assertions.assertTrue(notCondition.isMet(context));
    }

    @Test
    public void testConstructorRejectsEmptyConditions() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new LogicalCondition(LogicalCondition.LogicalOperator.AND, Collections.emptyList());
        });
    }

    @Test
    public void testNotOperatorRequiresExactlyOneChild() {
        Condition c1 = new StringCondition("a", StringCondition.Operator.EQUALS, "v");
        Condition c2 = new StringCondition("b", StringCondition.Operator.EQUALS, "v");
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new LogicalCondition(LogicalCondition.LogicalOperator.NOT, Arrays.asList(c1, c2));
        });
    }
}
