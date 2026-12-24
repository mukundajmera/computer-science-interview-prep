import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Map;
import java.util.HashMap;

public class RegionalOrderOrchestratorTest {

    private static class MockRouter implements RegionalOrderOrchestrator.RegionRouter {
        private final String region;
        public MockRouter(String region) { this.region = region; }
        public String readRegion(double lat, double lng) { return region; }
        public String writeRegion(double lat, double lng) { return region; }
    }

    private static class MockEngine implements RegionalOrderOrchestrator.ReservationEngine {
        private final boolean result;
        public boolean released = false;
        public MockEngine(boolean result) { this.result = result; }
        public boolean reserve(String r, String o) { return result; }
        public void release(String r, String o) { released = true; }
    }

    private static class MockBus implements RegionalOrderOrchestrator.EventBus {
        public boolean published = false;
        public void publish(String t, Map<String, String> p) { published = true; }
    }

    @Test
    void testCreateRegionalOrderSuccess() {
        MockRouter router = new MockRouter("US-West");
        MockEngine engine = new MockEngine(true);
        MockBus bus = new MockBus();
        RegionalOrderOrchestrator orchestrator = new RegionalOrderOrchestrator(router, engine, bus);
        
        String orderId = orchestrator.createRegionalOrder("user1", 1.0, 1.0, "req1");
        
        Assertions.assertEquals("req1", orderId);
    }

    @Test
    void testCreateRegionalOrderUnknownRegionThrowsException() {
        MockRouter router = new MockRouter("unknown");
        MockEngine engine = new MockEngine(true);
        MockBus bus = new MockBus();
        RegionalOrderOrchestrator orchestrator = new RegionalOrderOrchestrator(router, engine, bus);
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            orchestrator.createRegionalOrder("user1", 1.0, 1.0, "req1");
        });
    }

    @Test
    void testReconcileFailedOrder() {
        MockRouter router = new MockRouter("US-West");
        MockEngine engine = new MockEngine(true);
        MockBus bus = new MockBus();
        RegionalOrderOrchestrator orchestrator = new RegionalOrderOrchestrator(router, engine, bus);
        
        String orderId = orchestrator.createRegionalOrder("user1", 1.0, 1.0, "req1");
        orchestrator.reconcileFailedOrder(orderId, "reason");
        
        Assertions.assertEquals(true, engine.released);
        Assertions.assertEquals(true, bus.published);
    }
}
