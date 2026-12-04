import pytest
import time
import sys
import threading
import os
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..')))


import importlib.util
import types

def load_gateway_module(ver: str, folder: str):
    path = os.path.join(os.path.dirname(__file__), '..', folder, 'api_gateway.py')
    spec = importlib.util.spec_from_file_location(f"{ver}.api_gateway", path)
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    pkg = types.ModuleType(ver)
    pkg.api_gateway = mod
    sys.modules[ver] = pkg
    sys.modules[f"{ver}.api_gateway"] = mod
    return mod

load_gateway_module('v1_basic', 'v1-basic')

def clear_modules():
    load_gateway_module('v1_basic', 'v1-basic')

# ---- v1 tests ----
def test_v1_basic_routing():
    clear_modules()
    from v1_basic.api_gateway import ApiGateway, Request, Response
    gw = ApiGateway()
    gw.register_backend("users", lambda req: Response(200, {}, "Users Data"))
    gw.add_route("/api/users", "users")
    
    req = Request("/api/users/1", "GET", {})
    res = gw.handle(req)
    assert res.status_code == 200
    assert res.body == "Users Data"

def test_v1_not_found():
    clear_modules()
    from v1_basic.api_gateway import ApiGateway, Request, Response
    gw = ApiGateway()
    req = Request("/api/unknown", "GET", {})
    res = gw.handle(req)
    assert res.status_code == 404

def test_v1_auth_filter_unauthorized():
    clear_modules()
    from v1_basic.api_gateway import ApiGateway, Request, Response, AuthFilter
    gw = ApiGateway()
    gw.add_pre_filter(AuthFilter())
    gw.register_backend("users", lambda req: Response(200, {}, "Users Data"))
    gw.add_route("/api/users", "users")
    
    req = Request("/api/users/1", "GET", {})
    res = gw.handle(req)
    assert res.status_code == 401

def test_v1_auth_filter_authorized():
    clear_modules()
    from v1_basic.api_gateway import ApiGateway, Request, Response, AuthFilter
    gw = ApiGateway()
    gw.add_pre_filter(AuthFilter())
    gw.register_backend("users", lambda req: Response(200, {}, "Users Data"))
    gw.add_route("/api/users", "users")
    
    req = Request("/api/users/1", "GET", {"Authorization": "Bearer token"})
    res = gw.handle(req)
    assert res.status_code == 200
    
def test_v1_backend_error():
    clear_modules()
    from v1_basic.api_gateway import ApiGateway, Request, Response
    gw = ApiGateway()
    
    def failing_backend(req):
        raise Exception("DB Error")
        
    gw.register_backend("users", failing_backend)
    gw.add_route("/api/users", "users")
    
    req = Request("/api/users/1", "POST", {})
    res = gw.handle(req)
    assert res.status_code == 500

def test_v1_bounded_request_body():
    clear_modules()
    from v1_basic.api_gateway import ApiGateway, Request, Response
    gw = ApiGateway()
    gw.register_backend("users", lambda req: Response(200, {}, "OK"))
    gw.add_route("/api/users", "users")
    
    req = Request("/api/users/1", "POST", {}, "a" * (1024 * 1024 + 1))
    res = gw.handle(req)
    assert res.status_code == 413
    
def test_v1_downstream_cancellation():
    clear_modules()
    from v1_basic.api_gateway import ApiGateway, Request, Response
    gw = ApiGateway()
    gw.register_backend("users", lambda req: Response(200, {}, "OK"))
    gw.add_route("/api/users", "users")
    
    req = Request("/api/users/1", "GET", {})
    req.is_cancelled = True
    res = gw.handle(req)
    assert res.status_code == 499

def test_v1_deadline_propagation():
    clear_modules()
    from v1_basic.api_gateway import ApiGateway, Request, Response
    import time
    gw = ApiGateway()
    gw.register_backend("users", lambda req: Response(200, {}, "OK"))
    gw.add_route("/api/users", "users")
    
    req = Request("/api/users/1", "GET", {})
    req.deadline_ms = int(time.time() * 1000) - 1000
    res = gw.handle(req)
    assert res.status_code == 504

def test_v1_duplicate_retry_eligibility():
    clear_modules()
    from v1_basic.api_gateway import ApiGateway, Request, Response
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
