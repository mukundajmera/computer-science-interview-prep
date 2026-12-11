"""Response-cache filter: serves stored responses and short-circuits the backend."""

from typing import FrozenSet, Iterable, List, Optional, Sequence

from cache_key_v3 import CacheKey
from filter_chain_v3 import Filter
from response_cache_v3 import ResponseCache


class CachingFilter(Filter):
    """Caches the response of cacheable requests and replays it on a hit.

    Placement matters. Registered late in the route pipeline, next to the
    backend, it saves backend work and leaves authentication, rate limiting and
    the circuit breaker running on every request. Registered first, it would
    serve a cached body to an unauthenticated caller. The pipeline cannot tell
    which you meant, so pick the order deliberately.

    What is cached: only the configured methods (GET by default) and only a 200
    response. The key is method, path and the configured Vary-style headers, so
    a response negotiated on a header is not reused for a client that asked for
    something else. On a hit the filter writes the snapshot into the live
    response and returns without calling ``chain.do_filter``, which is what
    short-circuits the rest of the chain and the backend.

    Time Complexity: O(V) to build the key for V vary headers plus the cache's
    O(1) average lookup.
    Space Complexity: O(V) per request plus the cache's own bound.
    """

    def __init__(
        self,
        cache: ResponseCache,
        vary_headers: Optional[Sequence[str]] = None,
        cacheable_methods: Optional[Iterable[str]] = None,
        hit_header: Optional[str] = "X-Cache",
    ) -> None:
        if cache is None:
            raise ValueError("cache must not be None")
        methods = set()
        for method in cacheable_methods if cacheable_methods is not None else ("GET",):
            if method is not None and method.strip():
                methods.add(method.strip().upper())
        if not methods:
            raise ValueError("cacheable_methods must not be empty")
        self._cache = cache
        self._vary_headers = list(vary_headers or [])
        self._cacheable_methods = frozenset(methods)  # type: FrozenSet[str]
        self._hit_header = hit_header

    def do_filter(self, context, chain) -> None:
        request = context.request
        if request.method not in self._cacheable_methods:
            chain.do_filter(context)
            return

        key = CacheKey.of(request.method, request.path, self._vary_headers, request.headers)
        cached = self._cache.get(key)
        if cached is not None:
            cached.copy_into(context.response)
            self._mark(context, True)
            return

        chain.do_filter(context)
        if context.response.status_code == 200:
            self._cache.put(key, context.response)
        self._mark(context, False)

    def _mark(self, context, hit: bool) -> None:
        context.set_attribute("cache.hit", hit)
        if self._hit_header:
            context.response.set_header(self._hit_header, "HIT" if hit else "MISS")

    @property
    def cache(self) -> ResponseCache:
        return self._cache

    @property
    def vary_headers(self) -> List[str]:
        return list(self._vary_headers)
