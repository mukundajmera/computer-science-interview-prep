import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RiderAssignmentServiceTest {

    @Test
    public void testAssignBatchesCreatesValidBatchForFreeRider() {
        InMemoryQuickCommerce.Orders orders = new InMemoryQuickCommerce.Orders();
        RiderAssignmentService service = new RiderAssignmentService(orders);
        
        String centerId = "center-1";
        String orderId = orders.create("user-1", centerId, new ArrayList<>(), "key-1", Instant.now());
        service.addRider("rider-1", centerId, 2);
        
        List<RiderAssignmentService.Batch> batches = service.assignBatches(centerId);
        
        Assertions.assertEquals(1, batches.size());
        Assertions.assertEquals(centerId, batches.get(0).centerId);
        Assertions.assertEquals(orderId, batches.get(0).orderIds.get(0));
        Assertions.assertTrue(service.getRider("rider-1").get().isBusy());
    }

    @Test
    public void testAssignBatchesWithNoPendingOrdersReturnsEmptyList() {
        InMemoryQuickCommerce.Orders orders = new InMemoryQuickCommerce.Orders();
        RiderAssignmentService service = new RiderAssignmentService(orders);
        
        service.addRider("rider-1", "center-1", 5);
        List<RiderAssignmentService.Batch> batches = service.assignBatches("center-1");
        
        Assertions.assertEquals(0, batches.size());
    }

    @Test
    public void testCompleteBatchWithInvalidIdReturnsFalse() {
        InMemoryQuickCommerce.Orders orders = new InMemoryQuickCommerce.Orders();
        RiderAssignmentService service = new RiderAssignmentService(orders);
        
        boolean result = service.completeBatch("non-existent-id");
        
        Assertions.assertFalse(result);
    }

    @Test
    public void testRiderCapacityThrowsExceptionForInvalidInput() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new RiderAssignmentService.Rider("r1", "c1", 0);
        });
    }
}
