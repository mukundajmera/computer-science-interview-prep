
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class FoodDeliveryPlatformV3Test {
    @Test
    public void testSurgePricing() {
        PricingStrategy strategy = new SurgePricingStrategy();
        assertEquals(12.0, strategy.calculatePrice(10.0, 3, 2), 0.01);
        assertEquals(15.0, strategy.calculatePrice(10.0, 5, 2), 0.01);
        assertEquals(20.0, strategy.calculatePrice(10.0, 5, 0), 0.01);
    }
    
    @Test
    public void testOrderStateTransition() {
        Order order = new Order("O1", 10.0);
        
        order.transitionState(OrderState.CREATED, OrderState.ACCEPTED);
        assertEquals(OrderState.ACCEPTED, order.getState());
        
        assertThrows(IllegalStateException.class, () -> {
            order.transitionState(OrderState.ACCEPTED, OrderState.DELIVERED);
        });
    }

    // ---- added for IT-060a ----

    @Test
    public void surgeBoundariesAreExclusive() {
        PricingStrategy strategy = new SurgePricingStrategy();
        assertEquals(10.0, strategy.calculatePrice(10.0, 2, 2), 0.01);
        assertEquals(12.0, strategy.calculatePrice(10.0, 4, 2), 0.01);
        assertEquals(15.0, strategy.calculatePrice(10.0, 5, 2), 0.01);
        assertEquals(10.0, strategy.calculatePrice(10.0, 0, 3), 0.01);
    }

    @Test
    public void noDriversDoublesThePriceEvenWithoutOrders() {
        PricingStrategy strategy = new SurgePricingStrategy();
        assertEquals(20.0, strategy.calculatePrice(10.0, 0, 0), 0.01);
        assertEquals(0.0, strategy.calculatePrice(0.0, 7, 0), 0.01);
    }

    @Test
    public void orderWalksTheFullStateChainAndRejectsEverythingAfterDelivered() {
        Order order = new Order("O1", 25.0);
        order.transitionState(OrderState.CREATED, OrderState.ACCEPTED);
        order.transitionState(OrderState.ACCEPTED, OrderState.PREPARING);
        order.transitionState(OrderState.PREPARING, OrderState.OUT_FOR_DELIVERY);
        order.transitionState(OrderState.OUT_FOR_DELIVERY, OrderState.DELIVERED);
        assertEquals(OrderState.DELIVERED, order.getState());
        assertThrows(IllegalStateException.class,
                () -> order.transitionState(OrderState.DELIVERED, OrderState.CREATED));
        assertEquals(OrderState.DELIVERED, order.getState());
    }

    @Test
    public void orderReportsWhichCheckFailed() {
        Order order = new Order("O1", 25.0);
        IllegalStateException skipped = assertThrows(IllegalStateException.class,
                () -> order.transitionState(OrderState.CREATED, OrderState.DELIVERED));
        assertTrue(skipped.getMessage().contains("Invalid state transition"));
        IllegalStateException stale = assertThrows(IllegalStateException.class,
                () -> order.transitionState(OrderState.ACCEPTED, OrderState.PREPARING));
        assertTrue(stale.getMessage().contains("Concurrent modification"));
        assertEquals(OrderState.CREATED, order.getState());
    }

    @Test
    public void totalsStartEqualAndThePlatformDoesNotApplySurgePricing() {
        Order order = new Order("O1", 40.0);
        assertEquals(40.0, order.getBaseTotal(), 0.001);
        assertEquals(40.0, order.getFinalTotal(), 0.001);
        order.setFinalTotal(48.0);
        assertEquals(48.0, order.getFinalTotal(), 0.001);
        assertEquals(40.0, order.getBaseTotal(), 0.001);
        Order other = new Order("O2", 40.0);
        assertTrue(new FoodDeliveryPlatform().processOrder(other, "D1", true, true));
        // Pinned as current behavior: the platform never calls SurgePricingStrategy, so the total is untouched.
        assertEquals(40.0, other.getFinalTotal(), 0.001);
    }

    @Test
    public void successEndsOutForDeliveryAndABusyCourierBlocksTheNextOrder() {
        FoodDeliveryPlatform platform = new FoodDeliveryPlatform();
        Order first = new Order("O1", 10.0);
        Order second = new Order("O2", 10.0);
        assertTrue(platform.processOrder(first, "D1", true, true));
        assertEquals(OrderState.OUT_FOR_DELIVERY, first.getState());
        assertFalse(platform.processOrder(second, "D1", true, true));
        // Pinned as current behavior: the blocked order stays in PREPARING.
        assertEquals(OrderState.PREPARING, second.getState());
        assertTrue(platform.processOrder(new Order("O3", 10.0), "D2", true, true));
    }

    @Test
    public void failuresStopInTheStateWhereTheyFailedAndLeaveTheCourierFree() {
        FoodDeliveryPlatform platform = new FoodDeliveryPlatform();
        Order noStock = new Order("O1", 10.0);
        assertFalse(platform.processOrder(noStock, "D1", true, false));
        assertEquals(OrderState.CREATED, noStock.getState());
        // Pinned as current behavior: a rejection after acceptance leaves the order in ACCEPTED.
        Order rejected = new Order("O2", 10.0);
        assertFalse(platform.processOrder(rejected, "D1", false, true));
        assertEquals(OrderState.ACCEPTED, rejected.getState());
        assertTrue(platform.processOrder(new Order("O3", 10.0), "D1", true, true));
    }

    @Test
    public void competingOrdersForOneCourierGiveExactlyOneSuccess() throws Exception {
        FoodDeliveryPlatform platform = new FoodDeliveryPlatform();
        int n = 10;
        java.util.concurrent.CyclicBarrier barrier = new java.util.concurrent.CyclicBarrier(n);
        java.util.concurrent.atomic.AtomicInteger wins = new java.util.concurrent.atomic.AtomicInteger();
        Thread[] threads = new Thread[n];
        for (int i = 0; i < n; i++) {
            final Order order = new Order("O" + i, 10.0);
            threads[i] = new Thread(() -> {
                try {
                    barrier.await();
                } catch (Exception e) {
                    return;
                }
                if (platform.processOrder(order, "D1", true, true)) {
                    wins.incrementAndGet();
                }
            });
            threads[i].start();
        }
        for (Thread t : threads) {
            t.join(5000);
        }
        assertEquals(1, wins.get());
    }
}
