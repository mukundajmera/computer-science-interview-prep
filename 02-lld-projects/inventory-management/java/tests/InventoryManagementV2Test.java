import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// Compile with the java/v2-extended folder (default package, same as InventoryManagementTest).
class InventoryManagementV2Test {

    private static class Recorder implements AlertListener {
        final List<String> events = Collections.synchronizedList(new ArrayList<>());
        public void onLowStock(String warehouseId, String productId, int currentQty) {
            events.add(warehouseId + ":" + productId + ":" + currentQty);
        }
    }

    private static InventoryManager manager(String... warehouses) {
        InventoryManager m = new InventoryManager();
        for (String w : warehouses) m.addWarehouse(w);
        return m;
    }

    @Test
    void lowStockAlertFiresOnlyStrictlyBelowTheThreshold() {
        InventoryManager m = manager("W1");
        m.addStock("W1", "P", 10);
        Recorder rec = new Recorder();
        m.registerLowStockAlert("W1", "P", 5, rec);
        assertTrue(rec.events.isEmpty());
        m.removeStock("W1", "P", 5); // exactly 5: not below
        assertTrue(rec.events.isEmpty());
        m.removeStock("W1", "P", 1);
        assertEquals(Arrays.asList("W1:P:4"), rec.events);
    }

    @Test
    void registeringAnAlertOnAlreadyLowStockFiresAtOnce() {
        InventoryManager m = manager("W1");
        m.addStock("W1", "P", 2);
        Recorder rec = new Recorder();
        m.registerLowStockAlert("W1", "P", 5, rec);
        assertEquals(Arrays.asList("W1:P:2"), rec.events);
    }

    @Test
    void failedRemovalChangesNothingAndDoesNotAlert() {
        InventoryManager m = manager("W1");
        m.addStock("W1", "P", 3);
        Recorder rec = new Recorder();
        m.registerLowStockAlert("W1", "P", 2, rec);
        assertFalse(m.removeStock("W1", "P", 4));
        assertEquals(3, m.availabilitySnapshot("P").get("W1").intValue());
        assertTrue(rec.events.isEmpty());
    }

    @Test
    void unknownWarehouseIsRejected() {
        InventoryManager m = manager("W1");
        assertThrows(IllegalArgumentException.class, () -> m.addStock("nope", "P", 1));
        assertThrows(IllegalArgumentException.class, () -> m.transferStock("W1", "nope", "P", 1));
    }

    @Test
    void v2HasNoCheckAvailability() throws Exception {
        // Pinned as current behavior: v1 and v3 have checkAvailability(productId, qty); v2 replaced it with
        // availabilitySnapshot(productId). This also means InventoryManagementTest (v1 style) does not compile on v2.
        for (java.lang.reflect.Method method : InventoryManager.class.getMethods()) {
            assertFalse(method.getName().equals("checkAvailability"));
        }
    }

    @Test
    void zeroAndNegativeQuantitiesAreAcceptedUnlikeV1() {
        // Pinned as current behavior: Java v1 throws IllegalArgumentException for quantity <= 0 and for
        // requiredQuantity <= 0; this track has no such checks (and Python v2 still validates warehouse
        // add/remove). A negative removal adds stock.
        InventoryManager m = manager("W1");
        m.addStock("W1", "P", 5);
        assertEquals(5, m.addStock("W1", "P", 0));
        assertTrue(m.removeStock("W1", "P", -3));
        assertEquals(8, m.availabilitySnapshot("P").get("W1").intValue());
    }

    @Test
    void transferMovesStockAndFailsCleanlyWhenShort() {
        InventoryManager m = manager("A", "B");
        m.addStock("A", "P", 5);
        assertTrue(m.transferStock("A", "B", "P", 5));
        assertEquals(5, m.availabilitySnapshot("P").get("B").intValue());
        assertFalse(m.transferStock("A", "B", "P", 1));
        assertEquals(5, m.availabilitySnapshot("P").get("B").intValue());
        assertEquals(0, m.availabilitySnapshot("P").get("A").intValue());
    }

    @Test
    void reserveTakesStockAndNumbersReservationsInOrder() {
        InventoryManager m = manager("W1", "W2");
        m.addStock("W1", "P", 10);
        StockReservation r1 = m.reserveStock("W1", "P", 4);
        StockReservation r2 = m.reserveStock("W1", "P", 3);
        assertEquals("R-1", r1.getReservationId());
        assertEquals("R-2", r2.getReservationId());
        assertEquals("W1", r1.getWarehouseId());
        assertEquals(4, r1.getQuantity());
        assertTrue(r1.isActive());
        Map<String, Integer> snap = m.availabilitySnapshot("P");
        assertEquals(3, snap.get("W1").intValue());
        assertEquals(0, snap.get("W2").intValue());
    }

    @Test
    void reserveMoreThanAvailableReturnsNullAndBurnsNoId() {
        InventoryManager m = manager("W1");
        m.addStock("W1", "P", 2);
        assertNull(m.reserveStock("W1", "P", 3));
        assertEquals(2, m.availabilitySnapshot("P").get("W1").intValue());
        assertEquals("R-1", m.reserveStock("W1", "P", 2).getReservationId());
    }

    @Test
    void releaseReturnsTheStockOnceOnly() {
        InventoryManager m = manager("W1");
        m.addStock("W1", "P", 5);
        StockReservation res = m.reserveStock("W1", "P", 5);
        assertTrue(m.releaseReservation(res.getReservationId()));
        assertFalse(res.isActive());
        assertEquals(5, m.availabilitySnapshot("P").get("W1").intValue());
        assertFalse(m.releaseReservation(res.getReservationId()));
        assertEquals(5, m.availabilitySnapshot("P").get("W1").intValue());
        assertFalse(m.releaseReservation("R-99"));
    }

    @Test
    void commitKeepsTheStockRemovedAndBlocksALaterRelease() {
        InventoryManager m = manager("W1");
        m.addStock("W1", "P", 5);
        StockReservation res = m.reserveStock("W1", "P", 2);
        assertTrue(m.commitReservation(res.getReservationId()));
        assertFalse(res.isActive());
        assertFalse(m.commitReservation(res.getReservationId()));
        assertFalse(m.releaseReservation(res.getReservationId()));
        assertEquals(3, m.availabilitySnapshot("P").get("W1").intValue());
        assertFalse(m.commitReservation("R-99"));
    }

    @Test
    void reserveAndReleaseFireLowStockAlerts() {
        InventoryManager m = manager("W1");
        m.addStock("W1", "P", 6);
        Recorder rec = new Recorder();
        m.registerLowStockAlert("W1", "P", 4, rec);
        StockReservation res = m.reserveStock("W1", "P", 3); // 6 -> 3, below 4
        assertEquals(Arrays.asList("W1:P:3"), rec.events);
        m.releaseReservation(res.getReservationId()); // back to 6, no alert
        assertEquals(1, rec.events.size());
    }

    @Test
    void reserveRejectsAnUnknownWarehouse() {
        InventoryManager m = manager("W1");
        assertThrows(IllegalArgumentException.class, () -> m.reserveStock("nope", "P", 1));
    }

    @Test
    void snapshotListsEveryWarehouseIncludingZeroStock() {
        InventoryManager m = manager("A", "B");
        m.addStock("B", "P", 2);
        assertEquals(2, m.availabilitySnapshot("P").size());
        assertEquals(0, m.availabilitySnapshot("P").get("A").intValue());
        assertEquals(2, m.availabilitySnapshot("P").get("B").intValue());
        assertEquals(0, m.availabilitySnapshot("other").get("B").intValue());
    }
}
