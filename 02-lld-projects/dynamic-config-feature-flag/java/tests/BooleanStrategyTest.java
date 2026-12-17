import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class BooleanStrategyTest {

    @Test
    public void testEvaluateReturnsEnabledStatus() {
        BooleanStrategy enabledStrategy = new BooleanStrategy(true);
        BooleanStrategy disabledStrategy = new BooleanStrategy(false);

        EvaluationContext context = new EvaluationContext("user1");

        Assertions.assertEquals(Boolean.TRUE, enabledStrategy.evaluate(context), "Should return true when enabled");
        Assertions.assertEquals(Boolean.FALSE, disabledStrategy.evaluate(context), "Should return false when disabled");
    }

    @Test
    public void testEvaluateWithNullContextReturnsValue() {
        BooleanStrategy strategy = new BooleanStrategy(true);
        
        // The BooleanStrategy implementation ignores the context entirely
        Assertions.assertEquals(Boolean.TRUE, strategy.evaluate(null), "Should return true even with null context");
    }

    @Test
    public void testStrategyProperties() {
        BooleanStrategy strategy = new BooleanStrategy(true);
        
        Assertions.assertEquals("BOOLEAN", strategy.getStrategyName(), "Strategy name should be BOOLEAN");
        Assertions.assertTrue(strategy.isEnabled(), "isEnabled should return true for initialized true");
        
        BooleanStrategy other = new BooleanStrategy(true);
        Assertions.assertEquals(strategy, other, "Strategies with same enabled state should be equal");
    }
}
