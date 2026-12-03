"""Tests for the api-gateway v2-extended track (filter chain)."""
import os
import sys
import threading
import time
import types
import importlib.util

import pytest

_PKG = "gateway_v2_under_test"
_PATH = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "v2-extended", "api_gateway.py")


def clear_modules():
    """Load a fresh copy of the v2 module under a unique name."""
    spec = importlib.util.spec_from_file_location(_PKG + ".api_gateway", _PATH)
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    pkg = types.ModuleType(_PKG)
    pkg.api_gateway = mod
    sys.modules[_PKG] = pkg
    sys.modules[_PKG + ".api_gateway"] = mod
    return mod


def test_v2_rate_limiting():
    clear_modules()
    from gateway_v2_under_test.api_gateway import ApiGateway, Request, Response, RateLimitFilter
    gw = ApiGateway()
    
    gw.add_filter(RateLimitFilter(max_requests=2, window_sec=1))
    gw.register_backend("users", lambda req: Response(200, {}, "Users Data"))
    gw.add_route("/api/users", "users")
    
    req = Request("/api/users/1", "GET", {"Client-ID": "test_client"})
    assert gw.handle(req).status_code == 200
    assert gw.handle(req).status_code == 200
    assert gw.handle(req).status_code == 429
    
def test_v2_logging_filter():
    clear_modules()
    from gateway_v2_under_test.api_gateway import ApiGateway, Request, Response, LoggingFilter
    gw = ApiGateway()
    
    logger = LoggingFilter()
    gw.add_filter(logger)
    gw.register_backend("users", lambda req: Response(200, {}, "Users Data"))
    gw.add_route("/api/users", "users")
    
    req = Request("/api/users/1", "GET", {})
    gw.handle(req)
    assert len(logger.logs) == 1
    assert "Response code: 200" in logger.logs[0]

def test_v2_multiple_filters():
    clear_modules()
    from gateway_v2_under_test.api_gateway import ApiGateway, Request, Response, AuthFilter, RateLimitFilter
    gw = ApiGateway()
    
    gw.add_filter(AuthFilter())
    gw.add_filter(RateLimitFilter(max_requests=2, window_sec=1))
    gw.register_backend("users", lambda req: Response(200, {}, "Users Data"))
    gw.add_route("/api/users", "users")
    
    req1 = Request("/api/users/1", "GET", {"Client-ID": "test"})
    assert gw.handle(req1).status_code == 401
    
    req2 = Request("/api/users/1", "GET", {"Authorization": "token", "Client-ID": "test"})
    assert gw.handle(req2).status_code == 200

def test_v2_route_not_found():
    clear_modules()
    from gateway_v2_under_test.api_gateway import ApiGateway, Request, Response
    gw = ApiGateway()
    
    req = Request("/unknown", "GET", {})
    assert gw.handle(req).status_code == 404

def test_v2_backend_unavailable():
    clear_modules()
    from gateway_v2_under_test.api_gateway import ApiGateway, Request, Response
    gw = ApiGateway()
    gw.add_route("/api", "unknown_backend")
    
    req = Request("/api/test", "GET", {})
    assert gw.handle(req).status_code == 503

def test_v2_bounded_request_body():
    clear_modules()
    from gateway_v2_under_test.api_gateway import ApiGateway, Request, Response
    gw = ApiGateway()
    gw.register_backend("users", lambda req: Response(200, {}, "OK"))
    gw.add_route("/api/users", "users")
    
    req = Request("/api/users/1", "POST", {}, "a" * (1024 * 1024 + 1))
    res = gw.handle(req)
    assert res.status_code == 413
    
def test_v2_downstream_cancellation():
    clear_modules()
    from gateway_v2_under_test.api_gateway import ApiGateway, Request, Response
    gw = ApiGateway()
    gw.register_backend("users", lambda req: Response(200, {}, "OK"))
    gw.add_route("/api/users", "users")
    
    req = Request("/api/users/1", "GET", {})
    req.is_cancelled = True
    res = gw.handle(req)
    assert res.status_code == 499

def test_v2_deadline_propagation():
    clear_modules()
    from gateway_v2_under_test.api_gateway import ApiGateway, Request, Response
    import time
    gw = ApiGateway()
    gw.register_backend("users", lambda req: Response(200, {}, "OK"))
    gw.add_route("/api/users", "users")
    
    req = Request("/api/users/1", "GET", {})
    req.deadline_ms = int(time.time() * 1000) - 1000
    res = gw.handle(req)
    assert res.status_code == 504

