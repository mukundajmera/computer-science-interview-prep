"""Tests for the api-gateway v3-optimized track (circuit breaker, thread-safe limiter)."""
import os
import sys
import threading
import time
import types
import importlib.util

import pytest

_PKG = "gateway_v3_under_test"
_PATH = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "v3-optimized", "api_gateway.py")


def clear_modules():
    """Load a fresh copy of the v3 module under a unique name."""
    spec = importlib.util.spec_from_file_location(_PKG + ".api_gateway", _PATH)
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    pkg = types.ModuleType(_PKG)
    pkg.api_gateway = mod
    sys.modules[_PKG] = pkg
    sys.modules[_PKG + ".api_gateway"] = mod
    return mod


def test_v3_circuit_breaker():
    clear_modules()
    from gateway_v3_under_test.api_gateway import ApiGateway, Request, Response
    gw = ApiGateway()
    
    def failing_backend(req):
        return Response(500, {}, "Error")
        
    gw.register_backend("flaky", failing_backend)
    gw.add_route("/api", "flaky")
    
    req = Request("/api/test", "GET", {})
    
    # 3 failures to trigger circuit breaker (default threshold)
    assert gw.handle(req).status_code == 500
    assert gw.handle(req).status_code == 500
    assert gw.handle(req).status_code == 500
    
    # 4th request should fail fast with 503
    res = gw.handle(req)
    assert res.status_code == 503
    assert "Circuit Open" in res.body

def test_v3_circuit_breaker_recovery():
    clear_modules()
    from gateway_v3_under_test.api_gateway import ApiGateway, Request, Response
    gw = ApiGateway()
    
    backend_status = 500
    def dynamic_backend(req):
        return Response(backend_status, {}, "Dynamic")
        
    gw.register_backend("dynamic", dynamic_backend)
    gw.add_route("/api", "dynamic")
    gw.circuit_breakers["dynamic"].reset_timeout = 1  # 1 second timeout
    
    req = Request("/api/test", "GET", {})
    
    # Trip breaker
    gw.handle(req)
    gw.handle(req)
    gw.handle(req)
    assert gw.handle(req).status_code == 503
    
    # Wait for timeout
    time.sleep(1.1)
    
    # Half-open success
    backend_status = 200
    assert gw.handle(req).status_code == 200
    
    # Fully closed now
    assert gw.circuit_breakers["dynamic"].state == "CLOSED"

def test_v3_concurrent_rate_limiting():
    clear_modules()
    from gateway_v3_under_test.api_gateway import ApiGateway, Request, Response, RateLimitFilter
    gw = ApiGateway()
    gw.add_filter(RateLimitFilter(max_requests=5, window_sec=1))
    gw.register_backend("users", lambda req: Response(200, {}, "Users Data"))
    gw.add_route("/api/users", "users")
    
    results = []
    
    def worker():
        req = Request("/api/users/1", "GET", {"Client-ID": "concurrent_test"})
        results.append(gw.handle(req).status_code)
        
    threads = [threading.Thread(target=worker) for _ in range(10)]
    for t in threads:
        t.start()
    for t in threads:
        t.join()
        
    successes = len([r for r in results if r == 200])
    too_many = len([r for r in results if r == 429])
    
    assert successes == 5
    assert too_many == 5

def test_v3_logging_with_duration():
    clear_modules()
    from gateway_v3_under_test.api_gateway import ApiGateway, Request, Response, LoggingFilter
    gw = ApiGateway()
    logger = LoggingFilter()
    gw.add_filter(logger)
    
    def slow_backend(req):
        time.sleep(0.1)
        return Response(200, {}, "OK")
        
    gw.register_backend("slow", slow_backend)
    gw.add_route("/api/slow", "slow")
    
    req = Request("/api/slow/test", "GET", {})
    gw.handle(req)
    
    assert len(logger.logs) == 1
    assert "GET /api/slow/test 200" in logger.logs[0]
    assert "s" in logger.logs[0]

