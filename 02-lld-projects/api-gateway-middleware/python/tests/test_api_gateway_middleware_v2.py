"""Tests for the api-gateway-middleware v2-extended track (ordered pipelines)."""

import importlib
import os
import sys
import unittest
from typing import Any, Dict, List

V2_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "v2-extended"))
if V2_DIR not in sys.path:
    sys.path.insert(0, V2_DIR)

# The v2 modules carry the _v2 suffix, so they never collide with the v1 modules
# that the v1 test loads from ../v1-basic in the same interpreter.
api_gateway_v2 = importlib.import_module("api_gateway_v2")
context_v2 = importlib.import_module("context_v2")
filter_chain_v2 = importlib.import_module("filter_chain_v2")
ordered_filter_v2 = importlib.import_module("ordered_filter_v2")

ApiGateway = api_gateway_v2.ApiGateway
RequestContext = context_v2.RequestContext
Filter = filter_chain_v2.Filter
OrderedFilter = ordered_filter_v2.OrderedFilter


class FakeClock:
    def __init__(self, initial_ms: int) -> None:
        self.now_ms = initial_ms

    def __call__(self) -> int:
        return self.now_ms

    def advance(self, delta_ms: int) -> None:
        self.now_ms += delta_ms


class Tracer(Filter):
    def __init__(self, label: str, trace: List[str]) -> None:
        self.label = label
        self.trace = trace

    def do_filter(self, context: Any, chain: Any) -> None:
        self.trace.append(self.label)
        chain.do_filter(context)


