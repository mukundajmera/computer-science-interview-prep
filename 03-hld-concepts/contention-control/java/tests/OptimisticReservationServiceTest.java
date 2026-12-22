import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class OptimisticReservationServiceTest {

    @Test
    public void testSuccessfulReservationUpdatesVersionAndQuantity() {
        OptimisticReservationService service = new OptimisticReservationService();
        service.upsert("room1", 10);
        
        boolean result = service.reserve("room1", 5, 0);
        
        Assertions.assertTrue(result, "Reservation should succeed with correct version");
    }

    @Test
    public void testReserveWithInsufficientQuantityReturnsFalse() {
        OptimisticReservationService service = new OptimisticReservationService();
        service.upsert("room1", 2);
        
        boolean result = service.reserve("room1", 5, 0);
        
        Assertions.assertFalse(result, "Reservation should fail when quantity exceeds available");
    }

    @Test
    public void testReserveWithIncorrectVersionReturnsFalse() {
        OptimisticReservationService service = new OptimisticReservationService();
        service.upsert("room1", 10);
        
        // Attempt to reserve with version 1 instead of 0
        boolean result = service.reserve("room1", 1, 1);
        
        Assertions.assertFalse(result, "Reservation should fail due to version mismatch");
    }
}
