import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;

/**
 * v3-optimized double-entry ledger.
 *
 * v2's journal is unchanged and still the source of truth. v3 adds the
 * BatchedLedgerWriter (Variants: Micro-transactions / Gaming): committed
 * transactions are buffered and flushed to the journal in batches,
 * trading brief eventual consistency for fewer, larger writes where the
 * docs permit it. The double-entry invariant is still validated per
 * transaction at flush time, and an invalid transaction raises at flush
 * and stays in the buffer so nothing is half-written or silently dropped.
 */
public class DoubleEntryLedgerV3 {
    public enum EntryType { DEBIT, CREDIT }

    public static class LedgerEntry {
        public final String entryId;
        public final String transactionId;
        public final String accountId;
        public final EntryType entryType;
        public final BigDecimal amount;
        public final String currency;
        public final Instant createdAt;

        public LedgerEntry(String transactionId, String accountId, EntryType entryType, BigDecimal amount, String currency) {
            this.entryId = UUID.randomUUID().toString();
            this.transactionId = transactionId;
            this.accountId = accountId;
            this.entryType = entryType;
            this.amount = amount;
            this.currency = currency;
            this.createdAt = Instant.now();
        }
    }

    private final List<LedgerEntry> journal = new ArrayList<>();

    /** Throw unless the transaction balances. Pure check: touches no
     *  state, so it is safe to run before buffering or as an
     *  all-or-nothing gate before a batch commit. */
    public static void validateTransaction(List<LedgerEntry> entries) {
        BigDecimal totalDebit = BigDecimal.ZERO;
        BigDecimal totalCredit = BigDecimal.ZERO;

        for (LedgerEntry entry : entries) {
            if (entry.entryType == EntryType.DEBIT) {
                totalDebit = totalDebit.add(entry.amount);
            } else if (entry.entryType == EntryType.CREDIT) {
                totalCredit = totalCredit.add(entry.amount);
            }
        }

        if (totalDebit.compareTo(totalCredit) != 0) {
            throw new IllegalStateException("Double-entry invariant violated: Debits (" + totalDebit + ") do not equal Credits (" + totalCredit + ")");
        }
    }

    public synchronized void commitTransaction(List<LedgerEntry> entries) {
        validateTransaction(entries);
        journal.addAll(entries);
    }

    public synchronized List<LedgerEntry> getJournal() {
        return Collections.unmodifiableList(new ArrayList<>(journal));
    }

    /** Micro-transaction variant: buffer journal writes and flush them in
     *  batches. Balances read between flushes are stale by the buffered
     *  amount - that is the eventual-consistency trade the docs permit for
     *  high-volume sub-cent traffic, never for the primary wallet path. */
    public static class BatchedLedgerWriter {
        private final DoubleEntryLedgerV3 ledger;
        private final int maxBatchEntries;
        private final List<List<LedgerEntry>> buffer = new ArrayList<>();
        private int flushCount = 0;

        public BatchedLedgerWriter(DoubleEntryLedgerV3 ledger, int maxBatchEntries) {
            if (maxBatchEntries < 1) {
                throw new IllegalArgumentException("maxBatchEntries must be >= 1");
            }
            this.ledger = ledger;
            this.maxBatchEntries = maxBatchEntries;
        }

        public synchronized void bufferTransaction(List<LedgerEntry> entries) {
            // Validate at buffer time: an invalid transaction is rejected
            // immediately instead of poisoning every later flush.
            validateTransaction(entries);
            buffer.add(entries);
            if (pendingEntries() >= maxBatchEntries) {
                flushLocked();
            }
        }

        public synchronized void flush() {
            flushLocked();
        }

        private void flushLocked() {
            if (buffer.isEmpty()) {
                return;
            }
            // All-or-nothing: validate EVERY buffered transaction before
            // any commit, so a failed flush writes nothing and never
            // duplicates entries that a retry would commit again.
            for (List<LedgerEntry> entries : buffer) {
                validateTransaction(entries);
            }
            for (List<LedgerEntry> entries : buffer) {
                ledger.commitTransaction(entries);
            }
            buffer.clear();
            flushCount++;
        }

        public synchronized int pendingEntries() {
            int pending = 0;
            for (List<LedgerEntry> entries : buffer) {
                pending += entries.size();
            }
            return pending;
        }

        public synchronized int getFlushCount() {
            return flushCount;
        }
    }
}
