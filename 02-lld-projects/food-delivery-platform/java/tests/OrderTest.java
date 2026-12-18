import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class OrderTest {

    @Test
    public void testOrderInitialization() {
        Order order = new Order("ORD-123", 50.0);
        Assertions.assertEquals("ORD-123", order.getId());
        Assertions.assertEquals(50.0, order.getBaseTotal());
        Assertions.assertEquals(OrderState.CREATED, order.getState());
    }

    @Test
    public void testValidStateTransition() {
        Order order = new Order("ORD-456", 100.0);
        order.transitionState(OrderState.CREATED, OrderState.ACCEPTED);
        Assertions.assertEquals(OrderState.ACCEPTED, order.getState());
        
        order.transitionState(OrderState.ACCEPTED, OrderState.PREPARING);
        Assertions.assertEquals(OrderState.PREPARING, order.getState());
    }

    @Test
    public void testInvalidStateTransitionThrowsException() {
        Order order = new Order("ORD-789", 20.0);
        // Attempt to jump from CREATED to PREPARING directly
        Assertions.assertThrows(IllegalStateException.class, () -> {
            order.transitionState(OrderState.CREATED, OrderState.PREPARING);
        });
        
        // Verify state remains unchanged
        Assertions.assertEquals(OrderState.CREATED, order.getState());
    }
}
