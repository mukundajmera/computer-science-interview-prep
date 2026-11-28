import random
import unittest
import sys
import os

sys.path.append(os.path.abspath(os.path.join(os.path.dirname(__file__), '../v3-optimized')))

from api_gateway_simulator_v3 import (
    ApiGatewaySimulatorV3,
    CircuitBreaker,
    ConnectionPool,
    PoolExhaustedError,
    QuotaExhaustedError,
    Request,
    Response,
    TieredRateLimiter,
)


def make_gateway(**kwargs):
    kwargs.setdefault("max_retries", 2)
    kwargs.setdefault("backoff_base", 0.5)
    kwargs.setdefault("sleeper", lambda d: None)
    kwargs.setdefault("rng", random.Random(7))
    return ApiGatewaySimulatorV3(**kwargs)


def authed_request(extra_headers=None, path="/api/v1/data"):
    headers = {"Authorization": "Bearer valid-token"}
    if extra_headers:
        headers.update(extra_headers)
    return Request(path, headers)


class FakeClock:
    def __init__(self, now=1000.0):
        self.now = now

    def __call__(self):
        return self.now

    def advance(self, seconds):
        self.now += seconds


class CentralQuota:
    """Injectable central quota store: one bucket per client."""

    def __init__(self, quota_per_client):
        self.quota = dict(quota_per_client)
        self.fetches = []

    def fetch(self, client_id, max_tokens):
        self.fetches.append((client_id, max_tokens))
        remaining = self.quota.get(client_id, 0)
        if remaining <= 0:
            raise QuotaExhaustedError(client_id)
        dispensed = min(remaining, max_tokens)
        self.quota[client_id] = remaining - dispensed
        return dispensed


class TestApiGatewaySimulatorV3Parity(unittest.TestCase):
    """Key v1/v2 behaviors re-run against the v3 gateway."""

    def test_normal_trace(self):
        gateway = make_gateway()
        res = gateway.handle_request(authed_request())
        self.assertEqual(res.status_code, 200)
        self.assertEqual(res.body, "OK from downstream")

    def test_missing_authorization_returns_401(self):
        gateway = make_gateway()
        res = gateway.handle_request(Request("/api/v1/data", {}))
        self.assertEqual(res.status_code, 401)

    def test_open_breaker_fast_fails_503(self):
        breaker = CircuitBreaker()
        breaker.trip_open()
        gateway = make_gateway(circuit_breaker=breaker)
        res = gateway.handle_request(authed_request())
        self.assertEqual(res.status_code, 503)

    def test_internal_headers_scrubbed_before_forwarding(self):
        seen = {}

        def downstream(path, headers):
            seen.update(headers)
            return Response(200, "ok")

        gateway = make_gateway()
        gateway.handle_request(
            authed_request({"X-Internal-Auth": "spoofed", "x-gateway-internal": "x"}),
            downstream=downstream,
        )
        self.assertNotIn("X-Internal-Auth", seen)
        self.assertNotIn("x-gateway-internal", seen)
        self.assertIn("Authorization", seen)

    def test_retry_exhausted_returns_502(self):
        def always_failing(path, headers):
            raise Exception("boom") from None

        gateway = make_gateway(max_retries=1)

        from api_gateway_simulator_v3 import DownstreamError

        def failing(path, headers):
            raise DownstreamError("down")

        res = gateway.handle_request(authed_request(), downstream=failing)
        self.assertEqual(res.status_code, 502)


