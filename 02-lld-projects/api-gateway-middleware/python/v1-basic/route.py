"""Route definition mapping a URL path prefix to route filters and a backend handler."""

from typing import List, Optional, Sequence

from filter_chain import Filter, HandlerLike


class Route:
    """Associates a path prefix with route-specific filters and a BackendHandler.

    Prefix matching enforces path-segment boundaries so ``/api/user`` does not
    match ``/api/users``, whereas ``/api/users/42`` matches ``/api/users``.

    Time Complexity: O(P) for prefix matching where P is prefix length.
    Space Complexity: O(F) where F is the number of route-specific filters.
    """

    def __init__(
        self,
        path_prefix: str,
        handler: HandlerLike,
        filters: Optional[Sequence[Filter]] = None,
    ) -> None:
        if not path_prefix or not path_prefix.strip():
            raise ValueError("path_prefix must not be empty")
        if handler is None:
            raise ValueError("handler must not be None")
        self.path_prefix: str = path_prefix
        self.handler: HandlerLike = handler
        self.filters: List[Filter] = list(filters) if filters else []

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
