import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

public class SyncedFeatureFlagManagerTest {

    private static class MockStrategy implements EvaluationStrategy {
        private final boolean value;
        public MockStrategy(boolean value) { this.value = value; }
        public Boolean evaluate(EvaluationContext context) { return value; }
        public String getStrategyName() { return "MOCK"; }
    }

    @Test
    public void testPublishAndSyncUpdatesLocalState() {
        CentralConfigurationStore central = new CentralConfigurationStore();
        SyncedFeatureFlagManager manager = new SyncedFeatureFlagManager(central);

        manager.publish("feature.test", new MockStrategy(true));
        
        FeatureFlag flag = manager.getFlag("feature.test");
        Assertions.assertNotNull(flag);
        Assertions.assertEquals("feature.test", flag.getKey());
        Assertions.assertEquals(1L, manager.getWatermark());
    }

    @Test
    public void testEvaluateWithMissingFlagReturnsDefault() {
        CentralConfigurationStore central = new CentralConfigurationStore();
        SyncedFeatureFlagManager manager = new SyncedFeatureFlagManager(central);

        boolean result = manager.evaluate("non.existent", null, true);
        
        Assertions.assertEquals(true, result);
        Assertions.assertEquals(0L, manager.getWatermark());
    }

    @Test
    public void testSubscribeThrowsExceptionOnInvalidKey() {
        CentralConfigurationStore central = new CentralConfigurationStore();
        SyncedFeatureFlagManager manager = new SyncedFeatureFlagManager(central);

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            manager.subscribe("", (key, oldFlag, newFlag) -> {});
        });
    }
}
