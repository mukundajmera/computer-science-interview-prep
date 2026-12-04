import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Booking API v2: a retry with the same key but a different request is rejected.
 *
 * <p>v1 returns the first booking for any reuse of an idempotency key, even when the second
 * request asks for a different event or user. v2 remembers what the first request asked for and
 * throws when a reused key arrives with a different event or user.
 */
public class VersionedBookingApi {
    public static final class IdempotencyConflictException extends IllegalArgumentException {
        public IdempotencyConflictException(String message) {
            super(message);
        }
    }

    public static final class Booking {
        private final String bookingId;
        private final String eventId;
        private final String userId;

        private Booking(String bookingId, String eventId, String userId) {
            this.bookingId = bookingId;
            this.eventId = eventId;
            this.userId = userId;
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

        @Override
        public String toString() {
            return "{bookingId='" + bookingId + "', eventId='" + eventId + "', userId='" + userId + "'}";
        }
    }

    private final List<Booking> bookings = new ArrayList<>();
    private final Map<String, Booking> byKey = new HashMap<>();
    private int sequence = 1;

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

    // The lookup, the comparison and the insert run under one lock, so two concurrent first
    // requests with the same key create one booking.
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

        Booking booking = new Booking("b-" + sequence++, eventId, userId);
        bookings.add(booking);
        byKey.put(idempotencyKey, booking);
        return booking;
    }

    public synchronized List<Booking> getV1BookingsOffset(int offset, int limit) {
        int start = Math.max(0, Math.min(offset, bookings.size()));
        int end = Math.max(start, Math.min(start + limit, bookings.size()));
        return new ArrayList<>(bookings.subList(start, end));
    }

    public synchronized Map<String, Object> getV1BookingsCursor(String cursor, int limit) {
        int start = cursor == null ? 0 : Integer.parseInt(cursor);
        int end = Math.max(start, Math.min(start + limit, bookings.size()));

        Map<String, Object> response = new HashMap<>();
        response.put("items", new ArrayList<>(bookings.subList(start, end)));
        response.put("nextCursor", end < bookings.size() ? String.valueOf(end) : null);
        response.put("hasMore", end < bookings.size());
        return response;
    }

    public static void main(String[] args) {
        VersionedBookingApi api = new VersionedBookingApi();
        System.out.println("Create 1: " + api.postV1EventsEventIdBookings("e-100", "u-1", "req-1"));
        System.out.println("Create 1 retry: " + api.postV1EventsEventIdBookings("e-100", "u-1", "req-1"));
        try {
            api.postV1EventsEventIdBookings("e-999", "u-1", "req-1");
        } catch (IdempotencyConflictException error) {
            System.out.println("Conflict: " + error.getMessage());
        }
    }
}
