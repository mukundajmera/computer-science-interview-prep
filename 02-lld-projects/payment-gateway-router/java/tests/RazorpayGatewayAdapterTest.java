import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class RazorpayGatewayAdapterTest {

    @Test
    public void testProcessPaymentReturnsSuccess() {
        RazorpayGatewayAdapter adapter = new RazorpayGatewayAdapter();
        PaymentRequest request = new PaymentRequest("req1", "key1", 100.0, "INR", "user1");
        
        PaymentResponse response = adapter.processPayment(request);
        
        Assertions.assertEquals(PaymentResponse.Status.SUCCESS, response.getStatus());
        Assertions.assertEquals("Razorpay", response.getGatewayName());
        Assertions.assertNotNull(response.getTransactionId());
    }

    @Test
    public void testMetricsInitialization() {
        RazorpayGatewayAdapter adapter = new RazorpayGatewayAdapter();
        
        Assertions.assertEquals(1.0, adapter.getSuccessRate(), 0.001);
        Assertions.assertEquals(0.0, adapter.getAverageLatency(), 0.001);
        Assertions.assertEquals("Razorpay", adapter.getName());
    }

    @Test
    public void testCircuitBreakerRejection() {
        RazorpayGatewayAdapter adapter = new RazorpayGatewayAdapter();
        
        // Force circuit breaker to open by recording failures
        for (int i = 0; i < 5; i++) {
            adapter.recordMetrics(false, 100.0);
        }
        
        PaymentRequest request = new PaymentRequest("req2", "key2", 50.0, "INR", "user2");
        PaymentResponse response = adapter.processPayment(request);
        
        Assertions.assertEquals(PaymentResponse.Status.FAILED, response.getStatus());
        Assertions.assertEquals("Circuit breaker open", response.getMessage());
    }
}
