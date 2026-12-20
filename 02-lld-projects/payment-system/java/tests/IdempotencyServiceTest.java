import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class IdempotencyServiceTest {

    @Test
    public void testCheckOrAcquireNormalFlow() {
        IdempotencyService service = new IdempotencyService();
        String key = "tx_123";
        String hash = "hash_abc";

        // First call: should return null (acquire)
        String firstResult = service.checkOrAcquire(key, hash);
        Assertions.assertNull(firstResult);

        // Save response
        service.saveResponse(key, "SUCCESS:tx_123");

        // Second call: should return the saved response
        String secondResult = service.checkOrAcquire(key, hash);
        Assertions.assertEquals("SUCCESS:tx_123", secondResult);
    }

    @Test
    public void testCheckOrAcquireEmptyInputs() {
        IdempotencyService service = new IdempotencyService();
        
        // Testing with empty strings as valid keys/hashes
        String result = service.checkOrAcquire("", "");
        Assertions.assertNull(result);
        
        service.saveResponse("", "DONE");
        String result2 = service.checkOrAcquire("", "");
        Assertions.assertEquals("DONE", result2);
    }

    @Test
    public void testCheckOrAcquireRejectsChangedPayload() {
        IdempotencyService service = new IdempotencyService();
        String key = "tx_123";
        
        service.checkOrAcquire(key, "hash_original");
        
        // Attempting to use the same key with a different hash should throw exception
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            service.checkOrAcquire(key, "hash_changed");
        });
    }
}
