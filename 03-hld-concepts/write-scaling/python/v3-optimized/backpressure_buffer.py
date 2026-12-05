"""Bounded write buffer with a slow-down signal before it fills.

offer() returns "accepted", "slow_down" or "rejected". Once the size reaches `high_mark` the buffer enters
slow mode: new writes are still accepted but the producer is told to slow down, and a full buffer rejects.
Slow mode ends only when take_batch() drains the size to `low_mark` or less, so the signal does not flip on
and off around one size. Single-threaded, so tests are deterministic.
"""

from collections import deque
from typing import Deque, List, TypeVar, Generic

T = TypeVar("T")


class BackpressureBuffer(Generic[T]):
    def __init__(self, capacity: int, high_mark: int, low_mark: int):
        if not 0 <= low_mark < high_mark <= capacity:
            raise ValueError("marks must satisfy 0 <= low_mark < high_mark <= capacity")
        self.capacity = capacity
        self.high_mark = high_mark
        self.low_mark = low_mark
        self._items: Deque[T] = deque()
        self._slow = False
        self.rejected = 0

    def offer(self, item: T) -> str:
        if len(self._items) >= self.capacity:
            self.rejected += 1
            return "rejected"
        self._items.append(item)
        if len(self._items) >= self.high_mark:
            self._slow = True
        return "slow_down" if self._slow else "accepted"

    def take_batch(self, max_items: int) -> List[T]:
        if max_items <= 0:
            raise ValueError("max_items must be positive")
        batch = []
        while self._items and len(batch) < max_items:
            batch.append(self._items.popleft())
        if len(self._items) <= self.low_mark:
            self._slow = False
        return batch

    def is_slow(self) -> bool:
        return self._slow

    def size(self) -> int:
        return len(self._items)


if __name__ == "__main__":
    buf = BackpressureBuffer(capacity=4, high_mark=3, low_mark=1)
    print([buf.offer(i) for i in range(6)])
    print(buf.take_batch(3), buf.is_slow())
