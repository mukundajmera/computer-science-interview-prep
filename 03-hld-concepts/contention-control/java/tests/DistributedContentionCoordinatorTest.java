import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.function.Supplier;

public class DistributedContentionCoordinatorTest {

    @Test
    public void testExecuteOnceReturnsResultOfAction() {
        DistributedContentionCoordinator coordinator = new DistributedContentionCoordinator();
        DistributedContentionCoordinator.InMemoryIdempotencyStore<String> store = new DistributedContentionCoordinator.InMemoryIdempotencyStore<>();
        String key = "test-key";
        Supplier<String> action = () -> "success";

        String result = coordinator.executeOnce(key, action, store);

        Assertions.assertEquals("success", result);
        Assertions.assertEquals("success", store.get(key));
    }

    @Test
    public void testExecuteOnceHandlesEmptyKeyAndNullAction() {
        DistributedContentionCoordinator coordinator = new DistributedContentionCoordinator();
        DistributedContentionCoordinator.InMemoryIdempotencyStore<String> store = new DistributedContentionCoordinator.InMemoryIdempotencyStore<>();
        
        // Testing empty string as a valid key
        String result = coordinator.executeOnce("", () -> "empty-key-result", store);
        
        Assertions.assertEquals("empty-key-result", result);
        Assertions.assertEquals("empty-key-result", store.get(""));
    }

    @Test
    public void testExecuteOnceThrowsExceptionWhenActionIsNull() {
        DistributedContentionCoordinator coordinator = new DistributedContentionCoordinator();
        DistributedContentionCoordinator.InMemoryIdempotencyStore<String> store = new DistributedContentionCoordinator.InMemoryIdempotencyStore<>();
        
        // The action.get() will throw NullPointerException if action is null
        Assertions.assertThrows(NullPointerException.class, () -> {
            coordinator.executeOnce("key", null, store);
        });
    }
}
