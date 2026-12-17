import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.Map;

public class StickyPercentageRolloutStrategyTest {

    @Test
    public void testEvaluateWithUserIdStickyIdentifier() {
        // 100% rollout should always be true for any valid user
        StickyPercentageRolloutStrategy strategy = new StickyPercentageRolloutStrategy("testFlag", 100);
        EvaluationContext context = new EvaluationContext("user123");
        
        Assertions.assertEquals(Boolean.TRUE, strategy.evaluate(context));
        Assertions.assertEquals("testFlag", strategy.getFlagKey());
    }

    @Test
    public void testEvaluateWithEmptyContextReturnsNull() {
        StickyPercentageRolloutStrategy strategy = new StickyPercentageRolloutStrategy("testFlag", 50);
        
        // Anonymous context with no attributes should return null (fallback)
        Assertions.assertNull(strategy.evaluate(new EvaluationContext(null)));
        Assertions.assertNull(strategy.evaluate(null));
    }

    @Test
    public void testConstructorRejectsInvalidInputs() {
        // Check that invalid percentage throws exception
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new StickyPercentageRolloutStrategy("flag", 101);
        });

        // Check that empty identifier attributes list throws exception
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new StickyPercentageRolloutStrategy("flag", 50, List.of());
        });

        // Check that blank flag key throws exception
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new StickyPercentageRolloutStrategy("  ", 50);
        });
    }
}
