import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class DisputeManagerTest {

    @Test
    public void testOpenAndResolveDisputeSuccessfully() {
        DisputeManager manager = new DisputeManager();
        DisputeManager.Dispute dispute = manager.openDispute("tx_123", "fraud", 5000L);
        
        Assertions.assertEquals("OPEN", dispute.status);
        
        DisputeManager.Dispute resolved = manager.resolveDispute(dispute.disputeId, true);
        Assertions.assertEquals("WON", resolved.status);
        Assertions.assertEquals("WON", manager.getDispute(dispute.disputeId).status);
    }

    @Test
    public void testOpenDisputeWithInvalidAmountThrowsException() {
        DisputeManager manager = new DisputeManager();
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            manager.openDispute("tx_123", "invalid", 0L);
        });
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            manager.openDispute("tx_123", "invalid", -100L);
        });
    }

    @Test
    public void testListByTxReturnsCorrectDisputes() {
        DisputeManager manager = new DisputeManager();
        manager.openDispute("tx_A", "reason1", 100L);
        manager.openDispute("tx_B", "reason2", 200L);
        manager.openDispute("tx_A", "reason3", 300L);

        List<DisputeManager.Dispute> txADisputes = manager.listByTx("tx_A");
        Assertions.assertEquals(2, txADisputes.size());
        Assertions.assertEquals("tx_A", txADisputes.get(0).txId);
        Assertions.assertEquals("tx_A", txADisputes.get(1).txId);
        
        List<DisputeManager.Dispute> txBDisputes = manager.listByTx("tx_B");
        Assertions.assertEquals(1, txBDisputes.size());
        Assertions.assertEquals("tx_B", txBDisputes.get(0).txId);
    }
}
