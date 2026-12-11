"""A filter paired with the integer order that decides when it runs."""

from typing import Optional

from filter_chain_v3 import Filter


class OrderedFilter:
    """A ``Filter`` plus the order that places it in a merged route pipeline.

    Order is an explicit registration decision, not an insertion accident: the
    gateway sorts every global and route filter together by ``order`` when a
    route is registered. Lower numbers run earlier (closer to the client);
    higher numbers run later (closer to the backend).

    Thread Safety: Immutable after construction; safe to share across threads.
    Time Complexity: O(1) for every accessor.
    Space Complexity: O(1).
    """

    def __init__(self, name: str, order: int, middleware_filter: Filter) -> None:
        if not name or not name.strip():
            raise ValueError("Filter name must not be empty")
        if middleware_filter is None:
            raise ValueError("Filter must not be None")
        self.name: str = name.strip()
        self.order: int = int(order)
        self.filter: Filter = middleware_filter

    def __repr__(self) -> str:
        return "{0}({1})".format(self.name, self.order)


def ordered(order: int, middleware_filter: Filter, name: Optional[str] = None) -> OrderedFilter:
    """Convenience constructor: ``ordered(10, my_filter)``."""
    return OrderedFilter(name if name is not None else "filter@{0}".format(order), order, middleware_filter)
