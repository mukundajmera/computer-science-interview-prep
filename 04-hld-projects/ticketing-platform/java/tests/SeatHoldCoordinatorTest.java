import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class SeatHoldCoordinatorTest {

    private static class MockLockStore implements SeatHoldCoordinator.LockStore {
        public boolean tryLockSeat(String e, String s, String h, Instant ex) { return true; }
        public void unlockSeat(String e, String s, String h) {}
        public Optional<String> currentOwner(String e, String s) { return Optional.empty(); }
    }

    private static class MockHoldLedger implements SeatHoldCoordinator.HoldLedger {
        public SeatHoldCoordinator.HoldToken save(SeatHoldCoordinator.HoldToken t) { return t; }
        public Optional<SeatHoldCoordinator.HoldToken> find(String h) { return Optional.empty(); }
        public void markExpired(String h) {}
    }

    @Test
    public void testReserveSeatsSuccess() {
        SeatHoldCoordinator coordinator = new SeatHoldCoordinator(new MockLockStore(), new MockHoldLedger());
        List<String> seats = Arrays.asList("A1", "A2");
        SeatHoldCoordinator.HoldToken token = coordinator.reserveSeats("user1", "event1", seats, 60);
        
        Assertions.assertNotNull(token.getHoldId());
        Assertions.assertEquals("user1", token.getUserId());
        Assertions.assertEquals(2, token.getSeatIds().size());
    }

    @Test
    public void testReserveSeatsRejectionWhenLockFails() {
        SeatHoldCoordinator.LockStore failingStore = new MockLockStore() {
            @Override
            public boolean tryLockSeat(String e, String s, String h, Instant ex) {
                return false;
            }
        };
        SeatHoldCoordinator coordinator = new SeatHoldCoordinator(failingStore, new MockHoldLedger());
        
        Assertions.assertThrows(RuntimeException.class, () -> {
            coordinator.reserveSeats("user1", "event1", Arrays.asList("A1"), 60);
        });
    }

    @Test
    public void testReleaseSeatsReturnsFalseForNonExistentHold() {
        SeatHoldCoordinator coordinator = new SeatHoldCoordinator(new MockLockStore(), new MockHoldLedger());
        boolean released = coordinator.releaseSeats("non-existent-id", "expired");
        
        Assertions.assertEquals(false, released);
    }
}
