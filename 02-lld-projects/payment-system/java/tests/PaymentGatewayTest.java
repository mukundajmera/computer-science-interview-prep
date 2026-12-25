import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PaymentGatewayTest {

    @Test
    public void testChargeSuccessReturnsValidReference() {
        PaymentGateway gateway = new PaymentGateway("TestGateway");
        Money money = new Money(100L, "USD");
        PaymentMethod method = new PaymentMethod("pm_1", "CARD", "tok_valid");
        PaymentRequest request = new PaymentRequest("req_1", money, method, "idem_1");

        PaymentGateway.ChargeResult result = gateway.charge(request);

        Assertions.assertTrue(result.success);
        Assertions.assertEquals("gw_ref_1", result.gatewayRef);
    }

    @Test
    public void testChargeWithZeroAmountFails() {
        PaymentGateway gateway = new PaymentGateway();
        Money zeroMoney = new Money(0L, "USD");
        PaymentMethod method = new PaymentMethod("pm_1", "CARD", "tok_valid");
        PaymentRequest request = new PaymentRequest("req_1", zeroMoney, method, "idem_1");

        PaymentGateway.ChargeResult result = gateway.charge(request);

        Assertions.assertFalse(result.success);
        Assertions.assertEquals("", result.gatewayRef);
    }

    @Test
    public void testChargeWithFailTokenReturnsFailure() {
        PaymentGateway gateway = new PaymentGateway();
        Money money = new Money(500L, "USD");
        PaymentMethod failMethod = new PaymentMethod("pm_1", "CARD", "tok_fail");
        PaymentRequest request = new PaymentRequest("req_1", money, failMethod, "idem_1");

        PaymentGateway.ChargeResult result = gateway.charge(request);

        Assertions.assertFalse(result.success);
        Assertions.assertEquals("", result.gatewayRef);
    }
}
