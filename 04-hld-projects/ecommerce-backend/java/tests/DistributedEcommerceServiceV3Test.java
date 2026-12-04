import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DistributedEcommerceServiceV3Test {

    // OrderItem has no public constructor or setters; fields are set reflectively.
    private static OrderItem item(String productId, int quantity) {
        try {
            OrderItem item = new OrderItem();
            Field pid = OrderItem.class.getDeclaredField("productId");
            pid.setAccessible(true);
            pid.set(item, productId);
            Field qty = OrderItem.class.getDeclaredField("quantity");
            qty.setAccessible(true);
            qty.set(item, quantity);
            return item;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    // RegionalInventory has no public stock-loading API; records are seeded
    // reflectively into its private inventory map.
    private static void seed(RegionalInventory inventory, String productId, int available) {
        try {
            Field f = RegionalInventory.class.getDeclaredField("inventory");
            f.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<String, InventoryRecord> records = (Map<String, InventoryRecord>) f.get(inventory);
            records.put(productId, new InventoryRecord(productId, available));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static class NoopReplicationService implements InventoryReplicationService {
        public void scheduleTransfer(String productId, String toRegion, int quantity) {}
    }

    // 1. InventoryRecord moves stock between available and reserved: a successful
    //    reserve lowers available, an over-reserve fails and changes nothing, and a
    //    release restores availability.
    @Test
    public void inventoryRecordReserveReleaseCycle() {
        InventoryRecord record = new InventoryRecord("p1", 10);

        assertTrue(record.tryReserve(4));
        assertEquals(6, record.getAvailable());

        assertFalse(record.tryReserve(7));
        assertEquals(6, record.getAvailable());

        record.release(4);
        assertEquals(10, record.getAvailable());
    }

    // 2. Boundary: reserving exactly the available quantity succeeds and leaves zero;
    //    a further single unit then fails.
    @Test
    public void inventoryRecordExactFitReserveLeavesZero() {
        InventoryRecord record = new InventoryRecord("p1", 5);

        assertTrue(record.tryReserve(5));
        assertEquals(0, record.getAvailable());
        assertFalse(record.tryReserve(1));
    }

    // 3. Failure case: reserving a product the region does not stock throws
    //    InsufficientInventoryException naming that product.
    @Test
    public void regionalReserveOfUnknownProductThrows() {
        RegionalInventory region = new RegionalInventory("us");

        InsufficientInventoryException e = assertThrows(InsufficientInventoryException.class,
            () -> region.reserve("r1", Arrays.asList(item("ghost", 1))));
        assertTrue(e.getMessage().contains("ghost"));
    }

    // 4. Global stock is the sum across regions; an unknown region reports zero.
    @Test
    public void coordinatorSumsStockAcrossRegions() {
        Map<String, RegionalInventory> regions = new HashMap<>();
        RegionalInventory us = new RegionalInventory("us");
        RegionalInventory eu = new RegionalInventory("eu");
        seed(us, "p1", 7);
        seed(eu, "p1", 3);
        regions.put("us", us);
        regions.put("eu", eu);

        GlobalInventoryCoordinator coordinator =
            new GlobalInventoryCoordinator(regions, new NoopReplicationService());

        assertEquals(10, coordinator.getGlobalStock("p1"));
        assertEquals(7, coordinator.getRegionalStock("p1", "us"));
        assertEquals(0, coordinator.getRegionalStock("p1", "ap"));
    }

    // 5. reserveGlobal picks the preferred region when it can fulfill; when no
    //    region can fulfill, split fulfillment is unimplemented and it throws
    //    InsufficientGlobalInventoryException (pinned current behavior).
    @Test
    public void reserveGlobalPrefersPreferredRegionAndThrowsWhenNothingFits() {
        Map<String, RegionalInventory> regions = new HashMap<>();
        RegionalInventory us = new RegionalInventory("us");
        RegionalInventory eu = new RegionalInventory("eu");
        seed(us, "p1", 5);
        seed(eu, "p1", 5);
        regions.put("us", us);
        regions.put("eu", eu);
        GlobalInventoryCoordinator coordinator =
            new GlobalInventoryCoordinator(regions, new NoopReplicationService());

        List<OrderItem> items = Arrays.asList(item("p1", 2));
        InventoryReservation reservation = coordinator.reserveGlobal("r1", items, "us");
        assertTrue(reservation != null);
        assertEquals(3, us.getAvailableQuantity("p1"));
        assertEquals(5, eu.getAvailableQuantity("p1"));

        List<OrderItem> tooMuch = Arrays.asList(item("p1", 100));
        assertThrows(InsufficientGlobalInventoryException.class,
            () -> coordinator.reserveGlobal("r2", tooMuch, "us"));
    }

    // 6. Circuit breaker stays closed below the failure threshold, opens at the
    //    threshold, and a success closes it again.
    @Test
    public void circuitBreakerOpensAtThresholdAndClosesOnSuccess() {
        CircuitBreaker breaker = new CircuitBreaker(2, 60000);

        breaker.recordFailure("us");
        assertFalse(breaker.isOpen("us"));

        breaker.recordFailure("us");
        assertTrue(breaker.isOpen("us"));

        breaker.recordSuccess("us");
        assertFalse(breaker.isOpen("us"));
    }
}
