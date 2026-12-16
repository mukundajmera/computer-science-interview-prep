import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class StripeGatewayAdapterTest {

    @Test
    public void testProcessPaymentSuccess() {
        StripeGatewayAdapter adapter = new StripeGatewayAdapter();
        PaymentRequest request = new PaymentRequest("req1", "key1", 100.0, "USD", "user1");
        
        PaymentResponse response = adapter.processPayment(request);
        
        Assertions.assertEquals(PaymentResponse.Status.SUCCESS, response.getStatus());
        Assertions.assertEquals("Stripe", response.getGatewayName());
        Assertions.assertNotNull(response.getTransactionId());
    }

    @Test
    public void testCircuitBreakerRejection() {
        StripeGatewayAdapter adapter = new StripeGatewayAdapter();
        
        // Force the circuit breaker to open by recording failures
        // The threshold is 3 failures
        for (int i = 0; i < 3; i++) {
            adapter.recordMetrics(false, 10.0);
        }
        
        PaymentRequest request = new PaymentRequest("req2", "key2", 50.0, "USD", "user2");
        PaymentResponse response = adapter.processPayment(request);
        
        Assertions.assertEquals(PaymentResponse.Status.FAILED, response.getStatus());
        Assertions.assertEquals("Circuit breaker open", response.getMessage());
    }

    @Test
    public void testMetricsInitialization() {
        StripeGatewayAdapter adapter = new StripeGatewayAdapter();
        
        // Default success rate should be 1.0 (100%)
        Assertions.assertEquals(1.0, adapter.getSuccessRate(), 0.001);
        // Default latency should be 0.0
        Assertions.assertEquals(0.0, adapter.getAverageLatency(), 0.001);
    }
}
