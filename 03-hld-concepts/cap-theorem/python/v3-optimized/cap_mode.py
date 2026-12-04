"""CAP simulator v3: AP reads are served stale only within a staleness bound.

v2 serves stale data for an AP operation for as long as the partition lasts.
v3 tracks when the partition started and, once the data could be older than
the bound, rejects the AP read too. CP operations behave as in v2.
"""

import time
from dataclasses import dataclass
from typing import Callable, Dict, Optional

REJECTED = "REJECTED_FOR_CONSISTENCY"
STALE_OK = "STALE_OK"
TOO_STALE = "REJECTED_STALENESS_EXCEEDED"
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


def _monotonic_ms() -> int:
    # Monotonic, so a wall-clock adjustment cannot make the staleness jump or go negative.
    return int(time.monotonic() * 1000)


class CapSystem:
    def __init__(
        self,
        default: CapDecision,
        overrides: Optional[Dict[str, CapDecision]] = None,
        max_staleness_ms: int = 5000,
        clock: Callable[[], int] = _monotonic_ms,
    ):
        if not isinstance(default, CapDecision):
            raise ValueError("default must be a CapDecision")
        if isinstance(max_staleness_ms, bool) or not isinstance(max_staleness_ms, int):
            raise ValueError("max_staleness_ms must be an int")
        if max_staleness_ms < 0:
            raise ValueError("max_staleness_ms must not be negative")
        copied = {}  # type: Dict[str, CapDecision]
        for operation, decision in (overrides or {}).items():
            _check_operation(operation)
            if not isinstance(decision, CapDecision):
                raise ValueError("override for %r must be a CapDecision" % operation)
            copied[operation] = decision
        self._default = default
        self._overrides = copied
        self._max_staleness_ms = max_staleness_ms
        self._clock = clock
        self._partition_started_at = None  # type: Optional[int]

    @property
    def max_staleness_ms(self) -> int:
        return self._max_staleness_ms

    @property
    def partitioned(self) -> bool:
        return self._partition_started_at is not None

    def start_partition(self) -> None:
        # A second call keeps the first start time: the partition did not restart.
        if self._partition_started_at is None:
            self._partition_started_at = self._clock()

    def heal(self) -> None:
        self._partition_started_at = None

    def staleness_ms(self) -> int:
        if self._partition_started_at is None:
            return 0
        # A clock that steps backwards counts as no time passed, never as negative staleness.
        return max(0, self._clock() - self._partition_started_at)

    def mode_for(self, operation: str) -> str:
        _check_operation(operation)
        return self._overrides.get(operation, self._default).mode

    def read(self, operation: str) -> str:
        mode = self.mode_for(operation)
        if self._partition_started_at is None:
            return OK
        if mode == "CP":
            return REJECTED
        if self.staleness_ms() > self._max_staleness_ms:
            return TOO_STALE
        return STALE_OK


if __name__ == "__main__":
    now = [0]
    system = CapSystem(CapDecision("AP"), max_staleness_ms=1000, clock=lambda: now[0])
    system.start_partition()
    now[0] = 500
    print("after 500 ms:", system.read("read_feed"))
    now[0] = 1500
    print("after 1500 ms:", system.read("read_feed"))
