/**
 * Tests for the v3-expert SkipLockedQueue: FIFO order, empty dequeue, and
 * interleaved operations.
 *
 * Converted from the pre-existing one-case stub SkipLockedQueueTest.java;
 * the original assertion survives in fifoOrder. Bare `assert` replaced with
 * explicit AssertionError checks (asserts are inert without -ea).
 */
public class SkipLockedQueueV3Test {

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) {
        fifoOrder();
        emptyDequeueReturnsNull();
        interleavedEnqueueDequeue();
        System.out.println("SkipLockedQueueV3Test passed");
    }

    private static void fifoOrder() {
        SkipLockedQueue q = new SkipLockedQueue();
        q.enqueue(1);
        q.enqueue(2);
        q.enqueue(3);
        check(q.dequeue() == 1, "first out should be 1");
        check(q.dequeue() == 2, "second out should be 2");
        check(q.dequeue() == 3, "third out should be 3");
    }

    private static void emptyDequeueReturnsNull() {
        SkipLockedQueue q = new SkipLockedQueue();
        check(q.dequeue() == null, "empty queue should dequeue null");
        q.enqueue(1);
        check(q.dequeue() == 1, "enqueued item should come out");
        check(q.dequeue() == null, "drained queue should dequeue null");
    }

    private static void interleavedEnqueueDequeue() {
        SkipLockedQueue q = new SkipLockedQueue();
        q.enqueue(1);
        check(q.dequeue() == 1, "a");
        q.enqueue(2);
        q.enqueue(3);
        check(q.dequeue() == 2, "b");
        q.enqueue(4);
        check(q.dequeue() == 3 && q.dequeue() == 4, "c then d");
        check(q.dequeue() == null, "empty at the end");
    }
}
