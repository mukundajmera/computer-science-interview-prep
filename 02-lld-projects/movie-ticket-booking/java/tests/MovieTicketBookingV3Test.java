import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tests for the v3-optimized track of the movie ticket booking example.
 * v3 adds locking around seats, shows and the system, an all-or-nothing bookSeats, a blank payment check,
 * cancel protection for confirmed bookings, search, stats, a singleton API and an unused SeatLockCoordinator.
 * It does not carry the v2 snack classes.
 * Compile with the v3-optimized folder only: all three versions use the default package.
 */
class MovieTicketBookingV3Test {

    private long savedTimeout;
    private BookingSystem system;
    private Show show;

    @BeforeEach
    void setUp() {
        savedTimeout = ShowSeat.getLockTimeoutMs();
        system = BookingSystem.createNewInstance(600000L);
        show = new Show("SH1", movie(), Screen.createStandardScreen("S1", "Screen 1", 1, 1, 1, 3), new Date(0L));
        system.addMovie(show.getMovie());
        system.addScreen(show.getScreen());
        system.addShow(show);
    }

    @AfterEach
    void tearDown() {
        ShowSeat.setLockTimeoutMs(savedTimeout);
        BookingSystem.resetInstance();
    }

    private Booking pending(String user, String... seats) {
        return system.createBooking(user, "SH1", ids(seats));
    }

