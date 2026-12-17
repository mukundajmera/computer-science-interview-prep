import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PercentageRolloutStrategyTest {

    @Test
    void testEvaluateReturnsBooleanForValidContext() {
        PercentageRolloutStrategy strategy = new PercentageRolloutStrategy("flag", 50);
        EvaluationContext context = new EvaluationContext("user1");
        Boolean result = strategy.evaluate(context);
        Assertions.assertNotNull(result);
    }

    @Test
    void testEvaluateBoundaries() {
        // 0% rollout should always be false
        PercentageRolloutStrategy zeroStrategy = new PercentageRolloutStrategy("flag", 0);
        EvaluationContext context = new EvaluationContext("user1");
        Assertions.assertEquals(false, zeroStrategy.evaluate(context));

        // 100% rollout should always be true
        PercentageRolloutStrategy hundredStrategy = new PercentageRolloutStrategy("flag", 100);
        Assertions.assertEquals(true, hundredStrategy.evaluate(context));

        // Null context should return null
        Assertions.assertNull(zeroStrategy.evaluate(null));
        
        // Context with null userId should return null
        EvaluationContext nullUserContext = new EvaluationContext(null);
        Assertions.assertNull(zeroStrategy.evaluate(nullUserContext));
    }

    @Test
    void testConstructorValidation() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> new PercentageRolloutStrategy("flag", -1));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new PercentageRolloutStrategy("flag", 101));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new PercentageRolloutStrategy("", 50));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new PercentageRolloutStrategy(null, 50));
    }

    @Test
    void testConsistency() {
        PercentageRolloutStrategy strategy = new PercentageRolloutStrategy("flag", 50);
        EvaluationContext context = new EvaluationContext("user1");
        Boolean first = strategy.evaluate(context);
        Boolean second = strategy.evaluate(context);
        Assertions.assertEquals(first, second);
    }
}
