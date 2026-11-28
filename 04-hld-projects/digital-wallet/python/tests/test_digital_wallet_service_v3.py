import sys
import os

sys.path.append(os.path.join(os.path.dirname(__file__), '../v1-basic'))
sys.path.append(os.path.join(os.path.dirname(__file__), '../v3-optimized'))

import pytest
from decimal import Decimal

from digital_wallet_service import DigitalWalletService as V1Service, TccTransactionCoordinator as V1Coordinator
from double_entry_ledger import DoubleEntryLedger as V1Ledger
from digital_wallet_service_v3 import DigitalWalletService, TccTransactionCoordinator
from double_entry_ledger_v3 import DoubleEntryLedger, LedgerEntry, EntryType


class FakeClock:
    def __init__(self, start: float = 1_000_000.0):
        self.now = start

    def __call__(self) -> float:
        return self.now

    def advance(self, seconds: float):
        self.now += seconds


@pytest.fixture
def v1_wallet():
    ledger = V1Ledger()
    coordinator = V1Coordinator()
    service = V1Service(ledger, coordinator)
    service.create_account("A", "USD", Decimal('1000'))
    service.create_account("B", "USD", Decimal('500'))
    return service


@pytest.fixture
def wallet():
    ledger = DoubleEntryLedger()
    coordinator = TccTransactionCoordinator()
    service = DigitalWalletService(ledger, coordinator)
    service.create_account("A", "USD", Decimal('1000'))
    service.create_account("B", "USD", Decimal('500'))
    return service


# --- Parity tests: v3 must keep every v1/v2 guarantee ---

def test_transfer_success(wallet):
    status = wallet.transfer("A", "B", Decimal('100'), "USD", "tx1")
    assert status.name == 'SUCCESS'
    assert wallet.get_account("A").balance == Decimal('900')
    assert wallet.get_account("B").balance == Decimal('600')


def test_idempotent_retry(wallet):
    status1 = wallet.transfer("A", "B", Decimal('100'), "USD", "tx1")
    status2 = wallet.transfer("A", "B", Decimal('100'), "USD", "tx1")
    assert status1.name == 'SUCCESS'
    assert status2.name == 'SUCCESS'
    assert wallet.get_account("A").balance == Decimal('900')
    assert wallet.get_account("B").balance == Decimal('600')


def test_insufficient_funds(wallet):
    status = wallet.transfer("A", "B", Decimal('10000'), "USD", "tx2")
    assert status.name == 'FAILED'
    assert wallet.get_account("A").balance == Decimal('1000')


def test_v1_out_of_order_cancel_flag(v1_wallet):
    # v1 known issue / behavior note: flag exists on the state
    v1_wallet.simulate_out_of_order_cancel("tx3")
    status = v1_wallet.transfer("A", "B", Decimal('100'), "USD", "tx3")
    assert status.name == 'FAILED'
    assert v1_wallet.get_account("A").balance == Decimal('1000')


def test_v3_out_of_order_cancel_flag(wallet):
    wallet.simulate_out_of_order_cancel("tx3")
    status = wallet.transfer("A", "B", Decimal('100'), "USD", "tx3")
    assert status.name == 'FAILED'
    assert wallet.get_account("A").balance == Decimal('1000')


def test_event_replay(wallet):
    wallet.transfer("A", "B", Decimal('100'), "USD", "tx4")
    wallet.get_account("A").balance = Decimal('0')  # Simulate data corruption/loss
    wallet.replay_event_sourcing_history()
    assert wallet.get_account("A").balance == Decimal('900')
    assert wallet.get_account("B").balance == Decimal('600')


# --- v2 parity item 1: transfer input validation ---

def test_negative_amount_rejected(wallet):
    with pytest.raises(ValueError):
        wallet.transfer("A", "B", Decimal('-100'), "USD", "tx-neg")
    assert wallet.get_account("A").balance == Decimal('1000')
    assert wallet.get_account("B").balance == Decimal('500')
    assert len(wallet.ledger.get_journal()) == 4  # only the account funding entries


def test_zero_amount_rejected(wallet):
    with pytest.raises(ValueError):
        wallet.transfer("A", "B", Decimal('0'), "USD", "tx-zero")


def test_same_account_rejected(wallet):
    with pytest.raises(ValueError):
        wallet.transfer("A", "A", Decimal('100'), "USD", "tx-same")


