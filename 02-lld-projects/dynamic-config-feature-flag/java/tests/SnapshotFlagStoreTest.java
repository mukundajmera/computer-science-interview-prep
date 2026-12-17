import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class SnapshotFlagStoreTest {

    @Test
    public void testSetAndRetrieveFlag() {
        SnapshotFlagStore store = new SnapshotFlagStore();
        EvaluationStrategy strategy = new EvaluationStrategy() {
            public Boolean evaluate(EvaluationContext context) { return Boolean.TRUE; }
            public String getStrategyName() { return "test"; }
        };

        store.setFlag("feature.enabled", strategy);
        
        SnapshotFlagStore.FlagSet snapshot = store.snapshot();
        Assertions.assertEquals(1, snapshot.size());
        Assertions.assertNotNull(snapshot.getFlag("feature.enabled"));
        Assertions.assertEquals(1, store.currentVersion());
    }

    @Test
    public void testRemoveNonExistentFlagReturnsFalse() {
        SnapshotFlagStore store = new SnapshotFlagStore();
        boolean removed = store.removeFlag("non.existent");
        
        Assertions.assertFalse(removed);
        Assertions.assertEquals(0, store.currentVersion());
    }

    @Test
    public void testPollThrowsExceptionForUnregisteredWatcher() {
        SnapshotFlagStore store = new SnapshotFlagStore();
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            store.poll("unknown-watcher");
        });
    }
}
