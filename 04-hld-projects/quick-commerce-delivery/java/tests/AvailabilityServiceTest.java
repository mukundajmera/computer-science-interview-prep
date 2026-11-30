import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/** Tests the REAL v1 core in java/v1-basic (no local fakes). */
public class AvailabilityServiceTest {

    private AvailabilityService newService(InMemoryQuickCommerce.CenterResolver centers,
                                           InMemoryQuickCommerce.Inventory inventory,
                                           InMemoryQuickCommerce.Orders orders) {
        return new AvailabilityService(centers, inventory, orders);
    }

    private InMemoryQuickCommerce.CenterResolver centersWithTwoStores() {
        InMemoryQuickCommerce.CenterResolver centers = new InMemoryQuickCommerce.CenterResolver();
        centers.addCenter("near", 12.9716, 77.5946);   // Bengaluru center
        centers.addCenter("far", 13.0827, 80.2707);    // Chennai
        return centers;
    }

    @Test
    public void testResolveNearestFirst() {
        InMemoryQuickCommerce.CenterResolver centers = centersWithTwoStores();
        assertEquals(Arrays.asList("near", "far"), centers.resolve(12.97, 77.59, 10));
        assertEquals(Arrays.asList("far", "near"), centers.resolve(13.08, 80.27, 10));
        assertEquals(List.of("near"), centers.resolve(12.97, 77.59, 1));
    }

    @Test
    public void testLookupReportsStockAndEta() {
        InMemoryQuickCommerce.CenterResolver centers = centersWithTwoStores();
        InMemoryQuickCommerce.Inventory inventory = new InMemoryQuickCommerce.Inventory(centers);
        inventory.setStock("near", "milk-1l", 7);
        AvailabilityService svc = newService(centers, inventory, new InMemoryQuickCommerce.Orders());

        List<AvailabilityService.AvailabilityItem> items =
                svc.lookup(12.97, 77.59, "milk", 1, 10);
        assertEquals(1, items.size());
        assertEquals("milk-1l", items.get(0).getItemId());
        assertEquals("near", items.get(0).getCenterId());
        assertEquals(7, items.get(0).getAvailableQty());
        assertTrue(items.get(0).getEtaMinutes() >= 1);
    }

    @Test
    public void testReserveIsAtomicAllOrNothing() {
        InMemoryQuickCommerce.CenterResolver centers = centersWithTwoStores();
        InMemoryQuickCommerce.Inventory inventory = new InMemoryQuickCommerce.Inventory(centers);
        inventory.setStock("near", "milk-1l", 2);
        inventory.setStock("near", "bread", 1);

        List<AvailabilityService.OrderLine> tooMuch = Arrays.asList(
                new AvailabilityService.OrderLine("milk-1l", 2),
                new AvailabilityService.OrderLine("bread", 5));
        assertFalse(inventory.reserve("near", tooMuch));
        assertEquals(2, inventory.available("near", "milk-1l"));  // untouched after failure
        assertEquals(1, inventory.available("near", "bread"));

        assertTrue(inventory.reserve("near", List.of(new AvailabilityService.OrderLine("milk-1l", 2))));
        assertEquals(0, inventory.available("near", "milk-1l"));
    }

    @Test
    public void testPlaceOrderReservesAndIsIdempotent() {
        InMemoryQuickCommerce.CenterResolver centers = centersWithTwoStores();
        InMemoryQuickCommerce.Inventory inventory = new InMemoryQuickCommerce.Inventory(centers);
        InMemoryQuickCommerce.Orders orders = new InMemoryQuickCommerce.Orders();
        inventory.setStock("near", "milk-1l", 3);
        AvailabilityService svc = newService(centers, inventory, orders);

        List<AvailabilityService.OrderLine> lines =
                List.of(new AvailabilityService.OrderLine("milk-1l", 2));
        String orderId = svc.placeOrder("user1", 12.97, 77.59, lines, "key-1");
        assertEquals(1, inventory.available("near", "milk-1l"));
        assertEquals(orderId, svc.placeOrder("user1", 12.97, 77.59, lines, "key-1"));  // replay
        assertEquals(1, inventory.available("near", "milk-1l"));  // not reserved twice
    }

    @Test
    public void testPlaceOrderFallsBackToNextCenterThenFails() {
        InMemoryQuickCommerce.CenterResolver centers = centersWithTwoStores();
        InMemoryQuickCommerce.Inventory inventory = new InMemoryQuickCommerce.Inventory(centers);
        InMemoryQuickCommerce.Orders orders = new InMemoryQuickCommerce.Orders();
        inventory.setStock("far", "milk-1l", 5);  // only the far store has it
        AvailabilityService svc = newService(centers, inventory, orders);

        String orderId = svc.placeOrder("user1", 12.97, 77.59,
                List.of(new AvailabilityService.OrderLine("milk-1l", 1)), "key-far");
        assertEquals("far", orders.get(orderId).get().centerId);  // fell back past the empty near store

        assertThrows(IllegalStateException.class, () -> svc.placeOrder("user2", 12.97, 77.59,
                List.of(new AvailabilityService.OrderLine("milk-1l", 99)), "key-x"));
    }

    @Test
    public void testRiderBatchingRespectsCapacityAndBusyState() {
        InMemoryQuickCommerce.CenterResolver centers = centersWithTwoStores();
        InMemoryQuickCommerce.Inventory inventory = new InMemoryQuickCommerce.Inventory(centers);
        InMemoryQuickCommerce.Orders orders = new InMemoryQuickCommerce.Orders();
        inventory.setStock("near", "milk-1l", 100);
        AvailabilityService svc = newService(centers, inventory, orders);
        for (int i = 0; i < 4; i++) {
            svc.placeOrder("user" + i, 12.97, 77.59,
                    List.of(new AvailabilityService.OrderLine("milk-1l", 1)), "key-" + i);
        }

        RiderAssignmentService riders = new RiderAssignmentService(orders);
        riders.addRider("r1", "near", 3);
        riders.addRider("r2", "near", 2);

        List<RiderAssignmentService.Batch> first = riders.assignBatches("near");
        assertEquals(2, first.size());                    // 2 free riders, one batch each
        assertEquals(3, first.get(0).orderIds.size());    // r1 at capacity
        assertEquals(1, first.get(1).orderIds.size());    // r2 gets the leftover
        assertTrue(riders.assignBatches("near").isEmpty());  // both busy now

        assertTrue(riders.completeBatch(first.get(0).batchId));
        assertFalse(riders.completeBatch(first.get(0).batchId));  // already completed
        assertTrue(riders.getRider("r1").get().isBusy() == false);
    }

    @Test
    public void testHaversineAndEta() {
        double d = InMemoryQuickCommerce.distanceKm(12.9716, 77.5946, 13.0827, 80.2707);
        assertTrue(d > 250 && d < 350, "Bengaluru-Chennai should be ~290 km, got " + d);
        assertEquals(1, InMemoryQuickCommerce.etaMinutes(0.0));
        assertEquals(10, InMemoryQuickCommerce.etaMinutes(5.0));  // 5km at 30km/h = 10 min
    }
}
