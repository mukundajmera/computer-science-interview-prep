/**
 * v3-optimized digital wallet service.
 *
 * v2's invariants carry over intact: input validation before any TRY,
 * symmetrical TRY with an injectable destination hook, expiring
 * idempotency store, and event-sourcing replay. v3 adds three
 * optimizations the docs name:
 * 1. Hot-account striping (FOLLOW-UPS #1): an account created with
 *    stripes >= 2 gets sibling stripe accounts `H#stripe-{i}`; inbound
 *    transfer credits route by the idempotency key's (stable) hash code
 *    so concurrent top-ups land on different balances instead of
 *    contending on one hot row. Debits draw from the root first, then
 *    stripes in order, with sufficiency checked against the total;
 *    getTotalBalance sums root + stripes.
 * 2. Batched ledger writes (Variants: Micro-transactions / Gaming):
 *    enableBatchedWrites() routes journal commits through a
 *    BatchedLedgerWriter that flushes in batches. The balance moves
 *    immediately but the journal lags until flush - the
 *    eventual-consistency trade the docs permit for high-volume
 *    micro-transactions, opt-in only.
 * 3. Nightly reconciliation (FOLLOW-UPS #2): reconcile() flushes any
 *    pending batch, derives every balance from the journal (the source
 *    of truth, PITFALLS #4), compares against an external statement and
 *    reports every divergence for alerting or replay - never silently
 *    correcting.
 */

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Iterator;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Arrays;
import java.util.UUID;
import java.util.function.LongSupplier;

public class DigitalWalletServiceV3 {
    public static final String STRIPE_MARKER = "#stripe-";

    private final DoubleEntryLedgerV3 ledger;
    private final TccTransactionCoordinatorV3 coordinator;

    // Simplistic account store
    public static class Account {
        public final String accountId;
        public final String currency;
        public BigDecimal balance;
        public BigDecimal heldBalance;

        public Account(String accountId, String currency, BigDecimal balance) {
            this.accountId = accountId;
            this.currency = currency;
            this.balance = balance;
            this.heldBalance = BigDecimal.ZERO;
        }

        public boolean isStripe() {
            return accountId.contains(STRIPE_MARKER);
        }
    }

    // key -> (transactionId, recordedAtMillis) so entries can expire (v2 item 3)
    public static class IdempotencyRecord {
        public final String transactionId;
        public final long recordedAtMillis;

        public IdempotencyRecord(String transactionId, long recordedAtMillis) {
            this.transactionId = transactionId;
            this.recordedAtMillis = recordedAtMillis;
        }
    }

    /** One divergence found by reconcile(): the ledger-derived balance is
     *  the source of truth; the statement value is what was expected. */
    public static class ReconciliationMismatch {
        public final String accountId;
        public final String reason; // "balance_mismatch" or "missing_from_statement"
        public final BigDecimal ledgerBalance;
        public final BigDecimal statementBalance; // null when missing from the statement

        public ReconciliationMismatch(String accountId, String reason,
                                      BigDecimal ledgerBalance, BigDecimal statementBalance) {
            this.accountId = accountId;
            this.reason = reason;
            this.ledgerBalance = ledgerBalance;
            this.statementBalance = statementBalance;
        }
    }

    public static class ReconciliationReport {
        public final List<String> matched = new ArrayList<>();
        public final List<ReconciliationMismatch> mismatched = new ArrayList<>();
    }

    // Simulates the remote destination shard's TRY. Throwing or returning
    // false means the destination cannot accept the credit.
    @FunctionalInterface
    public interface DestinationTryHook {
        boolean tryDestination(Account destination, BigDecimal amount, String currency);
    }

    private static final DestinationTryHook DEFAULT_DESTINATION_TRY =
        (destination, amount, currency) -> destination != null && destination.currency.equals(currency);

    private final Map<String, Account> accounts = new ConcurrentHashMap<>();
    private final Map<String, IdempotencyRecord> idempotencyStore = new ConcurrentHashMap<>();
    private final Long idempotencyTtlMillis;
    private final LongSupplier clockMillis;
    // Opt-in batched writer (v3 item 2); null on the default path.
    private volatile DoubleEntryLedgerV3.BatchedLedgerWriter batchWriter;

    public DigitalWalletServiceV3(DoubleEntryLedgerV3 ledger, TccTransactionCoordinatorV3 coordinator) {
        this(ledger, coordinator, null, System::currentTimeMillis);
    }

