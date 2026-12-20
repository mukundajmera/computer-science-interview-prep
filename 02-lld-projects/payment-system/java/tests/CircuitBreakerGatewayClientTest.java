import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.concurrent.TimeoutException;

public class CircuitBreakerGatewayClientTest {

    @Test
    public void testChargeSuccessReturnsValidResponse() throws TimeoutException {
        CircuitBreakerGatewayClient client = new CircuitBreakerGatewayClient();
        CircuitBreakerGatewayClient.GatewayResponse response = client.charge(100, "abc");
        
        Assertions.assertEquals("SUCCESS", response.status);
        Assertions.assertEquals("ref_abc", response.referenceId);
        Assertions.assertEquals("CircuitBreakerGatewayClient", client.getId());
    }

    @Test
    public void testChargeDeclinedForSpecificAmount() throws TimeoutException {
        CircuitBreakerGatewayClient client = new CircuitBreakerGatewayClient();
        CircuitBreakerGatewayClient.GatewayResponse response = client.charge(2000, "token");
        
        Assertions.assertEquals("DECLINED", response.status);
        Assertions.assertNull(response.referenceId);
    }

    @Test
    public void testChargeThrowsExceptionForTimeoutAndCrash() {
        CircuitBreakerGatewayClient client = new CircuitBreakerGatewayClient();
        
        // Test TimeoutException
        Assertions.assertThrows(TimeoutException.class, () -> {
            client.charge(3000, "token");
        });
        
        // Test RuntimeException
        Assertions.assertThrows(RuntimeException.class, () -> {
            client.charge(4000, "token");
        });
    }
}
