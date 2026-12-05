import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

public class BackpressureBufferV3Test {
    @Test
    public void signalsFollowTheSize() {
        BackpressureBuffer<Integer> b = new BackpressureBuffer<>(4, 3, 1);
        String[] want = {"accepted", "accepted", "slow_down", "slow_down", "rejected", "rejected"};
        for (int i = 0; i < want.length; i++) {
            assertEquals(want[i], b.offer(i));
        }
        assertEquals(4, b.size());
        assertEquals(2, b.rejectedCount());
        assertTrue(b.isSlow());
    }

    @Test
    public void slowModeEndsOnlyAtTheLowMark() {
        BackpressureBuffer<Integer> b = new BackpressureBuffer<>(4, 3, 1);
        for (int i = 0; i < 4; i++) {
            b.offer(i);
        }
        assertEquals(List.of(0), b.takeBatch(1));
        assertTrue(b.isSlow());
        assertEquals("slow_down", b.offer(9));
        assertEquals(List.of(1, 2, 3), b.takeBatch(3));
        assertFalse(b.isSlow());
        assertEquals("accepted", b.offer(10));
    }

    @Test
    public void hysteresisKeepsSlowModeBetweenTheMarks() {
        BackpressureBuffer<Integer> b = new BackpressureBuffer<>(10, 6, 2);
        for (int i = 0; i < 6; i++) {
            b.offer(i);
        }
        assertTrue(b.isSlow());
        b.takeBatch(3);
        assertTrue(b.isSlow());
        assertEquals("slow_down", b.offer(7));
        b.takeBatch(3);
        assertFalse(b.isSlow());
    }

    @Test
    public void takeBatchIsFifoAndBounded() {
        BackpressureBuffer<Integer> b = new BackpressureBuffer<>(5, 5, 0);
        for (int i = 0; i < 5; i++) {
            b.offer(i);
        }
        assertEquals(List.of(0, 1), b.takeBatch(2));
        assertEquals(List.of(2, 3, 4), b.takeBatch(10));
        assertEquals(List.of(), b.takeBatch(1));
        assertEquals(0, b.size());
    }

    @Test
    public void aRejectedItemIsNotStoredAndDrainAcceptsAgain() {
        BackpressureBuffer<String> b = new BackpressureBuffer<>(2, 2, 0);
        b.offer("a");
        assertEquals("slow_down", b.offer("b"));
        assertEquals("rejected", b.offer("c"));
        assertEquals(List.of("a", "b"), b.takeBatch(5));
        assertFalse(b.isSlow());
        assertEquals("accepted", b.offer("d"));
    }

    @Test
    public void highMarkEqualToCapacitySignalsOnTheLastFreeSlot() {
        BackpressureBuffer<Integer> b = new BackpressureBuffer<>(3, 3, 0);
        assertEquals("accepted", b.offer(1));
        assertEquals("accepted", b.offer(2));
        assertEquals("slow_down", b.offer(3));
        assertEquals("rejected", b.offer(4));
    }

    @Test
    public void takeThatLeavesSizeAboveLowMarkKeepsSlowMode() {
        BackpressureBuffer<Integer> b = new BackpressureBuffer<>(4, 2, 0);
        b.offer(1);
        b.offer(2);
        assertTrue(b.isSlow());
        assertEquals(List.of(1), b.takeBatch(1));
        assertTrue(b.isSlow());
    }

    @Test
    public void validation() {
        int[][] bad = {{4, 3, 3}, {4, 5, 1}, {4, 3, -1}, {2, 3, 1}};
        for (int[] a : bad) {
            Exception e = assertThrows(IllegalArgumentException.class, () -> new BackpressureBuffer<Integer>(a[0], a[1], a[2]));
            assertEquals("marks must satisfy 0 <= low_mark < high_mark <= capacity", e.getMessage());
        }
        BackpressureBuffer<Integer> b = new BackpressureBuffer<>(4, 3, 1);
        for (int n : new int[] {0, -1}) {
            Exception e = assertThrows(IllegalArgumentException.class, () -> b.takeBatch(n));
            assertEquals("max_items must be positive", e.getMessage());
        }
    }
}
