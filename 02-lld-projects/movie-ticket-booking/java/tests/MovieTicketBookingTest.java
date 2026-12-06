import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

/**
 * Tests for the v1-basic track of the movie ticket booking example.
 * v2 and v3 have their own marker files (MovieTicketBookingV2Test and MovieTicketBookingV3Test).
 * Compile with the v1-basic folder only: all three versions use the default package.
 */
class MovieTicketBookingTest {

    private BookingSystem system;
    private Show show;

    @BeforeEach
    void setUp() {
        system = new BookingSystem();
        show = system.createShow("SH1", movie(), Screen.createStandardScreen("S1", "Screen 1", 1, 1, 1, 3), new Date(0L));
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

    // ---- entities
    @Test
    void movieKeepsItsProperties() {
        Movie m = movie();
        assertEquals("M1", m.getId());
        assertEquals("Avengers", m.getTitle());
        assertEquals(180, m.getDurationMinutes());
        assertEquals("Action", m.getGenre());
        assertEquals("Avengers (Action, 180 min)", m.toString());
    }

    @Test
    void standardScreenLayoutFollowsRowTypes() {
        Screen screen = Screen.createStandardScreen("S1", "Screen 1", 1, 2, 3, 5);
        assertEquals(30, screen.getCapacity());
        List<Seat> seats = screen.getSeats();
        assertEquals(SeatType.VIP, seats.get(0).getType());
        assertEquals(SeatType.PREMIUM, seats.get(5).getType());
        assertEquals(SeatType.PREMIUM, seats.get(14).getType());
        assertEquals(SeatType.REGULAR, seats.get(15).getType());
        assertEquals("A1", seats.get(0).getId());
        assertEquals("F5", seats.get(29).getId());
    }

    @Test
    void screenGetSeatsReturnsACopy() {
        Screen screen = Screen.createStandardScreen("S1", "Screen 1", 1, 0, 0, 2);
        screen.getSeats().clear();
        assertEquals(2, screen.getSeats().size());
    }

    @Test
    void screenWithNoRowsIsEmpty() {
        assertEquals(0, Screen.createStandardScreen("S1", "Empty", 0, 0, 0, 5).getCapacity());
    }

    @Test
    void seatTypeBasePrices() {
        assertEquals(10.0, SeatType.REGULAR.getBasePrice(), 0.001);
        assertEquals(15.0, SeatType.PREMIUM.getBasePrice(), 0.001);
        assertEquals(20.0, SeatType.VIP.getBasePrice(), 0.001);
    }

    @Test
    void showSeatLockThenBook() {
        ShowSeat ss = new ShowSeat(new Seat("A1", "A", 1, SeatType.VIP), 20.0);
        assertTrue(ss.isAvailable());
        assertTrue(ss.lock("user1"));
        assertEquals(SeatStatus.LOCKED, ss.getStatus());
        assertFalse(ss.isAvailable());
        assertFalse(ss.lock("user2"));
        assertTrue(ss.book("user1"));
        assertEquals(SeatStatus.BOOKED, ss.getStatus());
    }

    @Test
    void wrongUserCannotBookALockedSeat() {
        ShowSeat ss = new ShowSeat(new Seat("A1", "A", 1, SeatType.VIP), 20.0);
        ss.lock("user1");
        assertFalse(ss.book("user2"));
        assertEquals(SeatStatus.LOCKED, ss.getStatus());
    }

    @Test
    void cannotBookAnUnlockedSeat() {
        ShowSeat ss = new ShowSeat(new Seat("A1", "A", 1, SeatType.VIP), 20.0);
        assertFalse(ss.book("user1"));
        assertEquals(SeatStatus.AVAILABLE, ss.getStatus());
    }

    @Test
    void bookedSeatCannotBeLockedAgain() {
        ShowSeat ss = new ShowSeat(new Seat("A1", "A", 1, SeatType.VIP), 20.0);
        ss.lock("u1");
        ss.book("u1");
        assertFalse(ss.lock("u2"));
    }

    @Test
    void lockWithANullUserSucceedsAndThenBookThrows() {
        // Pinned as current behavior: v1 does not validate the user, and book() calls lockedBy.equals.
        ShowSeat ss = new ShowSeat(new Seat("A1", "A", 1, SeatType.VIP), 20.0);
        assertTrue(ss.lock(null));
        assertThrows(NullPointerException.class, () -> ss.book("u1"));
    }

    @Test
    void lockExpiresAfterTenMinutes() {
        ShowSeat ss = new ShowSeat(new Seat("A1", "A", 1, SeatType.VIP), 20.0);
        ss.lock("u1");
        ageLock(ss, 9L * 60 * 1000);
        assertFalse(ss.isAvailable());
        ageLock(ss, 10L * 60 * 1000 + 5000);
        assertTrue(ss.isLockExpired());
        assertTrue(ss.isAvailable());
        assertNull(ss.getLockedBy());
    }

    @Test
    void expiredLockCanBeTakenByAnotherUser() {
        ShowSeat ss = new ShowSeat(new Seat("A1", "A", 1, SeatType.VIP), 20.0);
        ss.lock("u1");
        ageLock(ss, 11L * 60 * 1000);
        assertTrue(ss.lock("u2"));
        assertEquals("u2", ss.getLockedBy());
    }

    @Test
    void bookDoesNotCheckLockExpiry() {
        // Pinned as current behavior: book() trusts the LOCKED status, so a stale lock still books.
        ShowSeat ss = new ShowSeat(new Seat("A1", "A", 1, SeatType.VIP), 20.0);
        ss.lock("u1");
        ageLock(ss, 60L * 60 * 1000);
        assertTrue(ss.book("u1"));
    }

    @Test
    void showSeatStringMarks() {
        ShowSeat ss = new ShowSeat(new Seat("A1", "A", 1, SeatType.VIP), 20.0);
        assertEquals("A1[ ]", ss.toString());
        ss.lock("u");
        assertEquals("A1[L]", ss.toString());
        ss.book("u");
        assertEquals("A1[X]", ss.toString());
    }

    // ---- show
    @Test
    void showHasOneShowSeatPerScreenSeatAtBasePrice() {
        Show s = show(1, 1, 1, 5);
        assertEquals(15, s.getAvailableSeats().size());
        assertEquals(20.0, s.getShowSeat("A1").getPrice(), 0.001);
        assertEquals(15.0, s.getShowSeat("B1").getPrice(), 0.001);
        assertEquals(10.0, s.getShowSeat("C1").getPrice(), 0.001);
        assertNull(s.getShowSeat("Z9"));
    }

    @Test
    void lockSeatsIsAllOrNothing() {
        Show s = show(1, 1, 1, 5);
        assertTrue(s.lockSeats(ids("A1", "A2", "A3"), "user1"));
        for (String id : ids("A1", "A2", "A3")) {
            assertEquals(SeatStatus.LOCKED, s.getShowSeat(id).getStatus());
        }
        assertFalse(s.lockSeats(ids("A4", "A2"), "user2"));
        assertEquals(SeatStatus.AVAILABLE, s.getShowSeat("A4").getStatus());
    }

    @Test
    void lockSeatsWithAnUnknownSeatLocksNothing() {
        Show s = show(1, 0, 0, 3);
        assertFalse(s.lockSeats(ids("A1", "Z9"), "u1"));
        assertTrue(s.getShowSeat("A1").isAvailable());
    }

    @Test
    void unlockSeatsIgnoresUnknownIds() {
        Show s = show(1, 0, 0, 3);
        s.lockSeats(ids("A1"), "u1");
        s.unlockSeats(ids("A1", "Z9"));
        assertTrue(s.getShowSeat("A1").isAvailable());
    }

    @Test
    void bookSeatsCanBookSomeAndThenFail() {
        // Pinned as current behavior: v1 books seat by seat, so a failure part way leaves earlier seats BOOKED.
        Show s = show(1, 0, 0, 3);
        s.lockSeats(ids("A1"), "u1");
        s.lockSeats(ids("A2"), "u2");
        assertFalse(s.bookSeats(ids("A1", "A2"), "u1"));
        assertEquals(SeatStatus.BOOKED, s.getShowSeat("A1").getStatus());
        assertEquals(SeatStatus.LOCKED, s.getShowSeat("A2").getStatus());
    }

    @Test
    void displaySeatsPrintsOneLinePerRow() {
        Show s = show(1, 1, 0, 2);
        String out = captureOut(s::displaySeats);
        assertTrue(out.contains("A: A1[ ] A2[ ] (VIP)"));
        assertTrue(out.contains("B: B1[ ] B2[ ] (PREMIUM)"));
        assertTrue(out.contains("Legend: [ ] = Available, [L] = Locked, [X] = Booked"));
    }

    // ---- booking
    @Test
    void bookingTotalIsTheSumOfSeatPrices() {
        Show s = show(1, 1, 0, 3);
        s.lockSeats(ids("A1", "B1"), "user1");
        Booking b = new Booking("BK1", s, "user1", Arrays.asList(s.getShowSeat("A1"), s.getShowSeat("B1")));
        assertEquals(35.0, b.getTotalAmount(), 0.01);
        assertEquals(BookingStatus.PENDING, b.getStatus());
    }

    @Test
    void bookingCancelUnlocksItsSeats() {
        Show s = show(1, 0, 0, 3);
        s.lockSeats(ids("A1"), "u1");
        Booking b = new Booking("BK1", s, "u1", Arrays.asList(s.getShowSeat("A1")));
        b.cancel();
        assertEquals(BookingStatus.CANCELLED, b.getStatus());
        assertTrue(s.getShowSeat("A1").isAvailable());
    }

    @Test
    void bookingGetSeatsExposesTheInternalList() {
        // Pinned as current behavior: v1 returns the list itself, v3 returns a copy.
        Show s = show(1, 0, 0, 3);
        s.lockSeats(ids("A1"), "u1");
        Booking b = new Booking("BK1", s, "u1", new ArrayList<>(Arrays.asList(s.getShowSeat("A1"))));
        b.getSeats().clear();
        assertEquals(0, b.getSeats().size());
    }

    @Test
    void bookingCopiesTheSeatListItWasGiven() {
        Show s = show(1, 0, 0, 3);
        s.lockSeats(ids("A1"), "u1");
        List<ShowSeat> given = new ArrayList<>(Arrays.asList(s.getShowSeat("A1")));
        Booking b = new Booking("BK1", s, "u1", given);
        given.clear();
        assertEquals(1, b.getSeats().size());
    }

    @Test
    void bookingStringListsMovieSeatsAndTotal() {
        Show s = show(1, 0, 0, 3);
        s.lockSeats(ids("A1"), "u1");
        String text = new Booking("BK1", s, "u1", Arrays.asList(s.getShowSeat("A1"))).toString();
        assertTrue(text.contains("Booking #BK1"));
        assertTrue(text.contains("Movie: Avengers"));
        assertTrue(text.contains("Total: $20.00"));
        assertTrue(text.contains("Status: PENDING"));
    }

    // ---- system
    @Test
    void createShowRegistersTheShow() {
        assertSame(show, system.getShow("SH1"));
        assertNull(system.getShow("nope"));
    }

    @Test
    void getShowsForMovieFiltersByMovie() {
        Movie other = new Movie("M2", "Other", 90, "Drama");
        system.createShow("SH2", other, show.getScreen(), new Date(0L));
        assertEquals(1, system.getShowsForMovie("M1").size());
        assertEquals(1, system.getShowsForMovie("M2").size());
        assertEquals(0, system.getShowsForMovie("none").size());
    }

    @Test
    void movieAndScreenLookup() {
        system.addMovie(movie());
        system.addScreen(show.getScreen());
        assertEquals("Avengers", system.getMovie("M1").getTitle());
        assertEquals(1, system.getAllMovies().size());
        assertEquals("Screen 1", system.getScreen("S1").getName());
        assertNull(system.getMovie("x"));
        assertNull(system.getScreen("x"));
    }

    @Test
    void createBookingNeedsSeatsAlreadyLockedByTheSameUser() {
        assertNull(system.createBooking("SH1", ids("A1"), "u1"));
        assertTrue(system.lockSeats("SH1", ids("A1"), "u1"));
        assertNull(system.createBooking("SH1", ids("A1"), "u2"));
        Booking b = system.createBooking("SH1", ids("A1"), "u1");
        assertEquals("BK1", b.getId());
        assertEquals(20.0, b.getTotalAmount(), 0.001);
    }

    @Test
    void createBookingFailsForUnknownShowOrSeat() {
        assertNull(system.createBooking("nope", ids("A1"), "u1"));
        system.lockSeats("SH1", ids("A1"), "u1");
        assertNull(system.createBooking("SH1", ids("A1", "Z9"), "u1"));
    }

    @Test
    void lockSeatsThroughTheSystemFailsForAnUnknownShow() {
        assertFalse(system.lockSeats("nope", ids("A1"), "u1"));
    }

    @Test
    void bookingIdsCountUp() {
        system.lockSeats("SH1", ids("A1", "A2"), "u1");
        assertEquals("BK1", system.createBooking("SH1", ids("A1"), "u1").getId());
        assertEquals("BK2", system.createBooking("SH1", ids("A2"), "u1").getId());
    }

    @Test
    void confirmBookingBooksTheSeats() {
        system.lockSeats("SH1", ids("A1"), "u1");
        Booking b = system.createBooking("SH1", ids("A1"), "u1");
        assertTrue(system.confirmBooking(b.getId()));
        assertEquals(BookingStatus.CONFIRMED, b.getStatus());
        assertEquals(SeatStatus.BOOKED, show.getShowSeat("A1").getStatus());
    }

    @Test
    void confirmTwiceFailsTheSecondTime() {
        system.lockSeats("SH1", ids("A1"), "u1");
        Booking b = system.createBooking("SH1", ids("A1"), "u1");
        assertTrue(system.confirmBooking(b.getId()));
        assertFalse(system.confirmBooking(b.getId()));
    }

    @Test
    void confirmUnknownBookingIsFalse() {
        assertFalse(system.confirmBooking("BK99"));
    }

    @Test
    void confirmFailsAfterTheLockWasReleased() {
        system.lockSeats("SH1", ids("A1"), "u1");
        Booking b = system.createBooking("SH1", ids("A1"), "u1");
        show.unlockSeats(ids("A1"));
        assertFalse(system.confirmBooking(b.getId()));
        assertEquals(BookingStatus.PENDING, b.getStatus());
    }

    @Test
    void cancelFreesTheSeatsOfASingleArgumentCancel() {
        // Pinned as current behavior: v1 cancelBooking takes only a booking id (the booking's own user still owns the seats).
        system.lockSeats("SH1", ids("A1"), "u1");
        Booking b = system.createBooking("SH1", ids("A1"), "u1");
        assertTrue(system.cancelBooking(b.getId()));
        assertEquals(BookingStatus.CANCELLED, b.getStatus());
        assertTrue(show.getShowSeat("A1").isAvailable());
    }

    @Test
    void cancelUnknownBookingIsFalse() {
        assertFalse(system.cancelBooking("BK99"));
    }

    @Test
    void cancelAfterConfirmFreesABookedSeat() {
        // Pinned as current behavior: v1 lets a confirmed booking be cancelled and the BOOKED seat becomes AVAILABLE.
        system.lockSeats("SH1", ids("A1"), "u1");
        Booking b = system.createBooking("SH1", ids("A1"), "u1");
        system.confirmBooking(b.getId());
        assertTrue(system.cancelBooking(b.getId()));
        assertEquals(SeatStatus.AVAILABLE, show.getShowSeat("A1").getStatus());
    }

    @Test
    void getBookingLookup() {
        system.lockSeats("SH1", ids("A1"), "u1");
        Booking b = system.createBooking("SH1", ids("A1"), "u1");
        assertSame(b, system.getBooking(b.getId()));
        assertNull(system.getBooking("BK99"));
    }

    @Test
    void displayShowsReportsAvailableSeatCounts() {
        String out = captureOut(() -> system.displayShows("M1"));
        assertTrue(out.contains("9 seats available"));
        String none = captureOut(() -> system.displayShows("none"));
        assertTrue(none.contains("No shows available for this movie"));
    }

    @Test
    void v1HasNoSearchStatsOrSingletonApi() {
        for (String name : new String[] {"searchMovies", "getSystemStats", "createNewInstance", "getInstance",
                "shutdown", "getUserBookings", "addShow"}) {
            for (java.lang.reflect.Method m : BookingSystem.class.getDeclaredMethods()) {
                assertFalse(m.getName().equals(name));
            }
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
