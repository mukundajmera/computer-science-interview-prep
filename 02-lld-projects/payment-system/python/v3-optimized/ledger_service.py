"""LedgerService for payment-system (v3-optimized)."""

import threading
from typing import Dict, List

from ledger_entry import LedgerEntry


class LedgerService:
    """Thread-safe double-entry accounting ledger."""

    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._entries: List[LedgerEntry] = []
        self._seq = 0

    def record_transfer(
        self,
        tx_id: str,
        debit_account: str,
        credit_account: str,
        amount_cents: int,
        currency: str = "USD",
    ) -> List[LedgerEntry]:
        if amount_cents <= 0:
            raise ValueError("amount_cents must be positive")
        if debit_account == credit_account:
            raise ValueError("debit_account and credit_account must differ")
        with self._lock:
            self._seq += 1
            debit = LedgerEntry(
                entry_id=f"le_{self._seq}_d",
                tx_id=tx_id,
                account=debit_account,
                direction="DEBIT",
                amount_cents=amount_cents,
                currency=currency.upper(),
            )
            credit = LedgerEntry(
                entry_id=f"le_{self._seq}_c",
                tx_id=tx_id,
                account=credit_account,
                direction="CREDIT",
                amount_cents=amount_cents,
                currency=currency.upper(),
            )
            self._entries.extend([debit, credit])
            return [debit, credit]

    def get_balance(self, account: str) -> int:
        with self._lock:
            balance = 0
            for entry in self._entries:
                if entry.account == account:
                    if entry.direction == "CREDIT":
                        balance += entry.amount_cents
                    else:
                        balance -= entry.amount_cents
            return balance

    def entries_for_tx(self, tx_id: str) -> List[LedgerEntry]:
        with self._lock:
            return [e for e in self._entries if e.tx_id == tx_id]

    def is_balanced(self) -> bool:
        with self._lock:
            debits = sum(e.amount_cents for e in self._entries if e.direction == "DEBIT")
            credits = sum(e.amount_cents for e in self._entries if e.direction == "CREDIT")
            return debits == credits

    def describe(self) -> str:
        with self._lock:
            return f"LedgerService:entries={len(self._entries)}"
