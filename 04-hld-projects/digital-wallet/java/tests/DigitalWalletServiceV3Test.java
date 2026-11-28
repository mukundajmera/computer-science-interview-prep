import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/**
 * v3 test suite: every v2 scenario re-run against the v3 classes
 * (parity), plus tests for each v3 optimization: hot-account striping
 * (FOLLOW-UPS #1), batched ledger writes (Variants: Micro-transactions)
 * and nightly reconciliation (FOLLOW-UPS #2).
 */
public class DigitalWalletServiceV3Test {

    private DoubleEntryLedgerV3 ledger;
    private TccTransactionCoordinatorV3 coordinator;
    private DigitalWalletServiceV3 service;

    @BeforeEach
    public void setup() {
        ledger = new DoubleEntryLedgerV3();
        coordinator = new TccTransactionCoordinatorV3();
        service = new DigitalWalletServiceV3(ledger, coordinator);
    }

    private void fundAccounts() {
        service.createAccount("A", "USD", new BigDecimal("1000"));
        service.createAccount("B", "USD", new BigDecimal("500"));
    }

    // --- Parity tests: v3 must keep every v1/v2 guarantee ---

    @Test
    public void testTransferSuccess() {
        fundAccounts();
        TccTransactionCoordinatorV3.Status status = service.transfer("A", "B", new BigDecimal("100"), "USD", "tx1");
        assertEquals(TccTransactionCoordinatorV3.Status.SUCCESS, status);
        assertEquals(new BigDecimal("900"), service.getAccount("A").balance);
        assertEquals(new BigDecimal("600"), service.getAccount("B").balance);
    }

    @Test
    public void testIdempotentRetryReturnsIdenticalStatus() {
        fundAccounts();
        TccTransactionCoordinatorV3.Status status1 = service.transfer("A", "B", new BigDecimal("100"), "USD", "tx1");
        TccTransactionCoordinatorV3.Status status2 = service.transfer("A", "B", new BigDecimal("100"), "USD", "tx1");
        assertEquals(TccTransactionCoordinatorV3.Status.SUCCESS, status1);
        assertEquals(TccTransactionCoordinatorV3.Status.SUCCESS, status2);
        assertEquals(new BigDecimal("900"), service.getAccount("A").balance);
        assertEquals(new BigDecimal("600"), service.getAccount("B").balance);
    }

    @Test
    public void testInsufficientFundsTriggersCancelCompensation() {
        fundAccounts();
        TccTransactionCoordinatorV3.Status status = service.transfer("A", "B", new BigDecimal("10000"), "USD", "tx2");
        assertEquals(TccTransactionCoordinatorV3.Status.FAILED, status);
        assertEquals(new BigDecimal("1000"), service.getAccount("A").balance);
    }

    @Test
    public void testOutOfOrderCancelFlag() {
        fundAccounts();
        service.simulateOutOfOrderCancel("tx3");
        TccTransactionCoordinatorV3.Status status = service.transfer("A", "B", new BigDecimal("100"), "USD", "tx3");
        assertEquals(TccTransactionCoordinatorV3.Status.FAILED, status);
        assertEquals(new BigDecimal("1000"), service.getAccount("A").balance);
    }

    @Test
    public void testEventReplay() {
        fundAccounts();
        service.transfer("A", "B", new BigDecimal("100"), "USD", "tx4");
        service.getAccount("A").balance = BigDecimal.ZERO; // Simulate data corruption/loss
        service.replayEventSourcingHistory();
        assertEquals(new BigDecimal("900"), service.getAccount("A").balance);
        assertEquals(new BigDecimal("600"), service.getAccount("B").balance);
    }

    // --- v2 parity item 1: transfer input validation ---

    @Test
    public void testNegativeAmountRejected() {
        fundAccounts();
        assertThrows(IllegalArgumentException.class,
            () -> service.transfer("A", "B", new BigDecimal("-100"), "USD", "tx-neg"));
        assertEquals(new BigDecimal("1000"), service.getAccount("A").balance);
        assertEquals(new BigDecimal("500"), service.getAccount("B").balance);
        assertEquals(4, ledger.getJournal().size()); // only the account funding entries
    }

    @Test
    public void testZeroAmountRejected() {
        fundAccounts();
        assertThrows(IllegalArgumentException.class,
            () -> service.transfer("A", "B", BigDecimal.ZERO, "USD", "tx-zero"));
    }

