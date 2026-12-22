import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.concurrent.Callable;

public class RetryWithBackoffTest {

    @Test
    public void testExecuteReturnsValueOnFirstAttempt() throws Exception {
        RetryWithBackoff retry = new RetryWithBackoff(1, 10, 2.0, 100, 0.1);
        String result = retry.execute(() -> "Success");
        Assertions.assertEquals("Success", result);
    }

    @Test
    public void testExecuteThrowsExceptionWhenMaxRetriesExceeded() {
        RetryWithBackoff retry = new RetryWithBackoff(2, 1, 1.0, 1, 0.0);
        RuntimeException exception = Assertions.assertThrows(RuntimeException.class, () -> {
            retry.execute(() -> {
                throw new Exception("Always fails");
            });
        });
        Assertions.assertEquals("All retries failed", exception.getMessage());
        Assertions.assertEquals("Always fails", exception.getCause().getMessage());
    }

    @Test
    public void testExecuteSucceedsAfterTransientFailure() throws Exception {
        RetryWithBackoff retry = new RetryWithBackoff(3, 1, 1.0, 1, 0.0);
        int[] attempts = {0};
        String result = retry.execute(() -> {
            attempts[0]++;
            if (attempts[0] < 2) {
                throw new Exception("Transient");
            }
            return "Recovered";
        });
        Assertions.assertEquals(2, attempts[0]);
        Assertions.assertEquals("Recovered", result);
    }
}
