package v2_realistic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class AsyncReplicationTest {

    @Test
    public void testPrimaryWriteAndRead() {
        AsyncReplication replication = new AsyncReplication(1, 0);
        replication.write("key1", "value1");
        
        // Consistent read should return the value from primary if replica is not ready
        String result = replication.readConsistent("key1");
        Assertions.assertEquals("value1", result, "Consistent read should return value written to primary");
        
        replication.shutdown();
    }

    @Test
    public void testReadNonExistentKeyReturnsNull() {
        AsyncReplication replication = new AsyncReplication(1, 0);
        
        String resultEventual = replication.readEventual("missing");
        String resultConsistent = replication.readConsistent("missing");
        
        Assertions.assertNull(resultEventual, "Eventual read of missing key should be null");
        Assertions.assertNull(resultConsistent, "Consistent read of missing key should be null");
        
        replication.shutdown();
    }

    @Test
    public void testShutdownThrowsExceptionOnSubsequentWrite() {
        AsyncReplication replication = new AsyncReplication(1, 0);
        replication.shutdown();
        
        // The executor service is shut down, so submitting new tasks should fail
        Assertions.assertThrows(java.util.concurrent.RejectedExecutionException.class, () -> {
            replication.write("key", "value");
        }, "Writing after shutdown should trigger a RejectedExecutionException");
    }
}