    @Test
    public void testSameAccountRejected() {
        fundAccounts();
        assertThrows(IllegalArgumentException.class,
            () -> service.transfer("A", "A", new BigDecimal("100"), "USD", "tx-same"));
    }

    @Test
    public void testMissingAccountRejected() {
        fundAccounts();
        assertThrows(IllegalArgumentException.class,
            () -> service.transfer("A", "ZZZ", new BigDecimal("100"), "USD", "tx-missing"));
    }

    @Test
    public void testCurrencyMismatchRejected() {
        fundAccounts();
        service.createAccount("C", "EUR", new BigDecimal("100"));
        assertThrows(IllegalArgumentException.class,
            () -> service.transfer("A", "C", new BigDecimal("50"), "USD", "tx-fx"));
    }

    // --- v2 parity item 2: symmetrical TRY phase with failure injection ---

    @Test
    public void testDestinationTryFailureCancelsSafely() {
        fundAccounts();
        List<String> calls = new ArrayList<>();
        TccTransactionCoordinatorV3.Status status = service.transfer("A", "B", new BigDecimal("100"), "USD", "tx-dest-fail",
            (dest, amount, currency) -> {
                calls.add(dest.accountId);
                throw new RuntimeException("destination shard unreachable");
            });
        assertEquals(TccTransactionCoordinatorV3.Status.FAILED, status);
        assertEquals(List.of("B"), calls);
        assertEquals(new BigDecimal("1000"), service.getAccount("A").balance);
        assertEquals(BigDecimal.ZERO, service.getAccount("A").heldBalance);
        assertEquals(new BigDecimal("500"), service.getAccount("B").balance);
        // No ledger entries beyond account funding: no money moved at all.
        assertEquals(4, ledger.getJournal().size());
    }

    @Test
    public void testDestinationTryHookCalledBeforeConfirm() {
        fundAccounts();
        List<String> phasesSeen = new ArrayList<>();
        TccTransactionCoordinatorV3.Status status = service.transfer("A", "B", new BigDecimal("100"), "USD", "tx-order",
            (dest, amount, currency) -> {
                phasesSeen.add(coordinator.getState(
                    service.idempotentTransactionId("tx-order")).phase.name());
                return true;
            });
        assertEquals(TccTransactionCoordinatorV3.Status.SUCCESS, status);
        assertEquals(List.of("TRY"), phasesSeen);
    }

    @Test
    public void testFailedTransferHoldFullyReleased() {
        fundAccounts();
        TccTransactionCoordinatorV3.Status status = service.transfer("A", "B", new BigDecimal("10000"), "USD", "tx-hold");
        assertEquals(TccTransactionCoordinatorV3.Status.FAILED, status);
        assertEquals(BigDecimal.ZERO, service.getAccount("A").heldBalance);
    }

    // --- v2 parity item 3: expiring idempotency store ---

    private static class FakeClock implements java.util.function.LongSupplier {
        long now = 1_000_000L;
        public long getAsLong() { return now; }
        void advance(long millis) { now += millis; }
    }

    @Test
    public void testDuplicateWithinTtlReturnsCached() {
        FakeClock clock = new FakeClock();
        DigitalWalletServiceV3 svc = new DigitalWalletServiceV3(new DoubleEntryLedgerV3(), new TccTransactionCoordinatorV3(), 60_000L, clock);
        svc.createAccount("A", "USD", new BigDecimal("1000"));
        svc.createAccount("B", "USD", new BigDecimal("500"));
        TccTransactionCoordinatorV3.Status status1 = svc.transfer("A", "B", new BigDecimal("100"), "USD", "tx-ttl");
        clock.advance(30_000L);
        TccTransactionCoordinatorV3.Status status2 = svc.transfer("A", "B", new BigDecimal("100"), "USD", "tx-ttl");
        assertEquals(TccTransactionCoordinatorV3.Status.SUCCESS, status1);
        assertEquals(TccTransactionCoordinatorV3.Status.SUCCESS, status2);
        // Within the TTL the duplicate is rejected: money moved exactly once.
        assertEquals(new BigDecimal("900"), svc.getAccount("A").balance);
    }

