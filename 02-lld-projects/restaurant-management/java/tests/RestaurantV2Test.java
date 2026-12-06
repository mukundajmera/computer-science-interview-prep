import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Tests for the v2-extended track of restaurant-management (Java).
 *
 * v2 adds reservations, modifiable and cancellable order items with their
 * own ids, and bill splitting (even and by amount). All classes are in the
 * default package; this file is compiled against v2-extended only.
 */
public class RestaurantV2Test {

    private RestaurantService restaurant;

    @BeforeEach
    void setUp() {
        restaurant = new RestaurantService();
        restaurant.addTable("T1", 2);
        restaurant.addTable("T2", 4);
        restaurant.addMenuItem("A1", "Appetizer", 10.0, MenuCategory.APPETIZER);
        restaurant.addMenuItem("M1", "Main", 25.0, MenuCategory.MAIN_COURSE);
    }

    private Order makeSeatedOrder() {
        restaurant.seatParty("T1", 2);
        return restaurant.createOrder("T1");
    }

    // ==================== Order items ====================

    @Test
    void addItemToOrderReturnsTheItemWithAnId() {
        Order order = makeSeatedOrder();
        OrderItem item = restaurant.addItemToOrder(order.getId(), "M1", 2, "no salt");

        assertNotNull(item);
        assertEquals("ORD-1-I1", item.getId());
        assertEquals(2, item.getQuantity());
        assertFalse(item.isCancelled());
        assertEquals(50.0, item.getSubtotal(), 0.001);

        // Unknown order, unknown item or unavailable item: null.
        assertNull(restaurant.addItemToOrder("NOPE", "M1", 1, null));
        assertNull(restaurant.addItemToOrder(order.getId(), "NOPE", 1, null));
    }

    @Test
    void modifyOrderItemChangesQuantityAndNotes() {
        Order order = makeSeatedOrder();
        OrderItem item = restaurant.addItemToOrder(order.getId(), "M1", 2, null);

        assertTrue(restaurant.modifyOrderItem(order.getId(), item.getId(), 3, "extra spicy"));
        assertEquals(3, item.getQuantity());
        assertEquals("extra spicy", item.getNotes());
        assertEquals(75.0, order.getTotal(), 0.001);
    }

    @Test
    void modifyOrderItemOnlyWorksWhilePlaced() {
        Order order = makeSeatedOrder();
        OrderItem item = restaurant.addItemToOrder(order.getId(), "M1", 2, null);

        restaurant.updateOrderStatus(order.getId(), OrderStatus.PREPARING);
        // Edge case: once the kitchen has the order, items are locked.
        assertFalse(restaurant.modifyOrderItem(order.getId(), item.getId(), 5, null));
        assertEquals(2, item.getQuantity());
    }

    @Test
    void cancellingAnItemRemovesItFromTheTotal() {
        Order order = makeSeatedOrder();
        OrderItem a1 = restaurant.addItemToOrder(order.getId(), "A1", 1, null);
        restaurant.addItemToOrder(order.getId(), "M1", 1, null);

        assertTrue(restaurant.cancelOrderItem(order.getId(), a1.getId()));
        assertTrue(a1.isCancelled());
        assertEquals(0.0, a1.getSubtotal(), 0.001);
        assertEquals(1, order.getActiveItems().size());
        // Total counts only the active main: 25.
        assertEquals(25.0, order.getTotal(), 0.001);

        // Zero-quantity modify is the same cancellation.
        OrderItem m1 = order.getActiveItems().get(0);
        assertTrue(restaurant.modifyOrderItem(order.getId(), m1.getId(), 0, null));
        assertTrue(m1.isCancelled());
        assertEquals(0, order.getActiveItems().size());
    }

    // ==================== Reservations ====================

    @Test
    void makeReservationAssignsAndConfirms() {
        Reservation res = restaurant.makeReservation(
                "John", "555-1234", 4, LocalDateTime.now().plusHours(2));

        assertEquals("RES-1", res.getId());
        assertTrue(res.isConfirmed());
        assertNotNull(res.getAssignedTable());
        assertEquals(TableStatus.RESERVED, res.getAssignedTable().getStatus());
        assertSame(res, restaurant.getReservation(res.getId()));
    }

