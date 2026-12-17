import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class ConfigurationStoreTest {

    @Test
    public void testPutAndGetFlagSuccess() {
        ConfigurationStore store = new ConfigurationStore();
        String key = "test-flag";
        EvaluationStrategy strategy = new PercentageRolloutStrategy(key, 50);
        
        ConfigurationStore.UpdateResult result = store.putFlag(key, strategy);
        
        Assertions.assertTrue(result.isChanged());
        Assertions.assertNotNull(result.getCurrentFlag());
        Assertions.assertEquals(key, store.getFlag(key).getKey());
        Assertions.assertEquals(1, store.size());
    }

    @Test
    public void testPutFlagWithEmptyKeyThrowsException() {
        ConfigurationStore store = new ConfigurationStore();
        EvaluationStrategy strategy = new PercentageRolloutStrategy("valid-key", 50);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            store.putFlag("  ", strategy);
        });
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            store.putFlag(null, strategy);
        });
    }

    @Test
    public void testRemoveFlagReturnsCorrectState() {
        ConfigurationStore store = new ConfigurationStore();
        String key = "remove-me";
        EvaluationStrategy strategy = new PercentageRolloutStrategy(key, 10);
        
        store.putFlag(key, strategy);
        Assertions.assertEquals(1, store.size());
        
        FeatureFlag removed = store.removeFlag(key);
        Assertions.assertNotNull(removed);
        Assertions.assertEquals(key, removed.getKey());
        Assertions.assertEquals(0, store.size());
        Assertions.assertNull(store.getFlag(key));
    }
}
