import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import mediator.v3.ServiceBrokerMediatorDemo.*;

/**
 * Tests for the v3-advanced service broker mediator.
 */
public class ServiceBrokerV3Test {

    private ServiceBroker broker;
    private OrderService order;
    private InventoryService inventory;
    private PaymentService payment;
    private NotificationService notification;

    @BeforeEach
    void wire() {
        broker = new ServiceBroker();
        order = new OrderService();
        inventory = new InventoryService();
        payment = new PaymentService();
        notification = new NotificationService();
        broker.subscribe("ORDER_CREATED", inventory);
        broker.subscribe("INVENTORY_RESERVED", payment);
        broker.subscribe("PAYMENT_COMPLETED", notification);
    }

    @Test
    @DisplayName("Event chain flows through all services")
    void testEventChainFlows() {
        order.createOrder(broker, "ORD-101", 89.50);
        assertTrue(order.getCreatedOrders().contains("ORD-101"));
        assertTrue(inventory.getReservedOrders().contains("ORD-101"));
        assertTrue(payment.getProcessedPayments().contains("ORD-101"));
        assertEquals(1, notification.getNotifications().size());
        assertTrue(notification.getNotifications().get(0).contains("ORD-101"));
    }

    @Test
    @DisplayName("History records events in publish order")
    void testHistoryOrder() {
        order.createOrder(broker, "ORD-7", 10.0);
        assertEquals(3, broker.getHistory().size());
        assertEquals("ORDER_CREATED", broker.getHistory().get(0).getType());
        assertEquals("INVENTORY_RESERVED", broker.getHistory().get(1).getType());
        assertEquals("PAYMENT_COMPLETED", broker.getHistory().get(2).getType());
        assertEquals(0, broker.countEventsByType("UNKNOWN"));
    }

    @Test
    @DisplayName("An event with no subscriber is recorded but not delivered")
    void testNoSubscriber() {
        ServiceBroker lonely = new ServiceBroker();
        NotificationService notif = new NotificationService();
        lonely.subscribe("PAYMENT_COMPLETED", notif);
        new OrderService().createOrder(lonely, "ORD-9", 5.0);
        assertEquals(1, lonely.countEventsByType("ORDER_CREATED"));
        assertTrue(notif.getNotifications().isEmpty());
    }

    @Test
    @DisplayName("History view cannot be modified by callers")
    void testHistoryIsUnmodifiable() {
        order.createOrder(broker, "ORD-1", 1.0);
        assertThrows(UnsupportedOperationException.class, () -> broker.getHistory().clear());
        assertEquals(3, broker.getHistory().size());
    }
}