    @Test
    public void testIdempotencyKeyExpiresAfterTtl() {
        FakeClock clock = new FakeClock();
        DigitalWalletServiceV3 svc = new DigitalWalletServiceV3(new DoubleEntryLedgerV3(), new TccTransactionCoordinatorV3(), 60_000L, clock);
        svc.createAccount("A", "USD", new BigDecimal("1000"));
        svc.createAccount("B", "USD", new BigDecimal("500"));
        TccTransactionCoordinatorV3.Status status1 = svc.transfer("A", "B", new BigDecimal("100"), "USD", "tx-ttl2");
        clock.advance(61_000L);
        TccTransactionCoordinatorV3.Status status2 = svc.transfer("A", "B", new BigDecimal("100"), "USD", "tx-ttl2");
        assertEquals(TccTransactionCoordinatorV3.Status.SUCCESS, status1);
        assertEquals(TccTransactionCoordinatorV3.Status.SUCCESS, status2);
        // After expiry the key can be reused: a genuine retry executes again.
        assertEquals(new BigDecimal("800"), svc.getAccount("A").balance);
        assertEquals(new BigDecimal("700"), svc.getAccount("B").balance);
    }

    @Test
    public void testExpiredEntriesPurgedFromStore() {
        FakeClock clock = new FakeClock();
        DigitalWalletServiceV3 svc = new DigitalWalletServiceV3(new DoubleEntryLedgerV3(), new TccTransactionCoordinatorV3(), 60_000L, clock);
        svc.createAccount("A", "USD", new BigDecimal("1000"));
        svc.createAccount("B", "USD", new BigDecimal("500"));
        svc.transfer("A", "B", new BigDecimal("50"), "USD", "tx-a");
        assertEquals(1, svc.idempotencyStoreSize());
        clock.advance(120_000L);
        svc.transfer("A", "B", new BigDecimal("50"), "USD", "tx-b"); // triggers purge
        assertEquals(1, svc.idempotencyStoreSize()); // tx-a purged, tx-b recorded
    }

    @Test
    public void testDefaultStoreHasNoExpiry() {
        fundAccounts();
        service.transfer("A", "B", new BigDecimal("100"), "USD", "tx-no-ttl");
        TccTransactionCoordinatorV3.Status status = service.transfer("A", "B", new BigDecimal("100"), "USD", "tx-no-ttl");
        assertEquals(TccTransactionCoordinatorV3.Status.SUCCESS, status);
        assertEquals(new BigDecimal("900"), service.getAccount("A").balance);
    }

    // --- v3 item 1: hot-account striping (FOLLOW-UPS #1) ---

    @Test
    public void testStripedAccountSpreadsCreditsAcrossStripes() {
        service.createAccount("A", "USD", new BigDecimal("10000"));
        service.createAccount("H", "USD", BigDecimal.ZERO, 4);

        for (int i = 0; i < 32; i++) {
            TccTransactionCoordinatorV3.Status status =
                service.transfer("A", "H", new BigDecimal("10"), "USD", "tx-stripe-" + i);
            assertEquals(TccTransactionCoordinatorV3.Status.SUCCESS, status);
        }

        // The total is exact, the root balance is untouched (credits
        // route to stripes), and the 32 keys spread over >1 stripe.
        assertEquals(new BigDecimal("320"), service.getTotalBalance("H"));
        assertEquals(BigDecimal.ZERO, service.getAccount("H").balance);
        long used = service.stripeIds("H").stream()
            .filter(s -> service.getAccount(s).balance.compareTo(BigDecimal.ZERO) > 0)
            .count();
        assertTrue(used >= 2, "credits should spread across stripes, used=" + used);
    }

    @Test
    public void testStripedAccountTotalIncludesRootAndStripes() {
        service.createAccount("A", "USD", new BigDecimal("1000"));
        service.createAccount("H", "USD", new BigDecimal("100"), 3);

        service.transfer("A", "H", new BigDecimal("50"), "USD", "tx-root-plus");
        assertEquals(new BigDecimal("150"), service.getTotalBalance("H"));
    }

