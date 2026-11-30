"""Unit tests for the API Gateway & Middleware Pipeline (v1-basic)."""

from concurrent.futures import ThreadPoolExecutor
import os
import sys
import threading
from typing import Dict, List, Optional
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "v1-basic")))

from api_gateway import ApiGateway
from authentication_filter import AuthenticationFilter
from circuit_breaker_filter import CircuitBreakerFilter, CircuitState
from context import HttpContext, RequestContext
from filter_chain import BackendHandler, Filter, FilterChain
from logging_filter import LoggingFilter
from rate_limiting_filter import RateLimitingFilter


class FakeClock:
    def __init__(self, initial_ms: int) -> None:
        self.now_ms = initial_ms

    def __call__(self) -> int:
        return self.now_ms

    def advance(self, delta_ms: int) -> None:
        self.now_ms += delta_ms


def _auth_headers(token: str, client_id: Optional[str] = None) -> Dict[str, str]:
    headers: Dict[str, str] = {"Authorization": token}
    if client_id is not None:
        headers["X-Client-Id"] = client_id
    return headers


class TestApiGatewayMiddleware(unittest.TestCase):
    def test_request_passes_all_filters_and_reaches_backend(self) -> None:
        clock = FakeClock(1000)
        logging_filter = LoggingFilter(clock=clock)
        auth_filter = AuthenticationFilter(["Bearer valid"])
        rate_limit = RateLimitingFilter(max_requests=5, window_ms=1000, clock=clock)
        cb = CircuitBreakerFilter(failure_threshold=3, open_duration_ms=5000, clock=clock)
        backend_calls = [0]

        class OrderBackend(BackendHandler):
            def execute(self, context: HttpContext) -> None:
                backend_calls[0] += 1
                context.response.status_code = 200
                context.response.body = "order-ok:" + context.request.path

        gateway = ApiGateway()
        gateway.add_filter(logging_filter)
        gateway.add_filter(auth_filter)
        gateway.add_filter(rate_limit)
        gateway.add_filter(cb)
        gateway.add_route("/api/orders", OrderBackend())

        res = gateway.handle(
            RequestContext("/api/orders/101", "GET", _auth_headers("Bearer valid", "c1"))
        )

        self.assertEqual(200, res.status_code)
        self.assertEqual("order-ok:/api/orders/101", res.body)
        self.assertEqual("4", res.get_header("X-RateLimit-Remaining"))
        self.assertEqual(1, backend_calls[0])
        self.assertEqual(2, len(logging_filter.get_entries()))

    def test_post_processing_runs_in_reverse_order(self) -> None:
        trace: List[str] = []

        class RecordingFilter(Filter):
            def __init__(self, label: str) -> None:
                self._label = label

            def do_filter(self, context: HttpContext, chain: FilterChain) -> None:
                trace.append("pre-" + self._label)
                chain.do_filter(context)
                trace.append("post-" + self._label)

        def backend(ctx: HttpContext) -> None:
            trace.append("backend")
            ctx.response.status_code = 200

        gateway = ApiGateway()
        gateway.add_filter(RecordingFilter("1"))
        gateway.add_filter(RecordingFilter("2"))
        gateway.add_filter(RecordingFilter("3"))
        gateway.add_route("/trace", backend)

        res = gateway.handle(RequestContext("/trace", "GET"))

        self.assertEqual(200, res.status_code)
        self.assertEqual(
            ["pre-1", "pre-2", "pre-3", "backend", "post-3", "post-2", "post-1"],
            trace,
        )

    def test_authentication_failure_short_circuits_with_401_and_never_calls_backend(self) -> None:
        backend_calls = [0]
        auth_filter = AuthenticationFilter(["Bearer good-token"])

        def backend(ctx: HttpContext) -> None:
            backend_calls[0] += 1
            ctx.response.status_code = 200

        gateway = ApiGateway()
        gateway.add_filter(auth_filter)
        gateway.add_route("/api/private", backend)

        missing = gateway.handle(RequestContext("/api/private", "GET"))
        wrong = gateway.handle(
            RequestContext("/api/private", "GET", _auth_headers("Bearer bad-token", "c1"))
        )

        self.assertEqual(401, missing.status_code)
        self.assertIn("Unauthorized", missing.body)
        self.assertEqual(401, wrong.status_code)
        self.assertEqual(0, backend_calls[0])

    def test_rate_limit_returns_429_and_recovers_after_window_with_fake_clock(self) -> None:
        clock = FakeClock(10000)
        backend_calls = [0]
        rate_limit = RateLimitingFilter(max_requests=2, window_ms=1000, clock=clock)

        def backend(ctx: HttpContext) -> None:
            backend_calls[0] += 1
            ctx.response.status_code = 200
            ctx.response.body = "ok"

        gateway = ApiGateway()
        gateway.add_filter(rate_limit)
        gateway.add_route("/api/items", backend)

        headers = {"X-Client-Id": "alice"}

        r1 = gateway.handle(RequestContext("/api/items", "GET", headers))
        clock.advance(200)
        r2 = gateway.handle(RequestContext("/api/items", "GET", headers))
        r3 = gateway.handle(RequestContext("/api/items", "GET", headers))

        self.assertEqual(200, r1.status_code)
        self.assertEqual(200, r2.status_code)
        self.assertEqual(429, r3.status_code)
        self.assertEqual("0", r3.get_header("X-RateLimit-Remaining"))
        self.assertIn("Too Many Requests", r3.body)
        self.assertEqual(2, backend_calls[0])

        clock.now_ms = 11000
        r4 = gateway.handle(RequestContext("/api/items", "GET", headers))
        self.assertEqual(200, r4.status_code)
        self.assertEqual(3, backend_calls[0])

    def test_logging_filter_records_request_and_response_with_latency(self) -> None:
        clock = FakeClock(5000)
        logging_filter = LoggingFilter(clock=clock)

        def backend(ctx: HttpContext) -> None:
            clock.advance(42)
            ctx.response.status_code = 201
            ctx.response.body = "pong"

        gateway = ApiGateway()
        gateway.add_filter(logging_filter)
        gateway.add_route("/api/ping", backend)

        res = gateway.handle(RequestContext("/api/ping", "POST"))

        self.assertEqual(201, res.status_code)
        entries = logging_filter.get_entries()
        self.assertEqual(2, len(entries))
        self.assertEqual("REQUEST POST /api/ping", entries[0])
        self.assertEqual("RESPONSE POST /api/ping -> 201 (42ms)", entries[1])

    def test_unmatched_path_returns_404(self) -> None:
        gateway = ApiGateway()
        gateway.add_route("/api/orders", lambda ctx: None)

        res = gateway.handle(RequestContext("/api/invoices", "GET"))

        self.assertEqual(404, res.status_code)
        self.assertEqual("application/json", res.get_header("Content-Type"))
        self.assertIn("Not Found", res.body)
        self.assertIn("/api/invoices", res.body)

    def test_longest_prefix_routing_and_segment_boundary_matching(self) -> None:
        def generic_backend(ctx: HttpContext) -> None:
            ctx.response.body = "generic-api"

        def users_backend(ctx: HttpContext) -> None:
            ctx.response.body = "users-service"

        gateway = ApiGateway()
        gateway.add_route("/api", generic_backend)
        gateway.add_route("/api/users", users_backend)

        users_detail = gateway.handle(RequestContext("/api/users/42", "GET"))
        user_singular = gateway.handle(RequestContext("/api/user", "GET"))

        self.assertEqual(200, users_detail.status_code)
        self.assertEqual("users-service", users_detail.body)
        self.assertEqual(200, user_singular.status_code)
        self.assertEqual("generic-api", user_singular.body)

    def test_backend_exception_becomes_structured_500(self) -> None:
        def crashing_backend(ctx: HttpContext) -> None:
            raise RuntimeError("DB connection lost")

        gateway = ApiGateway()
        gateway.add_route("/api/boom", crashing_backend)

        res = gateway.handle(RequestContext("/api/boom", "GET"))

        self.assertEqual(500, res.status_code)
        self.assertEqual("application/json", res.get_header("Content-Type"))
        self.assertIn("Internal Server Error", res.body)
        self.assertIn("DB connection lost", res.body)

    def test_filter_exception_becomes_structured_500(self) -> None:
        class BrokenFilter(Filter):
            def do_filter(self, context: HttpContext, chain: FilterChain) -> None:
                raise ValueError("Malformed header payload")

        gateway = ApiGateway()
        gateway.add_filter(BrokenFilter())
        gateway.add_route("/api/test", lambda ctx: None)

        res = gateway.handle(RequestContext("/api/test", "GET"))

        self.assertEqual(500, res.status_code)
        self.assertEqual("application/json", res.get_header("Content-Type"))
        self.assertIn("Internal Server Error", res.body)
        self.assertIn("Malformed header payload", res.body)

    def test_circuit_breaker_opens_after_n_backend_failures_and_returns_503(self) -> None:
        clock = FakeClock(1000)
        backend_calls = [0]
        cb = CircuitBreakerFilter(failure_threshold=3, open_duration_ms=10000, clock=clock)

        def flaky_backend(ctx: HttpContext) -> None:
            backend_calls[0] += 1
            ctx.response.status_code = 502
            ctx.response.body = "Bad Gateway"

        gateway = ApiGateway()
        gateway.add_filter(cb)
        gateway.add_route("/api/flaky", flaky_backend)

        self.assertEqual(502, gateway.handle(RequestContext("/api/flaky", "GET")).status_code)
        self.assertEqual(502, gateway.handle(RequestContext("/api/flaky", "GET")).status_code)
        self.assertEqual(CircuitState.CLOSED, cb.state)
        self.assertEqual(502, gateway.handle(RequestContext("/api/flaky", "GET")).status_code)
        self.assertEqual(CircuitState.OPEN, cb.state)

        short_circuited = gateway.handle(RequestContext("/api/flaky", "GET"))
        self.assertEqual(503, short_circuited.status_code)
        self.assertIn("Circuit breaker is OPEN", short_circuited.body)
        self.assertEqual(3, backend_calls[0])

    def test_circuit_breaker_recovers_after_open_duration_via_half_open(self) -> None:
        clock = FakeClock(1000)
        fail_remaining = [2]
        cb = CircuitBreakerFilter(failure_threshold=2, open_duration_ms=5000, clock=clock)

        def recovering_backend(ctx: HttpContext) -> None:
            if fail_remaining[0] > 0:
                fail_remaining[0] -= 1
                raise RuntimeError("Upstream down")
            ctx.response.status_code = 200
            ctx.response.body = "recovered"

        gateway = ApiGateway()
        gateway.add_filter(cb)
        gateway.add_route("/api/recover", recovering_backend)

        self.assertEqual(500, gateway.handle(RequestContext("/api/recover", "GET")).status_code)
        self.assertEqual(500, gateway.handle(RequestContext("/api/recover", "GET")).status_code)
        self.assertEqual(CircuitState.OPEN, cb.state)
        self.assertEqual(503, gateway.handle(RequestContext("/api/recover", "GET")).status_code)

        clock.advance(5000)
        probe = gateway.handle(RequestContext("/api/recover", "GET"))
        self.assertEqual(200, probe.status_code)
        self.assertEqual("recovered", probe.body)
        self.assertEqual(CircuitState.CLOSED, cb.state)

    def test_adding_custom_filter_requires_no_change_to_filter_chain(self) -> None:
        class CorrelationIdFilter(Filter):
            def do_filter(self, context: HttpContext, chain: FilterChain) -> None:
                context.request.set_header("X-Correlation-Id", "corr-99")
                chain.do_filter(context)
                corr_id = context.request.get_header("X-Correlation-Id")
                if corr_id is not None:
                    context.response.set_header("X-Correlation-Id", corr_id)

        def echo_backend(ctx: HttpContext) -> None:
            ctx.response.status_code = 200
            ctx.response.body = "seen:" + str(ctx.request.get_header("X-Correlation-Id"))

        gateway = ApiGateway()
        gateway.add_filter(CorrelationIdFilter())
        gateway.add_route("/api/echo", echo_backend)

        res = gateway.handle(RequestContext("/api/echo", "GET"))

        self.assertEqual(200, res.status_code)
        self.assertEqual("seen:corr-99", res.body)
        self.assertEqual("corr-99", res.get_header("X-Correlation-Id"))

    def test_concurrent_requests_from_eight_threads(self) -> None:
        clock = FakeClock(1000)
        logging_filter = LoggingFilter(clock=clock)
        auth_filter = AuthenticationFilter(["Bearer team-token"])
        rate_limit = RateLimitingFilter(max_requests=5, window_ms=1000, clock=clock)
        cb = CircuitBreakerFilter(failure_threshold=10, open_duration_ms=5000, clock=clock)
        counter_lock = threading.Lock()
        backend_calls = [0]

        def work_backend(ctx: HttpContext) -> None:
            with counter_lock:
                backend_calls[0] += 1
            ctx.response.status_code = 200
            ctx.response.body = "done:" + str(ctx.request.get_header("X-Client-Id"))

        gateway = ApiGateway()
        gateway.add_filter(logging_filter)
        gateway.add_filter(auth_filter)
        gateway.add_filter(rate_limit)
        gateway.add_filter(cb)
        gateway.add_route("/api/work", work_backend)

        thread_count = 8
        requests_per_thread = 4
        barrier = threading.Barrier(thread_count)

        def worker(thread_idx: int) -> List[int]:
            barrier.wait(timeout=5.0)
            client_id = "client-{}".format(thread_idx)
            codes: List[int] = []
            for req_idx in range(requests_per_thread):
                res = gateway.handle(
                    RequestContext(
                        "/api/work/{}".format(req_idx),
                        "GET",
                        _auth_headers("Bearer team-token", client_id),
                    )
                )
                codes.append(res.status_code)
            return codes

        with ThreadPoolExecutor(max_workers=thread_count) as pool:
            futures = [pool.submit(worker, i) for i in range(thread_count)]
            all_codes = [code for future in futures for code in future.result(timeout=5.0)]

        expected_total = thread_count * requests_per_thread
        self.assertEqual(expected_total, len(all_codes))
        self.assertTrue(all(code == 200 for code in all_codes))
        self.assertEqual(expected_total, backend_calls[0])
        self.assertEqual(expected_total * 2, len(logging_filter.get_entries()))


if __name__ == "__main__":
    unittest.main()
