import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the v3-production PaymentOrchestrationMotif: compensation
 * decision on payment status.
 */
public class PaymentOrchestrationMotifV3Test {

    @Test
    public void testFailedStatusCompensates() {
        PaymentOrchestrationMotif payment = new PaymentOrchestrationMotif();
        assertTrue(payment.shouldCompensate("FAILED"));
    }

    @Test
    public void testFailedStatusIsCaseInsensitive() {
        // Pinned as current behavior: the status check is case-insensitive
        // (equalsIgnoreCase), so mixed-case "Failed" also compensates.
        PaymentOrchestrationMotif payment = new PaymentOrchestrationMotif();
        assertTrue(payment.shouldCompensate("Failed"));
        assertTrue(payment.shouldCompensate("failed"));
    }

    @Test
    public void testSucceededStatusDoesNotCompensate() {
        PaymentOrchestrationMotif payment = new PaymentOrchestrationMotif();
        assertFalse(payment.shouldCompensate("SUCCEEDED"));
    }

    @Test
    public void testUnknownStatusDoesNotCompensate() {
        PaymentOrchestrationMotif payment = new PaymentOrchestrationMotif();
        assertFalse(payment.shouldCompensate("PENDING"));
    }

    @Test
    public void testOnlyExactFailedMatches() {
        // Pinned as current behavior: equalsIgnoreCase("FAILED") accepts only
        // case variants of the exact string "FAILED" - near-misses do not
        // compensate (the python motif behaves the same via status.upper()).
        PaymentOrchestrationMotif payment = new PaymentOrchestrationMotif();
        assertFalse(payment.shouldCompensate("FAILED_RETRY"));
        assertFalse(payment.shouldCompensate("NOT_FAILED"));
        assertFalse(payment.shouldCompensate("FAIL"));
    }
}