    public DigitalWalletServiceV3(DoubleEntryLedgerV3 ledger, TccTransactionCoordinatorV3 coordinator,
                                  Long idempotencyTtlMillis, LongSupplier clockMillis) {
        if (idempotencyTtlMillis != null && idempotencyTtlMillis <= 0) {
            throw new IllegalArgumentException("idempotencyTtlMillis must be positive or null");
        }
        if (clockMillis == null) {
            throw new IllegalArgumentException("clockMillis must not be null");
        }
        this.ledger = ledger;
        this.coordinator = coordinator;
        this.idempotencyTtlMillis = idempotencyTtlMillis;
        this.clockMillis = clockMillis;
    }

    public void createAccount(String accountId, String currency, BigDecimal initialBalance) {
        createAccount(accountId, currency, initialBalance, 0);
    }

    /** v3 item 1: stripes >= 2 creates a hot-account stripe set. The
     *  initial balance funds the root; stripes start at zero and absorb
     *  inbound transfer credits. stripes 0 (the default) or 1 is a
     *  plain account with v2 behavior. */
    public synchronized void createAccount(String accountId, String currency, BigDecimal initialBalance, int stripes) {
        if (initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("initialBalance must be >= 0");
        }
        if (stripes < 0) {
            throw new IllegalArgumentException("stripes must be >= 0");
        }
        if (stripes == 1) {
            stripes = 0;
        }
        accounts.put(accountId, new Account(accountId, currency, initialBalance));
        for (int i = 0; i < stripes; i++) {
            String stripeId = stripeId(accountId, i);
            accounts.put(stripeId, new Account(stripeId, currency, BigDecimal.ZERO));
        }
        if (initialBalance.compareTo(BigDecimal.ZERO) > 0) {
            String transactionId = UUID.randomUUID().toString();
            DoubleEntryLedgerV3.LedgerEntry credit = new DoubleEntryLedgerV3.LedgerEntry(transactionId, accountId, DoubleEntryLedgerV3.EntryType.CREDIT, initialBalance, currency);
            DoubleEntryLedgerV3.LedgerEntry debit = new DoubleEntryLedgerV3.LedgerEntry(transactionId, "SYSTEM", DoubleEntryLedgerV3.EntryType.DEBIT, initialBalance, currency);
            commitJournal(Arrays.asList(credit, debit));
        }
    }

    private static String stripeId(String accountId, int index) {
        return accountId + STRIPE_MARKER + index;
    }

    public List<String> stripeIds(String accountId) {
        String prefix = accountId + STRIPE_MARKER;
        List<String> ids = new ArrayList<>();
        for (String key : accounts.keySet()) {
            if (key.startsWith(prefix)) {
                ids.add(key);
            }
        }
        java.util.Collections.sort(ids);
        return ids;
    }

    public Account getAccount(String accountId) {
        return accounts.get(accountId);
    }

    /** Root balance plus every stripe balance. */
    public BigDecimal getTotalBalance(String accountId) {
        Account root = accounts.get(accountId);
        if (root == null || root.isStripe()) {
            throw new IllegalArgumentException("Account not found: " + accountId);
        }
        BigDecimal total = root.balance;
        for (String stripeId : stripeIds(accountId)) {
            total = total.add(accounts.get(stripeId).balance);
        }
        return total;
    }

    /** v3 item 2: opt in to batched journal writes. Balances move at
     *  once; the journal lags until the batch flushes. */
    public DoubleEntryLedgerV3.BatchedLedgerWriter enableBatchedWrites(int maxBatchEntries) {
        DoubleEntryLedgerV3.BatchedLedgerWriter writer =
            new DoubleEntryLedgerV3.BatchedLedgerWriter(ledger, maxBatchEntries);
        this.batchWriter = writer;
        return writer;
    }

    public DoubleEntryLedgerV3.BatchedLedgerWriter getBatchWriter() {
        return batchWriter;
    }

    private void commitJournal(List<DoubleEntryLedgerV3.LedgerEntry> entries) {
        DoubleEntryLedgerV3.BatchedLedgerWriter writer = batchWriter;
        if (writer != null) {
            writer.bufferTransaction(entries);
        } else {
            ledger.commitTransaction(entries);
        }
    }

    public int idempotencyStoreSize() {
        return idempotencyStore.size();
    }

    public String idempotentTransactionId(String idempotencyKey) {
        IdempotencyRecord record = idempotencyStore.get(idempotencyKey);
        return record != null ? record.transactionId : null;
    }

