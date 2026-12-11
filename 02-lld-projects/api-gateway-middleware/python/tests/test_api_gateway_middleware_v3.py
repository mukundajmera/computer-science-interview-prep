"""Tests for the api-gateway-middleware v3-optimized track (bounded response cache)."""

import importlib
import os
import sys
import unittest
from typing import Any, Dict, List

V3_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "v3-optimized"))
if V3_DIR not in sys.path:
    sys.path.insert(0, V3_DIR)

# The v3 modules carry the _v3 suffix, so they never collide with the v1 modules
# the v1 test loads from ../v1-basic or the v2 modules loaded by the v2 test.
api_gateway_v3 = importlib.import_module("api_gateway_v3")
caching_filter_v3 = importlib.import_module("caching_filter_v3")
context_v3 = importlib.import_module("context_v3")
filter_chain_v3 = importlib.import_module("filter_chain_v3")
ordered_filter_v3 = importlib.import_module("ordered_filter_v3")
response_cache_v3 = importlib.import_module("response_cache_v3")

ApiGateway = api_gateway_v3.ApiGateway
CachingFilter = caching_filter_v3.CachingFilter
RequestContext = context_v3.RequestContext
Filter = filter_chain_v3.Filter
OrderedFilter = ordered_filter_v3.OrderedFilter
ResponseCache = response_cache_v3.ResponseCache

TTL_MS = 5000


class FakeClock:
    """Mutable clock so tests advance time instead of sleeping."""

    def __init__(self, initial_ms: int = 1000) -> None:
        self.now_ms = initial_ms

    def __call__(self) -> int:
        return self.now_ms

    def advance(self, delta_ms: int) -> None:
        self.now_ms += delta_ms


class CountingFilter(Filter):
    """Counts how often the chain reaches it, so a cache hit is visible."""

    def __init__(self) -> None:
        self.calls = 0

    def do_filter(self, context: Any, chain: Any) -> None:
        self.calls += 1
        chain.do_filter(context)


class Fixture:
    """Gateway with the cache filter at order 90 and a counter behind it."""

    def __init__(self, max_entries: int, vary_headers: List[str] = None) -> None:
        self.clock = FakeClock()
        self.cache = ResponseCache(max_entries, TTL_MS, self.clock)
        self.downstream = CountingFilter()
        self.backend_calls = 0
        self.gateway = ApiGateway()
        caching_filter = CachingFilter(self.cache, vary_headers=vary_headers or [])
        self.gateway.add_route(
            "/api/orders",
            handler=self._backend,
            route_filters=[
                OrderedFilter("cache", 90, caching_filter),
                OrderedFilter("downstream", 95, self.downstream),
            ],
        )

    def _backend(self, context: Any) -> None:
        self.backend_calls += 1
        context.response.status_code = 200
        context.response.body = '{"call":%d}' % self.backend_calls

    def get(self, path: str, headers: Dict[str, str] = None):
        return self.gateway.handle(RequestContext(path, "GET", headers or {}))

    def request(self, method: str, path: str):
        return self.gateway.handle(RequestContext(path, method, {}))


