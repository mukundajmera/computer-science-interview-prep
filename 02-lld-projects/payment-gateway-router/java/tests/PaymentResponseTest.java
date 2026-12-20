import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PaymentResponseTest {

    @Test
    public void testSuccessfulPaymentResponseCreation() {
        String txId = "tx-123";
        String msg = "Success";
        String gateway = "Stripe";
        PaymentResponse response = new PaymentResponse(txId, PaymentResponse.Status.SUCCESS, msg, gateway);

        Assertions.assertEquals(txId, response.getTransactionId());
        Assertions.assertEquals(PaymentResponse.Status.SUCCESS, response.getStatus());
        Assertions.assertEquals(gateway, response.getGatewayName());
    }

    @Test
    public void testEdgeCaseNullValues() {
        // Testing constructor with nulls for fields that allow it
        PaymentResponse response = new PaymentResponse(null, PaymentResponse.Status.FAILED, null, null);

        Assertions.assertNull(response.getTransactionId());
        Assertions.assertEquals(PaymentResponse.Status.FAILED, response.getStatus());
        Assertions.assertNull(response.getMessage());
        Assertions.assertNull(response.getGatewayName());
    }

    @Test
    public void testConflictStatusRejection() {
        PaymentResponse response = new PaymentResponse("tx-999", PaymentResponse.Status.CONFLICT, "Concurrent request", "Razorpay");

        Assertions.assertEquals(PaymentResponse.Status.CONFLICT, response.getStatus());
        Assertions.assertEquals("Concurrent request", response.getMessage());
        Assertions.assertNotEquals(PaymentResponse.Status.SUCCESS, response.getStatus());
    }
}
