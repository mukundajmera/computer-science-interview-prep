import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;

class PaymentAdapterV2Test {

    private static final Map<String, String> CARD = Map.of(
        "number", "4111111111111111",
        "expiry", "12/25",
        "cvv", "123");

    static class RecordingStripe extends StripeAPI {
        int lastCents = -1;
        String lastCurrency;
        String lastToken;
        int lastRefundCents = -1;

        @Override
        public String createCharge(int amountInCents, String currency, String cardToken) {
            lastCents = amountInCents;
            lastCurrency = currency;
            lastToken = cardToken;
            return super.createCharge(amountInCents, currency, cardToken);
        }

        @Override
        public boolean createRefund(String chargeId, int amountInCents) {
            lastRefundCents = amountInCents;
            return true;
        }
    }

    @Test
    @DisplayName("Stripe adapter converts dollars to cents and tokenizes the card")
    void testStripeConvertsToCents() {
        RecordingStripe api = new RecordingStripe();
        assertTrue(new StripeAdapter(api).processPayment(12.5, "EUR", CARD));
        assertEquals(1250, api.lastCents);
        assertEquals("EUR", api.lastCurrency);
        assertEquals("tok_1111", api.lastToken);
    }

    @Test
    @DisplayName("Stripe adapter truncates fractional cents")
    void testStripeTruncates() {
        // (int) (19.99 * 100) is 1998 because of binary floating point; pinned as current behavior.
        RecordingStripe api = new RecordingStripe();
        new StripeAdapter(api).processPayment(19.99, "USD", CARD);
        assertEquals(1998, api.lastCents);
    }

    @Test
    @DisplayName("Stripe refund converts to cents")
    void testStripeRefund() {
        RecordingStripe api = new RecordingStripe();
        assertTrue(new StripeAdapter(api).refund("ch_1", 3.25));
        assertEquals(325, api.lastRefundCents);
    }

    @Test
    @DisplayName("Stripe adapter fails on a card without a number")
    void testStripeMissingCardNumber() {
        StripeAdapter adapter = new StripeAdapter(new StripeAPI());
        assertThrows(NullPointerException.class, () -> adapter.processPayment(1.0, "USD", Map.of()));
    }

    @Test
    @DisplayName("PayPal adapter reports a completed payment and supports refunds")
    void testPayPal() {
        PaymentProcessor processor = new PayPalAdapter(new PayPalSDK());
        assertTrue(processor.processPayment(10.0, "USD", Map.of()));
        assertTrue(processor.refund("pp_1", 5.0));
        assertEquals("PayPal", processor.getProviderName());
    }

    @Test
    @DisplayName("PayPal adapter returns false when the payment is not completed")
    void testPayPalNotCompleted() {
        PayPalSDK pending = new PayPalSDK() {
            @Override
            public PayPalPayment executePayment(PayPalPayment payment, String payerId) {
                return payment;
            }
        };
        assertFalse(new PayPalAdapter(pending).processPayment(10.0, "USD", Map.of()));
    }

    @Test
    @DisplayName("Square adapter maps amount and currency and uses the card number as source")
    void testSquareMapping() {
        final SquareClient.SquarePaymentRequest[] seen = new SquareClient.SquarePaymentRequest[1];
        SquareClient client = new SquareClient() {
            @Override
            public SquarePaymentResult charge(SquarePaymentRequest request) {
                seen[0] = request;
                return super.charge(request);
            }
        };
        assertTrue(new SquareAdapter(client).processPayment(2.5, "USD", CARD));
        assertEquals(250L, seen[0].amountMoney.amount);
        assertEquals("USD", seen[0].amountMoney.currency);
        assertEquals("4111111111111111", seen[0].sourceId);
    }

    @Test
    @DisplayName("Every adapter supports refunds through the shared interface")
    void testAllRefund() {
        List<PaymentProcessor> processors = List.of(
            new StripeAdapter(new StripeAPI()),
            new PayPalAdapter(new PayPalSDK()),
            new SquareAdapter(new SquareClient()));
        for (PaymentProcessor p : processors) {
            assertTrue(p.refund("txn", 1.0), p.getProviderName());
        }
    }

    @Test
    @DisplayName("PaymentService checks out through the selected adapter")
    void testServiceCheckout() {
        RecordingStripe api = new RecordingStripe();
        PaymentService service = new PaymentService();
        service.setProcessor(new StripeAdapter(api));
        assertTrue(service.checkout(2.0, CARD));
        assertEquals(200, api.lastCents);
        assertEquals("USD", api.lastCurrency);
    }

    @Test
    @DisplayName("PaymentService without a processor fails")
    void testServiceWithoutProcessor() {
        PaymentService service = new PaymentService();
        assertThrows(NullPointerException.class, () -> service.checkout(1.0, CARD));
    }
}
