import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the v2-extended booking API: a reused idempotency key with a different request is rejected. */
public class VersionedBookingApiV2Test {

    private VersionedBookingApi api;

    @BeforeEach
    public void setUp() {
        api = new VersionedBookingApi();
    }

    @Test
    public void testSameKeyAndSameRequestReturnsTheFirstBooking() {
        VersionedBookingApi.Booking first = api.postV1EventsEventIdBookings("e-1", "u-1", "k-1");
        VersionedBookingApi.Booking retry = api.postV1EventsEventIdBookings("e-1", "u-1", "k-1");
        assertSame(first, retry);
        assertEquals(1, api.getV1BookingsOffset(0, 10).size());
    }

    @Test
    public void testSameKeyWithADifferentEventIsRejected() {
        VersionedBookingApi.Booking first = api.postV1EventsEventIdBookings("e-1", "u-1", "k-1");
        assertThrows(VersionedBookingApi.IdempotencyConflictException.class,
                () -> api.postV1EventsEventIdBookings("e-2", "u-1", "k-1"));
        List<VersionedBookingApi.Booking> all = api.getV1BookingsOffset(0, 10);
        assertEquals(1, all.size());
        assertSame(first, all.get(0));
    }

    @Test
    public void testSameKeyWithADifferentUserIsRejected() {
        api.postV1EventsEventIdBookings("e-1", "u-1", "k-1");
        assertThrows(VersionedBookingApi.IdempotencyConflictException.class,
                () -> api.postV1EventsEventIdBookings("e-1", "u-2", "k-1"));
    }

    @Test
    public void testConflictIsAnIllegalArgumentExceptionNamingTheKey() {
        api.postV1EventsEventIdBookings("e-1", "u-1", "k-1");
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> api.postV1EventsEventIdBookings("e-9", "u-1", "k-1"));
        assertTrue(error.getMessage().contains("k-1"));
    }

    @Test
    public void testARejectedRetryDoesNotUseUpABookingId() {
        api.postV1EventsEventIdBookings("e-1", "u-1", "k-1");
        assertThrows(VersionedBookingApi.IdempotencyConflictException.class,
                () -> api.postV1EventsEventIdBookings("e-2", "u-1", "k-1"));
        assertEquals("b-2", api.postV1EventsEventIdBookings("e-2", "u-2", "k-2").getBookingId());
    }

    @Test
    public void testBlankKeyIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> api.postV1EventsEventIdBookings("e-1", "u-1", ""));
        assertThrows(IllegalArgumentException.class, () -> api.postV1EventsEventIdBookings("e-1", "u-1", "   "));
        assertThrows(IllegalArgumentException.class, () -> api.postV1EventsEventIdBookings("e-1", "u-1", null));
        assertThrows(IllegalArgumentException.class, () -> api.postV1EventsEventIdBookings("e-1", "u-1", "\u00a0 \t"));
        assertEquals(0, api.getV1BookingsOffset(0, 10).size());
    }

    @Test
    public void testConcurrentFirstRequestsWithOneKeyCreateOneBooking() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<VersionedBookingApi.Booking>> futures = new ArrayList<>();
            for (int i = 0; i < 32; i++) {
                Callable<VersionedBookingApi.Booking> call =
                        () -> api.postV1EventsEventIdBookings("e-1", "u-1", "k-1");
                futures.add(pool.submit(call));
            }
            VersionedBookingApi.Booking first = futures.get(0).get();
            for (Future<VersionedBookingApi.Booking> future : futures) {
                assertSame(first, future.get());
            }
        } finally {
            pool.shutdown();
        }
        assertEquals(1, api.getV1BookingsOffset(0, 100).size());
    }

    @Test
    public void testOffsetAndCursorPagesStillWork() {
        for (int i = 0; i < 5; i++) {
            api.postV1EventsEventIdBookings("e-" + i, "u-" + i, "k-" + i);
        }
        List<VersionedBookingApi.Booking> offsetPage = api.getV1BookingsOffset(1, 2);
        assertEquals("b-2", offsetPage.get(0).getBookingId());
        assertEquals("b-3", offsetPage.get(1).getBookingId());

        Map<String, Object> page1 = api.getV1BookingsCursor(null, 2);
        assertEquals(2, ((List<?>) page1.get("items")).size());
        assertEquals("2", page1.get("nextCursor"));
        assertEquals(true, page1.get("hasMore"));

        Map<String, Object> last = api.getV1BookingsCursor("4", 2);
        assertEquals(1, ((List<?>) last.get("items")).size());
        assertEquals(null, last.get("nextCursor"));
        assertEquals(false, last.get("hasMore"));
    }

    @Test
    public void testOffsetPagesClampANegativeOffsetAndANegativeLimit() {
        for (int i = 0; i < 3; i++) {
            api.postV1EventsEventIdBookings("e-" + i, "u-" + i, "k-" + i);
        }
        List<VersionedBookingApi.Booking> clamped = api.getV1BookingsOffset(-5, 2);
        assertEquals(2, clamped.size());
        assertEquals("b-1", clamped.get(0).getBookingId());
        assertEquals(0, api.getV1BookingsOffset(0, -1).size());
        assertEquals(0, api.getV1BookingsOffset(9, 2).size());
    }

    @Test
    public void testAnEmptyCursorStringIsNotTheFirstPage() {
        api.postV1EventsEventIdBookings("e-1", "u-1", "k-1");
        assertThrows(IllegalArgumentException.class, () -> api.getV1BookingsCursor("", 2));
    }

    @Test
    public void testAnOffsetPageIsACopyThatLaterBookingsDoNotChange() {
        api.postV1EventsEventIdBookings("e-1", "u-1", "k-1");
        List<VersionedBookingApi.Booking> page = api.getV1BookingsOffset(0, 10);
        api.postV1EventsEventIdBookings("e-2", "u-2", "k-2");
        assertEquals(1, page.size());
    }

    @Test
    public void testARetryWithNullEventAndUserReturnsTheFirstBookingLikeV1() {
        VersionedBookingApi.Booking first = api.postV1EventsEventIdBookings(null, null, "k-1");
        assertSame(first, api.postV1EventsEventIdBookings(null, null, "k-1"));
        assertThrows(VersionedBookingApi.IdempotencyConflictException.class,
                () -> api.postV1EventsEventIdBookings("e-1", null, "k-1"));
        assertThrows(VersionedBookingApi.IdempotencyConflictException.class,
                () -> api.postV1EventsEventIdBookings(null, "u-1", "k-1"));
        api.postV1EventsEventIdBookings("e-2", "u-2", "k-2");
        assertThrows(VersionedBookingApi.IdempotencyConflictException.class,
                () -> api.postV1EventsEventIdBookings(null, "u-2", "k-2"));
    }

    @Test
    public void testEveryPublicMethodIsSynchronized() throws Exception {
        assertTrue(Modifier.isSynchronized(VersionedBookingApi.class.getMethod(
                "postV1EventsEventIdBookings", String.class, String.class, String.class).getModifiers()));
        assertTrue(Modifier.isSynchronized(VersionedBookingApi.class.getMethod(
                "getV1BookingsOffset", int.class, int.class).getModifiers()));
        assertTrue(Modifier.isSynchronized(VersionedBookingApi.class.getMethod(
                "getV1BookingsCursor", String.class, int.class).getModifiers()));
    }
}