    @Test
    public void testStripedSourceDebitsDrawDownStripes() {
        // A striped source spends from the root first, then stripes:
        // sufficiency is checked against the total balance.
        service.createAccount("A", "USD", new BigDecimal("1000"));
        service.createAccount("S", "USD", new BigDecimal("50"), 3);
        service.createAccount("B", "USD", BigDecimal.ZERO);
        service.transfer("A", "S", new BigDecimal("30"), "USD", "tx-fund-s"); // lands on a stripe
        assertEquals(new BigDecimal("80"), service.getTotalBalance("S"));

        // More than the root holds, less than the total: succeeds by
        // drawing the root and then stripes.
        TccTransactionCoordinatorV3.Status status =
            service.transfer("S", "B", new BigDecimal("70"), "USD", "tx-draw-down");
        assertEquals(TccTransactionCoordinatorV3.Status.SUCCESS, status);
        assertEquals(new BigDecimal("10"), service.getTotalBalance("S"));
        assertEquals(new BigDecimal("70"), service.getAccount("B").balance);
        assertEquals(BigDecimal.ZERO, service.getAccount("S").heldBalance);
        for (String stripeId : service.stripeIds("S")) {
            assertEquals(BigDecimal.ZERO, service.getAccount(stripeId).heldBalance);
        }

        // More than the total: fails without moving anything.
        status = service.transfer("S", "B", new BigDecimal("11"), "USD", "tx-over-total");
        assertEquals(TccTransactionCoordinatorV3.Status.FAILED, status);
        assertEquals(new BigDecimal("10"), service.getTotalBalance("S"));
    }

    @Test
    public void testStripeRoutingIsDeterministic() {
        // Routing uses the idempotency key's stable hash code.
        service.createAccount("A", "USD", new BigDecimal("1000"));
        service.createAccount("H", "USD", BigDecimal.ZERO, 3);
        service.transfer("A", "H", new BigDecimal("10"), "USD", "tx-det");

        int expected = Math.floorMod("tx-det".hashCode(), 3);
        assertEquals(new BigDecimal("10"), service.getAccount("H#stripe-" + expected).balance);
        assertEquals(new BigDecimal("10"), service.getTotalBalance("H"));
    }

    @Test
    public void testStripeIdsAreNotAddressableAccounts() {
        fundAccounts();
        service.createAccount("H", "USD", BigDecimal.ZERO, 2);

        assertThrows(IllegalArgumentException.class,
            () -> service.transfer("A", "H#stripe-0", new BigDecimal("10"), "USD", "tx-direct-stripe"));
        assertThrows(IllegalArgumentException.class,
            () -> service.getTotalBalance("H#stripe-0"));
    }

    @Test
    public void testCreateAccountRejectsInvalidStripes() {
        assertThrows(IllegalArgumentException.class,
            () -> service.createAccount("H", "USD", BigDecimal.ZERO, -1));
        // 0 (default) and 1 both mean a plain, unstriped account.
        service.createAccount("P", "USD", BigDecimal.ZERO, 1);
        assertTrue(service.stripeIds("P").isEmpty());
    }

    // --- v3 item 2: batched ledger writes (Micro-transactions variant) ---

    @Test
    public void testBatchedWritesBufferThenFlush() {
        DoubleEntryLedgerV3.BatchedLedgerWriter writer = service.enableBatchedWrites(100);
        service.createAccount("A", "USD", new BigDecimal("1000"));
        service.createAccount("B", "USD", new BigDecimal("500"));

        // Funding entries are buffered too: the journal lags until flush.
        assertEquals(0, ledger.getJournal().size());
        writer.flush();
        assertEquals(4, ledger.getJournal().size());

        TccTransactionCoordinatorV3.Status status = service.transfer("A", "B", new BigDecimal("100"), "USD", "tx-batch");
        assertEquals(TccTransactionCoordinatorV3.Status.SUCCESS, status);
        // Balances moved immediately; the journal still lags.
        assertEquals(new BigDecimal("900"), service.getAccount("A").balance);
        assertEquals(4, ledger.getJournal().size());

        writer.flush();
        assertEquals(6, ledger.getJournal().size());
        service.replayEventSourcingHistory();
        assertEquals(new BigDecimal("900"), service.getAccount("A").balance);
        assertEquals(new BigDecimal("600"), service.getAccount("B").balance);
    }

    @Test
    public void testBatchedWriterAutoFlushesAtCapacity() {
        DoubleEntryLedgerV3.BatchedLedgerWriter writer = service.enableBatchedWrites(4);
        service.createAccount("A", "USD", new BigDecimal("1000"));
        service.createAccount("B", "USD", new BigDecimal("500"));

        // The two funding transactions are exactly 4 entries: auto-flush.
        assertEquals(4, ledger.getJournal().size());
        assertEquals(1, writer.getFlushCount());
        assertEquals(0, writer.pendingEntries());
    }

