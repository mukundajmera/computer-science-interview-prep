import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class FeatureFlagTest {

    private static class MockStrategy implements EvaluationStrategy {
        private final String name;
        public MockStrategy(String name) { this.name = name; }
        public Boolean evaluate(EvaluationContext context) { return Boolean.TRUE; }
        public String getStrategyName() { return name; }
    }

    @Test
    public void testFeatureFlagCreationAndAccessors() {
        EvaluationStrategy strategy = new MockStrategy("test-strategy");
        FeatureFlag flag = new FeatureFlag("my-flag", strategy, 1L, 1000L);

        Assertions.assertEquals("my-flag", flag.getKey());
        Assertions.assertEquals(strategy, flag.getStrategy());
        Assertions.assertEquals(1L, flag.getVersion());
        Assertions.assertEquals(1000L, flag.getUpdatedAtMillis());
    }

    @Test
    public void testFeatureFlagRejectsEmptyKey() {
        EvaluationStrategy strategy = new MockStrategy("test-strategy");
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new FeatureFlag("", strategy, 1L, 1000L);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new FeatureFlag("   ", strategy, 1L, 1000L);
        });
    }

    @Test
    public void testHasSameConfigurationEquality() {
        EvaluationStrategy s1 = new MockStrategy("s1");
        EvaluationStrategy s2 = new MockStrategy("s1");
        
        FeatureFlag flag1 = new FeatureFlag("key", s1, 1L, 1000L);
        FeatureFlag flag2 = new FeatureFlag("key", s1, 2L, 2000L);
        FeatureFlag flag3 = new FeatureFlag("other", s1, 1L, 1000L);

        Assertions.assertTrue(flag1.hasSameConfiguration(flag2), "Flags with same key and strategy should be equal");
        Assertions.assertFalse(flag1.hasSameConfiguration(flag3), "Flags with different keys should not be equal");
        Assertions.assertFalse(flag1.hasSameConfiguration(null), "Null check should return false");
    }
}
