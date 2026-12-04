import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// Compile with the java/v3-optimized folder (default package, same as InventoryManagementTest).
class InventoryManagementV3Test {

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
        assertEquals(Arrays.asList("W1"), m.checkAvailability("P", 3));
        assertTrue(rec.events.isEmpty());
    }

    @Test
    void unknownWarehouseIsRejected() {
        InventoryManager m = manager("W1");
        assertThrows(IllegalArgumentException.class, () -> m.addStock("nope", "P", 1));
        assertThrows(IllegalArgumentException.class, () -> m.transferStock("W1", "nope", "P", 1));
    }

    @Test
    void checkAvailabilityReturnsSortedWarehouseIds() {
        // HashMap iteration order for these names is Zeta, Kilo, Alpha, Mid, Omega, Beta, so a missing sort shows.
        InventoryManager m = manager("Zeta", "Alpha", "Mid", "Beta", "Omega", "Kilo");
        for (String w : new String[] {"Zeta", "Alpha", "Mid", "Beta", "Omega", "Kilo"}) m.addStock(w, "P", 1);
        assertEquals(Arrays.asList("Alpha", "Beta", "Kilo", "Mid", "Omega", "Zeta"), m.checkAvailability("P", 1));
    }

    @Test
    void zeroAndNegativeQuantitiesAreAcceptedUnlikeV1() {
        // Pinned as current behavior: Java v1 throws IllegalArgumentException for quantity <= 0 and for
        // requiredQuantity <= 0; this track has no such checks (and Python v3 still validates warehouse
        // add/remove). A negative removal adds stock.
        InventoryManager m = manager("W1");
        m.addStock("W1", "P", 5);
        assertEquals(5, m.addStock("W1", "P", 0));
        assertTrue(m.removeStock("W1", "P", -3));
        assertEquals(Arrays.asList("W1"), m.checkAvailability("P", 8));
        assertEquals(Arrays.asList("W1"), m.checkAvailability("P", 0));
    }

    @Test
    void transferMovesStockAndFailsCleanlyWhenShort() {
        InventoryManager m = manager("A", "B");
        m.addStock("A", "P", 5);
        assertTrue(m.transferStock("A", "B", "P", 5));
        assertEquals(Arrays.asList("B"), m.checkAvailability("P", 5));
        assertFalse(m.transferStock("A", "B", "P", 1));
        assertEquals(Arrays.asList("B"), m.checkAvailability("P", 5));
    }

    @Test
    void concurrentRemovalsNeverOversell() throws Exception {
        InventoryManager m = manager("W1");
        m.addStock("W1", "P", 100);
        java.util.concurrent.CyclicBarrier start = new java.util.concurrent.CyclicBarrier(20);
        java.util.concurrent.atomic.AtomicInteger wins = new java.util.concurrent.atomic.AtomicInteger();
        Thread[] threads = new Thread[20];
        for (int i = 0; i < 20; i++) {
            threads[i] = new Thread(() -> {
                try { start.await(); } catch (Exception e) { return; }
                if (m.removeStock("W1", "P", 10)) wins.incrementAndGet();
            });
            threads[i].start();
        }
        for (Thread t : threads) t.join(5000);
        assertEquals(10, wins.get());
        assertTrue(m.checkAvailability("P", 1).isEmpty());
    }

    @Test
    void oppositeTransfersDoNotDeadlockAndConserveStock() throws Exception {
        InventoryManager m = manager("A", "B");
        m.addStock("A", "P", 500);
        m.addStock("B", "P", 500);
        Thread t1 = new Thread(() -> { for (int i = 0; i < 200; i++) m.transferStock("A", "B", "P", 1); });
        Thread t2 = new Thread(() -> { for (int i = 0; i < 200; i++) m.transferStock("B", "A", "P", 1); });
        t1.start();
        t2.start();
        t1.join(10000);
        t2.join(10000);
        assertFalse(t1.isAlive() || t2.isAlive());
        // Whatever the interleaving, the pair holds 1000 in total.
        assertEquals(1000, m.addWarehouse("A").getStock("P") + m.addWarehouse("B").getStock("P"));
    }

    @Test
    void transferFiresAlertsOnBothSides() {
        InventoryManager m = manager("A", "B");
        m.addStock("A", "P", 5);
        Recorder src = new Recorder();
        Recorder dst = new Recorder();
        m.registerLowStockAlert("A", "P", 4, src);
        m.registerLowStockAlert("B", "P", 3, dst);
        assertEquals(Arrays.asList("B:P:0"), dst.events); // registered on empty stock
        m.transferStock("A", "B", "P", 2); // A: 5 -> 3 (below 4); B: 0 -> 2 (still below 3)
        assertEquals(Arrays.asList("A:P:3"), src.events);
        assertEquals(Arrays.asList("B:P:0", "B:P:2"), dst.events);
    }

    @Test
    void listenerCanCallBackIntoTheManagerWithoutDeadlock() throws Exception {
        InventoryManager m = manager("W1");
        m.addStock("W1", "P", 5);
        List<List<String>> seen = Collections.synchronizedList(new ArrayList<>());
        m.registerLowStockAlert("W1", "P", 4, (w, p, q) -> seen.add(m.checkAvailability(p, 1)));
        Thread t = new Thread(() -> m.removeStock("W1", "P", 2));
        t.start();
        t.join(3000);
        assertFalse(t.isAlive());
        assertEquals(1, seen.size());
        assertEquals(Arrays.asList("W1"), seen.get(0));
    }
}