    @Test
    public void testBatchedWriterRejectsUnbalancedTransactionAtBufferTime() {
        DoubleEntryLedgerV3.BatchedLedgerWriter writer = service.enableBatchedWrites(100);

        // A debit with no matching credit violates the double-entry
        // invariant: it is rejected at buffer time, never buffered, so
        // it cannot poison later flushes.
        List<DoubleEntryLedgerV3.LedgerEntry> bad = new ArrayList<>();
        bad.add(new DoubleEntryLedgerV3.LedgerEntry("tx-bad", "X",
            DoubleEntryLedgerV3.EntryType.DEBIT, new BigDecimal("10"), "USD"));
        assertThrows(IllegalStateException.class, () -> writer.bufferTransaction(bad));
        assertEquals(0, writer.pendingEntries());
        assertEquals(0, ledger.getJournal().size());
    }

    @Test
    public void testFailedFlushIsAtomicAndNeverDuplicates() {
        DoubleEntryLedgerV3.BatchedLedgerWriter writer = service.enableBatchedWrites(100);

        List<DoubleEntryLedgerV3.LedgerEntry> balanced = new ArrayList<>();
        balanced.add(new DoubleEntryLedgerV3.LedgerEntry("tx-good", "A",
            DoubleEntryLedgerV3.EntryType.DEBIT, new BigDecimal("10"), "USD"));
        balanced.add(new DoubleEntryLedgerV3.LedgerEntry("tx-good", "B",
            DoubleEntryLedgerV3.EntryType.CREDIT, new BigDecimal("10"), "USD"));
        writer.bufferTransaction(balanced);
        // Corrupt the buffered transaction AFTER buffering (white-box:
        // LedgerEntry fields are final, so swap the buffered entry the
        // way a buggy caller sharing entries effectively could).
        balanced.set(1, new DoubleEntryLedgerV3.LedgerEntry("tx-good", "B",
            DoubleEntryLedgerV3.EntryType.CREDIT, new BigDecimal("11"), "USD"));

        assertThrows(IllegalStateException.class, writer::flush);
        // All-or-nothing: NOTHING was written, so no duplicate can appear.
        assertEquals(0, ledger.getJournal().size());
        assertEquals(2, writer.pendingEntries());
        assertThrows(IllegalStateException.class, writer::flush); // still nothing
        assertEquals(0, ledger.getJournal().size());

        // Repaired, the same buffer commits exactly once.
        balanced.set(1, new DoubleEntryLedgerV3.LedgerEntry("tx-good", "B",
            DoubleEntryLedgerV3.EntryType.CREDIT, new BigDecimal("10"), "USD"));
        writer.flush();
        assertEquals(2, ledger.getJournal().size());
        assertEquals(0, writer.pendingEntries());
    }

    @Test
    public void testFailedJournalCommitMovesNoMoney() {
        // A poisoned batch makes commitJournal raise inside transfer
        // (the transfer's own buffer triggers the auto-flush); the
        // state is still in TRY, so the transfer cancels cleanly:
        // FAILED status, balances and holds exactly restored.
        DoubleEntryLedgerV3.BatchedLedgerWriter writer = service.enableBatchedWrites(4);
        service.createAccount("A", "USD", new BigDecimal("1000"));
        service.createAccount("B", "USD", new BigDecimal("500"));
        assertEquals(4, ledger.getJournal().size()); // funding auto-flushed

        List<DoubleEntryLedgerV3.LedgerEntry> poison = new ArrayList<>();
        poison.add(new DoubleEntryLedgerV3.LedgerEntry("tx-poison", "X",
            DoubleEntryLedgerV3.EntryType.DEBIT, new BigDecimal("1"), "USD"));
        poison.add(new DoubleEntryLedgerV3.LedgerEntry("tx-poison", "Y",
            DoubleEntryLedgerV3.EntryType.CREDIT, new BigDecimal("1"), "USD"));
        writer.bufferTransaction(poison); // pending 2 < 4: no flush yet
        // Corrupt AFTER buffering; the transfer's buffer then reaches
        // 4 pending entries and the auto-flush fails on the poison.
        poison.set(1, new DoubleEntryLedgerV3.LedgerEntry("tx-poison", "Y",
            DoubleEntryLedgerV3.EntryType.CREDIT, new BigDecimal("2"), "USD"));

        TccTransactionCoordinatorV3.Status status =
            service.transfer("A", "B", new BigDecimal("100"), "USD", "tx-poisoned");
        assertEquals(TccTransactionCoordinatorV3.Status.FAILED, status);
        assertEquals(new BigDecimal("1000"), service.getAccount("A").balance);
        assertEquals(BigDecimal.ZERO, service.getAccount("A").heldBalance);
        assertEquals(new BigDecimal("500"), service.getAccount("B").balance);
        assertEquals(4, ledger.getJournal().size()); // nothing half-written
    }

