import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashMap;
import java.util.Map;

public class EvaluationContextTest {

    @Test
    public void testBuilderAndGetters() {
        EvaluationContext context = EvaluationContext.builder("user123")
                .attribute("premium", true)
                .attribute("score", 95.5)
                .attribute("region", "US")
                .build();

        Assertions.assertEquals("user123", context.getUserId());
        Assertions.assertEquals(true, context.getBoolean("premium"));
        Assertions.assertEquals(95.5, context.getNumber("score"));
        Assertions.assertEquals("US", context.getString("region"));
        Assertions.assertTrue(context.hasAttribute("premium"));
    }

    @Test
    public void testEmptyContextAndNullHandling() {
        EvaluationContext context = new EvaluationContext(null);

        Assertions.assertNull(context.getUserId());
        Assertions.assertNull(context.getAttribute("nonexistent"));
        Assertions.assertFalse(context.hasAttribute("any"));
        Assertions.assertEquals(0, context.getAttributes().size());
    }

    @Test
    public void testBuilderAttributeKeyNullRejection() {
        EvaluationContext.Builder builder = EvaluationContext.builder("user1");
        
        Assertions.assertThrows(NullPointerException.class, () -> {
            builder.attribute(null, "value");
        });
    }
}
