import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class KeyHashPartitionStrategyTest {

    @Test
    public void testDeterministicPartitionAssignment() {
        KeyHashPartitionStrategy strategy = new KeyHashPartitionStrategy();
        int partitionCount = 4;
        String key = "test-key";

        int firstResult = strategy.selectPartition(key, partitionCount);
        int secondResult = strategy.selectPartition(key, partitionCount);

        Assertions.assertEquals(firstResult, secondResult, "Same key must map to the same partition");
        Assertions.assertTrue(firstResult >= 0 && firstResult < partitionCount, "Partition index out of bounds");
    }

    @Test
    public void testNullKeyFallbackToRoundRobin() {
        KeyHashPartitionStrategy strategy = new KeyHashPartitionStrategy();
        int partitionCount = 2;

        int p1 = strategy.selectPartition(null, partitionCount);
        int p2 = strategy.selectPartition(null, partitionCount);
        int p3 = strategy.selectPartition(null, partitionCount);

        // RoundRobin strategy cycles through 0, 1, 0...
        Assertions.assertEquals(0, p1);
        Assertions.assertEquals(1, p2);
        Assertions.assertEquals(0, p3);
    }

    @Test
    public void testInvalidPartitionCountThrowsException() {
        KeyHashPartitionStrategy strategy = new KeyHashPartitionStrategy();
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            strategy.selectPartition("key", 0);
        }, "Should throw exception for partition count < 1");
    }
}