    @Test
    public void testBatchedWriterValidatesCapacity() {
        assertThrows(IllegalArgumentException.class, () -> service.enableBatchedWrites(0));
    }

    // --- v3 item 3: nightly reconciliation (FOLLOW-UPS #2) ---

    @Test
    public void testReconcileMatched() {
        fundAccounts();
        service.transfer("A", "B", new BigDecimal("100"), "USD", "tx-rec");

        Map<String, BigDecimal> statement = new HashMap<>();
        statement.put("A", new BigDecimal("900"));
        statement.put("B", new BigDecimal("600"));
        DigitalWalletServiceV3.ReconciliationReport report = service.reconcile(statement);
        assertEquals(2, report.matched.size());
        assertTrue(report.mismatched.isEmpty());
    }

    @Test
    public void testReconcileReportsMismatchAndMissing() {
        fundAccounts();
        service.transfer("A", "B", new BigDecimal("100"), "USD", "tx-rec2");

        Map<String, BigDecimal> statement = new HashMap<>();
        statement.put("A", new BigDecimal("950")); // wrong balance, B missing
        DigitalWalletServiceV3.ReconciliationReport report = service.reconcile(statement);

        assertTrue(report.matched.isEmpty());
        assertEquals(2, report.mismatched.size());
        Map<String, DigitalWalletServiceV3.ReconciliationMismatch> byAccount = new HashMap<>();
        for (DigitalWalletServiceV3.ReconciliationMismatch m : report.mismatched) {
            byAccount.put(m.accountId, m);
        }
        assertEquals("balance_mismatch", byAccount.get("A").reason);
        assertEquals(new BigDecimal("900"), byAccount.get("A").ledgerBalance);
        assertEquals(new BigDecimal("950"), byAccount.get("A").statementBalance);
        assertEquals("missing_from_statement", byAccount.get("B").reason);
        // Reconciliation reports; it never corrects.
        assertEquals(new BigDecimal("900"), service.getAccount("A").balance);
    }

    @Test
    public void testReconcileFlushesPendingBatches() {
        service.enableBatchedWrites(100);
        service.createAccount("A", "USD", new BigDecimal("1000"));
        service.createAccount("B", "USD", new BigDecimal("500"));
        service.transfer("A", "B", new BigDecimal("100"), "USD", "tx-rec-batch");
        assertEquals(0, ledger.getJournal().size()); // still buffered

        // Reconciliation needs the complete journal: it flushes first.
        Map<String, BigDecimal> statement = new HashMap<>();
        statement.put("A", new BigDecimal("900"));
        statement.put("B", new BigDecimal("600"));
        DigitalWalletServiceV3.ReconciliationReport report = service.reconcile(statement);
        assertEquals(2, report.matched.size());
        assertEquals(6, ledger.getJournal().size());
    }

    @Test
    public void testReconcileReportsUnknownStatementAccounts() {
        fundAccounts();
        Map<String, BigDecimal> statement = new HashMap<>();
        statement.put("A", new BigDecimal("1000"));
        statement.put("B", new BigDecimal("500"));
        statement.put("GHOST", new BigDecimal("77"));
        DigitalWalletServiceV3.ReconciliationReport report = service.reconcile(statement);

        assertEquals(2, report.matched.size());
        assertEquals(1, report.mismatched.size());
        DigitalWalletServiceV3.ReconciliationMismatch ghost = report.mismatched.get(0);
        assertEquals("GHOST", ghost.accountId);
        assertEquals("unknown_account", ghost.reason);
        assertEquals(new BigDecimal("77"), ghost.statementBalance);
    }

    @Test
    public void testReconcileSumsStripesIntoTheRoot() {
        service.createAccount("A", "USD", new BigDecimal("1000"));
        service.createAccount("H", "USD", new BigDecimal("100"), 3);
        service.transfer("A", "H", new BigDecimal("50"), "USD", "tx-rec-stripe");

        Map<String, BigDecimal> statement = new HashMap<>();
        statement.put("A", new BigDecimal("950"));
        statement.put("H", new BigDecimal("150"));
        DigitalWalletServiceV3.ReconciliationReport report = service.reconcile(statement);
        assertEquals(2, report.matched.size());
        assertTrue(report.mismatched.isEmpty());
    }
}
