import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.function.Supplier;

public class ContentionPolicyCoordinatorTest {

    @Test
    void testExecuteOptimisticPolicyReturnsCorrectValue() {
        ContentionPolicyCoordinator coordinator = new ContentionPolicyCoordinator();
        String result = coordinator.execute("resource1", () -> "success");
        Assertions.assertEquals("success", result);
    }

    @Test
    void testExecuteSerialQueuePolicyWithEmptyKey() {
        ContentionPolicyCoordinator coordinator = new ContentionPolicyCoordinator();
        coordinator.setPolicy("", ContentionPolicyCoordinator.ContentionPolicy.SERIAL_QUEUE);
        String result = coordinator.execute("", () -> "serial-success");
        Assertions.assertEquals("serial-success", result);
    }

    @Test
    void testExecuteThrowsExceptionWhenActionIsNull() {
        ContentionPolicyCoordinator coordinator = new ContentionPolicyCoordinator();
        Assertions.assertThrows(NullPointerException.class, () -> {
            coordinator.execute("resource1", null);
        });
    }
}
