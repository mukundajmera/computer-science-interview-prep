import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Arrays;
import java.util.Collections;

public class StringConditionTest {

    @Test
    public void testEqualsOperatorMatchesCorrectly() {
        StringCondition condition = new StringCondition("env", StringCondition.Operator.EQUALS, "prod");
        EvaluationContext context = EvaluationContext.builder("user1").attribute("env", "prod").build();
        
        Assertions.assertTrue(condition.isMet(context));
        
        EvaluationContext wrongContext = EvaluationContext.builder("user1").attribute("env", "dev").build();
        Assertions.assertFalse(condition.isMet(wrongContext));
    }

    @Test
    public void testEmptyOrMissingAttributeReturnsFalse() {
        StringCondition condition = new StringCondition("env", StringCondition.Operator.EQUALS, "prod");
        
        // Case: Attribute missing
        EvaluationContext emptyContext = EvaluationContext.builder("user1").build();
        Assertions.assertFalse(condition.isMet(emptyContext));
        
        // Case: Context is null
        Assertions.assertFalse(condition.isMet(null));
    }

    @Test
    public void testInvalidOperatorUsageThrowsException() {
        // The constructor for IN/NOT_IN requires a collection, 
        // using the single string constructor for IN should throw IllegalArgumentException
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new StringCondition("key", StringCondition.Operator.IN, "value");
        });
        
        // The collection constructor for EQUALS should throw IllegalArgumentException
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new StringCondition("key", StringCondition.Operator.EQUALS, Collections.singletonList("value"));
        });
    }
}
