import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PaymentMethodTest {

    @Test
    public void testValidPaymentMethodCreation() {
        PaymentMethod pm = new PaymentMethod("pm_123", "CARD", "tok_abc");
        Assertions.assertEquals("pm_123", pm.getMethodId());
        Assertions.assertEquals("CARD", pm.getMethodType());
        Assertions.assertEquals("tok_abc", pm.getToken());
        Assertions.assertEquals(true, pm.isValid());
    }

    @Test
    public void testInvalidPaymentMethodWithEmptyFields() {
        PaymentMethod pm = new PaymentMethod("", "", "");
        Assertions.assertEquals(false, pm.isValid());
        
        PaymentMethod pmNull = new PaymentMethod(null, null, null);
        Assertions.assertEquals(false, pmNull.isValid());
    }

    @Test
    public void testDescribeMethodReturnsCorrectFormat() {
        PaymentMethod pm = new PaymentMethod();
        String description = pm.describe();
        Assertions.assertEquals("PaymentMethod:PaymentMethod", description);
    }
}
