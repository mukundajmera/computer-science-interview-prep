"""Merge global and route filters into the single ordered route pipeline."""

from typing import List, Optional, Sequence, Tuple

from filter_chain_v2 import Filter
from ordered_filter_v2 import OrderedFilter


def merge(
    global_filters: Optional[Sequence[OrderedFilter]],
    route_filters: Optional[Sequence[OrderedFilter]],
) -> List[Filter]:
    """Return the merged, ordered list of plain filters a route executes.

    The sort is stable with two explicit tie-breakers, applied in this order:

    1. Lower ``order`` first.
    2. At the same order, a global filter runs before a route filter, so a
       cross-cutting filter such as logging or authentication can be placed
       ahead of route-specific work without picking a lower number than every
       route.
    3. At the same order and the same origin, registration order is kept, so two
       filters registered in a known sequence always run in that sequence.

    Time Complexity: O((G + R) log(G + R)) for G global and R route filters.
    Space Complexity: O(G + R).
    """
    entries: List[Tuple[int, int, int, OrderedFilter]] = []
    index = 0
    # Route entries go in first on purpose: the origin tie-breaker, not the
    # insertion order, is what puts a global filter ahead of a route filter at
    # the same order, so a mutant that drops it fails instead of passing on
    # list order.
    for ordered_filter in route_filters or ():
        entries.append((ordered_filter.order, 1, index, ordered_filter))
        index += 1
    for ordered_filter in global_filters or ():
        entries.append((ordered_filter.order, 0, index, ordered_filter))
        index += 1

    entries.sort(key=lambda entry: (entry[0], entry[1], entry[2]))
    return [entry[3].filter for entry in entries]
