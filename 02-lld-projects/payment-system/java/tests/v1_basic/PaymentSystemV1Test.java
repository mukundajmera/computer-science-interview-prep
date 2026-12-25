import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class PaymentSystemV1Test {
    @Test
    void v1PaymentComponentsExposeStableDescriptions() {
        PaymentService service = new PaymentService();
        PaymentRequest request = new PaymentRequest();
        Money money = new Money();
        PaymentMethod method = new PaymentMethod();
        PaymentGateway gateway = new PaymentGateway();
        TransactionStore store = new TransactionStore();

        assertEquals("PaymentService", service.getId());
        assertEquals("PaymentService:PaymentService", service.describe());
        assertEquals("PaymentRequest:PaymentRequest", request.describe());
        assertEquals("Money:Money", money.describe());
        assertEquals("PaymentMethod:PaymentMethod", method.describe());
        assertEquals("PaymentGateway:PaymentGateway", gateway.describe());
        assertEquals("TransactionStore:TransactionStore", store.describe());
    }

    @Test
    void v1PaymentStatusFlowIncludesTerminalStates() {
        assertArrayEquals(
            new PaymentStatus[] {
                PaymentStatus.CREATED,
                PaymentStatus.RUNNING,
                PaymentStatus.SUCCEEDED,
                PaymentStatus.FAILED
            },
            PaymentStatus.values()
        );
    }

    @Test
    void v1ProcessesSuccessfulAndFailedPayments() {
        PaymentService service = new PaymentService();
        PaymentRequest okReq = new PaymentRequest(
            "req_1",
            new Money(2500L, "USD"),
            new PaymentMethod("pm_1", "CARD", "tok_visa"),
            "idem_1"
        );
        TransactionStore.TransactionRecord okRecord = service.processPayment(okReq);
        assertEquals(PaymentStatus.SUCCEEDED, okRecord.status);
        assertTrue(okRecord.gatewayRef.startsWith("gw_ref_"));
        assertEquals(1, service.getStore().count());

        PaymentRequest failReq = new PaymentRequest(
            "req_2",
            new Money(1000L, "USD"),
            new PaymentMethod("pm_2", "CARD", "tok_fail"),
            "idem_2"
        );
        TransactionStore.TransactionRecord failRecord = service.processPayment(failReq);
        assertEquals(PaymentStatus.FAILED, failRecord.status);
        assertEquals("", failRecord.gatewayRef);
    }
}
