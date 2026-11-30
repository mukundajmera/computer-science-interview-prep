"""Runnable demo exercising the core API Gateway middleware pipeline flows."""

import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from api_gateway import ApiGateway
from authentication_filter import AuthenticationFilter
from circuit_breaker_filter import CircuitBreakerFilter
from context import HttpContext, RequestContext
from logging_filter import LoggingFilter
from rate_limiting_filter import RateLimitingFilter


class _FakeClock:
    def __init__(self, initial_ms: int) -> None:
        self.now_ms = initial_ms

    def __call__(self) -> int:
        return self.now_ms

    def advance(self, delta_ms: int) -> None:
        self.now_ms += delta_ms


def main() -> None:
    clock = _FakeClock(1000)

    logging_filter = LoggingFilter(clock=clock)
    auth_filter = AuthenticationFilter(["Bearer secret-token"])
    rate_limiting_filter = RateLimitingFilter(max_requests=2, window_ms=1000, clock=clock)
    circuit_breaker_filter = CircuitBreakerFilter(
        failure_threshold=2, open_duration_ms=5000, clock=clock
    )

    gateway = ApiGateway()
    gateway.add_filter(logging_filter)
    gateway.add_filter(auth_filter)
    gateway.add_filter(rate_limiting_filter)

    def orders_handler(ctx: HttpContext) -> None:
        ctx.response.status_code = 200
        ctx.response.set_header("Content-Type", "application/json")
        ctx.response.body = '{{"service":"orders","path":"{}"}}'.format(ctx.request.path)

    def flaky_payments_handler(ctx: HttpContext) -> None:
        ctx.response.status_code = 500
        ctx.response.body = '{"error":"Payment upstream timeout"}'

    def crashing_handler(ctx: HttpContext) -> None:
        raise RuntimeError("Unexpected database failure")

    gateway.add_route("/api/orders", orders_handler)
    gateway.add_route("/api/payments", flaky_payments_handler, [circuit_breaker_filter])
    gateway.add_route("/api/crash", crashing_handler)

    valid_headers = {
        "Authorization": "Bearer secret-token",
        "X-Client-Id": "client-1",
    }

    ok = gateway.handle(RequestContext("/api/orders/42", "GET", valid_headers))
    print("1. Authorized request:", ok.status_code, ok.body)

    unauth = gateway.handle(RequestContext("/api/orders/42", "GET"))
    print("2. Missing token:", unauth.status_code, unauth.body)

    second_allowed = gateway.handle(RequestContext("/api/orders/43", "GET", valid_headers))
    limited = gateway.handle(RequestContext("/api/orders/44", "GET", valid_headers))
    print(
        "3. Second allowed:",
        second_allowed.status_code,
        "| Third rate-limited:",
        limited.status_code,
        limited.body,
    )

    clock.advance(1000)
    recovered = gateway.handle(RequestContext("/api/orders/45", "GET", valid_headers))
    print("4. After window advance:", recovered.status_code, recovered.body)

    clock.advance(1000)
    fail1 = gateway.handle(RequestContext("/api/payments/charge", "POST", valid_headers))
    fail2 = gateway.handle(RequestContext("/api/payments/charge", "POST", valid_headers))
    clock.advance(1000)
    open_circuit = gateway.handle(RequestContext("/api/payments/charge", "POST", valid_headers))
    print(
        "5. Circuit breaker: fail1={}, fail2={}, open={} {}".format(
            fail1.status_code, fail2.status_code, open_circuit.status_code, open_circuit.body
        )
    )

    not_found = gateway.handle(RequestContext("/api/unknown", "GET", valid_headers))
    print("6. Unmatched route:", not_found.status_code, not_found.body)

    clock.advance(1000)
    crashed = gateway.handle(RequestContext("/api/crash", "GET", valid_headers))
    print("7. Backend exception:", crashed.status_code, crashed.body)

    entries = logging_filter.get_entries()
    print("8. Recorded log entries ({}):".format(len(entries)))
    for entry in entries[:6]:
        print("  ", entry)


if __name__ == "__main__":
    main()
