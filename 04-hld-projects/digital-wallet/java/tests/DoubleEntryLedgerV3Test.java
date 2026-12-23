import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class DoubleEntryLedgerV3Test {

    @Test
    public void testValidateTransactionNormalCase() {
        DoubleEntryLedgerV3 ledger = new DoubleEntryLedgerV3();
        List<DoubleEntryLedgerV3.LedgerEntry> entries = new ArrayList<>();
        String txId = "tx-1";
        entries.add(new DoubleEntryLedgerV3.LedgerEntry(txId, "A", DoubleEntryLedgerV3.EntryType.DEBIT, new BigDecimal("100"), "USD"));
        entries.add(new DoubleEntryLedgerV3.LedgerEntry(txId, "B", DoubleEntryLedgerV3.EntryType.CREDIT, new BigDecimal("100"), "USD"));
        
        // Should not throw
        DoubleEntryLedgerV3.validateTransaction(entries);
        ledger.commitTransaction(entries);
        
        Assertions.assertEquals(2, ledger.getJournal().size());
    }

    @Test
    public void testValidateTransactionEmptyList() {
        List<DoubleEntryLedgerV3.LedgerEntry> entries = new ArrayList<>();
        // Empty list has 0 debit and 0 credit, which are equal
        DoubleEntryLedgerV3.validateTransaction(entries);
        Assertions.assertEquals(0, entries.size());
    }

    @Test
    public void testValidateTransactionRejectsImbalancedEntries() {
        List<DoubleEntryLedgerV3.LedgerEntry> entries = new ArrayList<>();
        String txId = "tx-err";
        entries.add(new DoubleEntryLedgerV3.LedgerEntry(txId, "A", DoubleEntryLedgerV3.EntryType.DEBIT, new BigDecimal("100"), "USD"));
        entries.add(new DoubleEntryLedgerV3.LedgerEntry(txId, "B", DoubleEntryLedgerV3.EntryType.CREDIT, new BigDecimal("50"), "USD"));
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            DoubleEntryLedgerV3.validateTransaction(entries);
        });
    }
}
