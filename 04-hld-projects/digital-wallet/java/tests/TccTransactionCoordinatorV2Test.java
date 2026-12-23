import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.math.BigDecimal;

public class TccTransactionCoordinatorV2Test {

    @Test
    public void testInitiateTryCreatesPendingState() {
        TccTransactionCoordinatorV2 coordinator = new TccTransactionCoordinatorV2();
        String txId = "tx-123";
        BigDecimal amount = new BigDecimal("100.00");
        
        TccTransactionCoordinatorV2.TransactionState state = coordinator.initiateTry(txId, "acc1", "acc2", amount);
        
        Assertions.assertEquals(TccTransactionCoordinatorV2.Phase.TRY, state.phase);
        Assertions.assertEquals(TccTransactionCoordinatorV2.Status.PENDING, state.status);
        Assertions.assertEquals(amount, state.amount);
    }

    @Test
    public void testCancelCreatesOutOfOrderStateWhenTransactionMissing() {
        TccTransactionCoordinatorV2 coordinator = new TccTransactionCoordinatorV2();
        String txId = "unknown-tx";
        
        TccTransactionCoordinatorV2.TransactionState state = coordinator.cancel(txId);
        
        Assertions.assertTrue(state.outOfOrderFlag);
        Assertions.assertEquals(TccTransactionCoordinatorV2.Phase.CANCEL, state.phase);
        Assertions.assertEquals(TccTransactionCoordinatorV2.Status.FAILED, state.status);
    }

    @Test
    public void testConfirmThrowsExceptionIfDestinationTryNotDone() {
        TccTransactionCoordinatorV2 coordinator = new TccTransactionCoordinatorV2();
        String txId = "tx-456";
        coordinator.initiateTry(txId, "a", "b", BigDecimal.TEN);
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            coordinator.confirm(txId);
        });
    }
}
