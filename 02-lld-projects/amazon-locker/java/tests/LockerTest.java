import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.time.Duration;
import java.time.Instant;

public class LockerTest {

    @Test
    public void testSuccessfulDepositAndPickup() {
        Locker locker = new Locker(1, 0, 0);
        String reservationId = locker.reserveCompartment(PackageSize.SMALL);
        Assertions.assertNotNull(reservationId);
        
        String token = locker.confirmDeposit(reservationId);
        Assertions.assertNotNull(token);
        
        boolean pickedUp = locker.pickupPackage(token);
        Assertions.assertTrue(pickedUp);
    }

    @Test
    public void testReserveWhenNoCompartmentsAvailable() {
        Locker locker = new Locker(0, 0, 0);
        String reservationId = locker.reserveCompartment(PackageSize.SMALL);
        Assertions.assertNull(reservationId);
    }

    @Test
    public void testConfirmInvalidReservationIdReturnsNull() {
        Locker locker = new Locker(1, 0, 0);
        String token = locker.confirmDeposit("INVALID-ID");
        Assertions.assertNull(token);
    }
}
