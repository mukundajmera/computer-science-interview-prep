import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class RegistryFactoryV3Test {

    @Test
    @DisplayName("Built-in types create the expected processors")
    void testBuiltInTypes() {
        assertTrue(PaymentProcessorFactory.create("credit_card") instanceof CreditCardProcessor);
        assertEquals("PayPal", PaymentProcessorFactory.create("paypal").getProviderName());
        assertEquals("Crypto (BTC)", PaymentProcessorFactory.create("bitcoin").getProviderName());
        assertEquals("Crypto (ETH)", PaymentProcessorFactory.create("ethereum").getProviderName());
    }

    @Test
    @DisplayName("Lookup is case-insensitive and supports() reports membership")
    void testCaseInsensitiveAndSupports() {
        assertEquals("PayPal", PaymentProcessorFactory.create("PayPal").getProviderName());
        assertTrue(PaymentProcessorFactory.supports("CREDIT_CARD"));
        assertFalse(PaymentProcessorFactory.supports("venmo"));
    }

    @Test
    @DisplayName("Unknown type raises with the supported list")
    void testUnknownType() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> PaymentProcessorFactory.create("venmo"));
        assertTrue(error.getMessage().contains("Unknown payment type: venmo"));
        assertTrue(error.getMessage().contains("paypal"));
    }

    @Test
    @DisplayName("Runtime registration adds a type")
    void testRuntimeRegistration() {
        // The registry has no unregister, so use a name no other test reads.
        PaymentProcessorFactory.register("Apple-Pay-V3-Test", ApplePayProcessor::new);
        assertTrue(PaymentProcessorFactory.supports("apple-pay-v3-test"));
        assertEquals("Apple Pay", PaymentProcessorFactory.create("apple-pay-v3-test").getProviderName());
    }

    @Test
    @DisplayName("Each create call returns a new instance")
    void testNewInstanceEachTime() {
        assertNotSame(PaymentProcessorFactory.create("paypal"), PaymentProcessorFactory.create("paypal"));
    }
}
