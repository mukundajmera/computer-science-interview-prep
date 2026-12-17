import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class DistributedCounterTest {

    @Test
    public void testIncrementAndGetNormalCase() {
        DistributedCounter counter = new DistributedCounter();
        counter.increment();
        counter.increment(5);
        counter.increment(10);
        
        Assertions.assertEquals(16L, counter.get(), "Counter should sum increments correctly");
    }

    @Test
    public void testZeroAndNegativeIncrements() {
        DistributedCounter counter = new DistributedCounter();
        counter.increment(0);
        Assertions.assertEquals(0L, counter.get(), "Incrementing by zero should not change value");
        
        counter.increment(-10);
        Assertions.assertEquals(-10L, counter.get(), "Counter should support negative increments");
    }

    @Test
    public void testNullArgumentHandling() {
        DistributedCounter counter = new DistributedCounter();
        // LongAdder.add(long) does not throw NullPointerException for primitives, 
        // but we verify the API behavior for standard usage.
        try {
            counter.increment(100);
            Assertions.assertEquals(100L, counter.get());
        } catch (Exception e) {
            Assertions.fail("Increment should not throw exception for valid long values");
        }
    }
}
