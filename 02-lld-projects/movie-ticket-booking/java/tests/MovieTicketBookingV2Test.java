import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

/**
 * Tests for the v2-extended track of the movie ticket booking example.
 * v2 is v1 plus snack add-ons (SnackConcession, Booking.addSnack, BookingSystem.addSnackToBooking).
 * Compile with the v2-extended folder only: all three versions use the default package.
 */
class MovieTicketBookingV2Test {

    private BookingSystem system;
    private Show show;

    @BeforeEach
    void setUp() {
        system = new BookingSystem();
        show = system.createShow("SH1", movie(), Screen.createStandardScreen("S1", "Screen 1", 1, 1, 1, 3), new Date(0L));
    }

    private Booking pending(String... seats) {
        system.lockSeats("SH1", ids(seats), "u1");
        return system.createBooking("SH1", ids(seats), "u1");
    }

    // ---- helpers
    private static void setField(Object target, String name, Object value) {
        try {
            java.lang.reflect.Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static Object getField(Object target, String name) {
        try {
            java.lang.reflect.Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(target);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** Moves a lock into the past so it counts as expired, without sleeping. */
    private static void ageLock(ShowSeat seat, long millisAgo) {
        setField(seat, "lockedAt", System.currentTimeMillis() - millisAgo);
    }

    private static String captureOut(Runnable r) {
        java.io.PrintStream old = System.out;
        java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
        System.setOut(new java.io.PrintStream(buf));
        try {
            r.run();
        } finally {
            System.setOut(old);
        }
        return buf.toString();
    }

    private static Movie movie() {
        return new Movie("M1", "Avengers", 180, "Action");
    }

    private static Show show(int vip, int premium, int regular, int perRow) {
        return new Show("SH1", movie(), Screen.createStandardScreen("S1", "Screen 1", vip, premium, regular, perRow),
                new Date(0L));
    }

    private static List<String> ids(String... s) {
        return new ArrayList<>(Arrays.asList(s));
    }

    // ---- snack catalogue
    @Test
    void snackPricesAndNames() {
        assertEquals(7.00, SnackConcession.POPCORN.getPrice(), 0.001);
        assertEquals(4.00, SnackConcession.SODA.getPrice(), 0.001);
        assertEquals(8.50, SnackConcession.NACHOS.getPrice(), 0.001);
        assertEquals(10.00, SnackConcession.COMBO_MEAL.getPrice(), 0.001);
        assertEquals("Large Popcorn", SnackConcession.POPCORN.getDisplayName());
        assertEquals("Large Popcorn ($7.00)", SnackConcession.POPCORN.toString());
        assertEquals("Loaded Nachos ($8.50)", SnackConcession.NACHOS.toString());
    }

    @Test
    void comboMealCostsLessThanItsPartsWouldSuggest() {
        // Pinned as current behavior: the combo is described as popcorn plus soda and priced at 10.00,
        // while the two items separately cost 11.00.
        assertEquals(10.00, SnackConcession.COMBO_MEAL.getPrice(), 0.001);
        assertTrue(SnackConcession.COMBO_MEAL.getPrice()
                < SnackConcession.POPCORN.getPrice() + SnackConcession.SODA.getPrice());
    }

    // ---- booking snacks
    @Test
    void newBookingHasNoSnacks() {
        Booking b = pending("A1");
        assertEquals(0, b.getSnacks().size());
        assertEquals(20.0, b.getTotalAmount(), 0.001);
    }

    @Test
    void addSnackRaisesTheTotal() {
        Booking b = pending("A1");
        b.addSnack(SnackConcession.POPCORN);
        b.addSnack(SnackConcession.SODA);
        assertEquals(31.0, b.getTotalAmount(), 0.001);
        assertEquals(2, b.getSnacks().size());
        assertEquals(SnackConcession.POPCORN, b.getSnacks().get(0));
    }

    @Test
    void sameSnackCanBeAddedTwiceAndIsCountedTwice() {
        Booking b = pending("A1");
        b.addSnack(SnackConcession.NACHOS);
        b.addSnack(SnackConcession.NACHOS);
        assertEquals(37.0, b.getTotalAmount(), 0.001);
    }

    @Test
    void snackListIsReadOnly() {
        Booking b = pending("A1");
        assertThrows(UnsupportedOperationException.class, () -> b.getSnacks().add(SnackConcession.SODA));
        assertEquals(0, b.getSnacks().size());
    }

    @Test
    void addNullSnackThrows() {
        // Pinned as current behavior: no null check, and the null is added to the list before the
        // price lookup throws, so the booking is left holding a null snack.
        Booking b = pending("A1");
        assertThrows(NullPointerException.class, () -> b.addSnack(null));
        assertEquals(1, b.getSnacks().size());
        assertNull(b.getSnacks().get(0));
        assertEquals(20.0, b.getTotalAmount(), 0.001);
    }

    @Test
    void bookingStringListsSnackAddOns() {
        Booking b = pending("A1");
        assertFalse(b.toString().contains("Snack Add-ons"));
        b.addSnack(SnackConcession.POPCORN);
        String text = b.toString();
        assertTrue(text.contains("Snack Add-ons: Large Popcorn ($7.00)"));
        assertTrue(text.contains("Total: $27.00"));
    }

    // ---- system snacks
    @Test
    void addSnackToPendingBooking() {
        Booking b = pending("A1");
        assertTrue(system.addSnackToBooking(b.getId(), SnackConcession.COMBO_MEAL));
        assertEquals(30.0, b.getTotalAmount(), 0.001);
    }

    @Test
    void addSnackToUnknownBookingIsFalse() {
        assertFalse(system.addSnackToBooking("BK99", SnackConcession.SODA));
    }

    @Test
    void addSnackToConfirmedBookingIsRefused() {
        Booking b = pending("A1");
        system.confirmBooking(b.getId());
        assertFalse(system.addSnackToBooking(b.getId(), SnackConcession.SODA));
        assertEquals(20.0, b.getTotalAmount(), 0.001);
    }

    @Test
    void addSnackToCancelledBookingIsRefused() {
        Booking b = pending("A1");
        system.cancelBooking(b.getId());
        assertFalse(system.addSnackToBooking(b.getId(), SnackConcession.SODA));
        assertEquals(20.0, b.getTotalAmount(), 0.001);
    }

    @Test
    void confirmingKeepsTheSnackTotal() {
        Booking b = pending("A1");
        system.addSnackToBooking(b.getId(), SnackConcession.POPCORN);
        assertTrue(system.confirmBooking(b.getId()));
        assertEquals(27.0, b.getTotalAmount(), 0.001);
        assertEquals(BookingStatus.CONFIRMED, b.getStatus());
    }

    // ---- v1 rules still hold in v2
    @Test
    void seatLockExpiresAfterTenMinutes() {
        ShowSeat ss = new ShowSeat(new Seat("A1", "A", 1, SeatType.VIP), 20.0);
        ss.lock("u1");
        ageLock(ss, 9L * 60 * 1000);
        assertFalse(ss.isAvailable());
        ageLock(ss, 10L * 60 * 1000 + 5000);
        assertTrue(ss.isAvailable());
    }

    @Test
    void lockSeatsIsAllOrNothing() {
        assertTrue(show.lockSeats(ids("A1", "A2"), "u1"));
        assertFalse(show.lockSeats(ids("A3", "A2"), "u2"));
        assertTrue(show.getShowSeat("A3").isAvailable());
        assertFalse(show.lockSeats(ids("A3", "Z9"), "u2"));
    }

    @Test
    void bookSeatsCanStillBookSomeAndThenFail() {
        // Pinned as current behavior (same as v1).
        show.lockSeats(ids("A1"), "u1");
        show.lockSeats(ids("A2"), "u2");
        assertFalse(show.bookSeats(ids("A1", "A2"), "u1"));
        assertEquals(SeatStatus.BOOKED, show.getShowSeat("A1").getStatus());
    }

    @Test
    void createBookingNeedsSeatsLockedByTheSameUser() {
        assertNull(system.createBooking("SH1", ids("A1"), "u1"));
        system.lockSeats("SH1", ids("A1"), "u1");
        assertNull(system.createBooking("SH1", ids("A1"), "u2"));
        assertEquals("BK1", system.createBooking("SH1", ids("A1"), "u1").getId());
    }

    @Test
    void confirmAndCancelFlow() {
        Booking b = pending("A1");
        assertTrue(system.confirmBooking(b.getId()));
        assertFalse(system.confirmBooking(b.getId()));
        assertFalse(system.confirmBooking("BK99"));
        assertEquals(SeatStatus.BOOKED, show.getShowSeat("A1").getStatus());
    }

    @Test
    void cancelAfterConfirmStillFreesABookedSeat() {
        // Pinned as current behavior (same as v1): cancelBooking takes only an id and ignores the status.
        Booking b = pending("A1");
        system.confirmBooking(b.getId());
        assertTrue(system.cancelBooking(b.getId()));
        assertEquals(SeatStatus.AVAILABLE, show.getShowSeat("A1").getStatus());
        assertFalse(system.cancelBooking("BK99"));
    }

    @Test
    void v2HasNoSearchStatsOrSingletonApi() {
        for (java.lang.reflect.Method m : BookingSystem.class.getDeclaredMethods()) {
            String n = m.getName();
            assertFalse(n.equals("searchMovies") || n.equals("getSystemStats") || n.equals("createNewInstance")
                    || n.equals("shutdown") || n.equals("getUserBookings"));
        }
    }

    // ---- seat unlock owner check (Booking.cancel frees only seats the booking's user holds) ----

    @Test
    void cancelLeavesASeatNowLockedByAnotherUser() {
        system.lockSeats("SH1", ids("A1"), "u1");
        Booking b = system.createBooking("SH1", ids("A1"), "u1");
        show.unlockSeats(ids("A1"));
        assertTrue(show.lockSeats(ids("A1"), "u2"));
        assertTrue(system.cancelBooking(b.getId()));
        assertEquals(BookingStatus.CANCELLED, b.getStatus());
        assertEquals(SeatStatus.LOCKED, show.getShowSeat("A1").getStatus());
        assertEquals("u2", show.getShowSeat("A1").getLockedBy());
    }

    @Test
    void cancelLeavesASeatNowBookedByAnotherUser() {
        system.lockSeats("SH1", ids("A1"), "u1");
        Booking b = system.createBooking("SH1", ids("A1"), "u1");
        show.unlockSeats(ids("A1"));
        system.lockSeats("SH1", ids("A1"), "u2");
        Booking other = system.createBooking("SH1", ids("A1"), "u2");
        assertTrue(system.confirmBooking(other.getId()));
        assertTrue(system.cancelBooking(b.getId()));
        assertEquals(SeatStatus.BOOKED, show.getShowSeat("A1").getStatus());
        assertEquals("u2", show.getShowSeat("A1").getLockedBy());
    }

    @Test
    void cancelFreesOnlyTheSeatsTheUserStillHolds() {
        system.lockSeats("SH1", ids("A1", "A2"), "u1");
        Booking b = system.createBooking("SH1", ids("A1", "A2"), "u1");
        show.unlockSeats(ids("A1"));
        show.lockSeats(ids("A1"), "u2");
        assertTrue(system.cancelBooking(b.getId()));
        assertEquals("u2", show.getShowSeat("A1").getLockedBy());
        assertTrue(show.getShowSeat("A2").isAvailable());
    }

    @Test
    void cancelFreesTheUsersOwnLockedSeatGuard() {
        // Regression guard: passes on old code too.
        system.lockSeats("SH1", ids("A1"), "u1");
        Booking b = system.createBooking("SH1", ids("A1"), "u1");
        assertTrue(system.cancelBooking(b.getId()));
        assertTrue(show.getShowSeat("A1").isAvailable());
    }

    @Test
    void cancelFreesTheUsersOwnBookedSeatGuard() {
        // Regression guard: passes on old code too.
        system.lockSeats("SH1", ids("A1"), "u1");
        Booking b = system.createBooking("SH1", ids("A1"), "u1");
        assertTrue(system.confirmBooking(b.getId()));
        assertTrue(system.cancelBooking(b.getId()));
        assertTrue(show.getShowSeat("A1").isAvailable());
    }

    @Test
    void releaseIfHeldByOnlyFreesTheHolder() {
        ShowSeat s = show.getShowSeat("A1");
        assertFalse(s.releaseIfHeldBy("u1"));
        show.lockSeats(ids("A1"), "u1");
        assertFalse(s.releaseIfHeldBy("u2"));
        assertEquals(SeatStatus.LOCKED, s.getStatus());
        assertTrue(s.releaseIfHeldBy("u1"));
        assertTrue(s.isAvailable());
    }
}
