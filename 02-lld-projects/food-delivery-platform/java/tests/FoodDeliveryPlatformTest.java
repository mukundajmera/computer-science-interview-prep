import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Tests for the food-delivery-platform v1-basic track.
class FoodDeliveryPlatformTest {

    @Test
    void cartTotalsItsItemsAndClears() {
        Cart cart = new Cart();
        cart.addItem(new MenuItem("1", "Burger", 10.0));
        cart.addItem(new MenuItem("2", "Fries", 4.5));
        assertEquals(14.5, cart.getTotal(), 0.001);
        cart.clear();
        assertEquals(0.0, cart.getTotal(), 0.001);
    }

    @Test
    void orderMovesThroughReservationAcceptanceAndDispatch() {
        FoodDeliveryPlatform platform = new FoodDeliveryPlatform();
        Order order = new Order("O1", 10.0);
        assertTrue(platform.processOrder(order, "D1", true, true));
        assertEquals(OrderState.COURIER_DISPATCH, order.getState());
        assertFalse(platform.processOrder(new Order("O2", 10.0), "D1", true, true));
    }

    @Test
    void duplicateRequestAndMissingStockDoNotChangeTheTotal() {
        FoodDeliveryPlatform platform = new FoodDeliveryPlatform();
        Order order = new Order("O1", 10.0);
        assertTrue(platform.processOrder(order, "D1", true, true));
        assertFalse(platform.processOrder(order, "D2", true, true));
        assertEquals(10.0, order.getFinalTotal(), 0.001);
        Order noStock = new Order("O3", 8.0);
        assertFalse(platform.processOrder(noStock, "D3", true, false));
        assertEquals(OrderState.CREATED, noStock.getState());
    }
}