def test_missing_account_rejected(wallet):
    with pytest.raises(ValueError):
        wallet.transfer("A", "ZZZ", Decimal('100'), "USD", "tx-missing")


def test_currency_mismatch_rejected(wallet):
    wallet.create_account("C", "EUR", Decimal('100'))
    with pytest.raises(ValueError):
        wallet.transfer("A", "C", Decimal('50'), "USD", "tx-fx")


# --- v2 parity item 2: symmetrical TRY phase with failure injection ---

def test_destination_try_failure_cancels_safely(wallet):
    calls = []

    def failing_hook(dest, amount, currency):
        calls.append(dest.account_id)
        raise TimeoutError("destination shard unreachable")

    status = wallet.transfer("A", "B", Decimal('100'), "USD", "tx-dest-fail",
                             destination_try=failing_hook)
    assert status.name == 'FAILED'
    assert calls == ["B"]
    assert wallet.get_account("A").balance == Decimal('1000')
    assert wallet.get_account("A").held_balance == Decimal('0')
    assert wallet.get_account("B").balance == Decimal('500')
    # No ledger entries beyond account funding: no money moved at all.
    assert len(wallet.ledger.get_journal()) == 4


def test_destination_try_hook_called_before_confirm(wallet):
    order = []

    def observing_hook(dest, amount, currency):
        state = wallet.coordinator.get_state(
            wallet.idempotency_store["tx-order"][0])
        order.append((dest.account_id, state.phase.name))
        return True

    status = wallet.transfer("A", "B", Decimal('100'), "USD", "tx-order",
                             destination_try=observing_hook)
    assert status.name == 'SUCCESS'
    # Hook saw the destination while the transaction was still in TRY.
    assert order == [("B", "TRY")]


def test_failed_transfer_hold_fully_released(wallet):
    status = wallet.transfer("A", "B", Decimal('10000'), "USD", "tx-hold")
    assert status.name == 'FAILED'
    assert wallet.get_account("A").held_balance == Decimal('0')


# --- v2 parity item 3: expiring idempotency store ---

def test_duplicate_within_ttl_returns_cached():
    clock = FakeClock()
    service = DigitalWalletService(DoubleEntryLedger(), TccTransactionCoordinator(),
                                   idempotency_ttl_seconds=60.0, clock=clock)
    service.create_account("A", "USD", Decimal('1000'))
    service.create_account("B", "USD", Decimal('500'))
    status1 = service.transfer("A", "B", Decimal('100'), "USD", "tx-ttl")
    clock.advance(30)
    status2 = service.transfer("A", "B", Decimal('100'), "USD", "tx-ttl")
    assert status1.name == 'SUCCESS' and status2.name == 'SUCCESS'
    # Within the TTL the duplicate is rejected: money moved exactly once.
    assert service.get_account("A").balance == Decimal('900')


def test_idempotency_key_expires_after_ttl():
    clock = FakeClock()
    service = DigitalWalletService(DoubleEntryLedger(), TccTransactionCoordinator(),
                                   idempotency_ttl_seconds=60.0, clock=clock)
    service.create_account("A", "USD", Decimal('1000'))
    service.create_account("B", "USD", Decimal('500'))
    status1 = service.transfer("A", "B", Decimal('100'), "USD", "tx-ttl2")
    clock.advance(61)
    status2 = service.transfer("A", "B", Decimal('100'), "USD", "tx-ttl2")
    assert status1.name == 'SUCCESS' and status2.name == 'SUCCESS'
    # After expiry the key can be reused: a genuine retry executes again.
    assert service.get_account("A").balance == Decimal('800')
    assert service.get_account("B").balance == Decimal('700')
    assert "tx-ttl2" in service.idempotency_store


def test_expired_entries_purged_from_store():
    clock = FakeClock()
    service = DigitalWalletService(DoubleEntryLedger(), TccTransactionCoordinator(),
                                   idempotency_ttl_seconds=60.0, clock=clock)
    service.create_account("A", "USD", Decimal('1000'))
    service.create_account("B", "USD", Decimal('500'))
    service.transfer("A", "B", Decimal('50'), "USD", "tx-a")
    assert len(service.idempotency_store) == 1
    clock.advance(120)
    service.transfer("A", "B", Decimal('50'), "USD", "tx-b")  # triggers purge
    assert "tx-a" not in service.idempotency_store
    assert "tx-b" in service.idempotency_store


