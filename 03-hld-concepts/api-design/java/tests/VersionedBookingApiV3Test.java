import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the v3-optimized booking API: opaque keyset cursor pagination. */
public class VersionedBookingApiV3Test {

    private static VersionedBookingApi makeApi(int count) {
        VersionedBookingApi api = new VersionedBookingApi();
        for (int i = 1; i <= count; i++) {
            api.postV1EventsEventIdBookings("e-" + i, "u-" + i, "k-" + i);
        }
        return api;
    }

    private static String ids(Map<String, Object> page) {
        StringBuilder out = new StringBuilder();
        for (Object item : (List<?>) page.get("items")) {
            out.append(((VersionedBookingApi.Booking) item).getBookingId()).append(' ');
        }
        return out.toString().trim();
    }

    @Test
    public void testPagesFollowTheCursorToTheEnd() {
        VersionedBookingApi api = makeApi(5);
        Map<String, Object> page = api.getV1BookingsCursor(null, 2);
        assertEquals("b-1 b-2", ids(page));
        assertEquals(true, page.get("hasMore"));
        page = api.getV1BookingsCursor((String) page.get("nextCursor"), 2);
        assertEquals("b-3 b-4", ids(page));
        assertEquals(true, page.get("hasMore"));
        page = api.getV1BookingsCursor((String) page.get("nextCursor"), 2);
        assertEquals("b-5", ids(page));
        assertNull(page.get("nextCursor"));
        assertEquals(false, page.get("hasMore"));
    }

    @Test
    public void testTheCursorIsAnOpaqueTokenNotAPosition() {
        Map<String, Object> page = makeApi(4).getV1BookingsCursor(null, 2);
        String cursor = (String) page.get("nextCursor");
        assertEquals("YWZ0ZXI6Mg", cursor);
        assertNotEquals("2", cursor);
        assertEquals(2L, VersionedBookingApi.decodeCursor(cursor));
        assertEquals(cursor, VersionedBookingApi.encodeCursor(2));
        assertEquals("YWZ0ZXI6MA", VersionedBookingApi.encodeCursor(0));
    }

    @Test
    public void testACursorTheServerDidNotIssueIsRejected() {
        VersionedBookingApi api = makeApi(3);
        String[] bad = {
            "2",              // a v2 style position
            "",               // empty
            "!!!!",           // not base64
            "bm9wZTo1",       // decodes to "nope:5", wrong prefix
            "YWZ0ZXI6",       // "after:" with no number
            "YWZ0ZXI6LTE",    // "after:-1"
            "YWZ0ZXI6MDE",    // "after:01", not the canonical form
            "YWZ0ZXI6Mg==",   // padded, not the form the server issues
            "YWZ0ZXI6MQ+/",   // characters outside the url-safe alphabet
        };
        for (String cursor : bad) {
            assertThrows(VersionedBookingApi.InvalidCursorException.class,
                    () -> api.getV1BookingsCursor(cursor, 2));
        }
    }

    @Test
    public void testACursorPastTheLastBookingReturnsAnEmptyFinalPage() {
        VersionedBookingApi api = makeApi(3);
        for (long after : new long[] {3L, 99L}) {
            Map<String, Object> page = api.getV1BookingsCursor(VersionedBookingApi.encodeCursor(after), 2);
            assertEquals("", ids(page));
            assertNull(page.get("nextCursor"));
            assertEquals(false, page.get("hasMore"));
        }
    }

    @Test
    public void testAFullLastPageReportsNoMore() {
        VersionedBookingApi api = makeApi(4);
        Map<String, Object> page = api.getV1BookingsCursor(null, 2);
        page = api.getV1BookingsCursor((String) page.get("nextCursor"), 2);
        assertEquals("b-3 b-4", ids(page));
        assertNull(page.get("nextCursor"));
        assertEquals(false, page.get("hasMore"));
    }

    @Test
    public void testLimitBelowOneIsRejected() {
        VersionedBookingApi api = makeApi(2);
        assertThrows(IllegalArgumentException.class, () -> api.getV1BookingsCursor(null, 0));
        assertThrows(IllegalArgumentException.class, () -> api.getV1BookingsCursor(null, -1));
    }

    @Test
    public void testTheNextCursorContinuesAfterANewBookingIsAdded() {
        VersionedBookingApi api = makeApi(3);
        Map<String, Object> page = api.getV1BookingsCursor(null, 2);
        api.postV1EventsEventIdBookings("e-4", "u-4", "k-4");
        page = api.getV1BookingsCursor((String) page.get("nextCursor"), 5);
        assertEquals("b-3 b-4", ids(page));
        assertEquals(false, page.get("hasMore"));
    }

    @Test
    public void testBookingsCarryTheirSequenceNumber() {
        Map<String, Object> page = makeApi(2).getV1BookingsCursor(null, 5);
        List<?> items = (List<?>) page.get("items");
        assertEquals(1L, ((VersionedBookingApi.Booking) items.get(0)).getSequence());
        assertEquals(2L, ((VersionedBookingApi.Booking) items.get(1)).getSequence());
    }

