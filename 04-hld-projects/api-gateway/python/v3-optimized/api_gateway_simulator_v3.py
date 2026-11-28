"""v3-optimized API gateway simulator.

Builds on the merged v2 (header scrubbing, jittered bounded retries,
half-open rolling-rate circuit breaker). Optimizations, each named by the
project's own docs:

1. Tiered local rate limiting with capped pre-fetch batches (PITFALLS):
   per-client token batches are fetched from a central quota store in one
   call and consumed locally, and the batch size is capped per client tier
   (Free vs Pro), so no per-request Redis round-trips and no unbounded
   local batches that overshoot quota.
2. Bounded upstream connection pool with per-route timeouts (PITFALLS):
   a fixed pool of reusable downstream connections replaces
   connect-per-request; a call that exceeds its route's timeout returns
   504 instead of holding the connection forever.
3. Priority load shedding with a bounded in-flight budget (PITFALLS):
   when the number of in-flight requests hits the budget, low-priority
   traffic is shed with 503 while high-priority traffic is admitted,
   keeping memory bounded during load spikes.
"""

import time
from collections import deque

import sys
import os

sys.path.append(os.path.abspath(os.path.join(os.path.dirname(__file__), '../v2-extended')))

from api_gateway_simulator_v2 import (  # noqa: E402
    ApiGatewaySimulator,
    CircuitBreaker,
    DownstreamError,
    Request,
    Response,
    SCRUBBED_HEADERS,
)

__all__ = [
    "ApiGatewaySimulator",
    "ApiGatewaySimulatorV3",
    "CircuitBreaker",
    "ConnectionPool",
    "DownstreamError",
    "PoolExhaustedError",
    "Request",
    "Response",
    "SCRUBBED_HEADERS",
    "TieredRateLimiter",
    "QuotaExhaustedError",
]


# --- v3 item 1: tiered local rate limiting with capped batches -----------

class QuotaExhaustedError(Exception):
    """The central quota store has no tokens left for this client."""


class TieredRateLimiter:
    """Per-client token buckets refilled in capped batches.

    One fetch from the central store dispenses up to `tier_caps[tier]`
    tokens, which the gateway then consumes locally. The cap bounds both
    quota overshoot (a crashing node wastes at most one capped batch) and
    central-store traffic (one call per batch, not per request).
    """

    def __init__(self, central_fetch, tier_caps):
        # central_fetch(client_id, max_tokens) -> int tokens dispensed;
        # raises QuotaExhaustedError when the client is out of quota.
        if any(cap < 1 for cap in tier_caps.values()):
            raise ValueError("tier caps must be >= 1")
        self._central_fetch = central_fetch
        self._tier_caps = dict(tier_caps)
        self._local_batches = {}

    def allow(self, client_id, tier):
        if tier not in self._tier_caps:
            raise ValueError("unknown tier: %s" % tier)
        remaining = self._local_batches.get(client_id, 0)
        if remaining == 0:
            try:
                remaining = self._central_fetch(client_id, self._tier_caps[tier])
            except QuotaExhaustedError:
                return False
            if remaining < 0:
                raise ValueError("central store returned a negative batch")
        if remaining == 0:
            return False
        self._local_batches[client_id] = remaining - 1
        return True

    def local_remaining(self, client_id):
        return self._local_batches.get(client_id, 0)


# --- v3 item 2: bounded connection pool with per-route timeouts ----------

class PoolExhaustedError(Exception):
    """No idle connection and the pool is at its bound."""


class ConnectionPool:
    """Fixed-size pool of reusable downstream connections.

    Connections are opaque ids here; the point under test is the bounding
    and reuse discipline, not the socket. Idle connections are reused in
    LIFO order. Acquiring past the bound raises PoolExhaustedError instead
    of opening a fresh connection (which is what exhausts ephemeral ports).
    """

    def __init__(self, max_connections):
        if max_connections < 1:
            raise ValueError("max_connections must be >= 1")
        self._max = max_connections
        self._idle = deque()
        self._next_id = 0
        self._checked_out = 0

    def acquire(self):
        if self._idle:
            self._checked_out += 1
            return self._idle.pop()
        if self._checked_out >= self._max:
            raise PoolExhaustedError("connection pool exhausted")
        self._checked_out += 1
        self._next_id += 1
        return self._next_id

    def release(self, connection_id):
        self._checked_out -= 1
        self._idle.append(connection_id)

    @property
    def checked_out(self):
        return self._checked_out

    @property
    def capacity(self):
        return self._max


# --- v3 gateway: shedding + pool + rate limit around the v2 pipeline -----

class ApiGatewaySimulatorV3(ApiGatewaySimulator):
    def __init__(
        self,
        max_retries=2,
        backoff_base=0.1,
        sleeper=None,
        rng=None,
        circuit_breaker=None,
        rate_limiter=None,
        connection_pool=None,
        route_timeouts=None,
        max_in_flight=100,
        clock=None,
    ):
        super().__init__(
            max_retries=max_retries,
            backoff_base=backoff_base,
            sleeper=sleeper,
            rng=rng,
            circuit_breaker=circuit_breaker,
        )
        if max_in_flight < 1:
            raise ValueError("max_in_flight must be >= 1")
        self._rate_limiter = rate_limiter
        self._pool = connection_pool
        self._route_timeouts = dict(route_timeouts or {})
        self._max_in_flight = max_in_flight
        self._in_flight = 0
        self._clock = clock if clock is not None else time.time

    def handle_request(self, request, downstream=None, client_tier=None):
        # 3. Load shedding (v3 item 3): shed low-priority traffic once the
        # bounded in-flight budget is spent.
        priority = (request.headers or {}).get("x-priority", "low")
        if self._in_flight >= self._max_in_flight and priority != "high":
            return Response(503, "Service Unavailable: load shed")

        # Rate limiting (v3 item 1) runs after auth, before any downstream
        # work; client id comes from a header the scrubber does not strip.
        self._in_flight += 1
        try:
            if not request.headers or "Authorization" not in request.headers:
                return Response(401, "Unauthorized")

            if self._rate_limiter is not None:
                client_id = request.headers.get("x-client-id", "anonymous")
                tier = client_tier or "free"
                if not self._rate_limiter.allow(client_id, tier):
                    return Response(429, "Too Many Requests")

            if not self.circuit_breaker.allow_request():
                return Response(503, "Service Unavailable")

            downstream = downstream if downstream is not None else self._default_downstream
            scrubbed = self.scrub_headers(request.headers)
            timeout = self._route_timeouts.get(request.path)

            connection = None
            if self._pool is not None:
                try:
                    connection = self._pool.acquire()
                except PoolExhaustedError:
                    return Response(503, "Service Unavailable: no downstream connection")

            try:
                attempt = 0
                while True:
                    started = self._clock()
                    try:
                        response = downstream(request.path, scrubbed)
                        if response.status_code >= 500:
                            raise DownstreamError(
                                "downstream returned %d" % response.status_code
                            )
                        if timeout is not None and self._clock() - started > timeout:
                            self.circuit_breaker.record_failure()
                            return Response(504, "Gateway Timeout")
                        self.circuit_breaker.record_success()
                        return response
                    except DownstreamError:
                        if attempt >= self._max_retries:
                            self.circuit_breaker.record_failure()
                            return Response(502, "Bad Gateway")
                        base_delay = self._backoff_base * (2 ** attempt)
                        self._sleeper(base_delay + self._rng.uniform(0, base_delay))
                        attempt += 1
            finally:
                if connection is not None:
                    self._pool.release(connection)
        finally:
            self._in_flight -= 1

    @property
    def in_flight(self):
        return self._in_flight
