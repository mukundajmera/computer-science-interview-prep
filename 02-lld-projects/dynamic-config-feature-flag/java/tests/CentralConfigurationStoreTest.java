import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.List;

public class CentralConfigurationStoreTest {

    @Test
    public void testPublishAndRetrieveChanges() {
        CentralConfigurationStore store = new CentralConfigurationStore();
        EvaluationStrategy strategy = new PercentageRolloutStrategy("test-flag", 50);
        
        store.publish("test-flag", strategy);
        
        Assertions.assertEquals(1, store.currentSequence());
        List<CentralConfigurationStore.FlagChange> changes = store.changesSince(0);
        Assertions.assertEquals(1, changes.size());
        Assertions.assertEquals("test-flag", changes.get(0).getFlagKey());
    }

    @Test
    public void testRemoveNonExistentFlagReturnsFalse() {
        CentralConfigurationStore store = new CentralConfigurationStore();
        
        boolean removed = store.remove("non-existent");
        
        Assertions.assertFalse(removed);
        Assertions.assertEquals(0, store.currentSequence());
    }

    @Test
    public void testPublishInvalidKeyThrowsException() {
        CentralConfigurationStore store = new CentralConfigurationStore();
        EvaluationStrategy strategy = new PercentageRolloutStrategy("valid-key", 50);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            store.publish("   ", strategy);
        });
    }
}
