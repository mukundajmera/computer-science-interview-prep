import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

public class DoubleEntryLedgerV2Test {

    @Test
    public void testCommitValidTransaction() {
        DoubleEntryLedgerV2 ledger = new DoubleEntryLedgerV2();
        String txId = "tx-123";
        BigDecimal amount = new BigDecimal("100.00");
        
        DoubleEntryLedgerV2.LedgerEntry debit = new DoubleEntryLedgerV2.LedgerEntry(txId, "A", DoubleEntryLedgerV2.EntryType.DEBIT, amount, "USD");
        DoubleEntryLedgerV2.LedgerEntry credit = new DoubleEntryLedgerV2.LedgerEntry(txId, "B", DoubleEntryLedgerV2.EntryType.CREDIT, amount, "USD");
        
        ledger.commitTransaction(Arrays.asList(debit, credit));
        
        List<DoubleEntryLedgerV2.LedgerEntry> journal = ledger.getJournal();
        Assertions.assertEquals(2, journal.size());
        Assertions.assertEquals(txId, journal.get(0).transactionId);
    }

    @Test
    public void testCommitEmptyTransactionList() {
        DoubleEntryLedgerV2 ledger = new DoubleEntryLedgerV2();
        // An empty list has totalDebit 0 and totalCredit 0, which are equal.
        ledger.commitTransaction(Arrays.asList());
        
        Assertions.assertEquals(0, ledger.getJournal().size());
    }

    @Test
    public void testCommitInvalidTransactionThrowsException() {
        DoubleEntryLedgerV2 ledger = new DoubleEntryLedgerV2();
        String txId = "tx-err";
        
        // Debit 100, Credit 50 -> Invariant violation
        DoubleEntryLedgerV2.LedgerEntry debit = new DoubleEntryLedgerV2.LedgerEntry(txId, "A", DoubleEntryLedgerV2.EntryType.DEBIT, new BigDecimal("100.00"), "USD");
        DoubleEntryLedgerV2.LedgerEntry credit = new DoubleEntryLedgerV2.LedgerEntry(txId, "B", DoubleEntryLedgerV2.EntryType.CREDIT, new BigDecimal("50.00"), "USD");
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            ledger.commitTransaction(Arrays.asList(debit, credit));
        });
        
        Assertions.assertEquals(0, ledger.getJournal().size());
    }
}
