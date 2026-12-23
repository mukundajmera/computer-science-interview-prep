import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class BackpressureBufferTest {

    @Test
    public void testNormalFlowAndBackpressureTransition() {
        // Capacity 4, HighMark 3, LowMark 1
        BackpressureBuffer<String> buffer = new BackpressureBuffer<>(4, 3, 1);

        Assertions.assertEquals("accepted", buffer.offer("A"));
        Assertions.assertEquals("accepted", buffer.offer("B"));
        Assertions.assertEquals("slow_down", buffer.offer("C"));
        Assertions.assertEquals("slow_down", buffer.offer("D"));
        
        Assertions.assertEquals(4, buffer.size());
        Assertions.assertEquals(true, buffer.isSlow());
    }

    @Test
    public void testRejectionWhenCapacityExceeded() {
        BackpressureBuffer<Integer> buffer = new BackpressureBuffer<>(2, 2, 1);
        
        buffer.offer(1);
        buffer.offer(2);
        
        Assertions.assertEquals("rejected", buffer.offer(3));
        Assertions.assertEquals(1L, buffer.rejectedCount());
        Assertions.assertEquals(2, buffer.size());
    }

    @Test
    public void testTakeBatchResetsSlowModeBelowLowMark() {
        BackpressureBuffer<Integer> buffer = new BackpressureBuffer<>(5, 3, 1);
        
        buffer.offer(1);
        buffer.offer(2);
        buffer.offer(3);
        Assertions.assertEquals(true, buffer.isSlow());
        
        // Take 3 items, size becomes 0, which is <= lowMark (1)
        List<Integer> batch = buffer.takeBatch(3);
        Assertions.assertEquals(3, batch.size());
        Assertions.assertEquals(false, buffer.isSlow());
    }

    @Test
    public void testInvalidConstructorArguments() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new BackpressureBuffer<>(1, 5, 2);
        });
    }

    @Test
    public void testTakeBatchInvalidInput() {
        BackpressureBuffer<Integer> buffer = new BackpressureBuffer<>(5, 3, 1);
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            buffer.takeBatch(0);
        });
    }
}
