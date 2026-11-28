"""v3-optimized Snowflake ID generator.

Everything v2 does (configurable backwards-clock policy, dynamic worker-ID
leasing, timestamp-overflow guard) is preserved. The v3 changes are the
production concerns the docs still name:

1. Clock-drift observability (PITFALLS.md #1): every backwards jump is
   counted and measured - drift_stats() reports tolerated waits, thrown
   rejections, the largest jump seen and the total drift absorbed - so an
   operator can alarm on a sick clock BEFORE a jump exceeds the WAIT
   tolerance and starts failing requests.

2. String serialization at the API boundary (PITFALLS.md #4,
   FOLLOW-UPS.md #2): see id_api.py - 64-bit IDs leave the service as
   strings, never raw JSON numbers, so JavaScript clients lose no
   precision above 2^53-1.

3. Lease TTL + fencing for worker IDs (FOLLOW-UPS.md #3): see
   worker_id_lease_pool.py - leases expire without a heartbeat, expired
   IDs are reclaimed for replacement nodes, and a fencing token rejects
   any stale holder that tries to act after losing its lease.
"""
import threading

from clock import Clock
from exceptions import ClockMovedBackwardsException, TimestampOverflowException


class BackwardsClockPolicy:
    THROW = "throw"
    WAIT = "wait"


class SnowflakeGenerator:
    WORKER_ID_BITS = 10
    SEQUENCE_BITS = 12

    MAX_WORKER_ID = -1 ^ (-1 << WORKER_ID_BITS)
    SEQUENCE_MASK = -1 ^ (-1 << SEQUENCE_BITS)
    MAX_TIMESTAMP_DELTA = (1 << 41) - 1  # 41 bits for the timestamp field

    WORKER_ID_SHIFT = SEQUENCE_BITS
    TIMESTAMP_LEFT_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS

    def __init__(self, worker_id: int, epoch: int, clock: Clock,
                 backwards_policy: str = BackwardsClockPolicy.THROW,
                 max_wait_millis: int = 10):
        if worker_id > self.MAX_WORKER_ID or worker_id < 0:
            raise ValueError(f"worker Id can't be greater than {self.MAX_WORKER_ID} or less than 0")
        if backwards_policy not in (BackwardsClockPolicy.THROW, BackwardsClockPolicy.WAIT):
            raise ValueError(f"unknown backwards clock policy: {backwards_policy}")
        if max_wait_millis < 0:
            raise ValueError("max_wait_millis can't be less than 0")

        self.worker_id = worker_id
        self.epoch = epoch
        self.clock = clock
        self.backwards_policy = backwards_policy
        self.max_wait_millis = max_wait_millis

        self.sequence = 0
        self.last_timestamp = -1
        self.lock = threading.Lock()
        # v3 item 1: clock-drift observability.
        self._drift = {
            "backwards_jumps": 0,
            "tolerated_waits": 0,
            "thrown_rejections": 0,
            "max_backwards_ms": 0,
            "total_backwards_ms": 0,
        }

    def next_id(self) -> int:
        with self.lock:
            timestamp = self.clock.current_time_millis()

            if timestamp < self.last_timestamp:
                backwards_ms = self.last_timestamp - timestamp
                self._drift["backwards_jumps"] += 1
                self._drift["max_backwards_ms"] = max(
                    self._drift["max_backwards_ms"], backwards_ms)
                self._drift["total_backwards_ms"] += backwards_ms
                # Improvement #1: tolerate small NTP corrections under WAIT.
                # A jump is counted as tolerated only after the catch-up
                # actually succeeds; a beyond-tolerance jump that raises is
                # a thrown rejection (the case operators alarm on).
                if self.backwards_policy == BackwardsClockPolicy.WAIT:
                    try:
                        timestamp = self._wait_for_catchup(self.last_timestamp)
                    except ClockMovedBackwardsException:
                        self._drift["thrown_rejections"] += 1
                        raise
                    self._drift["tolerated_waits"] += 1
                else:
                    self._drift["thrown_rejections"] += 1
                    raise ClockMovedBackwardsException(
                        f"Clock moved backwards. Refusing to generate id for {self.last_timestamp - timestamp} milliseconds"
                    )

            if self.last_timestamp == timestamp:
                self.sequence = (self.sequence + 1) & self.SEQUENCE_MASK
                if self.sequence == 0:
                    timestamp = self._wait_next_millis(self.last_timestamp)
            else:
                self.sequence = 0

            # Improvement #3: fail loudly at the 69-year boundary instead of
            # emitting negative or colliding IDs.
            delta = timestamp - self.epoch
            if delta < 0 or delta > self.MAX_TIMESTAMP_DELTA:
                raise TimestampOverflowException(
                    f"Timestamp delta {delta}ms does not fit the 41-bit field; migrate the epoch or ID format"
                )

            self.last_timestamp = timestamp

            return (delta << self.TIMESTAMP_LEFT_SHIFT) | \
                   (self.worker_id << self.WORKER_ID_SHIFT) | \
                   self.sequence

    def _wait_for_catchup(self, last_timestamp: int) -> int:
        timestamp = self.clock.current_time_millis()
        if last_timestamp - timestamp > self.max_wait_millis:
            raise ClockMovedBackwardsException(
                f"Clock moved backwards by {last_timestamp - timestamp}ms, beyond the tolerated {self.max_wait_millis}ms"
            )
        while timestamp < last_timestamp:
            timestamp = self.clock.current_time_millis()
        return timestamp

    def _wait_next_millis(self, last_timestamp: int) -> int:
        timestamp = self.clock.current_time_millis()
        while timestamp <= last_timestamp:
            timestamp = self.clock.current_time_millis()
        return timestamp

    def drift_stats(self) -> dict:
        """v3 item 1: a snapshot of the backwards-clock jumps this worker
        has seen (counts, largest jump, total drift absorbed). Operators
        alarm on these before a jump exceeds the WAIT tolerance."""
        with self.lock:
            return dict(self._drift)
