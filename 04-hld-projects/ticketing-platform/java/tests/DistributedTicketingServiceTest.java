import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.Map;
import java.util.Collections;

public class DistributedTicketingServiceTest {

    private static class MockRouter implements DistributedTicketingService.RegionRouter {
        public String routeReadRegion(String userRegion, String eventId) { return "us-east-1"; }
        public String routeWriteRegion(String eventId) {
            if (eventId == null) throw new IllegalArgumentException("Invalid ID");
            return "us-west-2";
        }
    }

    private static class MockOrchestrator implements DistributedTicketingService.BookingOrchestrator {
        public String createBooking(String region, String eventId, String holdId, String paymentToken, String idempotencyKey) {
            return "booking-123";
        }
        public void reconcile(String bookingId) {}
    }

    private static class MockRepo implements DistributedTicketingService.GlobalEventRepository {
        public List<Map<String, String>> search(String region, String city, int page, int pageSize) {
            return Collections.emptyList();
        }
    }

    @Test
    public void testSearchEventsGlobalReturnsEmptyListForValidInput() {
        DistributedTicketingService service = new DistributedTicketingService(
            new MockRouter(), new MockOrchestrator(), new MockRepo());
        
        List<Map<String, String>> results = service.searchEventsGlobal("us-east-1", "New York", 1, 10);
        
        Assertions.assertNotNull(results);
        Assertions.assertEquals(0, results.size());
    }

    @Test
    public void testGetRegionPlanReturnsCorrectPrimaryRegion() {
        DistributedTicketingService service = new DistributedTicketingService(
            new MockRouter(), new MockOrchestrator(), new MockRepo());
        
        DistributedTicketingService.RegionPlan plan = service.getRegionPlan("event-001");
        
        Assertions.assertEquals("event-001", plan.getEventId());
        Assertions.assertEquals("us-west-2", plan.getPrimaryRegion());
        Assertions.assertEquals(3, plan.getReadRegions().size());
    }

    @Test
    public void testCreateBookingGlobalThrowsExceptionOnNullEventId() {
        DistributedTicketingService service = new DistributedTicketingService(
            new MockRouter(), new MockOrchestrator(), new MockRepo());
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            service.createBookingGlobal(null, "hold-1", "pay-1", "key-1");
        });
    }
}
