import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

/**
 * Tests for the v1-basic track of restaurant-management (Java).
 *
 * v1 covers the core flow: tables, menu, orders and bills. Reservations
 * are a v2 addition; waitlist and kitchen display exist only in Python v3
 * (the Java versions have neither - see RestaurantV3Test).
 *
 * The previous version of this file did not compile against any Java
 * version: it used WaitlistEntry and KitchenDisplay, which only exist in
 * the Python v3 track. This rewrite is v1-only and compiles against
 * v1-basic. All classes are in the default package.
 */
public class RestaurantTest {

    private RestaurantService restaurant;

    @BeforeEach
    void setUp() {
        restaurant = new RestaurantService();
        restaurant.addTable("T1", 2);
        restaurant.addTable("T2", 4);
        restaurant.addTable("T3", 6);
        restaurant.addMenuItem("A1", "Appetizer", 10.0, MenuCategory.APPETIZER);
        restaurant.addMenuItem("M1", "Main", 25.0, MenuCategory.MAIN_COURSE);
        restaurant.addMenuItem("D1", "Dessert", 8.0, MenuCategory.DESSERT);
    }

    @Test
    void tableManagement() {
        Table table = restaurant.getTable("T1");
        assertNotNull(table);
        assertEquals(2, table.getCapacity());
        assertEquals(TableStatus.AVAILABLE, table.getStatus());
    }

    @Test
    void seatPartyMarksTableOccupied() {
        assertTrue(restaurant.seatParty("T2", 4));
        assertEquals(TableStatus.OCCUPIED, restaurant.getTable("T2").getStatus());
        // Already occupied: cannot seat again.
        assertFalse(restaurant.seatParty("T2", 2));
    }

    @Test
    void seatPartyRejectsOversizedAndUnknown() {
        assertFalse(restaurant.seatParty("T1", 5)); // capacity 2
        assertFalse(restaurant.seatParty("NOPE", 1));
    }

    @Test
    void availableTablesShrinkAfterSeating() {
        assertEquals(2, restaurant.getAvailableTables(4).size()); // T2 and T3
        restaurant.seatParty("T2", 4);
        List<Table> available = restaurant.getAvailableTables(4);
        assertEquals(1, available.size());
        assertEquals("T3", available.get(0).getId());
    }

    @Test
    void v1CannotSeatAReservedTable() {
        // Pinned as current behavior, contrast with v2/v3: v1
        // canAccommodate requires AVAILABLE, so a RESERVED table cannot be
        // seated directly.
        restaurant.getTable("T1").setStatus(TableStatus.RESERVED);
        assertFalse(restaurant.seatParty("T1", 2));
    }

    @Test
    void menuByCategorySkipsUnavailable() {
        assertEquals(1, restaurant.getMenuByCategory(MenuCategory.MAIN_COURSE).size());
        restaurant.getMenuItem("M1").setAvailable(false);
        assertEquals(0, restaurant.getMenuByCategory(MenuCategory.MAIN_COURSE).size());
    }

    @Test
    void createOrderRequiresAnOccupiedTable() {
        // Edge case: ordering before seating is rejected.
        assertNull(restaurant.createOrder("T1"));
        assertNull(restaurant.createOrder("NOPE"));

        restaurant.seatParty("T1", 2);
        Order order = restaurant.createOrder("T1");
        assertNotNull(order);
        assertEquals("ORD-1", order.getId());
        assertEquals(OrderStatus.PLACED, order.getStatus());
        assertSame(order, restaurant.getTable("T1").getCurrentOrder());
    }

    @Test
    void addItemsAndTotal() {
        restaurant.seatParty("T1", 2);
        Order order = restaurant.createOrder("T1");

        assertTrue(restaurant.addItemToOrder(order.getId(), "A1", 2, null));
        assertTrue(restaurant.addItemToOrder(order.getId(), "M1", 2, "no salt"));
        // 2 * 10 + 2 * 25 = 70
        assertEquals(70.0, order.getTotal(), 0.001);
        assertEquals(2, order.getItems().size());
    }

    @Test
    void addItemRejectsUnknownOrUnavailable() {
        restaurant.seatParty("T1", 2);
        Order order = restaurant.createOrder("T1");

        assertFalse(restaurant.addItemToOrder("NOPE", "A1", 1, null));
        assertFalse(restaurant.addItemToOrder(order.getId(), "NOPE", 1, null));
        restaurant.getMenuItem("A1").setAvailable(false);
        assertFalse(restaurant.addItemToOrder(order.getId(), "A1", 1, null));
    }

    @Test
    void orderWorkflow() {
        restaurant.seatParty("T1", 2);
        Order order = restaurant.createOrder("T1");
        restaurant.addItemToOrder(order.getId(), "M1", 1, null);

        assertEquals(OrderStatus.PLACED, order.getStatus());
        restaurant.updateOrderStatus(order.getId(), OrderStatus.PREPARING);
        assertEquals(OrderStatus.PREPARING, order.getStatus());
        restaurant.updateOrderStatus(order.getId(), OrderStatus.READY);
        assertEquals(OrderStatus.READY, order.getStatus());
        restaurant.updateOrderStatus(order.getId(), OrderStatus.SERVED);
        assertEquals(OrderStatus.SERVED, order.getStatus());
    }

    private Order makeOrderWithTwoMains() {
        restaurant.seatParty("T1", 2);
        Order order = restaurant.createOrder("T1");
        restaurant.addItemToOrder(order.getId(), "M1", 2, null);
        return order;
    }

    @Test
    void billMath() {
        Order order = makeOrderWithTwoMains();
        Bill bill = restaurant.generateBill(order.getId(), 0.10);

        assertNotNull(bill);
        assertEquals(50.0, bill.getSubtotal(), 0.001);
        assertEquals(5.0, bill.getTax(), 0.001);
        assertEquals(55.0, bill.getTotal(), 0.001);
        assertFalse(bill.isPaid());
    }

    @Test
    void generateBillTwiceReturnsNull() {
        Order order = makeOrderWithTwoMains();
        assertNotNull(restaurant.generateBill(order.getId(), 0.10));
        // Edge case: a BILLED order cannot be billed again.
        restaurant.updateOrderStatus(order.getId(), OrderStatus.BILLED);
        assertNull(restaurant.generateBill(order.getId(), 0.10));
    }

    @Test
    void payBillFreesTheTable() {
        Order order = makeOrderWithTwoMains();
        Bill bill = restaurant.generateBill(order.getId(), 0.10);

        assertTrue(restaurant.payBill(bill.getId(), 10.0));
        assertTrue(bill.isPaid());
        assertEquals(10.0, bill.getTip(), 0.001);
        assertEquals(65.0, bill.getTotal(), 0.001);
        assertEquals(OrderStatus.COMPLETED, order.getStatus());

        Table table = restaurant.getTable("T1");
        assertEquals(TableStatus.AVAILABLE, table.getStatus());
        assertNull(table.getCurrentOrder());

        // Edge case: paying twice is rejected.
        assertFalse(restaurant.payBill(bill.getId(), 5.0));
    }
}
