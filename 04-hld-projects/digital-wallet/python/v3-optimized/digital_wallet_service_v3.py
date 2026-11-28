"""v3-optimized digital wallet service.

v2's invariants carry over intact: input validation before any TRY,
symmetrical TRY with an injectable destination hook, expiring
idempotency store, and event-sourcing replay. v3 adds three
optimizations the docs name:
1. Hot-account striping (FOLLOW-UPS #1): an account created with
   stripes=N gets N sibling stripe accounts `H#stripe-{i}`; inbound
   transfer credits route by md5(idempotency_key) % N (a stable hash,
   not Python's salted built-in) so concurrent top-ups land on
   different balances instead of contending on one hot row. Debits
   draw from the root first, then stripes in order, with sufficiency
   checked against the total; get_total_balance sums root + stripes.
2. Batched ledger writes (Variants: Micro-transactions / Gaming):
   enable_batched_writes() routes journal commits through a
   BatchedLedgerWriter that flushes in batches. The balance moves
   immediately but the journal lags until flush - the
   eventual-consistency trade the docs permit for high-volume
   micro-transactions, opt-in only.
3. Nightly reconciliation (FOLLOW-UPS #2): reconcile() flushes any
   pending batch, derives every balance from the journal (the source
   of truth, PITFALLS #4), compares against an external statement and
   reports every divergence in both directions (mismatch, missing from
   statement, unknown on statement) for alerting or replay - never
   silently correcting.
"""

import hashlib
import threading
import time
import uuid
from decimal import Decimal
from datetime import datetime, timezone
from enum import Enum
from typing import Dict, List, Optional

from double_entry_ledger_v3 import DoubleEntryLedger, LedgerEntry, EntryType, BatchedLedgerWriter


class Phase(Enum):
    TRY = "TRY"
    CONFIRM = "CONFIRM"
    CANCEL = "CANCEL"


class Status(Enum):
    PENDING = "PENDING"
    SUCCESS = "SUCCESS"
    FAILED = "FAILED"


class TransactionState:
    def __init__(self, transaction_id: str, from_account: str, to_account: str, amount: Decimal):
        self.transaction_id = transaction_id
        self.from_account = from_account
        self.to_account = to_account
        self.amount = amount
        self.phase = Phase.TRY
        self.status = Status.PENDING
        self.out_of_order_flag = False
        self.destination_try_done = False
        self.updated_at = datetime.now(timezone.utc)


class TccTransactionCoordinator:
    """Unchanged from v2: the TRY/CONFIRM/CANCEL state machine is already correct."""

    def __init__(self):
        self._active_transactions: Dict[str, TransactionState] = {}
        self._lock = threading.Lock()

    def initiate_try(self, transaction_id: str, from_account: str, to_account: str, amount: Decimal) -> TransactionState:
        with self._lock:
            state = TransactionState(transaction_id, from_account, to_account, amount)
            self._active_transactions[transaction_id] = state
            return state

    def mark_destination_try_done(self, transaction_id: str) -> TransactionState:
        with self._lock:
            state = self._active_transactions.get(transaction_id)
            if not state:
                raise ValueError(f"Transaction not found: {transaction_id}")
            state.destination_try_done = True
            state.updated_at = datetime.now(timezone.utc)
            return state

    def confirm(self, transaction_id: str) -> TransactionState:
        with self._lock:
            state = self._active_transactions.get(transaction_id)
            if not state:
                raise ValueError(f"Transaction not found: {transaction_id}")
            if state.status == Status.FAILED and state.phase == Phase.CANCEL:
                raise ValueError("Cannot confirm a cancelled transaction")
            if state.phase == Phase.CANCEL and state.out_of_order_flag:
                raise ValueError("Transaction was already marked for cancellation")
            if not state.destination_try_done:
                raise ValueError("Cannot confirm before the destination TRY succeeds")

            state.phase = Phase.CONFIRM
            state.status = Status.SUCCESS
            state.updated_at = datetime.now(timezone.utc)
            return state

    def cancel(self, transaction_id: str) -> TransactionState:
        with self._lock:
            state = self._active_transactions.get(transaction_id)
            if not state:
                # Out of order: Cancel before Try
                state = TransactionState(transaction_id, "unknown", "unknown", Decimal('0'))
                state.out_of_order_flag = True
                state.phase = Phase.CANCEL
                state.status = Status.FAILED
                self._active_transactions[transaction_id] = state
                return state

            if state.phase == Phase.CONFIRM:
                raise ValueError("Cannot cancel an already confirmed transaction")

            state.phase = Phase.CANCEL
            state.status = Status.FAILED
            state.updated_at = datetime.now(timezone.utc)
            return state

    def get_state(self, transaction_id: str) -> Optional[TransactionState]:
        with self._lock:
            return self._active_transactions.get(transaction_id)


