import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class WeightedPermitGateTest {

    @Test
    public void testAcquireAndReleaseUpdatesAvailablePermits() throws InterruptedException {
        WeightedPermitGate gate = new WeightedPermitGate(10);
        
        boolean acquired = gate.tryAcquire(3, 0);
        Assertions.assertTrue(acquired, "Should acquire 3 permits");
        Assertions.assertEquals(7, gate.availablePermits(), "Available permits should be 7");
        
        gate.release(2);
        Assertions.assertEquals(9, gate.availablePermits(), "Available permits should be 9 after releasing 2");
    }

    @Test
    public void testInvalidPermitWeightThrowsException() {
        WeightedPermitGate gate = new WeightedPermitGate(5);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            gate.tryAcquire(0, 0);
        }, "Should throw exception for 0 permits");
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            gate.tryAcquire(6, 0);
        }, "Should throw exception for permits exceeding max");
    }

    @Test
    public void testTryAcquireReturnsFalseOnTimeout() throws InterruptedException {
        WeightedPermitGate gate = new WeightedPermitGate(5);
        
        // Consume all permits
        gate.tryAcquire(5, 0);
        
        // Try to acquire more with 0 timeout
        boolean acquired = gate.tryAcquire(1, 0);
        
        Assertions.assertFalse(acquired, "Should return false when no permits available and timeout is 0");
        Assertions.assertEquals(0, gate.availablePermits(), "Available permits should remain 0");
    }
}