def test_default_store_has_no_expiry(wallet):
    # v1 parity: without a TTL the store rejects duplicates indefinitely.
    wallet.transfer("A", "B", Decimal('100'), "USD", "tx-no-ttl")
    status = wallet.transfer("A", "B", Decimal('100'), "USD", "tx-no-ttl")
    assert status.name == 'SUCCESS'
    assert wallet.get_account("A").balance == Decimal('900')


# --- v3 item 1: hot-account striping (FOLLOW-UPS #1) ---

def test_striped_account_spreads_credits_across_stripes():
    service = DigitalWalletService(DoubleEntryLedger(), TccTransactionCoordinator())
    service.create_account("A", "USD", Decimal('10000'))
    service.create_account("H", "USD", Decimal('0'), stripes=4)

    for i in range(32):
        status = service.transfer("A", "H", Decimal('10'), "USD", "tx-stripe-%d" % i)
        assert status.name == 'SUCCESS'

    # The total is exact, the root balance is untouched (credits route
    # to stripes), and the 32 keys spread over more than one stripe.
    assert service.get_total_balance("H") == Decimal('320')
    assert service.get_account("H").balance == Decimal('0')
    used = [s for s in service.stripe_ids("H")
            if service.get_account(s).balance > 0]
    assert len(used) >= 2


def test_striped_account_total_includes_root_and_stripes():
    service = DigitalWalletService(DoubleEntryLedger(), TccTransactionCoordinator())
    service.create_account("A", "USD", Decimal('1000'))
    service.create_account("H", "USD", Decimal('100'), stripes=3)

    service.transfer("A", "H", Decimal('50'), "USD", "tx-root-plus")
    assert service.get_total_balance("H") == Decimal('150')


def test_striped_source_debits_draw_down_stripes():
    # A striped source spends from the root first, then stripes:
    # sufficiency is checked against the total balance.
    service = DigitalWalletService(DoubleEntryLedger(), TccTransactionCoordinator())
    service.create_account("A", "USD", Decimal('1000'))
    service.create_account("S", "USD", Decimal('50'), stripes=3)
    service.create_account("B", "USD", Decimal('0'))
    service.transfer("A", "S", Decimal('30'), "USD", "tx-fund-s")  # lands on a stripe
    assert service.get_total_balance("S") == Decimal('80')

    # More than the root holds, less than the total: succeeds by
    # drawing the root and then stripes.
    status = service.transfer("S", "B", Decimal('70'), "USD", "tx-draw-down")
    assert status.name == 'SUCCESS'
    assert service.get_total_balance("S") == Decimal('10')
    assert service.get_account("B").balance == Decimal('70')
    held = [service.get_account(s).held_balance
            for s in ["S"] + service.stripe_ids("S")]
    assert all(h == Decimal('0') for h in held)

    # More than the total: fails without moving anything.
    status = service.transfer("S", "B", Decimal('11'), "USD", "tx-over-total")
    assert status.name == 'FAILED'
    assert service.get_total_balance("S") == Decimal('10')


def test_stripe_routing_is_deterministic():
    # Routing uses a stable md5 hash, not the process-salted hash().
    import hashlib as _hl
    service = DigitalWalletService(DoubleEntryLedger(), TccTransactionCoordinator())
    service.create_account("A", "USD", Decimal('1000'))
    service.create_account("H", "USD", Decimal('0'), stripes=3)
    service.transfer("A", "H", Decimal('10'), "USD", "tx-det")

    expected = int(_hl.md5(b"tx-det").hexdigest(), 16) % 3
    assert service.get_account("H#stripe-%d" % expected).balance == Decimal('10')
    assert service.get_total_balance("H") == Decimal('10')


def test_stripe_ids_are_not_addressable_accounts():
    service = DigitalWalletService(DoubleEntryLedger(), TccTransactionCoordinator())
    service.create_account("A", "USD", Decimal('1000'))
    service.create_account("H", "USD", Decimal('0'), stripes=2)

    with pytest.raises(ValueError):
        service.transfer("A", "H#stripe-0", Decimal('10'), "USD", "tx-direct-stripe")
    with pytest.raises(ValueError):
        service.get_total_balance("H#stripe-0")


