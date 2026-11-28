import threading


class HybridLogicalClock:
    """v2 HLC: same algorithm as v1, plus a bounded forward jump.

    PITFALLS names physical clock drift as the silent-corruption risk of
    LWW. v2 adds ``max_drift_ms``: update() never lets a remote clock
    pull local physical time more than that far ahead of the local
    physical clock. Scope: the clamp bounds only the local HLC's forward
    jump. A far-future remote timestamp can still win last-writer-wins
    on this or any replica; the clamp stops a skewed peer from dragging
    the LOCAL clock into the far future, it does not by itself prevent
    the LWW corruption the pitfall describes.
    """

    def __init__(self, physical_time: int, logical_counter: int,
                 max_drift_ms: int = 60_000):
        self.physical_time = physical_time
        self.logical_counter = logical_counter
        self.max_drift_ms = max_drift_ms
        self.drift_clamped_count = 0
        self._lock = threading.Lock()

    def tick(self, current_physical_time: int):
        with self._lock:
            if current_physical_time > self.physical_time:
                self.physical_time = current_physical_time
                self.logical_counter = 0
            else:
                self.logical_counter += 1

    def update(self, other: 'HybridLogicalClock', current_physical_time: int):
        with self._lock:
            # Clamp a remote clock that is implausibly far ahead of the
            # local physical clock instead of adopting it wholesale.
            ceiling = current_physical_time + self.max_drift_ms
            other_physical = other.physical_time
            if other_physical > ceiling:
                other_physical = ceiling
                self.drift_clamped_count += 1

            if current_physical_time > self.physical_time and current_physical_time > other_physical:
                self.physical_time = current_physical_time
                self.logical_counter = 0
            elif self.physical_time == other_physical:
                self.logical_counter = max(self.logical_counter, other.logical_counter) + 1
            elif self.physical_time > other_physical:
                self.logical_counter += 1
            else:
                self.physical_time = other_physical
                self.logical_counter = other.logical_counter + 1

    def clone_clock(self):
        with self._lock:
            return HybridLogicalClock(self.physical_time, self.logical_counter,
                                      self.max_drift_ms)

    def __lt__(self, other):
        if self.physical_time == other.physical_time:
            return self.logical_counter < other.logical_counter
        return self.physical_time < other.physical_time

    def __eq__(self, other):
        return self.physical_time == other.physical_time and self.logical_counter == other.logical_counter

    def __gt__(self, other):
        return not (self < other or self == other)

    def __le__(self, other):
        return self < other or self == other

    def __ge__(self, other):
        return self > other or self == other
