"""DisputeManager for payment-system (v3-optimized)."""

from dataclasses import dataclass
import threading
from typing import Dict, List, Optional


@dataclass
class Dispute:
    dispute_id: str
    tx_id: str
    reason: str
    amount_cents: int
    status: str = "OPEN"


class DisputeManager:
    """Manages payment chargebacks and dispute resolutions."""

    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._disputes: Dict[str, Dispute] = {}
        self._seq = 0

    def open_dispute(self, tx_id: str, reason: str, amount_cents: int) -> Dispute:
        if amount_cents <= 0:
            raise ValueError("amount_cents must be positive")
        with self._lock:
            self._seq += 1
            dispute_id = f"disp_{self._seq}"
            dispute = Dispute(
                dispute_id=dispute_id,
                tx_id=tx_id,
                reason=reason,
                amount_cents=amount_cents,
                status="OPEN",
            )
            self._disputes[dispute_id] = dispute
            return dispute

    def resolve_dispute(self, dispute_id: str, merchant_won: bool) -> Optional[Dispute]:
        with self._lock:
            dispute = self._disputes.get(dispute_id)
            if dispute is None:
                return None
            if dispute.status != "OPEN":
                return dispute
            dispute.status = "WON" if merchant_won else "LOST"
            return dispute

    def get_dispute(self, dispute_id: str) -> Optional[Dispute]:
        with self._lock:
            return self._disputes.get(dispute_id)

    def list_by_tx(self, tx_id: str) -> List[Dispute]:
        with self._lock:
            return [d for d in self._disputes.values() if d.tx_id == tx_id]

    def describe(self) -> str:
        with self._lock:
            return f"DisputeManager:disputes={len(self._disputes)}"
