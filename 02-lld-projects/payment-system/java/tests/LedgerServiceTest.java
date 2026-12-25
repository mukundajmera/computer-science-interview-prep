import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class LedgerServiceTest {

    @Test
    public void testRecordTransferSuccess() {
        LedgerService ledger = new LedgerService();
        List<LedgerEntry> entries = ledger.recordTransfer("tx1", "accA", "accB", 100L, "USD");
        
        Assertions.assertEquals(2, entries.size());
        Assertions.assertEquals(100L, ledger.getBalance("accB"));
        Assertions.assertEquals(-100L, ledger.getBalance("accA"));
        Assertions.assertTrue(ledger.isBalanced());
    }

    @Test
    public void testRecordTransferInvalidAmountThrowsException() {
        LedgerService ledger = new LedgerService();
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            ledger.recordTransfer("tx2", "accA", "accB", 0L, "USD");
        });
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            ledger.recordTransfer("tx2", "accA", "accB", -50L, "USD");
        });
    }

    @Test
    public void testSameAccountTransferRejection() {
        LedgerService ledger = new LedgerService();
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            ledger.recordTransfer("tx3", "accA", "accA", 100L, "USD");
        });
        Assertions.assertEquals(0, ledger.entriesForTx("tx3").size());
    }
}
