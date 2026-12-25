import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class LedgerEntryTest {

    @Test
    public void testValidLedgerEntryCreation() {
        LedgerEntry entry = new LedgerEntry("e1", "tx1", "acc1", "DEBIT", 100L, "USD");
        
        Assertions.assertEquals("e1", entry.entryId);
        Assertions.assertEquals("tx1", entry.txId);
        Assertions.assertEquals("DEBIT", entry.direction);
        Assertions.assertEquals(100L, entry.amountCents);
        Assertions.assertEquals("USD", entry.currency);
    }

    @Test
    public void testEdgeCaseZeroOrNegativeAmountThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new LedgerEntry("e2", "tx2", "acc2", "CREDIT", 0L, "EUR");
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new LedgerEntry("e3", "tx3", "acc3", "CREDIT", -50L, "EUR");
        });
    }

    @Test
    public void testInvalidDirectionThrowsException() {
        IllegalArgumentException ex = Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new LedgerEntry("e4", "tx4", "acc4", "INVALID", 100L, "USD");
        });
        
        Assertions.assertEquals("Invalid ledger direction: INVALID", ex.getMessage());
    }
}