    @Test
    void cancelReservationFreesTheTable() {
        Reservation res = restaurant.makeReservation(
                "John", "555-1234", 2, LocalDateTime.now().plusHours(2));
        Table assigned = res.getAssignedTable();

        restaurant.cancelReservation(res.getId());
        assertTrue(res.isCancelled());
        assertEquals(TableStatus.AVAILABLE, assigned.getStatus());
        // Cancelled reservations drop off the per-date listing.
        assertEquals(0, restaurant.getReservationsForDate(
                res.getDateTime().toLocalDate()).size());
    }

    @Test
    void getReservationsForDateFiltersByDay() {
        LocalDateTime tomorrow = LocalDateTime.now().plusDays(1);
        Reservation res = restaurant.makeReservation("John", "555-1234", 2, tomorrow);
        restaurant.makeReservation("Jane", "555-5678", 2, tomorrow.plusDays(5));

        List<Reservation> forDay = restaurant.getReservationsForDate(tomorrow.toLocalDate());
        assertEquals(1, forDay.size());
        assertSame(res, forDay.get(0));
    }

    @Test
    void isAvailableAtIgnoresItsArgument() {
        // Pinned as current behavior: the time parameter is never used.
        Table table = restaurant.getTable("T1");
        assertTrue(table.isAvailableAt(LocalDateTime.now().plusYears(1)));
        table.setStatus(TableStatus.OCCUPIED);
        assertFalse(table.isAvailableAt(LocalDateTime.now().plusYears(1)));
        assertFalse(table.isAvailableAt(LocalDateTime.now().minusYears(1)));
    }

    @Test
    void seatPartySeatsAReservedTable() {
        // v2 relaxes seating: RESERVED tables can be seated (v1 cannot).
        restaurant.getTable("T1").setStatus(TableStatus.RESERVED);
        assertTrue(restaurant.seatParty("T1", 2));
        assertEquals(TableStatus.OCCUPIED, restaurant.getTable("T1").getStatus());
    }

    // ==================== Bill splitting ====================

    @Test
    void splitEvenlyDividesTheTotal() {
        Order order = makeSeatedOrder();
        restaurant.addItemToOrder(order.getId(), "M1", 4, null);

        Bill bill = restaurant.generateBill(order.getId(), 0.10);
        bill.setTip(20.0);
        bill.splitEvenly(4);

        Map<String, Double> splits = bill.getSplits();
        assertEquals(4, splits.size());
        // (100 + 10 + 20) / 4 = 32.5 per person
        for (double amount : splits.values()) {
            assertEquals(32.5, amount, 0.001);
        }
    }

    @Test
    void splitByAmountNamesEachShare() {
        Order order = makeSeatedOrder();
        restaurant.addItemToOrder(order.getId(), "M1", 2, null);

        Bill bill = restaurant.generateBill(order.getId(), 0.10);
        bill.splitByAmount("John", 30.0);
        bill.splitByAmount("Jane", 25.0);

        Map<String, Double> splits = bill.getSplits();
        assertEquals(30.0, splits.get("John"), 0.001);
        assertEquals(25.0, splits.get("Jane"), 0.001);
    }

    @Test
    void splitEvenlyZeroWaysLeavesNoSplits() {
        // Pinned as current behavior (edge case): splitEvenly(0) divides
        // by zero into an unused variable and records no splits; no
        // exception is raised.
        Order order = makeSeatedOrder();
        restaurant.addItemToOrder(order.getId(), "M1", 1, null);
        Bill bill = restaurant.generateBill(order.getId(), 0.10);
        bill.splitEvenly(0);
        assertEquals(0, bill.getSplits().size());
    }

    @Test
    void aReservedTableIsNotReservedAgain() {
        Reservation first = restaurant.makeReservation(
                "John", "555-1234", 2, LocalDateTime.now().plusHours(2));
        Reservation second = restaurant.makeReservation(
                "Jane", "555-5678", 2, LocalDateTime.now().plusHours(4));

        assertTrue(second.isConfirmed());
        assertNotSame(first.getAssignedTable(), second.getAssignedTable());
        assertEquals("T2", second.getAssignedTable().getId());
    }