    private void purgeExpiredIdempotencyKeys() {
        if (idempotencyTtlMillis == null) {
            return;
        }
        long now = clockMillis.getAsLong();
        Iterator<Map.Entry<String, IdempotencyRecord>> it = idempotencyStore.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, IdempotencyRecord> entry = it.next();
            if (now - entry.getValue().recordedAtMillis > idempotencyTtlMillis) {
                it.remove();
            }
        }
    }

    public synchronized TccTransactionCoordinatorV3.Status transfer(String fromAccount, String toAccount, BigDecimal amount, String currency, String idempotencyKey) {
        return transfer(fromAccount, toAccount, amount, currency, idempotencyKey, DEFAULT_DESTINATION_TRY);
    }

    public synchronized TccTransactionCoordinatorV3.Status transfer(String fromAccount, String toAccount, BigDecimal amount, String currency, String idempotencyKey, DestinationTryHook destinationTry) {
        purgeExpiredIdempotencyKeys();
        IdempotencyRecord cached = idempotencyStore.get(idempotencyKey);
        if (cached != null) {
            TccTransactionCoordinatorV3.TransactionState state = coordinator.getState(cached.transactionId);
            return state != null ? state.status : TccTransactionCoordinatorV3.Status.PENDING;
        }

        // v2 item 1: validate inputs BEFORE any TRY phase begins.
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        if (fromAccount.equals(toAccount)) {
            throw new IllegalArgumentException("fromAccount and toAccount must differ");
        }
        Account src = accounts.get(fromAccount);
        Account dest = accounts.get(toAccount);
        if (src == null || dest == null || src.isStripe() || dest.isStripe()) {
            throw new IllegalArgumentException("both accounts must exist");
        }
        if (!src.currency.equals(currency) || !dest.currency.equals(currency)) {
            throw new IllegalArgumentException("currency mismatch between accounts and transfer");
        }

        String transactionId = UUID.randomUUID().toString();
        idempotencyStore.put(idempotencyKey, new IdempotencyRecord(transactionId, clockMillis.getAsLong()));

        // v3 item 1: a striped source spends from root AND stripes;
        // sufficiency is checked against the total balance.
        if (getTotalBalance(fromAccount).compareTo(amount) < 0) {
            coordinator.initiateTry(transactionId, fromAccount, toAccount, amount);
            coordinator.cancel(transactionId);
            return TccTransactionCoordinatorV3.Status.FAILED;
        }

        // TRY (v2 item 2): source hold AND destination TRY must both succeed
        // before any CONFIRM is sent. The hold draws from the root first,
        // then stripes in order, tracking each draw for exact compensation
        // on cancel.
        coordinator.initiateTry(transactionId, fromAccount, toAccount, amount);
        List<Account> drawnAccounts = new ArrayList<>();
        List<BigDecimal> drawnAmounts = new ArrayList<>();
        BigDecimal remaining = amount;
        List<Account> drawOrder = new ArrayList<>();
        drawOrder.add(src);
        for (String stripeId : stripeIds(fromAccount)) {
            drawOrder.add(accounts.get(stripeId));
        }
        for (Account candidate : drawOrder) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            BigDecimal take = candidate.balance.min(remaining);
            if (take.compareTo(BigDecimal.ZERO) > 0) {
                candidate.balance = candidate.balance.subtract(take);
                candidate.heldBalance = candidate.heldBalance.add(take);
                drawnAccounts.add(candidate);
                drawnAmounts.add(take);
                remaining = remaining.subtract(take);
            }
        }

        try {
            if (coordinator.getState(transactionId).outOfOrderFlag) {
                throw new IllegalStateException("Out of order cancel flag detected");
            }

            if (!destinationTry.tryDestination(dest, amount, currency)) {
                throw new IllegalStateException("Destination TRY failed or timed out");
            }
            coordinator.markDestinationTryDone(transactionId);

            // v3 item 1: a striped destination routes the credit to one
            // stripe by the idempotency key's (stable) hash code,
            // spreading hot-account contention across stripe balances.
            List<String> creditIds = stripeIds(toAccount);
            String creditTarget;
            Account creditAccount;
            if (!creditIds.isEmpty()) {
                creditTarget = creditIds.get(Math.floorMod(idempotencyKey.hashCode(), creditIds.size()));
                creditAccount = accounts.get(creditTarget);
            } else {
                creditTarget = toAccount;
                creditAccount = dest;
            }

            // Journal BEFORE money moves: if the commit fails (for
            // example a poisoned batch flush), the state is still in
            // TRY, so the cancel below compensates cleanly and no
            // credit is ever applied.
            DoubleEntryLedgerV3.LedgerEntry debit = new DoubleEntryLedgerV3.LedgerEntry(transactionId, fromAccount, DoubleEntryLedgerV3.EntryType.DEBIT, amount, currency);
            DoubleEntryLedgerV3.LedgerEntry credit = new DoubleEntryLedgerV3.LedgerEntry(transactionId, creditTarget, DoubleEntryLedgerV3.EntryType.CREDIT, amount, currency);
            commitJournal(Arrays.asList(debit, credit));

            // CONFIRM: only after BOTH TRY halves succeeded.
            coordinator.confirm(transactionId);
            for (int i = 0; i < drawnAccounts.size(); i++) {
                Account account = drawnAccounts.get(i);
                account.heldBalance = account.heldBalance.subtract(drawnAmounts.get(i));
            }
            creditAccount.balance = creditAccount.balance.add(amount);

            return TccTransactionCoordinatorV3.Status.SUCCESS;
        } catch (Exception e) {
            // CANCEL: release every source hold; no credit was ever
            // applied, so a failed destination TRY or a failed journal
            // commit cannot create money.
            coordinator.cancel(transactionId);
            for (int i = 0; i < drawnAccounts.size(); i++) {
                Account account = drawnAccounts.get(i);
                account.heldBalance = account.heldBalance.subtract(drawnAmounts.get(i));
                account.balance = account.balance.add(drawnAmounts.get(i));
            }
            return TccTransactionCoordinatorV3.Status.FAILED;
        }
    }

    public synchronized void simulateOutOfOrderCancel(String idempotencyKey) {
        IdempotencyRecord record = idempotencyStore.get(idempotencyKey);
        String txId = record != null ? record.transactionId : null;
        if (txId == null) {
             txId = UUID.randomUUID().toString();
             idempotencyStore.put(idempotencyKey, new IdempotencyRecord(txId, clockMillis.getAsLong()));
        }
        coordinator.cancel(txId);
    }

    // Event sourcing replay
    public synchronized void replayEventSourcingHistory() {
        flushPendingBatch();
        // Reset balances
        for (Account acc : accounts.values()) {
            acc.balance = BigDecimal.ZERO;
            acc.heldBalance = BigDecimal.ZERO;
        }

        List<DoubleEntryLedgerV3.LedgerEntry> entries = ledger.getJournal();
        for (DoubleEntryLedgerV3.LedgerEntry entry : entries) {
            if ("SYSTEM".equals(entry.accountId)) continue;
            Account acc = accounts.get(entry.accountId);
            if (acc != null) {
                if (entry.entryType == DoubleEntryLedgerV3.EntryType.CREDIT) {
                    acc.balance = acc.balance.add(entry.amount);
                } else if (entry.entryType == DoubleEntryLedgerV3.EntryType.DEBIT) {
                    acc.balance = acc.balance.subtract(entry.amount);
                }
            }
        }
    }

    /** v3 item 3: nightly reconciliation against an external statement
     *  (accountId -> expected balance). Flushes any pending batch first
     *  so the journal is complete, then derives balances from the
     *  journal alone (PITFALLS #4: the ledger, not the cached balance,
     *  is the source of truth). Every divergence is reported; nothing
     *  is silently corrected. */
    public synchronized ReconciliationReport reconcile(Map<String, BigDecimal> statement) {
        flushPendingBatch();
        Map<String, BigDecimal> derived = ledgerDerivedBalances();
        ReconciliationReport report = new ReconciliationReport();
        for (Map.Entry<String, Account> entry : accounts.entrySet()) {
            Account account = entry.getValue();
            if (account.isStripe()) {
                continue;
            }
            String accountId = entry.getKey();
            // Stripes belong to the root account: sum them into it.
            BigDecimal actual = derived.getOrDefault(accountId, BigDecimal.ZERO);
            for (String stripeId : stripeIds(accountId)) {
                actual = actual.add(derived.getOrDefault(stripeId, BigDecimal.ZERO));
            }
            BigDecimal expected = statement.get(accountId);
            if (expected == null) {
                report.mismatched.add(new ReconciliationMismatch(
                    accountId, "missing_from_statement", actual, null));
            } else if (expected.compareTo(actual) != 0) {
                report.mismatched.add(new ReconciliationMismatch(
                    accountId, "balance_mismatch", actual, expected));
            } else {
                report.matched.add(accountId);
            }
        }
        // The other half of reconciliation: accounts that exist on the
        // statement but not in the service.
        for (Map.Entry<String, BigDecimal> entry : statement.entrySet()) {
            if (!accounts.containsKey(entry.getKey())) {
                report.mismatched.add(new ReconciliationMismatch(
                    entry.getKey(), "unknown_account", null, entry.getValue()));
            }
        }
        return report;
    }

    private void flushPendingBatch() {
        DoubleEntryLedgerV3.BatchedLedgerWriter writer = batchWriter;
        if (writer != null) {
            writer.flush();
        }
    }

    private Map<String, BigDecimal> ledgerDerivedBalances() {
        Map<String, BigDecimal> derived = new HashMap<>();
        for (DoubleEntryLedgerV3.LedgerEntry entry : ledger.getJournal()) {
            if ("SYSTEM".equals(entry.accountId)) continue;
            BigDecimal delta = entry.entryType == DoubleEntryLedgerV3.EntryType.CREDIT
                ? entry.amount : entry.amount.negate();
            derived.merge(entry.accountId, delta, BigDecimal::add);
        }
        return derived;
    }
}
