import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.time.Instant;

public class AccessTokenTest {

    @Test
    public void testAccessTokenInitializationAndGetters() {
        String code = "T-123";
        String compartmentId = "C-1";
        Instant expiry = Instant.parse("2023-10-01T10:00:00Z");
        AccessToken token = new AccessToken(code, compartmentId, expiry);

        Assertions.assertEquals(code, token.getCode());
        Assertions.assertEquals(compartmentId, token.getCompartmentId());
    }

    @Test
    public void testIsExpiredWithBoundaryConditions() {
        Instant expiry = Instant.parse("2023-10-01T10:00:00Z");
        AccessToken token = new AccessToken("T-1", "C-1", expiry);

        // Before expiry
        Assertions.assertEquals(false, token.isExpired(expiry.minusSeconds(1)));
        // Exactly at expiry
        Assertions.assertEquals(false, token.isExpired(expiry));
        // After expiry
        Assertions.assertEquals(true, token.isExpired(expiry.plusSeconds(1)));
    }

    @Test
    public void testNullInputsInConstructor() {
        // The class does not perform validation, so it should accept nulls without throwing
        // This test verifies the behavior of the existing implementation
        AccessToken token = new AccessToken(null, null, null);
        
        Assertions.assertEquals(null, token.getCode());
        Assertions.assertEquals(null, token.getCompartmentId());
        
        // Calling isExpired with null should throw a NullPointerException as per standard Java behavior
        Assertions.assertThrows(NullPointerException.class, () -> {
            token.isExpired(null);
        });
    }
}
