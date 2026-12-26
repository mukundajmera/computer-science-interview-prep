import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class TicketBookingServiceTest {

    // Mock implementations for the dependencies
    private static class MockEventRepo implements TicketBookingService.EventRepository {
        public List<Map<String, String>> search(String city, String category, Instant start, Instant end, int page, int pageSize) {
            return new ArrayList<>();
        }
        public List<TicketBookingService.Seat> getSeatMap(String eventId) {
            return new ArrayList<>();
        }
        public List<TicketBookingService.Seat> getSeatsForUpdate(String eventId, List<String> seatIds) {
            return new ArrayList<>();
        }
    }

    private static class MockHoldRepo implements TicketBookingService.HoldRepository {
        public Optional<TicketBookingService.SeatHold> findById(String holdId) {
            return Optional.empty();
        }
        public TicketBookingService.SeatHold save(TicketBookingService.SeatHold hold) {
            return hold;
        }
        public void deleteExpired(Instant now) {}
    }

    private static class MockBookingRepo implements TicketBookingService.BookingRepository {
        public String createBooking(String holdId, String userId, String idempotencyKey) {
            return "booking-id";
        }
        public Optional<String> findByIdempotencyKey(String idempotencyKey) {
            return Optional.empty();
        }
    }

    private static class MockPaymentGateway implements TicketBookingService.PaymentGateway {
        public boolean authorize(String paymentToken, long amountInCents) {
            return true;
        }
    }

    @Test
    void testSearchEventsReturnsEmptyList() {
        TicketBookingService service = new TicketBookingService(
            new MockEventRepo(),
            new MockHoldRepo(),
            new MockBookingRepo(),
            new MockPaymentGateway()
        );
        Assertions.assertNotNull(service);
        Instant fixedTime = Instant.parse("2023-01-01T00:00:00Z");
        List<Map<String, String>> results = service.searchEvents("London", "Music", fixedTime, fixedTime, 1, 10);
        Assertions.assertEquals(0, results.size());
    }

    @Test
    void testCreateHoldThrowsExceptionWhenSeatsNotFound() {
        TicketBookingService.EventRepository repo = new MockEventRepo() {
            @Override
            public List<TicketBookingService.Seat> getSeatsForUpdate(String eventId, List<String> seatIds) {
                return new ArrayList<>(); // Returns empty list, but seatIds has 1 element
            }
        };
        TicketBookingService service = new TicketBookingService(
            repo,
            new MockHoldRepo(),
            new MockBookingRepo(),
            new MockPaymentGateway()
        );
        List<String> seatIds = new ArrayList<>();
        seatIds.add("seat1");
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            service.createHold("user1", "event1", seatIds, 60);
        });
    }

    @Test
    void testConfirmBookingThrowsExceptionForMissingHold() {
        TicketBookingService service = new TicketBookingService(
            new MockEventRepo(),
            new MockHoldRepo(),
            new MockBookingRepo(),
            new MockPaymentGateway()
        );
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            service.confirmBooking("non-existent-hold", "token", "idempotency");
        });
    }
}