class Account:
    def __init__(self, account_id: str, currency: str, balance: Decimal):
        self.account_id = account_id
        self.currency = currency
        self.balance = balance
        self.held_balance = Decimal('0')

    def is_stripe(self) -> bool:
        return DigitalWalletService.STRIPE_MARKER in self.account_id


def _default_destination_try(destination: Account, amount: Decimal, currency: str) -> bool:
    """Default destination TRY: validate the destination can accept the credit."""
    return destination is not None and destination.currency == currency


class DigitalWalletService:
    STRIPE_MARKER = "#stripe-"

    def __init__(self, ledger: DoubleEntryLedger, coordinator: TccTransactionCoordinator,
                 idempotency_ttl_seconds: Optional[float] = None, clock=None):
        if idempotency_ttl_seconds is not None and idempotency_ttl_seconds <= 0:
            raise ValueError("idempotency_ttl_seconds must be positive or None")
        self.ledger = ledger
        self.coordinator = coordinator
        self.accounts: Dict[str, Account] = {}
        self.idempotency_store: Dict[str, tuple] = {}
        self.idempotency_ttl_seconds = idempotency_ttl_seconds
        self._clock = clock if clock is not None else time.time
        self._lock = threading.RLock()
        # Opt-in batched writer (v3 item 2); None on the default path.
        self.batch_writer: Optional[BatchedLedgerWriter] = None

    def create_account(self, account_id: str, currency: str, initial_balance: Decimal, stripes: int = 0):
        """v3 item 1: stripes >= 2 creates a hot-account stripe set. The
        initial balance funds the root; stripes start at zero and absorb
        inbound transfer credits. stripes 0 (the default) or 1 is a
        plain account with v2 behavior."""
        with self._lock:
            if initial_balance < Decimal('0'):
                raise ValueError("initial_balance must be >= 0")
            if stripes < 0:
                raise ValueError("stripes must be >= 0")
            if stripes == 1:
                stripes = 0
            self.accounts[account_id] = Account(account_id, currency, initial_balance)
            for i in range(stripes):
                stripe_id = self._stripe_id(account_id, i)
                self.accounts[stripe_id] = Account(stripe_id, currency, Decimal('0'))
            if initial_balance > Decimal('0'):
                transaction_id = str(uuid.uuid4())
                credit = LedgerEntry(transaction_id, account_id, EntryType.CREDIT, initial_balance, currency)
                debit = LedgerEntry(transaction_id, "SYSTEM", EntryType.DEBIT, initial_balance, currency)
                self._commit_journal([credit, debit])

    def _stripe_id(self, account_id: str, index: int) -> str:
        return f"{account_id}{self.STRIPE_MARKER}{index}"

    def stripe_ids(self, account_id: str) -> List[str]:
        prefix = f"{account_id}{self.STRIPE_MARKER}"
        with self._lock:
            return sorted(k for k in self.accounts if k.startswith(prefix))

    def get_account(self, account_id: str) -> Optional[Account]:
        with self._lock:
            return self.accounts.get(account_id)

    def get_total_balance(self, account_id: str) -> Decimal:
        """Root balance plus every stripe balance."""
        with self._lock:
            root = self.accounts.get(account_id)
            if root is None or root.is_stripe():
                raise ValueError(f"Account not found: {account_id}")
            total = root.balance
            for stripe_id in self.stripe_ids(account_id):
                total += self.accounts[stripe_id].balance
            return total

    def enable_batched_writes(self, max_batch_entries: int = 100) -> BatchedLedgerWriter:
        """v3 item 2: opt in to batched journal writes. Balances move at
        once; the journal lags until the batch flushes."""
        with self._lock:
            self.batch_writer = BatchedLedgerWriter(self.ledger, max_batch_entries)
            return self.batch_writer

    def _commit_journal(self, entries: List[LedgerEntry]):
        writer = self.batch_writer
        if writer is not None:
            writer.buffer_transaction(entries)
        else:
            self.ledger.commit_transaction(entries)

    def _purge_expired_idempotency_keys(self):
        if self.idempotency_ttl_seconds is None:
            return
        now = self._clock()
        expired = [
            key for key, (_, recorded_at) in self.idempotency_store.items()
            if now - recorded_at > self.idempotency_ttl_seconds
        ]
        for key in expired:
            del self.idempotency_store[key]

    def _lookup_idempotent_status(self, idempotency_key: str) -> Optional[Status]:
        record = self.idempotency_store.get(idempotency_key)
        if record is None:
            return None
        tx_id, _ = record
        state = self.coordinator.get_state(tx_id)
        return state.status if state else Status.PENDING

    def transfer(self, from_account: str, to_account: str, amount: Decimal, currency: str,
                 idempotency_key: str, destination_try=None) -> Status:
        with self._lock:
            self._purge_expired_idempotency_keys()
            cached = self._lookup_idempotent_status(idempotency_key)
            if cached is not None:
                return cached

            # v2 item 1: validate inputs BEFORE any TRY phase begins.
            if amount is None or amount <= Decimal('0'):
                raise ValueError("amount must be positive")
            if from_account == to_account:
                raise ValueError("from_account and to_account must differ")
            src = self.accounts.get(from_account)
            dest = self.accounts.get(to_account)
            if src is None or dest is None or src.is_stripe() or dest.is_stripe():
                raise ValueError("both accounts must exist")
            if src.currency != currency or dest.currency != currency:
                raise ValueError("currency mismatch between accounts and transfer")

            transaction_id = str(uuid.uuid4())
            self.idempotency_store[idempotency_key] = (transaction_id, self._clock())

            # v3 item 1: a striped source spends from root AND stripes;
            # sufficiency is checked against the total balance.
            if self.get_total_balance(from_account) < amount:
                self.coordinator.initiate_try(transaction_id, from_account, to_account, amount)
                self.coordinator.cancel(transaction_id)
                return Status.FAILED

            # TRY (v2 item 2): source hold AND destination TRY must both
            # succeed before any CONFIRM is sent. The hold draws from the
            # root first, then stripes in order, tracking each draw for
            # exact compensation on cancel.
            self.coordinator.initiate_try(transaction_id, from_account, to_account, amount)
            drawn = []
            remaining = amount
            for candidate in [src] + [self.accounts[s] for s in self.stripe_ids(from_account)]:
                if remaining <= 0:
                    break
                take = min(candidate.balance, remaining)
                if take > 0:
                    candidate.balance -= take
                    candidate.held_balance += take
                    drawn.append((candidate, take))
                    remaining -= take

            try:
                state = self.coordinator.get_state(transaction_id)
                if state and state.out_of_order_flag:
                    raise ValueError("Out of order cancel flag detected")

                hook = destination_try if destination_try is not None else _default_destination_try
                if hook(dest, amount, currency) is not True:
                    raise ValueError("Destination TRY failed or timed out")
                self.coordinator.mark_destination_try_done(transaction_id)

                # v3 item 1: a striped destination routes the credit to
                # one stripe by a STABLE hash of the idempotency key
                # (md5; Python's built-in hash is salted per process).
                credit_ids = self.stripe_ids(to_account)
                if credit_ids:
                    stable = int(hashlib.md5(idempotency_key.encode('utf-8')).hexdigest(), 16)
                    credit_target = credit_ids[stable % len(credit_ids)]
                    credit_account = self.accounts[credit_target]
                else:
                    credit_target = to_account
                    credit_account = dest

                # Journal BEFORE money moves: if the commit fails (for
                # example a poisoned batch flush), the state is still in
                # TRY, so the cancel below compensates cleanly and no
                # credit is ever applied.
                debit = LedgerEntry(transaction_id, from_account, EntryType.DEBIT, amount, currency)
                credit = LedgerEntry(transaction_id, credit_target, EntryType.CREDIT, amount, currency)
                self._commit_journal([debit, credit])

                # CONFIRM: only after BOTH TRY halves succeeded.
                self.coordinator.confirm(transaction_id)
                for account, taken in drawn:
                    account.held_balance -= taken
                credit_account.balance += amount

                return Status.SUCCESS
            except Exception:
                # CANCEL: release every source hold; no credit was ever
                # applied, so a failed destination TRY or a failed journal
                # commit cannot create money.
                self.coordinator.cancel(transaction_id)
                for account, taken in drawn:
                    account.held_balance -= taken
                    account.balance += taken
                return Status.FAILED

    def simulate_out_of_order_cancel(self, idempotency_key: str):
        with self._lock:
            record = self.idempotency_store.get(idempotency_key)
            tx_id = record[0] if record else None
            if not tx_id:
                tx_id = str(uuid.uuid4())
                self.idempotency_store[idempotency_key] = (tx_id, self._clock())
            self.coordinator.cancel(tx_id)

    def replay_event_sourcing_history(self):
        with self._lock:
            self._flush_pending_batch()
            for acc in self.accounts.values():
                acc.balance = Decimal('0')
                acc.held_balance = Decimal('0')

            entries = self.ledger.get_journal()
            for entry in entries:
                if entry.account_id == "SYSTEM":
                    continue
                acc = self.accounts.get(entry.account_id)
                if acc:
                    if entry.entry_type == EntryType.CREDIT:
                        acc.balance += entry.amount
                    elif entry.entry_type == EntryType.DEBIT:
                        acc.balance -= entry.amount

    def reconcile(self, statement: Dict[str, Decimal]) -> dict:
        """v3 item 3: nightly reconciliation against an external
        statement {account_id: expected_balance}. Flushes any pending
        batch first so the journal is complete, then derives balances
        from the journal alone (PITFALLS #4: the ledger, not the cached
        balance, is the source of truth). Every divergence is reported;
        nothing is silently corrected."""
        with self._lock:
            self._flush_pending_batch()
            derived = self._ledger_derived_balances()
            report = {"matched": [], "mismatched": []}
            for account_id, account in self.accounts.items():
                if account.is_stripe():
                    continue
                expected = statement.get(account_id)
                # Stripes belong to the root account: sum them into it.
                actual = derived.get(account_id, Decimal('0'))
                for stripe_id in self.stripe_ids(account_id):
                    actual += derived.get(stripe_id, Decimal('0'))
                if expected is None:
                    report["mismatched"].append({
                        "account_id": account_id,
                        "reason": "missing_from_statement",
                        "ledger_balance": actual,
                    })
                elif expected != actual:
                    report["mismatched"].append({
                        "account_id": account_id,
                        "reason": "balance_mismatch",
                        "ledger_balance": actual,
                        "statement_balance": expected,
                    })
                else:
                    report["matched"].append(account_id)
            # The other half of reconciliation: accounts that exist on
            # the statement but not in the service.
            for statement_id, statement_balance in statement.items():
                if statement_id not in self.accounts:
                    report["mismatched"].append({
                        "account_id": statement_id,
                        "reason": "unknown_account",
                        "statement_balance": statement_balance,
                    })
            return report

    def _flush_pending_batch(self):
        if self.batch_writer is not None:
            self.batch_writer.flush()

    def _ledger_derived_balances(self) -> Dict[str, Decimal]:
        derived: Dict[str, Decimal] = {}
        for entry in self.ledger.get_journal():
            if entry.account_id == "SYSTEM":
                continue
            delta = entry.amount if entry.entry_type == EntryType.CREDIT else -entry.amount
            derived[entry.account_id] = derived.get(entry.account_id, Decimal('0')) + delta
        return derived
