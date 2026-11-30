"""Central API Gateway dispatcher assembling per-request FilterChains."""

import threading
from typing import List, Optional, Sequence, Union

from context import HttpContext, RequestContext, ResponseContext
from filter_chain import Filter, FilterChain, HandlerLike
from route import Route


def _escape_json(value: str) -> str:
    return value.replace("\\", "\\\\").replace('"', '\\"')


class ApiGateway:
    """Routes incoming requests by longest path prefix and executes middleware.

    Constructs a fresh ``HttpContext`` and ``FilterChain`` for every request so
    concurrent requests never share chain cursor state. Uncaught exceptions in
    any filter or backend handler are converted into a structured HTTP 500
    JSON response.

    Thread Safety: Protects route and global filter registration with a lock
    and snapshots lists on each request.

    Time Complexity: O(R * P + F) per request for R routes of max prefix
        length P and F total filters.
    Space Complexity: O(R + F) for gateway configuration plus O(F) per request.
    """

    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._global_filters: List[Filter] = []
        self._routes: List[Route] = []

    def add_filter(self, middleware_filter: Filter) -> None:
        if middleware_filter is None:
            raise ValueError("Filter must not be None")
        with self._lock:
            self._global_filters.append(middleware_filter)

    def add_route(
        self,
        path_prefix_or_route: Union[str, Route],
        handler: Optional[HandlerLike] = None,
        route_filters: Optional[Sequence[Filter]] = None,
    ) -> None:
        if isinstance(path_prefix_or_route, Route):
            route = path_prefix_or_route
        else:
            if handler is None:
                raise ValueError("handler must not be None when registering a path prefix")
            route = Route(path_prefix_or_route, handler, route_filters)
        with self._lock:
            self._routes.append(route)

    def handle(self, request: RequestContext) -> ResponseContext:
        """Route and execute ``request`` through the middleware pipeline."""
        if request is None:
            raise ValueError("RequestContext must not be None")

        context = HttpContext(request)
        with self._lock:
            routes_snapshot = list(self._routes)
            global_filters_snapshot = list(self._global_filters)

        matched_route = self._match_route(routes_snapshot, request.path)
        if matched_route is None:
            context.response.status_code = 404
            context.response.set_header("Content-Type", "application/json")
            context.response.body = (
                '{{"error":"Not Found","status":404,"path":"{}"}}'.format(
                    _escape_json(request.path)
                )
            )
            return context.response

        pipeline = global_filters_snapshot + matched_route.filters
        chain = FilterChain(pipeline, matched_route.handler)
        try:
            chain.do_filter(context)
        except Exception as exc:
            context.response.status_code = 500
            context.response.set_header("Content-Type", "application/json")
            message = str(exc) if str(exc) else type(exc).__name__
            context.response.body = (
                '{{"error":"Internal Server Error","status":500,"message":"{}"}}'.format(
                    _escape_json(message)
                )
            )
        return context.response

    @staticmethod
    def _match_route(routes: Sequence[Route], path: str) -> Optional[Route]:
        best_match: Optional[Route] = None
        for route in routes:
            if route.matches(path):
                if best_match is None or len(route.path_prefix) > len(best_match.path_prefix):
                    best_match = route
        return best_match
