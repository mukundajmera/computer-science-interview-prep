import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Arrays;
import java.util.List;

public class SeatLockCoordinatorTest {

    @Test
    public void testAcquireAndReleaseLock() {
        SeatLockCoordinator coordinator = new SeatLockCoordinator();
        List<String> seats = Arrays.asList("A1", "A2");
        
        SeatLockCoordinator.SeatLockToken token = coordinator.acquire("SH1", seats, "user1", 5000L);
        
        Assertions.assertNotNull(token);
        Assertions.assertEquals(1, coordinator.activeLockCount());
        Assertions.assertTrue(coordinator.isActive(token.getTokenId()));
        
        boolean released = coordinator.release(token.getTokenId());
        Assertions.assertTrue(released);
        Assertions.assertEquals(0, coordinator.activeLockCount());
    }

    @Test
    public void testAcquireWithInvalidInputReturnsNull() {
        SeatLockCoordinator coordinator = new SeatLockCoordinator();
        
        // Test null showId
        SeatLockCoordinator.SeatLockToken token1 = coordinator.acquire(null, Arrays.asList("A1"), "user1", 1000L);
        Assertions.assertNull(token1);
        
        // Test empty seat list
        SeatLockCoordinator.SeatLockToken token2 = coordinator.acquire("SH1", Arrays.asList(), "user1", 1000L);
        Assertions.assertNull(token2);
        
        // Test null userId
        SeatLockCoordinator.SeatLockToken token3 = coordinator.acquire("SH1", Arrays.asList("A1"), null, 1000L);
        Assertions.assertNull(token3);
    }

    @Test
    public void testIsActiveReturnsFalseForNonExistentToken() {
        SeatLockCoordinator coordinator = new SeatLockCoordinator();
        
        boolean active = coordinator.isActive("non-existent-id");
        
        Assertions.assertFalse(active);
        Assertions.assertEquals(0, coordinator.activeLockCount());
    }
}