class TestTieredRateLimiter(unittest.TestCase):
    def test_batch_is_capped_per_tier(self):
        central = CentralQuota({"c1": 100, "c2": 100})
        limiter = TieredRateLimiter(central.fetch, {"free": 5, "pro": 20})

        limiter.allow("c1", "free")
        limiter.allow("c2", "pro")

        self.assertEqual(central.fetches, [("c1", 5), ("c2", 20)])
        self.assertEqual(limiter.local_remaining("c1"), 4)
        self.assertEqual(limiter.local_remaining("c2"), 19)

    def test_local_batch_serves_requests_without_central_calls(self):
        central = CentralQuota({"c1": 100})
        limiter = TieredRateLimiter(central.fetch, {"free": 5})

        for _ in range(5):
            self.assertTrue(limiter.allow("c1", "free"))
        self.assertEqual(len(central.fetches), 1)  # one fetch for five requests

    def test_exhausted_quota_rejects_and_refetches_next_time(self):
        central = CentralQuota({"c1": 2})
        limiter = TieredRateLimiter(central.fetch, {"free": 5})

        self.assertTrue(limiter.allow("c1", "free"))
        self.assertTrue(limiter.allow("c1", "free"))
        self.assertFalse(limiter.allow("c1", "free"))  # central says empty

    def test_unknown_tier_raises(self):
        limiter = TieredRateLimiter(CentralQuota({}).fetch, {"free": 5})
        with self.assertRaises(ValueError):
            limiter.allow("c1", "enterprise")

    def test_gateway_returns_429_when_quota_gone(self):
        central = CentralQuota({"client-9": 1})
        limiter = TieredRateLimiter(central.fetch, {"free": 5})
        gateway = make_gateway(rate_limiter=limiter)
        request = authed_request({"x-client-id": "client-9"})

        self.assertEqual(gateway.handle_request(request).status_code, 200)
        self.assertEqual(gateway.handle_request(request).status_code, 429)


class TestConnectionPool(unittest.TestCase):
    def test_pool_reuses_idle_connections(self):
        pool = ConnectionPool(2)
        first = pool.acquire()
        pool.release(first)
        self.assertEqual(pool.acquire(), first)  # reused, not a new id
        self.assertEqual(pool.checked_out, 1)

    def test_pool_is_bounded(self):
        pool = ConnectionPool(2)
        pool.acquire()
        pool.acquire()
        with self.assertRaises(PoolExhaustedError):
            pool.acquire()

    def test_gateway_503s_when_pool_exhausted_and_recovers(self):
        pool = ConnectionPool(1)
        held = pool.acquire()  # simulate another request holding the one connection
        gateway = make_gateway(connection_pool=pool)

        res = gateway.handle_request(authed_request())
        self.assertEqual(res.status_code, 503)

        pool.release(held)
        res = gateway.handle_request(authed_request())
        self.assertEqual(res.status_code, 200)
        self.assertEqual(pool.checked_out, 0)  # gateway released its connection back

    def test_route_timeout_returns_504(self):
        clock = FakeClock()

        def slow(path, headers):
            clock.advance(2.0)
            return Response(200, "slow but ok")

        gateway = make_gateway(clock=clock, route_timeouts={"/api/slow": 1.0})
        res = gateway.handle_request(authed_request(path="/api/slow"), downstream=slow)
        self.assertEqual(res.status_code, 504)
        self.assertEqual(res.body, "Gateway Timeout")

    def test_route_within_timeout_passes(self):
        clock = FakeClock()

        def quick(path, headers):
            clock.advance(0.5)
            return Response(200, "quick")

        gateway = make_gateway(clock=clock, route_timeouts={"/api/fast": 1.0})
        res = gateway.handle_request(authed_request(path="/api/fast"), downstream=quick)
        self.assertEqual(res.status_code, 200)


class TestLoadShedding(unittest.TestCase):
    def test_low_priority_shed_when_budget_spent(self):
        gateway = make_gateway(max_in_flight=1)
        gateway._in_flight = 1  # simulate one request in flight
        res = gateway.handle_request(authed_request({"x-priority": "low"}))
        self.assertEqual(res.status_code, 503)
        self.assertIn("load shed", res.body)

    def test_high_priority_admitted_when_budget_spent(self):
        gateway = make_gateway(max_in_flight=1)
        gateway._in_flight = 1
        res = gateway.handle_request(authed_request({"x-priority": "high"}))
        self.assertEqual(res.status_code, 200)
        self.assertEqual(gateway.in_flight, 1)  # restored after the call

    def test_default_priority_is_low(self):
        gateway = make_gateway(max_in_flight=1)
        gateway._in_flight = 1
        res = gateway.handle_request(authed_request())
        self.assertEqual(res.status_code, 503)



    def test_null_headers_never_crash(self):
        gateway = make_gateway(max_in_flight=1)
        gateway._in_flight = 1
        res = gateway.handle_request(Request("/api/v1/data", None))
        self.assertEqual(res.status_code, 503)  # sheds, no crash

        gateway._in_flight = 0
        res = gateway.handle_request(Request("/api/v1/data", None))
        self.assertEqual(res.status_code, 401)  # auth check, no crash

if __name__ == "__main__":
    unittest.main()
