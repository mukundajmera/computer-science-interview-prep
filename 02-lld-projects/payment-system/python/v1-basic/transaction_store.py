"""TransactionStore for payment-system (v1-basic)."""

from dataclasses import dataclass
from typing import Dict, Optional

from payment_request import PaymentRequest
from payment_status import PaymentStatus


@dataclass
class TransactionRecord:
    tx_id: str
    request: PaymentRequest
    status: PaymentStatus
    gateway_ref: str = ""


class TransactionStore:
    """In-memory store for payment transaction states."""

    def __init__(self) -> None:
        self.id = "TransactionStore"
        self._records: Dict[str, TransactionRecord] = {}

    def save(self, record: TransactionRecord) -> None:
        self._records[record.tx_id] = record

    def get(self, tx_id: str) -> Optional[TransactionRecord]:
        return self._records.get(tx_id)

    def get_status(self, tx_id: str) -> Optional[PaymentStatus]:
        rec = self._records.get(tx_id)
        return rec.status if rec else None

    def count(self) -> int:
        return len(self._records)

    def describe(self) -> str:
        return f"TransactionStore:{self.id}"
