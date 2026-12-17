import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class BulkheadTest {

    @Test
    public void testSuccessfulAcquireAndRelease() {
        Bulkhead bulkhead = new Bulkhead(1);
        
        boolean acquired = bulkhead.tryAcquire();
        Assertions.assertTrue(acquired, "Should acquire slot when empty");
        Assertions.assertEquals(1, bulkhead.inFlight());
        Assertions.assertEquals(1, bulkhead.admittedCount());
        
        bulkhead.release();
        Assertions.assertEquals(0, bulkhead.inFlight());
    }

    @Test
    public void testRejectionWhenFull() {
        Bulkhead bulkhead = new Bulkhead(1);
        
        // Fill the bulkhead
        bulkhead.tryAcquire();
        
        // Attempt to acquire again
        boolean acquired = bulkhead.tryAcquire();
        Assertions.assertFalse(acquired, "Should reject when full");
        Assertions.assertEquals(1, bulkhead.rejectedCount());
        Assertions.assertEquals(1, bulkhead.inFlight());
    }

    @Test
    public void testReleaseWithoutAcquireThrowsException() {
        Bulkhead bulkhead = new Bulkhead(5);
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            bulkhead.release();
        }, "Releasing without an active acquire should throw IllegalStateException");
    }
}