    /** Runs the action on another thread while this thread holds the monitor, and checks it waits. */
    private void assertWaitsFor(Object monitor, Runnable action) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        Thread t = new Thread(() -> {
            action.run();
            done.countDown();
        });
        synchronized (monitor) {
            t.start();
            assertFalse(done.await(200, TimeUnit.MILLISECONDS));
        }
        assertTrue(done.await(5, TimeUnit.SECONDS));
        t.join(5000);
    }

    private void runTogether(int n, java.util.function.IntConsumer body) throws Exception {
        CountDownLatch gate = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(n);
        List<Future<?>> fs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            final int idx = i;
            fs.add(pool.submit(() -> {
                try {
                    gate.await();
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                body.accept(idx);
            }));
        }
        gate.countDown();
        for (Future<?> f : fs) {
            f.get(10, TimeUnit.SECONDS);
        }
        pool.shutdownNow();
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
    void movieHasAnOptionalRating() {
        assertNull(movie().getRating());
        Movie rated = new Movie("M2", "Rated", 100, "Drama", "PG-13");
        assertEquals("PG-13", rated.getRating());
        assertEquals("Rated (Drama, PG-13, 100 min)", rated.toString());
        assertEquals("Avengers (Action, 180 min)", movie().toString());
    }

    @Test
    void lockTimeoutDefaultsToTenMinutesAndHasAFloorOfOneMs() {
        ShowSeat.setLockTimeoutMs(30000L);
        assertEquals(30000L, ShowSeat.getLockTimeoutMs());
        ShowSeat.setLockTimeoutMs(-5L);
        assertEquals(1L, ShowSeat.getLockTimeoutMs());
        ShowSeat.setLockTimeoutMs(0L);
        assertEquals(1L, ShowSeat.getLockTimeoutMs());
    }

    @Test
    void createNewInstanceSetsTheLockTimeout() {
        BookingSystem.createNewInstance(45000L);
        assertEquals(45000L, ShowSeat.getLockTimeoutMs());
    }

    @Test
    void showSeatLockBookAndUnlock() {
        ShowSeat ss = new ShowSeat(new Seat("A1", "A", 1, SeatType.VIP), 20.0);
        assertTrue(ss.lock("u1"));
        assertFalse(ss.lock("u2"));
        assertFalse(ss.book("u2"));
        assertTrue(ss.isLockedBy("u1"));
        assertTrue(ss.book("u1"));
        assertEquals(SeatStatus.BOOKED, ss.getStatus());
        assertFalse(ss.isLockedBy("u1"));
        ss.unlock();
        assertEquals(SeatStatus.AVAILABLE, ss.getStatus());
        assertNull(ss.getLockedBy());
    }

    @Test
    void lockRejectsNullAndBlankUsers() {
        ShowSeat ss = new ShowSeat(new Seat("A1", "A", 1, SeatType.VIP), 20.0);
        assertFalse(ss.lock(null));
        assertFalse(ss.lock("  "));
        assertTrue(ss.isAvailable());
    }

    @Test
    void unlockIfOwnedByOnlyUnlocksTheOwner() {
        ShowSeat ss = new ShowSeat(new Seat("A1", "A", 1, SeatType.VIP), 20.0);
        ss.lock("u1");
        assertFalse(ss.unlockIfOwnedBy("u2"));
        assertEquals(SeatStatus.LOCKED, ss.getStatus());
        assertTrue(ss.unlockIfOwnedBy("u1"));
        assertEquals(SeatStatus.AVAILABLE, ss.getStatus());
    }

    @Test
    void lockExpiresAfterTheConfiguredTimeout() {
        ShowSeat.setLockTimeoutMs(30000L);
        ShowSeat ss = new ShowSeat(new Seat("A1", "A", 1, SeatType.VIP), 20.0);
        ss.lock("u1");
        ageLock(ss, 20000L);
        assertFalse(ss.isAvailable());
        ageLock(ss, 31000L);
        assertTrue(ss.isAvailable());
        assertNull(ss.getLockedBy());
    }

    @Test
    void bookDoesNotCheckLockExpiry() {
        // Pinned as current behavior: isLockedBy and book trust the LOCKED status, so a stale lock still books.
        ShowSeat.setLockTimeoutMs(30000L);
        ShowSeat ss = new ShowSeat(new Seat("A1", "A", 1, SeatType.VIP), 20.0);
        ss.lock("u1");
        ageLock(ss, 60000L);
        assertTrue(ss.isLockedBy("u1"));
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
    void showPricesAreTheBasePrices() {
        assertEquals(20.0, show.getShowSeat("A1").getPrice(), 0.001);
        assertEquals(15.0, show.getShowSeat("B1").getPrice(), 0.001);
        assertEquals(10.0, show.getShowSeat("C1").getPrice(), 0.001);
        assertEquals(9, show.getAvailableSeats().size());
    }

    @Test
    void lockSeatsRejectsNullEmptyAndBlankInput() {
        assertFalse(show.lockSeats(null, "u1"));
        assertFalse(show.lockSeats(new ArrayList<String>(), "u1"));
        assertFalse(show.lockSeats(ids("A1"), null));
        assertFalse(show.lockSeats(ids("A1"), " "));
        assertTrue(show.getShowSeat("A1").isAvailable());
    }

    @Test
    void lockSeatsIsAllOrNothing() {
        assertTrue(show.lockSeats(ids("A1", "A2"), "u1"));
        assertFalse(show.lockSeats(ids("A3", "A2"), "u2"));
        assertTrue(show.getShowSeat("A3").isAvailable());
        assertFalse(show.lockSeats(ids("A3", "Z9"), "u2"));
        assertTrue(show.getShowSeat("A3").isAvailable());
    }

    @Test
    void lockSeatsWithADuplicateIdFailsAndLeavesTheSeatFree() {
        // Pinned as current behavior: the second lock of the same seat fails and the rollback frees it.
        assertFalse(show.lockSeats(ids("A1", "A1"), "u1"));
        assertTrue(show.getShowSeat("A1").isAvailable());
    }

    @Test
    void areSeatsLockedByUserChecksEverySeat() {
        show.lockSeats(ids("A1", "A2"), "u1");
        assertTrue(show.areSeatsLockedByUser(ids("A1", "A2"), "u1"));
        assertFalse(show.areSeatsLockedByUser(ids("A1", "A2"), "u2"));
        assertFalse(show.areSeatsLockedByUser(ids("A1", "A3"), "u1"));
        assertFalse(show.areSeatsLockedByUser(ids("A1", "Z9"), "u1"));
        assertFalse(show.areSeatsLockedByUser(new ArrayList<String>(), "u1"));
        assertFalse(show.areSeatsLockedByUser(ids("A1"), null));
    }

    @Test
    void bookSeatsIsAllOrNothing() {
        show.lockSeats(ids("A1"), "u1");
        show.lockSeats(ids("A2"), "u2");
        assertFalse(show.bookSeats(ids("A1", "A2"), "u1"));
        assertEquals(SeatStatus.LOCKED, show.getShowSeat("A1").getStatus());
    }

    @Test
    void bookSeatsRejectsUnknownEmptyAndNull() {
        show.lockSeats(ids("A1"), "u1");
        assertFalse(show.bookSeats(ids("A1", "Z9"), "u1"));
        assertFalse(show.bookSeats(new ArrayList<String>(), "u1"));
        assertFalse(show.bookSeats(null, "u1"));
        assertFalse(show.bookSeats(ids("A1"), null));
        assertEquals(SeatStatus.LOCKED, show.getShowSeat("A1").getStatus());
        assertTrue(show.bookSeats(ids("A1"), "u1"));
    }

    @Test
    void unlockSeatsToleratesNullAndUnknownIds() {
        show.lockSeats(ids("A1"), "u1");
        show.unlockSeats(null);
        show.unlockSeats(ids("Z9", "A1"));
        assertTrue(show.getShowSeat("A1").isAvailable());
    }

    @Test
    void displaySeatsPrintsOneLinePerRow() {
        Show s = new Show("S2", movie(), Screen.createStandardScreen("S2", "Two", 1, 1, 0, 2), new Date(0L));
        String out = captureOut(s::displaySeats);
        assertTrue(out.contains("A: A1[ ] A2[ ] (VIP)"));
        assertTrue(out.contains("B: B1[ ] B2[ ] (PREMIUM)"));
    }

    // ---- booking
    @Test
    void bookingGetSeatsAndSeatIdsReturnCopies() {
        Booking b = pending("u1", "A1", "A2");
        b.getSeats().clear();
        b.getSeatIds().clear();
        assertEquals(2, b.getSeats().size());
        assertEquals(2, b.getSeatIds().size());
    }

    @Test
    void bookingCancelUnlocksThroughTheShow() {
        Booking b = pending("u1", "A1");
        b.cancel();
        assertEquals(BookingStatus.CANCELLED, b.getStatus());
        assertTrue(show.getShowSeat("A1").isAvailable());
    }

    @Test
    void bookingStringListsMovieSeatsAndTotal() {
        String text = pending("u1", "A1", "B1").toString();
        assertTrue(text.contains("Booking #BK1"));
        assertTrue(text.contains("Movie: Avengers"));
        assertTrue(text.contains("Total: $35.00"));
        assertTrue(text.contains("Status: PENDING"));
    }

    // ---- system: setup and lookups
    @Test
    void getInstanceReturnsTheCurrentSingletonUntilReset() {
        BookingSystem a = BookingSystem.getInstance();
        assertSame(system, a);
        BookingSystem.resetInstance();
        BookingSystem b = BookingSystem.getInstance();
        assertNotSame(a, b);
        assertSame(b, BookingSystem.getInstance());
    }

    @Test
    void createNewInstanceReplacesTheSingleton() {
        BookingSystem fresh = BookingSystem.createNewInstance(1000L);
        assertNotSame(system, fresh);
        assertSame(fresh, BookingSystem.getInstance());
        assertEquals(0, fresh.getAllMovies().size());
    }

    @Test
    void nullMovieScreenAndShowAreIgnored() {
        system.addMovie(null);
        system.addScreen(null);
        system.addShow(null);
        assertEquals(1, system.getAllMovies().size());
        assertEquals(1, ((Number) system.getSystemStats().get("totalShows")).intValue());
    }

    @Test
    void createShowRegistersTheShow() {
        Show s = system.createShow("SH2", movie(), show.getScreen(), new Date(0L));
        assertSame(s, system.getShow("SH2"));
        assertEquals(2, system.getShowsForMovie("M1").size());
        assertEquals(0, system.getShowsForMovie("none").size());
        assertNull(system.getShow("nope"));
    }

    @Test
    void searchMatchesTitleOrGenreIgnoringCaseAndSpaces() {
        assertEquals(1, system.searchMovies("aveng").size());
        assertEquals(1, system.searchMovies("  ACTION ").size());
        assertEquals(0, system.searchMovies("drama").size());
    }

    @Test
    void blankOrNullSearchReturnsEveryMovie() {
        system.addMovie(new Movie("M2", "Other", 90, "Drama"));
        assertEquals(2, system.searchMovies(null).size());
        assertEquals(2, system.searchMovies("   ").size());
    }

    // ---- system: bookings
    @Test
    void createBookingLocksSeatsAndTotalsPrices() {
        Booking b = pending("u1", "B1", "B2");
        assertEquals("BK1", b.getId());
        assertEquals(30.0, b.getTotalAmount(), 0.001);
        assertEquals(SeatStatus.LOCKED, show.getShowSeat("B1").getStatus());
        assertEquals("BK2", pending("u1", "A1").getId());
    }

    @Test
    void createBookingAcceptsSeatsAlreadyLockedByTheSameUser() {
        assertTrue(system.lockSeats("SH1", ids("A1"), "u1"));
        assertNotNull(pending("u1", "A1"));
    }

    @Test
    void createBookingWithTheOtherArgumentOrderDelegates() {
        Booking b = system.createBooking("SH1", ids("A1"), "u1");
        assertEquals("u1", b.getUserId());
    }

    @Test
    void createBookingRejectsBadInput() {
        assertNull(system.createBooking("u1", "nope", ids("A1")));
        assertNull(system.createBooking("u1", "SH1", null));
        assertNull(system.createBooking("u1", "SH1", new ArrayList<String>()));
        assertNull(system.createBooking(null, "SH1", ids("A1")));
        assertNull(system.createBooking("", "SH1", ids("A1")));
        assertNull(system.createBooking("u1", "SH1", ids("Z9")));
        assertTrue(show.getShowSeat("A1").isAvailable());
    }

    @Test
    void createBookingFailsWhenAnotherUserHoldsTheSeat() {
        pending("u1", "A1");
        assertNull(pending("u2", "A1", "A2"));
        assertTrue(show.getShowSeat("A2").isAvailable());
    }

    @Test
    void lockSeatsThroughTheSystemValidatesInput() {
        assertTrue(system.lockSeats("SH1", ids("A1"), "u1"));
        assertFalse(system.lockSeats("nope", ids("A2"), "u1"));
        assertFalse(system.lockSeats("SH1", null, "u1"));
        assertFalse(system.lockSeats("SH1", ids("A2"), ""));
    }

    @Test
    void confirmBookingBooksSeats() {
        Booking b = pending("u1", "A1");
        assertTrue(system.confirmBooking(b.getId(), "CARD"));
        assertEquals(BookingStatus.CONFIRMED, b.getStatus());
        assertEquals(SeatStatus.BOOKED, show.getShowSeat("A1").getStatus());
    }

    @Test
    void confirmWithoutAMethodUsesDefault() {
        Booking b = pending("u1", "A1");
        assertTrue(system.confirmBooking(b.getId()));
    }

    @Test
    void confirmRejectsABlankOrMissingPaymentMethod() {
        Booking b = pending("u1", "A1");
        assertFalse(system.confirmBooking(b.getId(), null));
        assertFalse(system.confirmBooking(b.getId(), ""));
        assertFalse(system.confirmBooking(b.getId(), "   "));
        assertEquals(BookingStatus.PENDING, b.getStatus());
        assertEquals(SeatStatus.LOCKED, show.getShowSeat("A1").getStatus());
    }

    @Test
    void confirmOnlyWorksOnPendingBookings() {
        Booking b = pending("u1", "A1");
        assertTrue(system.confirmBooking(b.getId(), "CARD"));
        assertFalse(system.confirmBooking(b.getId(), "CARD"));
        Booking c = pending("u1", "A2");
        system.cancelBooking(c.getId(), "u1");
        assertFalse(system.confirmBooking(c.getId(), "CARD"));
        assertFalse(system.confirmBooking("BK99", "CARD"));
    }

    @Test
    void confirmOfACancelledBookingFailsEvenAfterTheSameUserRebooksTheSeat() {
        Booking a = pending("u1", "A1");
        assertTrue(system.cancelBooking(a.getId(), "u1"));
        Booking b = pending("u1", "A1");
        assertFalse(system.confirmBooking(a.getId(), "CARD"));
        assertEquals(BookingStatus.CANCELLED, a.getStatus());
        assertTrue(system.confirmBooking(b.getId(), "CARD"));
    }

    @Test
    void confirmFailsAfterTheLockExpiredAndWasTaken() {
        Booking b = pending("u1", "A1");
        ageLock(show.getShowSeat("A1"), 11L * 60 * 1000);
        assertTrue(show.lockSeats(ids("A1"), "u2"));
        assertFalse(system.confirmBooking(b.getId(), "CARD"));
        assertEquals(BookingStatus.PENDING, b.getStatus());
    }

    @Test
    void cancelPendingBookingByOwner() {
        Booking b = pending("u1", "A1");
        assertTrue(system.cancelBooking(b.getId(), "u1"));
        assertEquals(BookingStatus.CANCELLED, b.getStatus());
        assertTrue(show.getShowSeat("A1").isAvailable());
    }

    @Test
    void cancelByWrongUserNullUserOrUnknownBookingIsFalse() {
        Booking b = pending("u1", "A1");
        assertFalse(system.cancelBooking(b.getId(), "u2"));
        assertFalse(system.cancelBooking(b.getId(), null));
        assertFalse(system.cancelBooking("BK99", "u1"));
        assertEquals(BookingStatus.PENDING, b.getStatus());
    }

    @Test
    void confirmedBookingCannotBeCancelled() {
        Booking b = pending("u1", "A1");
        system.confirmBooking(b.getId(), "CARD");
        assertFalse(system.cancelBooking(b.getId(), "u1"));
        assertFalse(system.cancelBooking(b.getId()));
        assertEquals(BookingStatus.CONFIRMED, b.getStatus());
        assertEquals(SeatStatus.BOOKED, show.getShowSeat("A1").getStatus());
    }

    @Test
    void cancellingACancelledBookingReturnsTrue() {
        // Pinned as current behavior: a repeat cancel is treated as success.
        Booking b = pending("u1", "A1");
        assertTrue(system.cancelBooking(b.getId(), "u1"));
        assertTrue(system.cancelBooking(b.getId(), "u1"));
        assertTrue(system.cancelBooking(b.getId()));
    }

    @Test
    void cancelWithoutAUserHasNoOwnerCheck() {
        // Pinned as current behavior: the one-argument cancel skips the owner check.
        Booking b = pending("u1", "A1");
        assertTrue(system.cancelBooking(b.getId()));
        assertFalse(system.cancelBooking("BK99"));
    }

    @Test
    void cancelLeavesASeatNowLockedByAnotherUser() {
        Booking b = pending("u1", "A1");
        ageLock(show.getShowSeat("A1"), 11L * 60 * 1000);
        assertTrue(show.lockSeats(ids("A1"), "u2"));
        assertTrue(system.cancelBooking(b.getId(), "u1"));
        assertEquals(SeatStatus.LOCKED, show.getShowSeat("A1").getStatus());
        assertEquals("u2", show.getShowSeat("A1").getLockedBy());
    }

    @Test
    void cancelLeavesASeatNowBookedByAnotherUser() {
        Booking b = pending("u1", "A1");
        ageLock(show.getShowSeat("A1"), 11L * 60 * 1000);
        assertTrue(show.lockSeats(ids("A1"), "u2"));
        assertTrue(show.bookSeats(ids("A1"), "u2"));
        assertTrue(system.cancelBooking(b.getId(), "u1"));
        assertEquals(SeatStatus.BOOKED, show.getShowSeat("A1").getStatus());
        assertEquals("u2", show.getShowSeat("A1").getLockedBy());
    }

    @Test
    void cancelFreesOnlyTheSeatsTheUserStillHolds() {
        Booking b = pending("u1", "A1", "A2");
        ageLock(show.getShowSeat("A1"), 11L * 60 * 1000);
        assertTrue(show.lockSeats(ids("A1"), "u2"));
        assertTrue(system.cancelBooking(b.getId(), "u1"));
        assertEquals("u2", show.getShowSeat("A1").getLockedBy());
        assertTrue(show.getShowSeat("A2").isAvailable());
    }

    @Test
    void cancelFreesTheUsersOwnLockedSeatGuard() {
        // Regression guard: passes on old code too.
        Booking b = pending("u1", "A1");
        assertTrue(system.cancelBooking(b.getId(), "u1"));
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

    @Test
    void unlockSeatsWithAUserFreesOnlyThatUsersSeats() {
        show.lockSeats(ids("A1"), "u1");
        show.lockSeats(ids("A2"), "u2");
        show.unlockSeats(ids("A1", "A2"), "u1");
        assertTrue(show.getShowSeat("A1").isAvailable());
        assertEquals("u2", show.getShowSeat("A2").getLockedBy());
    }

    @Test
    void unlockSeatsWithAUserFreesTheUsersOwnBookedSeatAndNotAnothersBookedSeat() {
        show.lockSeats(ids("A1"), "u1");
        show.bookSeats(ids("A1"), "u1");
        show.lockSeats(ids("A2"), "u2");
        show.bookSeats(ids("A2"), "u2");
        show.unlockSeats(ids("A1", "A2"), "u1");
        assertTrue(show.getShowSeat("A1").isAvailable());
        assertEquals(SeatStatus.BOOKED, show.getShowSeat("A2").getStatus());
    }

    @Test
    void unlockSeatsWithoutAUserStillFreesAnySeatGuard() {
        // Regression guard: rollback paths rely on the unconditional form.
        show.lockSeats(ids("A1"), "u1");
        show.unlockSeats(ids("A1"));
        assertTrue(show.getShowSeat("A1").isAvailable());
    }

    @Test
    void userBookingsAreFilteredByUserWithoutAnOrder() {
        Booking a = pending("u1", "A1");
        Booking b = pending("u1", "A2");
        pending("u2", "A3");
        Set<String> got = new HashSet<>();
        for (Booking x : system.getUserBookings("u1")) {
            got.add(x.getId());
        }
        assertEquals(new HashSet<>(Arrays.asList(a.getId(), b.getId())), got);
        assertEquals(0, system.getUserBookings("nobody").size());
    }

    @Test
    void getBookingLookup() {
        Booking b = pending("u1", "A1");
        assertSame(b, system.getBooking(b.getId()));
        assertNull(system.getBooking("BK99"));
    }

    @Test
    void systemStatsCountEverything() {
        Map<String, Object> stats = system.getSystemStats();
        assertEquals(1, stats.get("totalMovies"));
        assertEquals(1, stats.get("totalScreens"));
        assertEquals(1, stats.get("totalShows"));
        assertEquals(0, stats.get("totalBookings"));
        pending("u1", "A1");
        assertEquals(1, system.getSystemStats().get("totalBookings"));
    }

    @Test
    void shutdownClearsEverythingResetsTheCounterAndDropsTheSingleton() {
        pending("u1", "A1");
        system.shutdown();
        assertEquals(0, system.getAllMovies().size());
        assertNull(system.getShow("SH1"));
        assertEquals(0, ((Number) system.getSystemStats().get("totalBookings")).intValue());
        assertNotSame(system, BookingSystem.getInstance());
        system.addShow(show);
        assertEquals("BK1", pending("u1", "A2").getId());
    }

    @Test
    void shutdownOfAnOldInstanceKeepsTheCurrentSingleton() {
        BookingSystem old = system;
        BookingSystem fresh = BookingSystem.createNewInstance(1000L);
        old.shutdown();
        assertSame(fresh, BookingSystem.getInstance());
    }

    @Test
    void printTicketAndDisplayShows() {
        assertEquals("", captureOut(() -> system.printTicket(null)));
        Booking b = pending("u1", "A1");
        assertTrue(captureOut(() -> system.printTicket(b)).contains("========== TICKET =========="));
        assertTrue(captureOut(() -> system.displayShows("M1")).contains("8 seats available"));
        assertTrue(captureOut(() -> system.displayShows("none")).contains("No shows available for this movie"));
    }

    @Test
    void v3DoesNotCarryTheV2SnackClasses() {
        // Pinned as current behavior: v3 grew from v1, so the v2 snack API is absent.
        for (java.lang.reflect.Method m : BookingSystem.class.getDeclaredMethods()) {
            assertFalse(m.getName().equals("addSnackToBooking"));
        }
        for (java.lang.reflect.Method m : Booking.class.getDeclaredMethods()) {
            assertFalse(m.getName().equals("addSnack"));
        }
    }

    // ---- concurrency
    @Test
    void onlyOneThreadLocksTheSameSeats() throws Exception {
        AtomicInteger wins = new AtomicInteger();
        runTogether(10, i -> {
            if (show.lockSeats(ids("A1", "A2"), "user" + i)) {
                wins.incrementAndGet();
            }
        });
        assertEquals(1, wins.get());
    }

    @Test
    void onlyOneThreadCreatesABookingForTheSameSeats() throws Exception {
        AtomicInteger made = new AtomicInteger();
        runTogether(6, i -> {
            if (system.createBooking("user" + i, "SH1", ids("A1", "A2")) != null) {
                made.incrementAndGet();
            }
        });
        assertEquals(1, made.get());
        assertEquals(1, ((Number) system.getSystemStats().get("totalBookings")).intValue());
    }

    @Test
    void bookingIdsAreUniqueUnderConcurrentCreation() throws Exception {
        Show big = new Show("SH2", movie(), Screen.createStandardScreen("S2", "Big", 4, 0, 0, 5), new Date(0L));
        system.addShow(big);
        Set<String> seen = ConcurrentHashMap.newKeySet();
        runTogether(20, i -> {
            Booking b = system.createBooking("user" + i, "SH2", ids(big.getScreen().getSeats().get(i).getId()));
            seen.add(b.getId());
        });
        assertEquals(20, seen.size());
    }

    @Test
    void onlyOneConcurrentConfirmSucceeds() throws Exception {
        Booking b = pending("u1", "A1");
        AtomicInteger ok = new AtomicInteger();
        runTogether(5, i -> {
            if (system.confirmBooking(b.getId(), "CARD")) {
                ok.incrementAndGet();
            }
        });
        assertEquals(1, ok.get());
        assertEquals(BookingStatus.CONFIRMED, b.getStatus());
    }

    @Test
    void showMethodsWaitForTheShowMonitor() throws Exception {
        assertWaitsFor(show, () -> show.lockSeats(ids("A1"), "u1"));
        assertWaitsFor(show, () -> show.bookSeats(ids("A1"), "u1"));
        assertWaitsFor(show, () -> show.getAvailableSeats());
    }

    @Test
    void seatMethodsWaitForTheSeatMonitor() throws Exception {
        ShowSeat ss = show.getShowSeat("A1");
        assertWaitsFor(ss, () -> ss.lock("u1"));
        assertWaitsFor(ss, () -> ss.isAvailable());
    }

    @Test
    void concurrentLocksLetOnlyOneThreadWin() throws Exception {
        ShowSeat ss = show.getShowSeat("A1");
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            for (int round = 0; round < 3000; round++) {
                ss.unlock();
                CyclicBarrier barrier = new CyclicBarrier(2);
                Future<Boolean> f1 = pool.submit(() -> {
                    barrier.await();
                    return ss.lock("u1");
                });
                Future<Boolean> f2 = pool.submit(() -> {
                    barrier.await();
                    return ss.lock("u2");
                });
                boolean first = f1.get(5, TimeUnit.SECONDS);
                boolean second = f2.get(5, TimeUnit.SECONDS);
                if (first && second) {
                    fail("two threads both locked the same seat");
                }
                assertTrue(first || second);
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void systemMethodsWaitForTheStateLock() throws Exception {
        Object lock = getField(system, "stateLock");
        Booking b = pending("u1", "A1");
        assertWaitsFor(lock, () -> system.createBooking("u2", "SH1", ids("A2")));
        assertWaitsFor(lock, () -> system.confirmBooking(b.getId(), "CARD"));
        assertWaitsFor(lock, () -> system.getSystemStats());
        assertWaitsFor(lock, () -> system.searchMovies("a"));
    }

    @Test
    void cancelWaitsForTheStateLock() throws Exception {
        Object lock = getField(system, "stateLock");
        Booking b = pending("u1", "A1");
        assertWaitsFor(lock, () -> system.cancelBooking(b.getId(), "u1"));
    }

    @Test
    void singletonAccessWaitsForTheInstanceLock() throws Exception {
        java.lang.reflect.Field f = BookingSystem.class.getDeclaredField("INSTANCE_LOCK");
        f.setAccessible(true);
        Object lock = f.get(null);
        assertWaitsFor(lock, () -> BookingSystem.getInstance());
        assertWaitsFor(lock, () -> BookingSystem.resetInstance());
    }

    // ---- seat lock coordinator
    private static void expire(SeatLockCoordinator.SeatLockToken token) {
        setField(token, "expiresAtMs", System.currentTimeMillis() - 1L);
    }

    @Test
    void coordinatorIsNotUsedByTheBookingSystem() {
        // Pinned as current behavior: BookingSystem has no coordinator field.
        for (java.lang.reflect.Field f : BookingSystem.class.getDeclaredFields()) {
            assertFalse(f.getType() == SeatLockCoordinator.class);
        }
    }

    @Test
    void coordinatorAcquireReturnsAnActiveToken() {
        SeatLockCoordinator c = new SeatLockCoordinator();
        List<String> seats = ids("A1", "A2");
        SeatLockCoordinator.SeatLockToken t = c.acquire("SH1", seats, "u1", 60000L);
        seats.add("A3");
        assertEquals(2, t.getSeatIds().size());
        assertEquals("SH1", t.getShowId());
        assertEquals("u1", t.getUserId());
        assertTrue(c.isActive(t.getTokenId()));
        assertEquals(1, c.activeLockCount());
        assertThrows(UnsupportedOperationException.class, () -> t.getSeatIds().add("A9"));
    }

    @Test
    void coordinatorRejectsMissingArguments() {
        SeatLockCoordinator c = new SeatLockCoordinator();
        assertNull(c.acquire(null, ids("A1"), "u1", 5000L));
        assertNull(c.acquire("SH1", null, "u1", 5000L));
        assertNull(c.acquire("SH1", new ArrayList<String>(), "u1", 5000L));
        assertNull(c.acquire("SH1", ids("A1"), null, 5000L));
        assertEquals(0, c.activeLockCount());
    }

    @Test
    void coordinatorTtlHasAOneSecondFloor() {
        SeatLockCoordinator c = new SeatLockCoordinator();
        long before = System.currentTimeMillis();
        SeatLockCoordinator.SeatLockToken t = c.acquire("SH1", ids("A1"), "u1", 5L);
        long ttl = t.getExpiresAtMs() - before;
        assertTrue(ttl >= 1000L && ttl < 1000L + 5000L);
        SeatLockCoordinator.SeatLockToken longer = c.acquire("SH1", ids("A2"), "u1", 60000L);
        assertTrue(longer.getExpiresAtMs() - before >= 60000L);
    }

    @Test
    void coordinatorExpiredTokenIsNotActive() {
        SeatLockCoordinator c = new SeatLockCoordinator();
        SeatLockCoordinator.SeatLockToken t = c.acquire("SH1", ids("A1"), "u1", 60000L);
        expire(t);
        assertTrue(t.isExpired());
        assertFalse(c.isActive(t.getTokenId()));
        assertFalse(c.isActive("unknown"));
    }

    @Test
    void coordinatorAcquirePurgesExpiredTokens() {
        SeatLockCoordinator c = new SeatLockCoordinator();
        SeatLockCoordinator.SeatLockToken stale = c.acquire("SH1", ids("A1"), "u1", 60000L);
        expire(stale);
        c.acquire("SH1", ids("A2"), "u2", 60000L);
        assertFalse(c.release(stale.getTokenId()));
        assertEquals(1, c.activeLockCount());
    }

    @Test
    void coordinatorReleaseRemovesTheTokenOnce() {
        SeatLockCoordinator c = new SeatLockCoordinator();
        SeatLockCoordinator.SeatLockToken t = c.acquire("SH1", ids("A1"), "u1", 60000L);
        assertTrue(c.release(t.getTokenId()));
        assertFalse(c.release(t.getTokenId()));
        assertFalse(c.isActive(t.getTokenId()));
    }

    @Test
    void coordinatorCleanupRemovesOnlyExpiredTokens() {
        SeatLockCoordinator c = new SeatLockCoordinator();
        SeatLockCoordinator.SeatLockToken shortLived = c.acquire("SH1", ids("A1"), "u1", 60000L);
        SeatLockCoordinator.SeatLockToken longLived = c.acquire("SH1", ids("A2"), "u2", 60000L);
        expire(shortLived);
        assertEquals(1, c.cleanupExpired());
        assertEquals(0, c.cleanupExpired());
        assertTrue(c.isActive(longLived.getTokenId()));
        assertEquals(1, c.activeLockCount());
    }

    @Test
    void coordinatorAcquireCleansUpExpiredTokens() {
        SeatLockCoordinator c = new SeatLockCoordinator();
        SeatLockCoordinator.SeatLockToken old = c.acquire("SH1", ids("A1"), "u1", 60000L);
        expire(old);
        c.acquire("SH1", ids("A2"), "u2", 60000L);
        assertEquals(1, c.activeLockCount());
    }

    @Test
    void coordinatorAllowsTwoUsersToHoldTheSameSeat() {
        // Pinned as current behavior: acquire never checks for an existing token on the same seats.
        SeatLockCoordinator c = new SeatLockCoordinator();
        SeatLockCoordinator.SeatLockToken a = c.acquire("SH1", ids("A1"), "u1", 60000L);
        SeatLockCoordinator.SeatLockToken b = c.acquire("SH1", ids("A1"), "u2", 60000L);
        assertNotEquals(a.getTokenId(), b.getTokenId());
        assertEquals(2, c.activeLockCount());
    }
}
