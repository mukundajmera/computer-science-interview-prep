import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.math.BigDecimal;

public class TccTransactionCoordinatorTest {

    @Test
    public void testInitiateAndConfirmTransactionSuccess() {
        TccTransactionCoordinator coordinator = new TccTransactionCoordinator();
        String txId = "tx-123";
        
        coordinator.initiateTry(txId, "acc1", "acc2", new BigDecimal("100.00"));
        TccTransactionCoordinator.TransactionState state = coordinator.confirm(txId);
        
        Assertions.assertEquals(TccTransactionCoordinator.Status.SUCCESS, state.status);
        Assertions.assertEquals(TccTransactionCoordinator.Phase.CONFIRM, state.phase);
        Assertions.assertNotNull(state.updatedAt);
    }

    @Test
    public void testCancelTransactionBeforeInitiateCreatesOutOfOrderState() {
        TccTransactionCoordinator coordinator = new TccTransactionCoordinator();
        String txId = "tx-unknown";
        
        TccTransactionCoordinator.TransactionState state = coordinator.cancel(txId);
        
        Assertions.assertTrue(state.outOfOrderFlag);
        Assertions.assertEquals(TccTransactionCoordinator.Status.FAILED, state.status);
        Assertions.assertEquals(TccTransactionCoordinator.Phase.CANCEL, state.phase);
    }

    @Test
    public void testConfirmAlreadyCancelledTransactionThrowsException() {
        TccTransactionCoordinator coordinator = new TccTransactionCoordinator();
        String txId = "tx-456";
        
        coordinator.initiateTry(txId, "acc1", "acc2", new BigDecimal("50.00"));
        coordinator.cancel(txId);
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            coordinator.confirm(txId);
        });
    }
}
