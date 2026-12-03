import importlib.util
import warnings
from pathlib import Path

import pytest

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


mw = load_module("middleware_v3", "python/v3-advanced/middleware.py")


def request(path="/api/users", method="GET", token=None, ip=None):
    req = mw.HttpRequest(method, path)
    if token:
        req.headers["Authorization"] = "Bearer " + token
    if ip:
        req.headers["X-Client-IP"] = ip
    return req


def test_application_handler_routes_by_path():
    app = mw.ApplicationHandler()
    users = app.handle(request("/api/users"))
    assert users.status_code == 200 and "Alice" in users.body
    assert users.headers["Content-Type"] == "application/json"
    assert app.handle(request("/nope")).status_code == 404
    assert app.handle(request("/api/protected")).status_code == 401


def test_authentication_sets_user_for_valid_token_only():
    handler = mw.AuthenticationMiddleware(mw.ApplicationHandler())
    good = request("/api/protected", token="valid-token-123")
    assert handler.handle(good).status_code == 200
    assert good.get_attribute("user") == "AuthenticatedUser"
    bad = request("/api/protected", token="wrong")
    assert handler.handle(bad).status_code == 401
    assert bad.get_attribute("user") is None


def test_authentication_ignores_non_bearer_scheme():
    handler = mw.AuthenticationMiddleware(mw.ApplicationHandler())
    req = request("/api/protected")
    req.headers["Authorization"] = "Basic valid-token-123"
    assert handler.handle(req).status_code == 401


def test_rate_limit_blocks_after_max_requests_per_client():
    handler = mw.RateLimitMiddleware(mw.ApplicationHandler(), max_requests=2)
    assert handler.handle(request(ip="1.1.1.1")).status_code == 200
    assert handler.handle(request(ip="1.1.1.1")).status_code == 200
    blocked = handler.handle(request(ip="1.1.1.1"))
    assert blocked.status_code == 429
    assert blocked.headers["Retry-After"] == "60"
    # A different client has its own counter.
    assert handler.handle(request(ip="2.2.2.2")).status_code == 200


def test_rate_limit_groups_missing_ip_under_unknown():
    handler = mw.RateLimitMiddleware(mw.ApplicationHandler(), max_requests=1)
    assert handler.handle(request()).status_code == 200
    assert handler.handle(request()).status_code == 429


def test_caching_marks_miss_then_hit_for_get():
    handler = mw.CachingMiddleware(mw.ApplicationHandler())
    assert handler.handle(request()).headers["X-Cache"] == "MISS"
    assert handler.handle(request()).headers["X-Cache"] == "HIT"


def test_caching_skips_non_get_and_non_200_responses():
    handler = mw.CachingMiddleware(mw.ApplicationHandler())
    post = handler.handle(request(method="POST"))
    assert "X-Cache" not in post.headers
    assert handler.handle(request("/nope")).headers["X-Cache"] == "MISS"
    assert handler.handle(request("/nope")).headers["X-Cache"] == "MISS"


def test_logging_middleware_passes_response_through_and_logs(capsys):
    handler = mw.LoggingMiddleware(mw.ApplicationHandler())
    assert handler.handle(request()).status_code == 200
    out = capsys.readouterr().out
    assert "[LOG] GET /api/users" in out and "[LOG] Response: 200" in out


def test_full_stack_authenticated_request_succeeds():
    handler = mw.create_middleware_stack(mw.ApplicationHandler())
    response = handler.handle(request("/api/protected", token="valid-token-123", ip="9.9.9.9"))
    assert response.status_code == 200 and "Welcome" in response.body


def test_full_stack_caches_before_authentication():
    # Pinned as current behavior: the cache sits outside the auth middleware, so a
    # response cached for an authenticated caller is served to an unauthenticated one.
    handler = mw.create_middleware_stack(mw.ApplicationHandler())
    first = handler.handle(request("/api/protected", token="valid-token-123", ip="9.9.9.9"))
    second = handler.handle(request("/api/protected", ip="8.8.8.8"))
    assert first.status_code == 200
    assert second.status_code == 200
    assert second.headers["X-Cache"] == "HIT"