def test_v3_circuit_breaker_exclude_own_rejections():
    clear_modules()
    from gateway_v3_under_test.api_gateway import ApiGateway, Request, Response, RateLimitFilter
    gw = ApiGateway()
    
    # Add a rate limit filter to simulate fast-fail
    gw.add_filter(RateLimitFilter(max_requests=1, window_sec=10))
    gw.register_backend("users", lambda req: Response(200, {}, "OK"))
    gw.add_route("/api", "users")
    
    req = Request("/api/test", "GET", {"Client-ID": "test"})
    
    # First request works
    assert gw.handle(req).status_code == 200
    
    # Next requests fail fast due to rate limit (429)
    assert gw.handle(req).status_code == 429
    assert gw.handle(req).status_code == 429
    assert gw.handle(req).status_code == 429
    assert gw.handle(req).status_code == 429
    
    # Circuit breaker should NOT open because 429 is from filter, not backend
    assert gw.circuit_breakers["users"].state == "CLOSED"
    assert gw.circuit_breakers["users"].failures == 0


def test_v3_breaker_counts_exceptions_and_missing_backend():
    clear_modules()
    from gateway_v3_under_test.api_gateway import ApiGateway, Request

    gw = ApiGateway()

    def boom(req):
        raise RuntimeError("down")

    gw.register_backend("svc", boom)
    gw.add_route("/api", "svc")
    breaker = gw.circuit_breakers["svc"]
    res = gw.handle(Request("/api/x", "GET", {}))
    assert res.status_code == 500
    assert breaker.failures == 1
    assert breaker.state == "CLOSED"


def test_v3_half_open_probe_failure_reopens_breaker():
    clear_modules()
    from gateway_v3_under_test.api_gateway import ApiGateway, Request, Response

    gw = ApiGateway()
    gw.register_backend("svc", lambda req: Response(500, {}, "bad"))
    gw.add_route("/api", "svc")
    breaker = gw.circuit_breakers["svc"]
    for _ in range(3):
        gw.handle(Request("/api/x", "GET", {}))
    assert breaker.state == "OPEN"
    breaker.last_failure_time = time.time() - breaker.reset_timeout - 1
    probe = gw.handle(Request("/api/x", "GET", {}))
    assert probe.status_code == 500
    assert breaker.state == "OPEN"
    assert gw.handle(Request("/api/x", "GET", {})).status_code == 503


def test_v3_success_resets_failure_count():
    clear_modules()
    from gateway_v3_under_test.api_gateway import ApiGateway, Request, Response

    gw = ApiGateway()
    status = [500]
    gw.register_backend("svc", lambda req: Response(status[0], {}, "x"))
    gw.add_route("/api", "svc")
    gw.handle(Request("/api/x", "GET", {}))
    gw.handle(Request("/api/x", "GET", {}))
    assert gw.circuit_breakers["svc"].failures == 2
    status[0] = 200
    gw.handle(Request("/api/x", "GET", {}))
    assert gw.circuit_breakers["svc"].failures == 0


def test_v3_open_breaker_is_per_backend():
    clear_modules()
    from gateway_v3_under_test.api_gateway import ApiGateway, Request, Response

    gw = ApiGateway()
    gw.register_backend("bad", lambda req: Response(500, {}, "x"))
    gw.register_backend("good", lambda req: Response(200, {}, "ok"))
    gw.add_route("/bad", "bad")
    gw.add_route("/good", "good")
    for _ in range(3):
        gw.handle(Request("/bad/x", "GET", {}))
    assert gw.handle(Request("/bad/x", "GET", {})).status_code == 503
    assert gw.handle(Request("/good/x", "GET", {})).status_code == 200


def test_v3_dropped_v2_guards_pinned():
    # Pinned as current behavior: v3 handle() has no body-size, cancellation, deadline or retry guards that v2 has.
    clear_modules()
    from gateway_v3_under_test.api_gateway import ApiGateway, Request, Response

    gw = ApiGateway()
    calls = [0]

    def backend(req):
        calls[0] += 1
        return Response(200, {}, "OK")

    gw.register_backend("svc", backend)
    gw.add_route("/api", "svc")
    big = Request("/api/x", "POST", {}, "a" * (1024 * 1024 + 1))
    assert gw.handle(big).status_code == 200
    cancelled = Request("/api/x", "GET", {})
    cancelled.is_cancelled = True
    assert gw.handle(cancelled).status_code == 200
    expired = Request("/api/x", "GET", {})
    expired.deadline_ms = 1
    assert gw.handle(expired).status_code == 200
    assert calls[0] == 3
