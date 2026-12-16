import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.time.Instant;

public class ReservationTest {

    @Test
    public void testReservationInitialization() {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(60);
        Reservation reservation = new Reservation("R-1", "C-1", expiry);

        Assertions.assertEquals("R-1", reservation.getReservationId());
        Assertions.assertEquals("C-1", reservation.getCompartmentId());
        Assertions.assertEquals(ReservationStatus.RESERVED, reservation.getStatus());
    }

    @Test
    public void testIsExpiredBoundaryCondition() {
        Instant now = Instant.parse("2023-01-01T10:00:00Z");
        Instant expiry = Instant.parse("2023-01-01T10:00:00Z");
        Reservation reservation = new Reservation("R-1", "C-1", expiry);

        // isExpired returns true only if now is strictly after expiresAt
        Assertions.assertFalse(reservation.isExpired(now), "Should not be expired at exact expiry time");
        Assertions.assertTrue(reservation.isExpired(now.plusSeconds(1)), "Should be expired after expiry time");
    }

    @Test
    public void testStatusTransition() {
        Reservation reservation = new Reservation("R-1", "C-1", Instant.now().plusSeconds(60));
        
        reservation.setStatus(ReservationStatus.CONFIRMED);
        Assertions.assertEquals(ReservationStatus.CONFIRMED, reservation.getStatus());
        
        reservation.setStatus(ReservationStatus.CANCELLED);
        Assertions.assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
    }
}