def test_create_account_rejects_invalid_stripes():
    service = DigitalWalletService(DoubleEntryLedger(), TccTransactionCoordinator())
    with pytest.raises(ValueError):
        service.create_account("H", "USD", Decimal('0'), stripes=-1)
    # 0 (default) and 1 both mean a plain, unstriped account.
    service.create_account("P", "USD", Decimal('0'), stripes=1)
    assert service.stripe_ids("P") == []


# --- v3 item 2: batched ledger writes (Micro-transactions variant) ---

def test_batched_writes_buffer_then_flush():
    service = DigitalWalletService(DoubleEntryLedger(), TccTransactionCoordinator())
    service.enable_batched_writes(max_batch_entries=100)
    service.create_account("A", "USD", Decimal('1000'))
    service.create_account("B", "USD", Decimal('500'))

    # Funding entries are buffered too: the journal lags until flush.
    assert len(service.ledger.get_journal()) == 0
    service.batch_writer.flush()
    assert len(service.ledger.get_journal()) == 4

    status = service.transfer("A", "B", Decimal('100'), "USD", "tx-batch")
    assert status.name == 'SUCCESS'
    # Balances moved immediately; the journal still lags.
    assert service.get_account("A").balance == Decimal('900')
    assert len(service.ledger.get_journal()) == 4

    service.batch_writer.flush()
    assert len(service.ledger.get_journal()) == 6
    service.replay_event_sourcing_history()
    assert service.get_account("A").balance == Decimal('900')
    assert service.get_account("B").balance == Decimal('600')


def test_batched_writer_auto_flushes_at_capacity():
    ledger = DoubleEntryLedger()
    service = DigitalWalletService(ledger, TccTransactionCoordinator())
    writer = service.enable_batched_writes(max_batch_entries=4)
    service.create_account("A", "USD", Decimal('1000'))
    service.create_account("B", "USD", Decimal('500'))

    # The two funding transactions are exactly 4 entries: auto-flush.
    assert len(ledger.get_journal()) == 4
    assert writer.flush_count == 1
    assert writer.pending_entries == 0


def test_batched_writer_rejects_unbalanced_transaction_at_buffer_time():
    ledger = DoubleEntryLedger()
    service = DigitalWalletService(ledger, TccTransactionCoordinator())
    writer = service.enable_batched_writes(max_batch_entries=100)

    # A debit with no matching credit violates the double-entry
    # invariant: it is rejected at buffer time, never buffered, so it
    # cannot poison later flushes.
    with pytest.raises(ValueError):
        writer.buffer_transaction([
            LedgerEntry("tx-bad", "X", EntryType.DEBIT, Decimal('10'), "USD"),
        ])
    assert writer.pending_entries == 0
    assert len(ledger.get_journal()) == 0


def test_failed_flush_is_atomic_and_never_duplicates():
    ledger = DoubleEntryLedger()
    writer = ledger  # journal inspected directly
    service = DigitalWalletService(ledger, TccTransactionCoordinator())
    batch = service.enable_batched_writes(max_batch_entries=100)

    balanced = [
        LedgerEntry("tx-good", "A", EntryType.DEBIT, Decimal('10'), "USD"),
        LedgerEntry("tx-good", "B", EntryType.CREDIT, Decimal('10'), "USD"),
    ]
    batch.buffer_transaction(balanced)
    # Corrupt the buffered transaction AFTER buffering (white-box: the
    # same thing a buggy caller could do by mutating shared entries).
    balanced[1].amount = Decimal('11')

    with pytest.raises(ValueError):
        batch.flush()
    # All-or-nothing: NOTHING was written, so no duplicate can appear.
    assert len(ledger.get_journal()) == 0
    assert batch.pending_entries == 2
    with pytest.raises(ValueError):
        batch.flush()  # still nothing, still no duplication
    assert len(ledger.get_journal()) == 0

    # Repaired, the same buffer commits exactly once.
    balanced[1].amount = Decimal('10')
    batch.flush()
    assert len(ledger.get_journal()) == 2
    assert batch.pending_entries == 0


