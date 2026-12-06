import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

/**
 * Tests for the v3-optimized track of restaurant-management (Java).
 *
 * Pinned as current behavior: Java v3-optimized is a byte-identical copy
 * of v2-extended (verified with diff -rq; the task file lists it as a
 * known copy). Unlike the Python v3 track, the Java versions have no
 * waitlist or kitchen display at all. These tests load the v3 folder, pin
 * the v2-identical behavior and pin the absence of the Python-only
 * classes. When Java v3 gains its own features these tests should be
 * replaced with real v3 tests. All classes are in the default package;
 * this file is compiled against v3-optimized only.
 */
public class RestaurantV3Test {

    private RestaurantService restaurant;

    @BeforeEach
    void setUp() {
        restaurant = new RestaurantService();
        restaurant.addTable("T1", 2);
        restaurant.addTable("T2", 4);
        restaurant.addMenuItem("M1", "Main", 25.0, MenuCategory.MAIN_COURSE);
    }

    @Test
    void coreFlowMatchesV2() {
        // Ordering before seating is rejected, like v1/v2.
        assertNull(restaurant.createOrder("T1"));

        assertTrue(restaurant.seatParty("T1", 2));
        Order order = restaurant.createOrder("T1");
        assertEquals("ORD-1", order.getId());

        OrderItem item = restaurant.addItemToOrder(order.getId(), "M1", 2, null);
        assertNotNull(item);
        assertEquals("ORD-1-I1", item.getId());
        assertEquals(50.0, order.getTotal(), 0.001);

        Bill bill = restaurant.generateBill(order.getId(), 0.10);
        assertEquals(55.0, bill.getTotal(), 0.001);
        assertTrue(restaurant.payBill(bill.getId(), 10.0));
        assertEquals(OrderStatus.COMPLETED, order.getStatus());
        assertEquals(TableStatus.AVAILABLE, restaurant.getTable("T1").getStatus());
    }

    @Test
    void reservationFlowMatchesV2() {
        Reservation res = restaurant.makeReservation(
                "John", "555-1234", 2, LocalDateTime.now().plusHours(2));
        assertTrue(res.isConfirmed());
        assertEquals(TableStatus.RESERVED, res.getAssignedTable().getStatus());

        // A second reservation gets a different table (no double booking), as in v2.
        Reservation second = restaurant.makeReservation(
                "Jane", "555-5678", 2, LocalDateTime.now().plusHours(4));
        assertTrue(second.isConfirmed());
        assertNotSame(res.getAssignedTable(), second.getAssignedTable());

        restaurant.cancelReservation(res.getId());
        assertEquals(TableStatus.AVAILABLE, res.getAssignedTable().getStatus());
    }

    @Test
    void billSplittingMatchesV2() {
        restaurant.seatParty("T2", 4);
        Order order = restaurant.createOrder("T2");
        restaurant.addItemToOrder(order.getId(), "M1", 4, null);

        Bill bill = restaurant.generateBill(order.getId(), 0.10);
        bill.setTip(20.0);
        bill.splitEvenly(4);
        // (100 + 10 + 20) / 4 = 32.5 per person
        assertEquals(32.5, bill.getSplits().get("Person 1"), 0.001);

        bill.splitByAmount("John", 65.0);
        assertEquals(65.0, bill.getSplits().get("John"), 0.001);
    }

    @Test
    void javaHasNoWaitlistOrKitchenDisplay() {
        // Pinned as current behavior: WaitlistEntry and KitchenDisplay
        // exist only in the Python v3 track. The old unmarked
        // RestaurantTest.java referenced them and never compiled.
        assertThrows(ClassNotFoundException.class, () -> Class.forName("WaitlistEntry"));
        assertThrows(ClassNotFoundException.class, () -> Class.forName("KitchenDisplay"));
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
    void anOccupiedTableIsNotReserved() {
        assertTrue(restaurant.seatParty("T1", 2));
        Reservation res = restaurant.makeReservation("A", "1", 2, LocalDateTime.now().plusHours(2));
        assertTrue(res.isConfirmed());
        assertEquals("T2", res.getAssignedTable().getId());
        assertEquals(TableStatus.OCCUPIED, restaurant.getTable("T1").getStatus());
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
        assertTrue(a.isCancelled());
        assertEquals(TableStatus.AVAILABLE, a.getAssignedTable().getStatus());
    }
}
