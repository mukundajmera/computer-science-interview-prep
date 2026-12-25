import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.concurrent.Future;

public class WorkerPoolTest {

    @Test
    public void testSubmitTaskSuccessfully() throws Exception {
        WorkerPool pool = new WorkerPool(2);
        try {
            Future<?> future = pool.submit(() -> {
                // Simple task
            });
            Assertions.assertNotNull(future);
            Assertions.assertFalse(future.isCancelled());
        } finally {
            pool.shutdown();
        }
    }

    @Test
    public void testConstructorThrowsExceptionForInvalidWorkerCount() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new WorkerPool(0);
        });
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new WorkerPool(-5);
        });
    }

    @Test
    public void testSubmitThrowsExceptionAfterShutdown() {
        WorkerPool pool = new WorkerPool(1);
        pool.shutdown();
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            pool.submit(() -> {});
        });
    }
}
