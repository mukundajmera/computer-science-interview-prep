"""CAP simulator v2: the CP or AP choice is made per operation.

v1 applies one mode to the whole system. v2 takes a default mode plus
per-operation overrides, so billing can be CP while a feed read is AP.
"""

from dataclasses import dataclass
from typing import Dict, Optional

REJECTED = "REJECTED_FOR_CONSISTENCY"
STALE_OK = "STALE_OK"
OK = "OK"


@dataclass(frozen=True)
class CapDecision:
    mode: str  # CP or AP

    def __post_init__(self) -> None:
        if self.mode not in ("CP", "AP"):  # a tuple, so an unhashable mode raises ValueError too
            raise ValueError("mode must be CP or AP")


def _check_operation(operation: str) -> None:
    if not isinstance(operation, str) or not operation.strip():
        raise ValueError("operation must be a non-blank string")


class CapSystem:
    def __init__(self, default: CapDecision, overrides: Optional[Dict[str, CapDecision]] = None):
        if not isinstance(default, CapDecision):
            raise ValueError("default must be a CapDecision")
        copied = {}  # type: Dict[str, CapDecision]
        for operation, decision in (overrides or {}).items():
            _check_operation(operation)
            if not isinstance(decision, CapDecision):
                raise ValueError("override for %r must be a CapDecision" % operation)
            copied[operation] = decision
        self._default = default
        self._overrides = copied

    def mode_for(self, operation: str) -> str:
        _check_operation(operation)
        return self._overrides.get(operation, self._default).mode

    def read(self, operation: str, partitioned: bool) -> str:
        mode = self.mode_for(operation)
        if not partitioned:
            return OK
        return REJECTED if mode == "CP" else STALE_OK


if __name__ == "__main__":
    system = CapSystem(CapDecision("AP"), {"charge_card": CapDecision("CP")})
    print("feed read:", system.read("read_feed", True))
    print("charge card:", system.read("charge_card", True))
