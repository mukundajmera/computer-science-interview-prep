import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import templatemethod.v3.PaymentTransactionTemplateDemo.*;

public class PaymentTransactionV3Test {

    @Test
    @DisplayName("Successful payment is audited and not compensated")
    void testSuccessfulPayment() {
        TransactionResult result = new CreditCardProcessor().processPayment("TXN-101", 250.0, "USD");
        assertTrue(result.isSuccess());
        assertEquals("Success", result.getMessage());
        assertTrue(result.getAuditLogs().contains("Audit record stored for TXN-101"));
        assertTrue(result.getAuditLogs().stream().noneMatch(l -> l.contains("Compensation")));
    }

    @Test
    @DisplayName("Fraud hook blocks amounts at the 10000 boundary")
    void testFraudBoundary() {
        PaymentProcessorTemplate card = new CreditCardProcessor();
        TransactionResult blocked = card.processPayment("TXN-102", 10000.0, "USD");
        assertFalse(blocked.isSuccess());
        assertEquals("Fraud check failed", blocked.getMessage());
        assertTrue(blocked.getAuditLogs().stream().anyMatch(l -> l.contains("Compensation executed")));
        assertTrue(card.processPayment("TXN-102b", 9999.99, "USD").isSuccess());
    }

    @Test
    @DisplayName("Debit failure triggers compensation")
    void testDebitFailureCompensates() {
        TransactionResult result = new HighRiskCryptoProcessor(true).processPayment("TXN-103", 500.0, "ETH");
        assertFalse(result.isSuccess());
        assertEquals("Payment debit declined", result.getMessage());
        assertTrue(result.getAuditLogs().stream()
            .anyMatch(l -> l.contains("Compensation executed for TXN-103: Debit failure")));
    }

    @Test
    @DisplayName("Crypto processor overrides the fraud-check hook")
    void testCryptoSkipsFraudCheck() {
        assertTrue(new HighRiskCryptoProcessor(false).processPayment("TXN-104", 50000.0, "BTC").isSuccess());
    }

    @Test
    @DisplayName("Invalid amount and declined pre-auth short-circuit without compensation")
    void testShortCircuits() {
        PaymentProcessorTemplate card = new CreditCardProcessor();
        for (double amount : new double[] {0.0, -5.0}) {
            TransactionResult result = card.processPayment("TXN-105", amount, "USD");
            assertFalse(result.isSuccess());
            assertEquals("Invalid amount", result.getMessage());
        }
        PaymentProcessorTemplate declining = new CreditCardProcessor() {
            @Override
            protected boolean preAuthorize(String txnId, double amount) {
                return false;
            }
        };
        TransactionResult declined = declining.processPayment("TXN-106", 10.0, "USD");
        assertEquals("Pre-auth failed", declined.getMessage());
        assertTrue(declined.getAuditLogs().stream().noneMatch(l -> l.contains("Compensation")));
    }
}
