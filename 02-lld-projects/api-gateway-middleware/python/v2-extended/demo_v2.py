"""Runnable demo of the v2 ordered pipeline."""

import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from api_gateway_v2 import ApiGateway  # noqa: E402
from authentication_filter_v2 import AuthenticationFilter  # noqa: E402
from context_v2 import RequestContext  # noqa: E402
from filter_chain_v2 import Filter  # noqa: E402
from logging_filter_v2 import LoggingFilter  # noqa: E402
from ordered_filter_v2 import OrderedFilter  # noqa: E402
from rate_limiting_filter_v2 import RateLimitingFilter  # noqa: E402


class FakeClock:
    def __init__(self, now_ms):
        self.now_ms = now_ms

    def __call__(self):
        return self.now_ms

    def advance(self, delta_ms):
        self.now_ms += delta_ms


class Tracer(Filter):
    def __init__(self, label, trace):
        self.label = label
        self.trace = trace

    def do_filter(self, context, chain):
        self.trace.append(self.label)
        chain.do_filter(context)


def main():
    trace = []
    clock = FakeClock(1000)
    auth = AuthenticationFilter(["Bearer secret-token"])
    logging_filter = LoggingFilter(clock=clock)
    rate_limit = RateLimitingFilter(max_requests=3, window_ms=1000, clock=clock)

    gateway = ApiGateway()
    gateway.add_global_filter(auth, 10, "auth")
    gateway.add_global_filter(logging_filter, 20, "logging")
    gateway.add_global_filter(rate_limit, 30, "rate-limit")
    gateway.add_global_filter(Tracer("global-trace(40)", trace), 40, "global-trace")

    orders = gateway.add_route(
        "/api/orders",
        lambda ctx: _ok(ctx),
        [
            OrderedFilter("route-first", 15, Tracer("route-first(15)", trace)),
            OrderedFilter("route-tie", 40, Tracer("route-tie(40)", trace)),
        ],
    )

    print("1. /api/orders merged pipeline size:", len(orders.pipeline))

    headers = {"Authorization": "Bearer secret-token", "X-Client-Id": "demo-client"}
    ok = gateway.handle(RequestContext("/api/orders/42", "GET", headers))
    print("2. Authorized request:", ok.status_code, ok.body)
    print("   execution trace:", trace)

    del trace[:]
    denied = gateway.handle(RequestContext("/api/orders/42", "GET", {}))
    print("3. Missing token:", denied.status_code, denied.body, "trace:", trace)

    gateway.add_global_filter(Tracer("late-trace(5)", trace), 5, "late-trace")
    after = gateway.handle(RequestContext("/api/orders/43", "GET", headers))
    print(
        "4. After a global filter is added at order 5, /api/orders still runs",
        len(orders.pipeline),
        "filters (snapshot), status",
        after.status_code,
    )

    late = gateway.add_route("/api/late", lambda ctx: _ok(ctx))
    print("5. A route registered after that change runs", len(late.pipeline), "filters")

    missing = gateway.handle(RequestContext("/api/unknown", "GET", headers))
    print("6. Unmatched route:", missing.status_code, missing.body)
    print("7. Log entries recorded:", len(logging_filter.get_entries()))


def _ok(ctx):
    ctx.response.status_code = 200
    ctx.response.body = '{"service":"orders"}'


if __name__ == "__main__":
    main()