    @Test
    void whenEveryFittingTableIsReservedTheReservationIsNotConfirmed() {
        restaurant.makeReservation("A", "1", 4, LocalDateTime.now().plusHours(2));
        Reservation second = restaurant.makeReservation("B", "2", 4, LocalDateTime.now().plusHours(3));
        assertFalse(second.isConfirmed());
        assertNull(second.getAssignedTable());
    }

    @Test
    void aCancelledReservationsTableCanBeReservedAgain() {
        // Regression guard (passes on old code too).
        Reservation first = restaurant.makeReservation("A", "1", 4, LocalDateTime.now().plusHours(2));
        restaurant.cancelReservation(first.getId());
        Reservation second = restaurant.makeReservation("B", "2", 4, LocalDateTime.now().plusHours(3));
        assertSame(first.getAssignedTable(), second.getAssignedTable());
        assertTrue(second.isConfirmed());
    }

    @Test
    void cancellingTwiceDoesNotFreeATableReservedBySomeoneElse() {
        Reservation first = restaurant.makeReservation("A", "1", 4, LocalDateTime.now().plusHours(2));
        restaurant.cancelReservation(first.getId());
        Reservation second = restaurant.makeReservation("B", "2", 4, LocalDateTime.now().plusHours(3));
        restaurant.cancelReservation(first.getId());
        assertEquals(TableStatus.RESERVED, second.getAssignedTable().getStatus());
    }

    @Test
    void cancellingAReservationDoesNotFreeATableThatIsNowOccupied() {
        Reservation res = restaurant.makeReservation("A", "1", 2, LocalDateTime.now().plusHours(2));
        assertTrue(restaurant.seatParty("T1", 2));
        restaurant.cancelReservation(res.getId());
        assertEquals(TableStatus.OCCUPIED, restaurant.getTable("T1").getStatus());
    }

    @Test
    void isAvailableAtIsFalseForAReservedTable() {
        Table table = restaurant.getTable("T1");
        table.setStatus(TableStatus.RESERVED);
        assertFalse(table.isAvailableAt(LocalDateTime.now()));
        table.setStatus(TableStatus.AVAILABLE);
        assertTrue(table.isAvailableAt(LocalDateTime.now()));
    }

    @Test
    void cancellingAFulfilledReservationDoesNotFreeALaterReservationsTable() {
        Reservation a = restaurant.makeReservation("A", "1", 2, LocalDateTime.now().plusHours(2));
        assertEquals("T1", a.getAssignedTable().getId());
        assertTrue(restaurant.seatParty("T1", 2));
        Order order = restaurant.createOrder("T1");
        restaurant.addItemToOrder(order.getId(), "M1", 1, null);
        Bill bill = restaurant.generateBill(order.getId(), 0.10);
        assertTrue(restaurant.payBill(bill.getId(), bill.getTotal()));
        Reservation b = restaurant.makeReservation("B", "2", 2, LocalDateTime.now().plusHours(5));
        assertEquals("T1", b.getAssignedTable().getId());

        restaurant.cancelReservation(a.getId());

        assertEquals(TableStatus.RESERVED, restaurant.getTable("T1").getStatus());
        // T2 (capacity 4) is also free for a party of 2, so book it out, then a third party cannot get T1.
        restaurant.makeReservation("X", "9", 4, LocalDateTime.now().plusHours(6));
        Reservation c = restaurant.makeReservation("C", "3", 2, LocalDateTime.now().plusHours(7));
        assertFalse(c.isConfirmed());
        assertNull(c.getAssignedTable());
    }

    @Test
    void cancellingTheCurrentReservationStillFreesTheTable() {
        // Regression guard (passes on old code too).
        Reservation a = restaurant.makeReservation("A", "1", 2, LocalDateTime.now().plusHours(2));
        restaurant.cancelReservation(a.getId());
        assertEquals(TableStatus.AVAILABLE, a.getAssignedTable().getStatus());
    }
}
