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

    // Reads the private InventoryRecord for a product inside a region (no public accessor).
    private static InventoryRecord recordOf(RegionalInventory region, String productId) {
        try {
            Field f = RegionalInventory.class.getDeclaredField("inventory");
            f.setAccessible(true);
            Map<?, ?> records = (Map<?, ?>) f.get(region);
            return (InventoryRecord) records.get(productId);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    // Reads the private reserved counter (no public getter).
    private static int reservedOf(InventoryRecord record) {
        try {
            Field f = InventoryRecord.class.getDeclaredField("reserved");
            f.setAccessible(true);
            return f.getInt(record);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static GlobalInventoryCoordinator coordinatorWith(String regionA, int stockA,
                                                              String regionB, int stockB,
                                                              Map<String, RegionalInventory> out) {
        RegionalInventory a = new RegionalInventory(regionA);
        RegionalInventory b = new RegionalInventory(regionB);
        if (stockA > 0) seed(a, "p1", stockA);
        if (stockB > 0) seed(b, "p1", stockB);
        out.put(regionA, a);
        out.put(regionB, b);
        return new GlobalInventoryCoordinator(out, new NoopReplicationService());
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

    // 7. Exact fit through the coordinator: reserving the full regional stock
    //    succeeds and leaves zero available in that region.
    @Test
    public void reserveGlobalExactFitLeavesZero() {
        Map<String, RegionalInventory> regions = new HashMap<>();
        GlobalInventoryCoordinator coordinator = coordinatorWith("us", 5, "eu", 0, regions);

        InventoryReservation reservation =
            coordinator.reserveGlobal("r1", Arrays.asList(item("p1", 5)), "us");
        assertTrue(reservation != null);
        assertEquals(0, coordinator.getRegionalStock("p1", "us"));
    }

    // 8. Fallback: when the preferred region cannot fulfill, the reservation lands
    //    in a region that can.
    @Test
    public void reserveGlobalFallsBackToRegionWithStock() {
        Map<String, RegionalInventory> regions = new HashMap<>();
        GlobalInventoryCoordinator coordinator = coordinatorWith("us", 1, "eu", 4, regions);

        InventoryReservation reservation =
            coordinator.reserveGlobal("r1", Arrays.asList(item("p1", 2)), "us");
        assertTrue(reservation != null);
        assertEquals(1, coordinator.getRegionalStock("p1", "us"));
        assertEquals(2, coordinator.getRegionalStock("p1", "eu"));
    }

    // 9. release restores availability; commit consumes the reservation without
    //    restoring it, and clears the reserved counter.
    @Test
    public void releaseRestoresAvailabilityAndCommitConsumes() {
        RegionalInventory region = new RegionalInventory("us");
        seed(region, "p1", 10);

        region.reserve("r1", Arrays.asList(item("p1", 4)));
        assertEquals(6, region.getAvailableQuantity("p1"));
        region.release("r1");
        assertEquals(10, region.getAvailableQuantity("p1"));

        region.reserve("r2", Arrays.asList(item("p1", 3)));
        assertEquals(7, region.getAvailableQuantity("p1"));
        region.commit("r2");
        assertEquals(7, region.getAvailableQuantity("p1"));
        assertEquals(0, reservedOf(recordOf(region, "p1")));
    }

    // 10. A committed reservation is removed from the reservations map, so a later
    //     release of the same id does not restore stock a second time.
    @Test
    public void releaseAfterCommitIsANoOp() {
        RegionalInventory region = new RegionalInventory("us");
        seed(region, "p1", 10);

        region.reserve("r1", Arrays.asList(item("p1", 2)));
        region.commit("r1");
        region.release("r1");
        assertEquals(8, region.getAvailableQuantity("p1"));
    }

    // 11. recordSuccess resets the failure count: a failure below the threshold,
    //     a success, then one more failure keeps the breaker closed (a no-reset
    //     mutant would open it).
    @Test
    public void circuitBreakerSuccessResetsFailureCount() {
        CircuitBreaker breaker = new CircuitBreaker(2, 60000);

        breaker.recordFailure("us");
        breaker.recordSuccess("us");
        breaker.recordFailure("us");
        assertFalse(breaker.isOpen("us"));

        breaker.recordFailure("us");
        assertTrue(breaker.isOpen("us"));
    }
}