class TestApiGatewayMiddlewareV3(unittest.TestCase):
    def test_loaded_modules_are_the_v3_sources(self) -> None:
        self.assertTrue(
            api_gateway_v3.__file__.endswith(os.path.join("v3-optimized", "api_gateway_v3.py"))
        )
        self.assertTrue(
            response_cache_v3.__file__.endswith(
                os.path.join("v3-optimized", "response_cache_v3.py")
            )
        )

    def test_repeat_request_is_served_from_the_cache_without_the_backend(self) -> None:
        fixture = Fixture(10)

        first = fixture.get("/api/orders/1")
        second = fixture.get("/api/orders/1")

        self.assertEqual(fixture.backend_calls, 1)
        self.assertEqual(first.get_header("X-Cache"), "MISS")
        self.assertEqual(second.get_header("X-Cache"), "HIT")
        self.assertEqual(first.body, second.body)
        self.assertEqual(fixture.cache.hits, 1)
        self.assertEqual(fixture.cache.misses, 1)

    def test_cache_hit_skips_the_filters_behind_it(self) -> None:
        fixture = Fixture(10)

        fixture.get("/api/orders/1")
        self.assertEqual(fixture.downstream.calls, 1)

        fixture.get("/api/orders/1")
        self.assertEqual(fixture.downstream.calls, 1, "a hit must not reach downstream filters")

    def test_entry_expires_after_the_ttl_on_the_injected_clock(self) -> None:
        fixture = Fixture(10)

        fixture.get("/api/orders/1")
        fixture.clock.advance(TTL_MS - 1)
        self.assertEqual(fixture.get("/api/orders/1").get_header("X-Cache"), "HIT")

        fixture.clock.advance(1)
        after_expiry = fixture.get("/api/orders/1")

        self.assertEqual(after_expiry.get_header("X-Cache"), "MISS")
        self.assertEqual(fixture.backend_calls, 2)
        self.assertEqual(fixture.cache.expirations, 1)
        self.assertEqual(fixture.cache.size, 1)

    def test_least_recently_used_entry_is_evicted_at_the_cap(self) -> None:
        fixture = Fixture(2)

        fixture.get("/api/orders/a")
        fixture.get("/api/orders/b")
        fixture.get("/api/orders/a")
        fixture.get("/api/orders/c")

        self.assertEqual(fixture.cache.size, 2)
        self.assertEqual(fixture.cache.evictions, 1)
        self.assertEqual(fixture.get("/api/orders/a").get_header("X-Cache"), "HIT")
        self.assertEqual(fixture.get("/api/orders/b").get_header("X-Cache"), "MISS")

    def test_vary_header_separates_entries(self) -> None:
        fixture = Fixture(10, vary_headers=["Accept-Language"])

        english = fixture.get("/api/orders/1", {"Accept-Language": "en"})
        french = fixture.get("/api/orders/1", {"Accept-Language": "fr"})

        self.assertEqual(english.get_header("X-Cache"), "MISS")
        self.assertEqual(french.get_header("X-Cache"), "MISS")
        self.assertEqual(fixture.backend_calls, 2)
        self.assertEqual(fixture.cache.size, 2)
        self.assertEqual(
            fixture.get("/api/orders/1", {"Accept-Language": "en"}).get_header("X-Cache"), "HIT"
        )

    def test_non_cacheable_method_is_never_stored(self) -> None:
        fixture = Fixture(10)

        fixture.request("POST", "/api/orders/1")
        fixture.request("POST", "/api/orders/1")

        self.assertEqual(fixture.backend_calls, 2)
        self.assertEqual(fixture.cache.size, 0)
        self.assertEqual(fixture.cache.hits, 0)
        self.assertEqual(fixture.cache.misses, 0)

    def test_non_ok_response_is_not_stored(self) -> None:
        fixture = Fixture(10)
        failing_calls = {"count": 0}

        def failing(context: Any) -> None:
            failing_calls["count"] += 1
            context.response.status_code = 503
            context.response.body = '{"error":"down"}'

        fixture.gateway.add_route(
            "/api/failing",
            handler=failing,
            route_filters=[OrderedFilter("cache", 90, CachingFilter(fixture.cache))],
        )

        fixture.get("/api/failing")
        fixture.get("/api/failing")

        self.assertEqual(failing_calls["count"], 2, "a 503 must not be cached")
        self.assertEqual(fixture.cache.size, 0)

    def test_expired_entry_is_dropped_on_read(self) -> None:
        fixture = Fixture(10)

        fixture.get("/api/orders/1")
        self.assertEqual(fixture.cache.size, 1)
        fixture.clock.advance(TTL_MS)

        fixture.get("/api/orders/1")
        self.assertEqual(fixture.cache.expirations, 1)
        self.assertEqual(fixture.cache.size, 1)

    def test_cache_rejects_non_positive_limits(self) -> None:
        with self.assertRaises(ValueError):
            ResponseCache(0, TTL_MS)
        with self.assertRaises(ValueError):
            ResponseCache(1, 0)
        with self.assertRaises(ValueError):
            CachingFilter(ResponseCache(1, TTL_MS), cacheable_methods=[])


if __name__ == "__main__":
    unittest.main()
