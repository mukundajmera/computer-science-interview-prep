"""Runnable demo for THEORY.md's write-conflict strategies.

Side by side, with logical timestamps only:
- Last-Writer-Wins registers: highest timestamp survives, which silently
  drops data when clocks skew or two regions write concurrently.
- CRDT counters (G-Counter and PN-Counter): per-region counts merged by
  per-region max, so replicas converge regardless of message order or
  duplicate deliveries.
"""

from typing import Dict, Tuple


class LWWRegister:
    """Last-Writer-Wins: the write with the highest timestamp wins."""

    def __init__(self, region: str):
        self.region = region
        self.value = None
        self.timestamp = -1

    def write(self, value: str, timestamp: int) -> None:
        if timestamp > self.timestamp:
            self.value = value
            self.timestamp = timestamp

    def replicate_to(self, other: "LWWRegister") -> None:
        other.write(self.value, self.timestamp)


class GCounter:
    """Grow-only counter CRDT: merge is per-region max - commutative,
    associative and idempotent, so every replica converges."""

    def __init__(self, region: str):
        self.region = region
        self.counts: Dict[str, int] = {region: 0}

    def increment(self, amount: int = 1) -> None:
        self.counts[self.region] = self.counts.get(self.region, 0) + amount

    def merge(self, other: "GCounter") -> None:
        for region, count in other.counts.items():
            self.counts[region] = max(self.counts.get(region, 0), count)

    @property
    def value(self) -> int:
        return sum(self.counts.values())


class PNCounter:
    """Positive-negative counter CRDT: a G-Counter for increments minus
    a G-Counter for decrements."""

    def __init__(self, region: str):
        self.region = region
        self._increments = GCounter(region)
        self._decrements = GCounter(region)

    def increment(self, amount: int = 1) -> None:
        self._increments.increment(amount)

    def decrement(self, amount: int = 1) -> None:
        self._decrements.increment(amount)

    def merge(self, other: "PNCounter") -> None:
        self._increments.merge(other._increments)
        self._decrements.merge(other._decrements)

    @property
    def value(self) -> int:
        return self._increments.value - self._decrements.value


def main() -> None:
    # LWW with skewed clocks: region A runs 50 ms ahead (THEORY.md range).
    region_a = LWWRegister("A")
    region_b = LWWRegister("B")
    region_b.write("newer-write", timestamp=100)    # written later, true time
    region_a.write("stale-write", timestamp=140)    # written earlier, skewed clock
    region_a.replicate_to(region_b)
    print("LWW after skewed-clock conflict:", region_b.value)

    # CRDT: both regions count independently, then merge in any order.
    counter_a = GCounter("A")
    counter_b = GCounter("B")
    counter_a.increment(3)
    counter_b.increment(4)
    counter_a.merge(counter_b)
    counter_b.merge(counter_a)
    counter_a.merge(counter_b)  # duplicate delivery is harmless
    print("G-Counter converged:", counter_a.value, counter_b.value)

    pn = PNCounter("A")
    pn.increment(5)
    pn.decrement(2)
    print("PN-Counter value:", pn.value)


if __name__ == "__main__":
    main()
