import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Booking API v3: opaque keyset cursor pagination.
 *
 * <p>v2 hands out the list position as the cursor ("2"), so clients can guess or forge it and the
 * server must trust any integer. v3 encodes "the last booking sequence number the client has seen"
 * as an opaque token and returns the bookings after it, found with a binary search. A token the
 * server did not issue is rejected. The v2 idempotency conflict check is kept.
 */
public class VersionedBookingApi {
    private static final String CURSOR_PREFIX = "after:";

    public static final class IdempotencyConflictException extends IllegalArgumentException {
        public IdempotencyConflictException(String message) {
            super(message);
        }
    }

    public static final class InvalidCursorException extends IllegalArgumentException {
        public InvalidCursorException(String message) {
            super(message);
        }
    }

    public static final class Booking {
        private final String bookingId;
        private final String eventId;
        private final String userId;
        private final long sequence;

        private Booking(String bookingId, String eventId, String userId, long sequence) {
            this.bookingId = bookingId;
            this.eventId = eventId;
            this.userId = userId;
            this.sequence = sequence;
        }

        public String getBookingId() {
            return bookingId;
        }

        public String getEventId() {
            return eventId;
        }

        public String getUserId() {
            return userId;
        }

        public long getSequence() {
            return sequence;
        }

        @Override
        public String toString() {
            return "{bookingId='" + bookingId + "', eventId='" + eventId + "', userId='" + userId
                    + "', sequence=" + sequence + "}";
        }
    }

    private final List<Booking> bookings = new ArrayList<>();
    private final Map<String, Booking> byKey = new HashMap<>();
    private long sequence = 1;

    public static String encodeCursor(long lastSequence) {
        byte[] raw = (CURSOR_PREFIX + lastSequence).getBytes(StandardCharsets.US_ASCII);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
    }

    public static long decodeCursor(String cursor) {
        try {
            String text = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.US_ASCII);
            if (text.startsWith(CURSOR_PREFIX) && text.substring(CURSOR_PREFIX.length()).matches("[0-9]{1,18}")) {
                long value = Long.parseLong(text.substring(CURSOR_PREFIX.length()));
                if (encodeCursor(value).equals(cursor)) {
                    return value;
                }
            }
        } catch (IllegalArgumentException ignored) {
            // falls through to the single error below
        }
        throw new InvalidCursorException("cursor is not valid");
    }

    // Blank means empty or only whitespace, including non-breaking spaces, like Python's str.isspace().
    private static boolean isBlank(String text) {
        if (text == null) {
            return true;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (!Character.isWhitespace(c) && !Character.isSpaceChar(c)) {
                return false;
            }
        }
        return true;
    }

    public synchronized Booking postV1EventsEventIdBookings(String eventId, String userId, String idempotencyKey) {
        if (isBlank(idempotencyKey)) {
            throw new IllegalArgumentException("idempotencyKey must not be blank");
        }

        Booking existing = byKey.get(idempotencyKey);
        if (existing != null) {
            if (!Objects.equals(existing.eventId, eventId) || !Objects.equals(existing.userId, userId)) {
                throw new IdempotencyConflictException(
                        "idempotency key '" + idempotencyKey + "' was used for a different request");
            }
            return existing;
        }

        Booking booking = new Booking("b-" + sequence, eventId, userId, sequence);
        sequence++;
        bookings.add(booking);
        byKey.put(idempotencyKey, booking);
        return booking;
    }

    public synchronized Map<String, Object> getV1BookingsCursor(String cursor, int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be at least 1");
        }
        long after = cursor == null ? 0 : decodeCursor(cursor);

        // Sequences are 1, 2, 3, ... in list order, so the first booking after `after` is found
        // by binary search for the first sequence greater than it.
        int low = 0;
        int high = bookings.size();
        while (low < high) {
            int mid = (low + high) >>> 1;
            if (bookings.get(mid).sequence <= after) {
                low = mid + 1;
            } else {
                high = mid;
            }
        }
        // limit can be Integer.MAX_VALUE, so clamp it to the remaining size before adding.
        int end = low + (int) Math.min((long) limit, (long) (bookings.size() - low));
        List<Booking> items = new ArrayList<>(bookings.subList(low, end));
        boolean hasMore = end < bookings.size();

        Map<String, Object> response = new HashMap<>();
        response.put("items", items);
        response.put("nextCursor", hasMore ? encodeCursor(items.get(items.size() - 1).sequence) : null);
        response.put("hasMore", hasMore);
        return response;
    }

    public static void main(String[] args) {
        VersionedBookingApi api = new VersionedBookingApi();
        for (int number = 1; number <= 3; number++) {
            api.postV1EventsEventIdBookings("e-" + number, "u-" + number, "req-" + number);
        }
        Map<String, Object> page1 = api.getV1BookingsCursor(null, 2);
        System.out.println("Page 1: " + page1);
        System.out.println("Page 2: " + api.getV1BookingsCursor((String) page1.get("nextCursor"), 2));
    }
}
