"""v3-optimized double-entry ledger.

v2's journal is unchanged and still the source of truth. v3 adds:
1. Batched ledger writes (Variants: Micro-transactions / Gaming):
   BatchedLedgerWriter buffers committed transactions and flushes them
   to the journal in batches, trading brief eventual consistency for
   fewer, larger writes where the docs permit it. The double-entry
   invariant is still validated per transaction at flush time.
2. Per-account entry access for the nightly reconciliation pipeline
   (FOLLOW-UPS #2): entries_for_account replays the journal for one
   account without materializing the whole history at the call site.
"""
import threading
import uuid
from decimal import Decimal
from datetime import datetime, timezone
from enum import Enum
from typing import List


class EntryType(Enum):
    DEBIT = "DEBIT"
    CREDIT = "CREDIT"


class LedgerEntry:
    def __init__(self, transaction_id: str, account_id: str, entry_type: EntryType, amount: Decimal, currency: str):
        self.entry_id = str(uuid.uuid4())
        self.transaction_id = transaction_id
        self.account_id = account_id
        self.entry_type = entry_type
        self.amount = amount
        self.currency = currency
        self.created_at = datetime.now(timezone.utc)


class DoubleEntryLedger:
    """Unchanged from v1/v2: the double-entry invariant is already correct."""

    def __init__(self):
        self._journal: List[LedgerEntry] = []
        self._lock = threading.Lock()

    @staticmethod
    def validate_transaction(entries: List[LedgerEntry]):
        """Raise ValueError unless the transaction balances. Pure check:
        touches no state, so it is safe to run before buffering or as an
        all-or-nothing gate before a batch commit."""
        total_debit = Decimal('0')
        total_credit = Decimal('0')

        for entry in entries:
            if entry.entry_type == EntryType.DEBIT:
                total_debit += entry.amount
            elif entry.entry_type == EntryType.CREDIT:
                total_credit += entry.amount

        if total_debit != total_credit:
            raise ValueError(f"Double-entry invariant violated: Debits ({total_debit}) do not equal Credits ({total_credit})")

    def commit_transaction(self, entries: List[LedgerEntry]):
        with self._lock:
            self.validate_transaction(entries)
            self._journal.extend(entries)

    def get_journal(self) -> List[LedgerEntry]:
        with self._lock:
            return list(self._journal)

    def entries_for_account(self, account_id: str) -> List[LedgerEntry]:
        """FOLLOW-UPS #2: one account's journal slice for reconciliation."""
        with self._lock:
            return [entry for entry in self._journal
                    if entry.account_id == account_id]


class BatchedLedgerWriter:
    """Micro-transaction variant: buffer journal writes and flush them in
    batches. Balances read between flushes are stale by the buffered
    amount - that is the eventual-consistency trade the docs permit for
    high-volume sub-cent traffic, never for the primary wallet path.

    Transactions are validated twice: at buffer time (an invalid
    transaction is rejected immediately and never buffered) and again
    all-or-nothing at flush time, so a transaction corrupted after
    buffering cannot write a partial batch. A failed flush writes
    NOTHING and leaves the buffer intact, so no entry is ever
    duplicated and one bad transaction cannot poison later flushes
    into double-commits.
    """

    def __init__(self, ledger: DoubleEntryLedger, max_batch_entries: int = 100):
        if max_batch_entries < 1:
            raise ValueError("max_batch_entries must be >= 1")
        self.ledger = ledger
        self.max_batch_entries = max_batch_entries
        self._buffer: List[List[LedgerEntry]] = []
        self.flush_count = 0
        self._lock = threading.Lock()

    def buffer_transaction(self, entries: List[LedgerEntry]):
        # Validate at buffer time: an invalid transaction is rejected
        # immediately instead of poisoning every later flush.
        DoubleEntryLedger.validate_transaction(entries)
        with self._lock:
            self._buffer.append(entries)
            pending = sum(len(tx) for tx in self._buffer)
            if pending >= self.max_batch_entries:
                self._flush_locked()

    def flush(self):
        with self._lock:
            self._flush_locked()

    def _flush_locked(self):
        if not self._buffer:
            return
        # All-or-nothing: validate EVERY buffered transaction before any
        # commit, so a failed flush writes nothing and never duplicates
        # entries that a retry would commit again.
        for entries in self._buffer:
            DoubleEntryLedger.validate_transaction(entries)
        for entries in self._buffer:
            self.ledger.commit_transaction(entries)
        self._buffer = []
        self.flush_count += 1

    @property
    def pending_entries(self) -> int:
        with self._lock:
            return sum(len(tx) for tx in self._buffer)
