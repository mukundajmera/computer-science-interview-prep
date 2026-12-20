import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PaymentRequestTest {

    @Test
    public void testPaymentRequestCreationAndGetters() {
        PaymentRequest request = new PaymentRequest("req-001", "key-123", 99.99, "USD", "user-abc");
        
        Assertions.assertEquals("req-001", request.getId());
        Assertions.assertEquals("key-123", request.getIdempotencyKey());
        Assertions.assertEquals(99.99, request.getAmount(), 0.001);
        Assertions.assertEquals("USD", request.getCurrency());
        Assertions.assertEquals("user-abc", request.getUserId());
    }

    @Test
    public void testPaymentRequestWithZeroAmount() {
        PaymentRequest request = new PaymentRequest("req-002", null, 0.0, "EUR", "user-xyz");
        
        Assertions.assertEquals(0.0, request.getAmount(), 0.0);
        Assertions.assertNull(request.getIdempotencyKey());
    }

    @Test
    public void testPaymentRequestWithEmptyStrings() {
        PaymentRequest request = new PaymentRequest("", "", 10.0, "", "");
        
        Assertions.assertEquals("", request.getId());
        Assertions.assertEquals("", request.getIdempotencyKey());
        Assertions.assertEquals("", request.getCurrency());
        Assertions.assertEquals("", request.getUserId());
    }
}
