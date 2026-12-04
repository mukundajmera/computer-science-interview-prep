import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Tests for the food-delivery-platform v2-extended track: drivers, dispatch strategy and driver claiming.
class FoodDeliveryPlatformV2Test {

    private FoodDeliveryPlatform platformWith(Driver... drivers) {
        DriverManager manager = new DriverManager(new NearestDriverStrategy());
        for (Driver d : drivers) {
            manager.addDriver(d);
        }
        return new FoodDeliveryPlatform(manager);
    }

    @Test
    void locationDistanceIsEuclidean() {
        assertEquals(5.0, new Location(0, 0).distanceTo(new Location(3, 4)), 0.0001);
        assertEquals(0.0, new Location(2, 2).distanceTo(new Location(2, 2)), 0.0001);
    }

    @Test
    void nearestStrategySkipsBusyDriversAndReturnsNullWhenNobodyIsFree() {
        Restaurant rest = new Restaurant("R1", new Location(0, 0));
        Driver near = new Driver("NEAR", new Location(0, 1));
        Driver far = new Driver("FAR", new Location(0, 9));
        near.setAvailable(false);
        NearestDriverStrategy strategy = new NearestDriverStrategy();
        assertEquals("FAR", strategy.dispatch(rest, Arrays.asList(near, far)).getId());
        far.setAvailable(false);
        assertNull(strategy.dispatch(rest, Arrays.asList(near, far)));
        assertNull(strategy.dispatch(rest, Arrays.<Driver>asList()));
    }

    @Test
    void nearestStrategyPicksTheFirstDriverOnADistanceTie() {
        Restaurant rest = new Restaurant("R1", new Location(0, 0));
        Driver a = new Driver("A", new Location(0, 5));
        Driver b = new Driver("B", new Location(5, 0));
        NearestDriverStrategy strategy = new NearestDriverStrategy();
        assertEquals("A", strategy.dispatch(rest, Arrays.asList(a, b)).getId());
        assertEquals("B", strategy.dispatch(rest, Arrays.asList(b, a)).getId());
    }

    @Test
    void driverManagerHandsOutDriversNearestFirstThenNull() {
        DriverManager manager = new DriverManager(new NearestDriverStrategy());
        manager.addDriver(new Driver("D1", new Location(0, 9)));
        manager.addDriver(new Driver("D2", new Location(0, 2)));
        Restaurant rest = new Restaurant("R1", new Location(0, 0));
        assertEquals("D2", manager.assignDriver(rest).getId());
        assertEquals("D1", manager.assignDriver(rest).getId());
        assertNull(manager.assignDriver(rest));
        assertEquals(2, manager.getDrivers().size());
    }

    @Test
    void driverClaimIsExclusiveUntilReleased() {
        Driver driver = new Driver("D1", new Location(0, 0));
        assertTrue(driver.isAvailable());
        assertTrue(driver.tryClaim());
        assertFalse(driver.isAvailable());
        assertFalse(driver.tryClaim());
        driver.release();
        assertTrue(driver.isAvailable());
        driver.release();
        assertTrue(driver.isAvailable());
    }

    @Test
    void successfulOrderEndsInCourierDispatchAndHoldsTheDriver() {
        Driver driver = new Driver("D1", new Location(0, 5));
        FoodDeliveryPlatform platform = platformWith(driver);
        Order order = new Order("O1", 10.0);
        assertTrue(platform.processOrder(order, new Restaurant("R1", new Location(0, 0)), true, true));
        assertEquals(OrderState.COURIER_DISPATCH, order.getState());
        assertFalse(driver.isAvailable());
    }

    @Test
    void failedOrdersStopInTheStateWhereTheyFailed() {
        Driver driver = new Driver("D1", new Location(0, 5));
        FoodDeliveryPlatform platform = platformWith(driver);
        Restaurant rest = new Restaurant("R1", new Location(0, 0));
        Order noStock = new Order("O1", 10.0);
        assertFalse(platform.processOrder(noStock, rest, true, false));
        assertEquals(OrderState.CREATED, noStock.getState());
        // Pinned as current behavior: a rejected order is left in RESERVATION; nothing rolls it back.
        Order rejected = new Order("O2", 10.0);
        assertFalse(platform.processOrder(rejected, rest, false, true));
        assertEquals(OrderState.RESERVATION, rejected.getState());
        assertEquals(10.0, rejected.getFinalTotal(), 0.001);
        assertTrue(driver.isAvailable());
    }

    @Test
    void secondOrderFailsWhileTheOnlyDriverIsBusy() {
        FoodDeliveryPlatform platform = platformWith(new Driver("D1", new Location(0, 5)));
        Restaurant rest = new Restaurant("R1", new Location(0, 0));
        assertTrue(platform.processOrder(new Order("O1", 10.0), rest, true, true));
        Order second = new Order("O2", 12.0);
        assertFalse(platform.processOrder(second, rest, true, true));
        // Pinned as current behavior: the order stays ACCEPTED when no driver is free.
        assertEquals(OrderState.ACCEPTED, second.getState());
    }

    @Test
    void platformWithoutADriverManagerStillDispatches() {
        FoodDeliveryPlatform platform = new FoodDeliveryPlatform();
        Order order = new Order("O1", 10.0);
        // Pinned as current behavior: unlike Python v2 (which returns False without a driver manager),
        // the Java platform skips driver assignment and dispatches the order.
        assertTrue(platform.processOrder(order, new Restaurant("R1", new Location(0, 0)), true, true));
        assertEquals(OrderState.COURIER_DISPATCH, order.getState());
    }

    @Test
    void duplicateRequestForTheSameOrderIsRejected() {
        FoodDeliveryPlatform platform = platformWith(new Driver("D1", new Location(0, 5)),
                new Driver("D2", new Location(0, 6)));
        Restaurant rest = new Restaurant("R1", new Location(0, 0));
        Order order = new Order("O1", 10.0);
        assertTrue(platform.processOrder(order, rest, true, true));
        assertFalse(platform.processOrder(order, rest, true, true));
        assertEquals(OrderState.COURIER_DISPATCH, order.getState());
    }

    @Test
    void orderRejectsSkippedStepsAndStaleExpectedStates() {
        Order order = new Order("O1", 10.0);
        IllegalStateException skipped = assertThrows(IllegalStateException.class,
                () -> order.transitionState(OrderState.CREATED, OrderState.ACCEPTED));
        assertTrue(skipped.getMessage().contains("Invalid state transition"));
        IllegalStateException stale = assertThrows(IllegalStateException.class,
                () -> order.transitionState(OrderState.RESERVATION, OrderState.ACCEPTED));
        assertTrue(stale.getMessage().contains("Concurrent modification"));
        assertEquals(OrderState.CREATED, order.getState());
    }

    @Test
    void driverIsReleasedWhenTheDispatchTransitionLosesARace() {
        Order order = new Order("O1", 10.0);
        DispatchStrategy racing = (restaurant, drivers) -> {
            // Another request moves the order on after acceptance but before this dispatch finishes.
            order.transitionState(OrderState.ACCEPTED, OrderState.COURIER_DISPATCH);
            return drivers.get(0);
        };
        DriverManager manager = new DriverManager(racing);
        Driver driver = new Driver("D1", new Location(0, 1));
        manager.addDriver(driver);
        FoodDeliveryPlatform platform = new FoodDeliveryPlatform(manager);
        assertFalse(platform.processOrder(order, new Restaurant("R1", new Location(0, 0)), true, true));
        assertTrue(driver.isAvailable());
        assertEquals(OrderState.COURIER_DISPATCH, order.getState());
    }
}
