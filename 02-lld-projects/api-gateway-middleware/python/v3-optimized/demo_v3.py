"""Runnable demo of the v3 response-cache pipeline."""

import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from api_gateway_v3 import ApiGateway  # noqa: E402
from authentication_filter_v3 import AuthenticationFilter  # noqa: E402
from caching_filter_v3 import CachingFilter  # noqa: E402
from context_v3 import RequestContext  # noqa: E402
from logging_filter_v3 import LoggingFilter  # noqa: E402
from ordered_filter_v3 import OrderedFilter  # noqa: E402
from response_cache_v3 import ResponseCache  # noqa: E402


class FakeClock:
    def __init__(self, now_ms):
        self.now_ms = now_ms

    def __call__(self):
        return self.now_ms

    def advance(self, delta_ms):
        self.now_ms += delta_ms


def main():
    clock = FakeClock(1000)
    cache = ResponseCache(2, 5000, clock)
    caching_filter = CachingFilter(cache, vary_headers=["Accept-Language"], hit_header="X-Cache")

    gateway = ApiGateway()
    gateway.add_global_filter(AuthenticationFilter({"demo-token"}), 10, "auth")
    gateway.add_global_filter(LoggingFilter(), 50, "log")

    backend_calls = {"count": 0}

    def orders(context):
        backend_calls["count"] += 1
        context.response.status_code = 200
        context.response.set_header("Content-Type", "application/json")
        context.response.body = '{"order":42,"backendCalls":%d}' % backend_calls["count"]

    gateway.add_route(
        "/api/orders",
        handler=orders,
        route_filters=[OrderedFilter("cache", 90, caching_filter)],
    )

    def call(method, path, language):
        headers = {"Authorization": "demo-token", "Accept-Language": language}
        response = gateway.handle(RequestContext(path, method, headers))
        return "{0} cache={1} body={2}".format(
            response.status_code, response.get_header("X-Cache"), response.body
        )

    print("1. first GET /api/orders/42: " + call("GET", "/api/orders/42", "en"))
    print("2. repeat GET:            " + call("GET", "/api/orders/42", "en"))
    print("   backend calls so far:  %d" % backend_calls["count"])
    print("3. same path, fr header:  " + call("GET", "/api/orders/42", "fr"))
    print("   backend calls so far:  %d" % backend_calls["count"])

    clock.advance(5000)
    print("4. after the TTL passes:  " + call("GET", "/api/orders/42", "en"))
    print("   backend calls so far:  %d" % backend_calls["count"])

    call("GET", "/api/orders/43", "en")
    call("GET", "/api/orders/42", "en")
    call("GET", "/api/orders/44", "en")
    print("5. cap is 2, three keys were used, cache size: %d" % cache.size)
    print(
        "6. hits=%d misses=%d evictions=%d expirations=%d hitRate=%.2f"
        % (cache.hits, cache.misses, cache.evictions, cache.expirations, cache.hit_rate)
    )


if __name__ == "__main__":
    main()
