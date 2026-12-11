"""API gateway whose filter pipeline is ordered by explicit integers."""

import threading
from typing import List, Optional, Sequence

from context_v2 import HttpContext, RequestContext, ResponseContext
from filter_chain_v2 import Filter, FilterChain, HandlerLike
from filter_pipeline_v2 import merge
from ordered_filter_v2 import OrderedFilter, ordered
from route_v2 import Route


def _escape_json(value: str) -> str:
    return value.replace("\\", "\\\\").replace('"', '\\"')


class ApiGateway:
    """Routes requests to a frozen, order-sorted middleware pipeline.

    Global filters are registered once with an order, and each route declares
    its own ordered filters. When a route is registered the gateway snapshots
    the global list, merges it with the route's filters, and stores the frozen
    pipeline on the ``Route``. Requests then execute that stored pipeline, so
    the chain a route runs never changes underneath it.

    Thread Safety: Registration is guarded by a lock and each request builds its
    own ``HttpContext`` and ``FilterChain``.

    Time Complexity: O(G log G) per registration for G global filters, and
        O(R * P + F) per request for R routes of max prefix length P and F
        filters in the matched pipeline.
    Space Complexity: O(R * F) to store one merged pipeline per route.
    """

    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._global_filters: List[OrderedFilter] = []
        self._routes: List[Route] = []

    def add_global_filter(
        self,
        middleware_filter: Filter,
        order: int = 0,
        name: Optional[str] = None,
    ) -> None:
        """Register a global filter at ``order`` (lower runs earlier)."""
        if middleware_filter is None:
            raise ValueError("Filter must not be None")
        registration = ordered(order, middleware_filter, name)
        with self._lock:
            self._global_filters.append(registration)

    def add_route(
        self,
        path_prefix: str,
        handler: Optional[HandlerLike] = None,
        route_filters: Optional[Sequence[OrderedFilter]] = None,
        route: Optional[Route] = None,
    ) -> Route:
        """Register a route and freeze its merged pipeline immediately.

        A caller that passes a ready-made ``route`` gets the same treatment as a
        path prefix: the gateway merges the current global filters with the
        filters that route declared and registers a route holding the merged
        pipeline. The pipeline object on the supplied route is replaced, because a
        route added with no global filters would silently skip authentication and
        rate limiting.
        """
        if route is not None:
            declared = list(route.declared_filters)
            with self._lock:
                merged = merge(self._global_filters, declared)
                merged_route = Route(route.path_prefix, route.handler, declared, merged)
                self._routes.append(merged_route)
            return merged_route
        if handler is None:
            raise ValueError("handler must not be None when registering a path prefix")
        declared = list(route_filters) if route_filters else []
        with self._lock:
            pipeline = merge(self._global_filters, declared)
            new_route = Route(path_prefix, handler, declared, pipeline)
            self._routes.append(new_route)
        return new_route

    @property
    def global_filters(self) -> List[OrderedFilter]:
        with self._lock:
            return list(self._global_filters)

    @property
    def routes(self) -> List[Route]:
        with self._lock:
            return list(self._routes)

    def handle(self, request: RequestContext) -> ResponseContext:
        """Route and execute ``request`` through the matched route's pipeline."""
        if request is None:
            raise ValueError("RequestContext must not be None")

        context = HttpContext(request)
        matched = self._match_route(request.path)
        if matched is None:
            response = context.response
            response.status_code = 404
            response.set_header("Content-Type", "application/json")
            response.body = '{{"error":"Not Found","status":404,"path":"{0}"}}'.format(
                _escape_json(request.path)
            )
            return response

        chain = FilterChain(matched.pipeline, matched.handler)
        try:
            chain.do_filter(context)
        except Exception as exc:  # noqa: BLE001 - normalized into a 500 response
            response = context.response
            response.status_code = 500
            response.set_header("Content-Type", "application/json")
            message = str(exc) if str(exc) else type(exc).__name__
            response.body = '{{"error":"Internal Server Error","status":500,"message":"{0}"}}'.format(
                _escape_json(message)
            )
        return context.response

    def _match_route(self, path: str) -> Optional[Route]:
        best: Optional[Route] = None
        with self._lock:
            routes = list(self._routes)
        for route in routes:
            if route.matches(path):
                if best is None or len(route.path_prefix) > len(best.path_prefix):
                    best = route
        return best
