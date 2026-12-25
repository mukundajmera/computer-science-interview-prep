import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Thread-safe double-entry accounting ledger (v3-optimized).
 */
public class LedgerService {
    private final List<LedgerEntry> entries = new ArrayList<>();
    private int seq = 0;

    public synchronized List<LedgerEntry> recordTransfer(
            String txId,
            String debitAccount,
            String creditAccount,
            long amountCents,
            String currency
    ) {
        if (amountCents <= 0) {
            throw new IllegalArgumentException("amountCents must be positive");
        }
        if (debitAccount == null || debitAccount.equals(creditAccount)) {
            throw new IllegalArgumentException("debitAccount and creditAccount must differ");
        }
        seq++;
        LedgerEntry debit = new LedgerEntry("le_" + seq + "_d", txId, debitAccount, "DEBIT", amountCents, currency);
        LedgerEntry credit = new LedgerEntry("le_" + seq + "_c", txId, creditAccount, "CREDIT", amountCents, currency);
        entries.add(debit);
        entries.add(credit);
        return Arrays.asList(debit, credit);
    }

    public synchronized long getBalance(String account) {
        long balance = 0L;
        for (LedgerEntry entry : entries) {
            if (entry.account.equals(account)) {
                balance += "CREDIT".equals(entry.direction) ? entry.amountCents : -entry.amountCents;
            }
        }
        return balance;
    }

    public synchronized List<LedgerEntry> entriesForTx(String txId) {
        List<LedgerEntry> result = new ArrayList<>();
        for (LedgerEntry entry : entries) {
            if (entry.txId.equals(txId)) {
                result.add(entry);
            }
        }
        return result;
    }

    public synchronized boolean isBalanced() {
        long debits = 0L;
        long credits = 0L;
        for (LedgerEntry entry : entries) {
            if ("DEBIT".equals(entry.direction)) {
                debits += entry.amountCents;
            } else {
                credits += entry.amountCents;
            }
        }
        return debits == credits;
    }

    public synchronized String describe() {
        return "LedgerService:entries=" + entries.size();
    }
}
