import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class DoubleEntryLedgerTest {

    @Test
    public void testCommitValidTransactionRecordsEntries() {
        DoubleEntryLedger ledger = new DoubleEntryLedger();
        String txId = UUID.randomUUID().toString();
        BigDecimal amount = new BigDecimal("100.00");
        
        DoubleEntryLedger.LedgerEntry debit = new DoubleEntryLedger.LedgerEntry(
            txId, "ACC1", DoubleEntryLedger.EntryType.DEBIT, amount, "USD");
        DoubleEntryLedger.LedgerEntry credit = new DoubleEntryLedger.LedgerEntry(
            txId, "ACC2", DoubleEntryLedger.EntryType.CREDIT, amount, "USD");
        
        ledger.commitTransaction(Arrays.asList(debit, credit));
        
        List<DoubleEntryLedger.LedgerEntry> journal = ledger.getJournal();
        Assertions.assertEquals(2, journal.size());
        Assertions.assertEquals(amount, journal.get(0).amount);
    }

    @Test
    public void testCommitZeroAmountTransaction() {
        DoubleEntryLedger ledger = new DoubleEntryLedger();
        String txId = UUID.randomUUID().toString();
        
        DoubleEntryLedger.LedgerEntry debit = new DoubleEntryLedger.LedgerEntry(
            txId, "ACC1", DoubleEntryLedger.EntryType.DEBIT, BigDecimal.ZERO, "USD");
        DoubleEntryLedger.LedgerEntry credit = new DoubleEntryLedger.LedgerEntry(
            txId, "ACC2", DoubleEntryLedger.EntryType.CREDIT, BigDecimal.ZERO, "USD");
        
        ledger.commitTransaction(Arrays.asList(debit, credit));
        
        Assertions.assertEquals(2, ledger.getJournal().size());
    }

    @Test
    public void testCommitInvalidTransactionThrowsException() {
        DoubleEntryLedger ledger = new DoubleEntryLedger();
        String txId = UUID.randomUUID().toString();
        
        DoubleEntryLedger.LedgerEntry debit = new DoubleEntryLedger.LedgerEntry(
            txId, "ACC1", DoubleEntryLedger.EntryType.DEBIT, new BigDecimal("10.00"), "USD");
        DoubleEntryLedger.LedgerEntry credit = new DoubleEntryLedger.LedgerEntry(
            txId, "ACC2", DoubleEntryLedger.EntryType.CREDIT, new BigDecimal("5.00"), "USD");
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            ledger.commitTransaction(Arrays.asList(debit, credit));
        });
    }
}
