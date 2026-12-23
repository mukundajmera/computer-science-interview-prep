import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.math.BigDecimal;
import java.time.Instant;

public class TccTransactionCoordinatorV3Test {

    @Test
    public void testInitiateTryCreatesCorrectState() {
        TccTransactionCoordinatorV3 coordinator = new TccTransactionCoordinatorV3();
        String txId = "tx-123";
        BigDecimal amount = new BigDecimal("100.00");
        
        TccTransactionCoordinatorV3.TransactionState state = coordinator.initiateTry(txId, "acc1", "acc2", amount);
        
        Assertions.assertNotNull(state);
        Assertions.assertEquals(txId, state.transactionId);
        Assertions.assertEquals(TccTransactionCoordinatorV3.Phase.TRY, state.phase);
        Assertions.assertEquals(TccTransactionCoordinatorV3.Status.PENDING, state.status);
    }

    @Test
    public void testCancelOnNonExistentTransactionCreatesOutOfOrderState() {
        TccTransactionCoordinatorV3 coordinator = new TccTransactionCoordinatorV3();
        String txId = "unknown-tx";
        
        TccTransactionCoordinatorV3.TransactionState state = coordinator.cancel(txId);
        
        Assertions.assertTrue(state.outOfOrderFlag);
        Assertions.assertEquals(TccTransactionCoordinatorV3.Status.FAILED, state.status);
        Assertions.assertEquals(TccTransactionCoordinatorV3.Phase.CANCEL, state.phase);
    }

    @Test
    public void testConfirmThrowsExceptionIfDestinationTryNotDone() {
        TccTransactionCoordinatorV3 coordinator = new TccTransactionCoordinatorV3();
        String txId = "tx-456";
        coordinator.initiateTry(txId, "a", "b", BigDecimal.TEN);
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            coordinator.confirm(txId);
        });
    }
}
