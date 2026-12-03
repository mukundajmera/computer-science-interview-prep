import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

class CheckoutFacadeV2Test {

    private InventoryService inventory;
    private CheckoutFacade facade;

    @BeforeEach
    void setUp() {
        inventory = new InventoryService(Map.of("book", 2));
        facade = new CheckoutFacade(inventory, new CheckoutPaymentService(),
            new ShippingService(), new NotificationService());
    }

    private OrderConfirmation order(String item, int quantity, double price, String token,
                                    String address, String email) {
        return facade.placeOrder(item, quantity, price, token, address, email);
    }

    @Test
    @DisplayName("placeOrder returns a confirmation and reserves stock")
    void testPlaceOrder() {
        OrderConfirmation c = order("book", 1, 20.0, "tok", "10 Main St", "reader@example.com");
        assertEquals("order-book-1", c.getOrderId());
        assertEquals("ship-book-1", c.getShipmentId());
        assertEquals(1, inventory.available("book"));
    }

    @Test
    @DisplayName("Total is price times quantity plus the flat shipping fee")
    void testTotal() {
        OrderConfirmation c = order("book", 2, 10.0, "tok", "10 Main St", "reader@example.com");
        // 2 * 10.00 + 5.00 shipping = 25.00, charged as 2500 cents
        assertEquals(25.0, c.getTotal(), 0.0001);
        assertEquals("pay-2500", c.getPaymentId());
    }

    @Test
    @DisplayName("Out-of-stock request is rejected and stock is unchanged")
    void testOutOfStock() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> order("book", 3, 20.0, "tok", "10 Main St", "reader@example.com"));
        assertTrue(error.getMessage().contains("Insufficient stock for book"));
        assertEquals(2, inventory.available("book"));
    }

    @Test
    @DisplayName("Unknown item counts as zero stock")
    void testUnknownItem() {
        assertEquals(0, inventory.available("ghost"));
        assertThrows(IllegalArgumentException.class,
            () -> order("ghost", 1, 1.0, "tok", "10 Main St", "reader@example.com"));
    }

    @Test
    @DisplayName("Non-positive quantity is rejected before touching stock")
    void testBadQuantity() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> order("book", 0, 20.0, "tok", "10 Main St", "reader@example.com"));
        assertTrue(error.getMessage().contains("quantity must be positive"));
        assertEquals(2, inventory.available("book"));
    }

    @Test
    @DisplayName("Blank address fails after stock was reserved")
    void testBlankAddress() {
        // Pinned as current behavior: the facade reserves stock first and has no rollback.
        assertThrows(IllegalArgumentException.class,
            () -> order("book", 1, 20.0, "tok", " ", "reader@example.com"));
        assertEquals(1, inventory.available("book"));
    }

    @Test
    @DisplayName("Missing card token is rejected")
    void testMissingToken() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> order("book", 1, 20.0, null, "10 Main St", "reader@example.com"));
        assertTrue(error.getMessage().contains("cardToken is required"));
    }

    @Test
    @DisplayName("Invalid email is rejected")
    void testBadEmail() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> order("book", 1, 20.0, "tok", "10 Main St", "not-an-email"));
        assertTrue(error.getMessage().contains("valid email is required"));
    }
}
