import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class AllowlistStrategyTest {

    @Test
    public void testEvaluateReturnsTrueForAllowedUser() {
        List<String> allowed = Arrays.asList("user1", "user2");
        AllowlistStrategy strategy = new AllowlistStrategy(allowed);
        EvaluationContext context = new EvaluationContext("user1");

        Boolean result = strategy.evaluate(context);

        Assertions.assertEquals(Boolean.TRUE, result, "Should return true for allowed user");
    }

    @Test
    public void testEvaluateReturnsFalseForEmptyAllowlist() {
        AllowlistStrategy strategy = new AllowlistStrategy(Collections.emptyList());
        EvaluationContext context = new EvaluationContext("user1");

        Boolean result = strategy.evaluate(context);

        Assertions.assertEquals(Boolean.FALSE, result, "Should return false when allowlist is empty");
    }

    @Test
    public void testConstructorThrowsExceptionForNullCollection() {
        Assertions.assertThrows(NullPointerException.class, () -> {
            new AllowlistStrategy(null);
        }, "Constructor should throw NullPointerException when collection is null");
    }

    @Test
    public void testEvaluateReturnsNullForMissingUserId() {
        AllowlistStrategy strategy = new AllowlistStrategy(Arrays.asList("user1"));
        EvaluationContext context = new EvaluationContext(null);

        Boolean result = strategy.evaluate(context);

        Assertions.assertNull(result, "Should return null when user ID is missing in context");
    }
}
