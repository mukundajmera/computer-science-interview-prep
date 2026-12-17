import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class FallbackChainTest {

    @Test
    public void testNormalFallbackExecution() {
        FallbackChain<String> chain = FallbackChain.<String>builder()
                .then("first", cause -> "fallback-value")
                .build();

        String result = chain.execute(new RuntimeException("original failure"));
        Assertions.assertEquals("fallback-value", result);
        Assertions.assertEquals(1, chain.size());
    }

    @Test
    public void testEmptyChainThrowsExhaustedException() {
        FallbackChain<String> chain = FallbackChain.empty();
        RuntimeException original = new RuntimeException("fail");

        FallbackExhaustedException ex = Assertions.assertThrows(FallbackExhaustedException.class, () -> {
            chain.execute(original);
        });

        Assertions.assertTrue(ex.getAttempted().isEmpty());
        Assertions.assertEquals(original, ex.getCause());
    }

    @Test
    public void testChainSkipsFailingStrategies() {
        FallbackChain<String> chain = FallbackChain.<String>builder()
                .then("bad", cause -> { throw new RuntimeException("bad"); })
                .then("good", cause -> "success")
                .build();

        String result = chain.execute(new RuntimeException("original"));
        
        Assertions.assertEquals("success", result);
        Assertions.assertEquals(2, chain.size());
    }
}