def test_failed_journal_commit_moves_no_money():
    # A poisoned batch makes _commit_journal raise inside transfer;
    # the state is still in TRY, so the transfer cancels cleanly:
    # FAILED status, balances and holds exactly restored.
    service = DigitalWalletService(DoubleEntryLedger(), TccTransactionCoordinator())
    batch = service.enable_batched_writes(max_batch_entries=100)
    service.create_account("A", "USD", Decimal('1000'))
    service.create_account("B", "USD", Decimal('500'))
    batch.flush()
    assert len(service.ledger.get_journal()) == 4

    poison = [
        LedgerEntry("tx-poison", "X", EntryType.DEBIT, Decimal('1'), "USD"),
        LedgerEntry("tx-poison", "Y", EntryType.CREDIT, Decimal('1'), "USD"),
    ]
    batch.buffer_transaction(poison)
    poison[1].amount = Decimal('2')  # corrupt after buffering
    batch.max_batch_entries = 1  # the next buffer triggers the flush

    status = service.transfer("A", "B", Decimal('100'), "USD", "tx-poisoned")
    assert status.name == 'FAILED'
    assert service.get_account("A").balance == Decimal('1000')
    assert service.get_account("A").held_balance == Decimal('0')
    assert service.get_account("B").balance == Decimal('500')
    assert len(service.ledger.get_journal()) == 4  # nothing half-written


def test_batched_writer_validates_capacity():
    service = DigitalWalletService(DoubleEntryLedger(), TccTransactionCoordinator())
    with pytest.raises(ValueError):
        service.enable_batched_writes(max_batch_entries=0)


# --- v3 item 3: nightly reconciliation (FOLLOW-UPS #2) ---

def test_reconcile_matched(wallet):
    wallet.transfer("A", "B", Decimal('100'), "USD", "tx-rec")
    report = wallet.reconcile({"A": Decimal('900'), "B": Decimal('600')})
    assert sorted(report["matched"]) == ["A", "B"]
    assert report["mismatched"] == []


def test_reconcile_reports_mismatch_and_missing(wallet):
    wallet.transfer("A", "B", Decimal('100'), "USD", "tx-rec2")
    report = wallet.reconcile({"A": Decimal('950')})  # wrong balance, B missing

    assert report["matched"] == []
    reasons = {m["account_id"]: m["reason"] for m in report["mismatched"]}
    assert reasons == {"A": "balance_mismatch", "B": "missing_from_statement"}
    mismatch = [m for m in report["mismatched"] if m["account_id"] == "A"][0]
    assert mismatch["ledger_balance"] == Decimal('900')
    assert mismatch["statement_balance"] == Decimal('950')
    # Reconciliation reports; it never corrects.
    assert wallet.get_account("A").balance == Decimal('900')


def test_reconcile_flushes_pending_batches():
    service = DigitalWalletService(DoubleEntryLedger(), TccTransactionCoordinator())
    service.enable_batched_writes(max_batch_entries=100)
    service.create_account("A", "USD", Decimal('1000'))
    service.create_account("B", "USD", Decimal('500'))
    service.transfer("A", "B", Decimal('100'), "USD", "tx-rec-batch")
    assert len(service.ledger.get_journal()) == 0  # still buffered

    # Reconciliation needs the complete journal: it flushes first.
    report = service.reconcile({"A": Decimal('900'), "B": Decimal('600')})
    assert sorted(report["matched"]) == ["A", "B"]
    assert len(service.ledger.get_journal()) == 6


def test_reconcile_reports_unknown_statement_accounts(wallet):
    report = wallet.reconcile({
        "A": Decimal('1000'),
        "B": Decimal('500'),
        "GHOST": Decimal('77'),
    })
    assert sorted(report["matched"]) == ["A", "B"]
    assert len(report["mismatched"]) == 1
    ghost = report["mismatched"][0]
    assert ghost["account_id"] == "GHOST"
    assert ghost["reason"] == "unknown_account"
    assert ghost["statement_balance"] == Decimal('77')


def test_reconcile_sums_stripes_into_the_root():
    service = DigitalWalletService(DoubleEntryLedger(), TccTransactionCoordinator())
    service.create_account("A", "USD", Decimal('1000'))
    service.create_account("H", "USD", Decimal('100'), stripes=3)
    service.transfer("A", "H", Decimal('50'), "USD", "tx-rec-stripe")

    report = service.reconcile({"A": Decimal('950'), "H": Decimal('150')})
    assert sorted(report["matched"]) == ["A", "H"]
    assert report["mismatched"] == []
