"""TokenVault for payment-system (v3-optimized)."""

from dataclasses import dataclass
import threading
from typing import Dict, Optional


@dataclass
class VaultRecord:
    token: str
    last4: str
    active: bool = True


class TokenVault:
    """PCI-isolating token vault storing only masked last-4 digits."""

    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._records: Dict[str, VaultRecord] = {}
        self._seq = 0

    def tokenize(self, card_number: str) -> str:
        digits = "".join(ch for ch in card_number if ch.isdigit())
        if len(digits) < 4:
            raise ValueError("card_number must contain at least 4 digits")
        last4 = digits[-4:]
        with self._lock:
            self._seq += 1
            token = f"tok_vault_{self._seq}"
            self._records[token] = VaultRecord(token=token, last4=last4, active=True)
            return token

    def get_last4(self, token: str) -> Optional[str]:
        with self._lock:
            rec = self._records.get(token)
            return rec.last4 if rec and rec.active else None

    def revoke(self, token: str) -> bool:
        with self._lock:
            rec = self._records.get(token)
            if rec is None or not rec.active:
                return False
            rec.active = False
            return True

    def is_active(self, token: str) -> bool:
        with self._lock:
            rec = self._records.get(token)
            return bool(rec and rec.active)

    def describe(self) -> str:
        with self._lock:
            return f"TokenVault:tokens={len(self._records)}"