class TestApiGatewayMiddlewareV2(unittest.TestCase):
    def test_loaded_modules_are_the_v2_sources(self) -> None:
        self.assertTrue(api_gateway_v2.__file__.endswith(os.path.join("v2-extended", "api_gateway_v2.py")))
        self.assertTrue(ordered_filter_v2.__file__.endswith(os.path.join("v2-extended", "ordered_filter_v2.py")))

    def test_lower_order_runs_first(self) -> None:
        trace: List[str] = []
        gateway = ApiGateway()
        gateway.add_global_filter(Tracer("late", trace), 30, "late")
        gateway.add_global_filter(Tracer("early", trace), 10, "early")
        gateway.add_global_filter(Tracer("middle", trace), 20, "middle")
        gateway.add_route("/api/orders", lambda ctx: self._ok(ctx))

        response = gateway.handle(RequestContext("/api/orders/1"))

        self.assertEqual(200, response.status_code)
        self.assertEqual(["early", "middle", "late"], trace)

    def test_global_filter_runs_before_route_filter_at_the_same_order(self) -> None:
        trace: List[str] = []
        gateway = ApiGateway()
        gateway.add_global_filter(Tracer("global", trace), 50, "global-tie")
        gateway.add_route(
            "/api/orders",
            lambda ctx: self._ok(ctx),
            [OrderedFilter("route-tie", 50, Tracer("route", trace))],
        )

        gateway.handle(RequestContext("/api/orders/1"))

        self.assertEqual(["global", "route"], trace)

    def test_registration_order_is_kept_inside_one_list_at_the_same_order(self) -> None:
        trace: List[str] = []
        gateway = ApiGateway()
        gateway.add_global_filter(Tracer("first", trace), 10, "first")
        gateway.add_global_filter(Tracer("second", trace), 10, "second")
        gateway.add_global_filter(Tracer("third", trace), 10, "third")
        gateway.add_route("/api/orders", lambda ctx: self._ok(ctx))

        gateway.handle(RequestContext("/api/orders/1"))

        self.assertEqual(["first", "second", "third"], trace)

    def test_pipeline_is_snapshotted_when_the_route_is_registered(self) -> None:
        trace: List[str] = []
        gateway = ApiGateway()
        gateway.add_global_filter(Tracer("before", trace), 10, "before")
        route = gateway.add_route("/api/orders", lambda ctx: self._ok(ctx))
        size_at_registration = len(route.pipeline)

        gateway.add_global_filter(Tracer("after", trace), 5, "after")
        gateway.handle(RequestContext("/api/orders/1"))

        self.assertEqual(1, size_at_registration)
        self.assertEqual(1, len(route.pipeline))
        self.assertEqual(["before"], trace)

    def test_route_filters_stay_on_their_own_route(self) -> None:
        trace: List[str] = []
        gateway = ApiGateway()
        gateway.add_global_filter(Tracer("global", trace), 10, "global")
        gateway.add_route(
            "/api/orders",
            lambda ctx: self._ok(ctx),
            [OrderedFilter("orders-only", 20, Tracer("orders-only", trace))],
        )
        gateway.add_route("/api/payments", lambda ctx: self._ok(ctx))

        orders = gateway.handle(RequestContext("/api/orders/1"))
        payments = gateway.handle(RequestContext("/api/payments/1"))

        self.assertEqual(200, orders.status_code)
        self.assertEqual(200, payments.status_code)
        self.assertEqual(["global", "orders-only", "global"], trace)

    def test_short_circuit_stops_the_ordered_pipeline(self) -> None:
        from authentication_filter_v2 import AuthenticationFilter
        from logging_filter_v2 import LoggingFilter

        backend_calls = [0]
        clock = FakeClock(1000)
        gateway = ApiGateway()
        gateway.add_global_filter(AuthenticationFilter(["Bearer valid"]), 10, "auth")
        gateway.add_global_filter(LoggingFilter(clock=clock), 20, "logging")

        def backend(ctx: Any) -> None:
            backend_calls[0] += 1
            self._ok(ctx)

        gateway.add_route("/api/orders", backend)

        denied = gateway.handle(RequestContext("/api/orders/1"))
        allowed = gateway.handle(RequestContext("/api/orders/1", "GET", {"Authorization": "Bearer valid"}))

        self.assertEqual(401, denied.status_code)
        self.assertEqual(200, allowed.status_code)
        self.assertEqual(1, backend_calls[0])

    def test_rejects_null_filter_and_missing_handler(self) -> None:
        gateway = ApiGateway()

        with self.assertRaises(ValueError):
            gateway.add_global_filter(None, 10, "bad")
        with self.assertRaises(ValueError):
            OrderedFilter("bad", 10, None)
        with self.assertRaises(ValueError):
            gateway.add_route("/api/orders", None)

    def test_same_behaviour_as_the_java_track(self) -> None:
        """The merged order and the snapshot size match the Java v2 demo output."""
        trace: List[str] = []
        clock = FakeClock(1000)
        from authentication_filter_v2 import AuthenticationFilter
        from logging_filter_v2 import LoggingFilter
        from rate_limiting_filter_v2 import RateLimitingFilter

        gateway = ApiGateway()
        gateway.add_global_filter(AuthenticationFilter(["Bearer secret-token"]), 10, "auth")
        gateway.add_global_filter(LoggingFilter(clock=clock), 20, "logging")
        gateway.add_global_filter(RateLimitingFilter(3, 1000, clock), 30, "rate-limit")
        gateway.add_global_filter(Tracer("global-trace(40)", trace), 40, "global-trace")
        orders = gateway.add_route(
            "/api/orders",
            lambda ctx: self._ok(ctx),
            [
                OrderedFilter("route-first", 15, Tracer("route-first(15)", trace)),
                OrderedFilter("route-tie", 40, Tracer("route-tie(40)", trace)),
            ],
        )

        headers: Dict[str, str] = {"Authorization": "Bearer secret-token", "X-Client-Id": "demo-client"}
        response = gateway.handle(RequestContext("/api/orders/42", "GET", headers))

        self.assertEqual(6, len(orders.pipeline))
        self.assertEqual(200, response.status_code)
        self.assertEqual(["route-first(15)", "global-trace(40)", "route-tie(40)"], trace)

    @staticmethod
    def _ok(ctx: Any) -> None:
        ctx.response.status_code = 200
        ctx.response.body = '{"service":"orders"}'

    def test_a_ready_made_route_still_gets_the_global_filters(self) -> None:
        route_module = importlib.import_module("route_v2")
        trace: List[str] = []
        gateway = ApiGateway()
        gateway.add_global_filter(Tracer("global", trace), 10, "global")

        # A caller-built route whose pipeline holds only its own filter, as a
        # hand-assembled route would: without the merge it would skip auth.
        hand_built = route_module.Route(
            "/api/orders",
            lambda ctx: self._ok(ctx),
            [OrderedFilter("orders-only", 20, Tracer("orders-only", trace))],
            [Tracer("orders-only", trace)],
        )
        registered = gateway.add_route("/api/orders", route=hand_built)

        response = gateway.handle(RequestContext("/api/orders/1"))

        self.assertEqual(200, response.status_code)
        self.assertEqual(["global", "orders-only"], trace, "the global filter must run")
        self.assertEqual(2, len(registered.pipeline))
        self.assertIsNot(registered, hand_built, "the registered route carries the merged pipeline")


if __name__ == "__main__":
    unittest.main()