    @Test
    public void testTheV2IdempotencyChecksAreKept() {
        VersionedBookingApi api = new VersionedBookingApi();
        VersionedBookingApi.Booking first = api.postV1EventsEventIdBookings("e-1", "u-1", "k-1");
        assertSame(first, api.postV1EventsEventIdBookings("e-1", "u-1", "k-1"));
        assertThrows(VersionedBookingApi.IdempotencyConflictException.class,
                () -> api.postV1EventsEventIdBookings("e-2", "u-1", "k-1"));
        assertThrows(VersionedBookingApi.IdempotencyConflictException.class,
                () -> api.postV1EventsEventIdBookings("e-1", "u-2", "k-1"));
        assertThrows(IllegalArgumentException.class, () -> api.postV1EventsEventIdBookings("e-1", "u-1", " "));
        assertThrows(IllegalArgumentException.class, () -> api.postV1EventsEventIdBookings("e-1", "u-1", ""));
        assertThrows(IllegalArgumentException.class, () -> api.postV1EventsEventIdBookings("e-1", "u-1", null));
        assertThrows(IllegalArgumentException.class, () -> api.postV1EventsEventIdBookings("e-1", "u-1", "\u00a0 \t"));
    }

    @Test
    public void testCursorNumbersUpToEighteenDigitsAreAcceptedAndNineteenAreNot() {
        VersionedBookingApi api = makeApi(2);
        Map<String, Object> page = api.getV1BookingsCursor(VersionedBookingApi.encodeCursor(100000000000000000L), 2);
        assertEquals("", ids(page));
        assertEquals(999999999999999999L,
                VersionedBookingApi.decodeCursor(VersionedBookingApi.encodeCursor(999999999999999999L)));
        String nineteenDigits = VersionedBookingApi.encodeCursor(1000000000000000000L);
        assertThrows(VersionedBookingApi.InvalidCursorException.class,
                () -> api.getV1BookingsCursor(nineteenDigits, 2));
    }

    @Test
    public void testTheTwoErrorTypesAreIllegalArgumentExceptions() {
        assertThrows(IllegalArgumentException.class, () -> VersionedBookingApi.decodeCursor("2"));
        VersionedBookingApi api = makeApi(1);
        assertThrows(IllegalArgumentException.class, () -> api.postV1EventsEventIdBookings("e-2", "u-1", "k-1"));
    }

    @Test
    public void testALimitOfOneReturnsOneBookingPerPage() {
        VersionedBookingApi api = makeApi(3);
        Map<String, Object> page = api.getV1BookingsCursor(null, 1);
        assertEquals("b-1", ids(page));
        assertEquals(true, page.get("hasMore"));
        page = api.getV1BookingsCursor((String) page.get("nextCursor"), 1);
        assertEquals("b-2", ids(page));
        page = api.getV1BookingsCursor((String) page.get("nextCursor"), 1);
        assertEquals("b-3", ids(page));
        assertNull(page.get("nextCursor"));
    }

    @Test
    public void testAHugeLimitDoesNotOverflowAfterTheFirstPage() {
        VersionedBookingApi api = makeApi(3);
        Map<String, Object> page = api.getV1BookingsCursor(VersionedBookingApi.encodeCursor(1), Integer.MAX_VALUE);
        assertEquals("b-2 b-3", ids(page));
        assertNull(page.get("nextCursor"));
        assertEquals(false, page.get("hasMore"));
        page = api.getV1BookingsCursor(null, Integer.MAX_VALUE);
        assertEquals("b-1 b-2 b-3", ids(page));
    }

    @Test
    public void testARetryWithNullEventAndUserReturnsTheFirstBookingLikeV1() {
        VersionedBookingApi api = new VersionedBookingApi();
        VersionedBookingApi.Booking first = api.postV1EventsEventIdBookings(null, null, "k-1");
        assertSame(first, api.postV1EventsEventIdBookings(null, null, "k-1"));
        assertThrows(VersionedBookingApi.IdempotencyConflictException.class,
                () -> api.postV1EventsEventIdBookings("e-1", null, "k-1"));
        assertThrows(VersionedBookingApi.IdempotencyConflictException.class,
                () -> api.postV1EventsEventIdBookings(null, "u-1", "k-1"));
    }

    @Test
    public void testEveryPublicMethodIsSynchronized() throws Exception {
        assertTrue(Modifier.isSynchronized(VersionedBookingApi.class.getMethod(
                "postV1EventsEventIdBookings", String.class, String.class, String.class).getModifiers()));
        assertTrue(Modifier.isSynchronized(VersionedBookingApi.class.getMethod(
                "getV1BookingsCursor", String.class, int.class).getModifiers()));
    }

    @Test
    public void testTheErrorMessagesAreSet() {
        VersionedBookingApi.InvalidCursorException badCursor = assertThrows(
                VersionedBookingApi.InvalidCursorException.class, () -> VersionedBookingApi.decodeCursor("2"));
        assertEquals("cursor is not valid", badCursor.getMessage());
        VersionedBookingApi api = makeApi(1);
        VersionedBookingApi.IdempotencyConflictException conflict = assertThrows(
                VersionedBookingApi.IdempotencyConflictException.class,
                () -> api.postV1EventsEventIdBookings("e-9", "u-1", "k-1"));
        assertTrue(conflict.getMessage().contains("k-1"));
    }
}
