"""Route holding a frozen, order-sorted filter pipeline."""

from typing import List, Optional, Sequence

from filter_chain_v2 import Filter, HandlerLike
from ordered_filter_v2 import OrderedFilter


class Route:
    """Associates a path prefix with a merged pipeline and a backend handler.

    Unlike v1, the route does not keep a filter list that the gateway
    concatenates at request time. The gateway merges the global filters and the
    route's own filters once, when the route is registered, and the route stores
    that frozen pipeline. Later global registrations therefore do not change an
    existing route's behaviour.

    Prefix matching enforces path-segment boundaries so ``/api/user`` does not
    match ``/api/users``, whereas ``/api/users/42`` matches ``/api/users``.

    Time Complexity: O(P) for prefix matching where P is prefix length.
    Space Complexity: O(F) for the merged pipeline of F filters.
    """

    def __init__(
        self,
        path_prefix: str,
        handler: HandlerLike,
        declared_filters: Optional[Sequence[OrderedFilter]] = None,
        pipeline: Optional[Sequence[Filter]] = None,
    ) -> None:
        if not path_prefix or not path_prefix.strip():
            raise ValueError("path_prefix must not be empty")
        if handler is None:
            raise ValueError("handler must not be None")
        self.path_prefix: str = path_prefix.strip()
        self.handler: HandlerLike = handler
        self._declared: List[OrderedFilter] = list(declared_filters) if declared_filters else []
        self._pipeline: List[Filter] = list(pipeline) if pipeline else []

    @property
    def pipeline(self) -> List[Filter]:
        """Return a copy of the merged pipeline this route executes."""
        return list(self._pipeline)

    @property
    def declared_filters(self) -> List[OrderedFilter]:
        """Return a copy of the filters this route declared, in registration order."""
        return list(self._declared)

    def matches(self, path: str) -> bool:
        """Return True if ``path`` matches this route's prefix on a segment boundary."""
        if path is None:
            return False
        if path == self.path_prefix:
            return True
        if self.path_prefix == "/":
            return path.startswith("/")
        if not path.startswith(self.path_prefix):
            return False
        return self.path_prefix.endswith("/") or path[len(self.path_prefix)] == "/"