def test_v2_duplicate_retry_eligibility():
    clear_modules()
    from gateway_v2_under_test.api_gateway import ApiGateway, Request, Response
    gw = ApiGateway()
    
    calls = [0]
    def flaky_backend(req):
        calls[0] += 1
        if calls[0] == 1:
            raise Exception("DB Error")
        return Response(200, {}, "OK")
        
    gw.register_backend("users", flaky_backend)
    gw.add_route("/api/users", "users")
    
    req = Request("/api/users/1", "GET", {})
    res = gw.handle(req)
    assert res.status_code == 200
    assert calls[0] == 2

def test_v2_filter_short_circuit_and_order():
    clear_modules()
    from gateway_v2_under_test.api_gateway import ApiGateway, Request, Response, Filter
    gw = ApiGateway()
    order = []
    
    class Filter1(Filter):
        def pre_filter(self, req):
            order.append("pre1")
            return None
        def post_filter(self, res):
            order.append("post1")
            return res
            
    class Filter2(Filter):
        def pre_filter(self, req):
            order.append("pre2-short-circuit")
            return Response(401, {}, "Stop")
        def post_filter(self, res):
            order.append("post2")
            return res
            
    class Filter3(Filter):
        def pre_filter(self, req):
            order.append("pre3")
            return None
        def post_filter(self, res):
            order.append("post3")
            return res

    gw.add_filter(Filter1())
    gw.add_filter(Filter2())
    gw.add_filter(Filter3())
    
    def backend(req):
        order.append("backend")
        return Response(200, {}, "OK")
        
    gw.register_backend("users", backend)
    gw.add_route("/api/users", "users")
    
    req = Request("/api/users/1", "GET", {})
    res = gw.handle(req)
    
    assert res.status_code == 401
    assert len(order) == 3
    assert order[0] == "pre1"
    assert order[1] == "pre2-short-circuit"
    assert order[2] == "post1" # post2 should NOT be called because pre2 returned response



def test_v2_idempotency_key_enables_retry_on_post():
    clear_modules()
    from gateway_v2_under_test.api_gateway import ApiGateway, Request, Response

    gw = ApiGateway()
    calls = [0]

    def flaky(req):
        calls[0] += 1
        return Response(503 if calls[0] == 1 else 200, {}, "x")

    gw.register_backend("svc", flaky)
    gw.add_route("/api", "svc")
    assert gw.handle(Request("/api/x", "POST", {"Idempotency-Key": "k"})).status_code == 200
    assert calls[0] == 2


def test_v2_post_without_key_is_not_retried():
    clear_modules()
    from gateway_v2_under_test.api_gateway import ApiGateway, Request, Response

    gw = ApiGateway()
    calls = [0]

    def flaky(req):
        calls[0] += 1
        raise RuntimeError("fail")

    gw.register_backend("svc", flaky)
    gw.add_route("/api", "svc")
    assert gw.handle(Request("/api/x", "POST", {})).status_code == 500
    assert calls[0] == 1


def test_v2_payload_limit_boundary():
    clear_modules()
    from gateway_v2_under_test.api_gateway import ApiGateway, Request, Response

    gw = ApiGateway()
    gw.register_backend("svc", lambda req: Response(200, {}, "OK"))
    gw.add_route("/api", "svc")
    assert gw.handle(Request("/api/x", "POST", {}, "a" * (1024 * 1024))).status_code == 200
    assert gw.handle(Request("/api/x", "POST", {}, "a" * (1024 * 1024 + 1))).status_code == 413


def test_v2_post_filters_run_in_reverse_order():
    clear_modules()
    from gateway_v2_under_test.api_gateway import ApiGateway, Request, Response, Filter

    order = []

    class Tag(Filter):
        def __init__(self, name):
            self.name = name

        def post_filter(self, res):
            order.append(self.name)
            return res

    gw = ApiGateway()
    gw.add_filter(Tag("a"))
    gw.add_filter(Tag("b"))
    gw.register_backend("svc", lambda req: Response(200, {}, "OK"))
    gw.add_route("/api", "svc")
    gw.handle(Request("/api/x", "GET", {}))
    assert order == ["b", "a"]
