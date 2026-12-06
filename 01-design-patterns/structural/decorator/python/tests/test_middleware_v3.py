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


def test_full_stack_does_not_serve_a_cached_authenticated_response_to_anonymous():
    # Old code: the cache sat outside auth and keyed by path only, so the second
    # (anonymous) request got the first caller's 200 as a HIT.
    handler = mw.create_middleware_stack(mw.ApplicationHandler())
    first = handler.handle(request("/api/protected", token="valid-token-123", ip="9.9.9.9"))
    second = handler.handle(request("/api/protected", ip="8.8.8.8"))
    assert first.status_code == 200
    assert second.status_code == 401
    assert second.body == '{"error": "Unauthorized"}'
    assert second.headers["X-Cache"] == "MISS"


def test_full_stack_does_not_serve_one_callers_cache_to_another_token():
    handler = mw.create_middleware_stack(mw.ApplicationHandler())
    first = handler.handle(request("/api/protected", token="valid-token-123", ip="1.1.1.1"))
    other = handler.handle(request("/api/protected", token="admin-token-456", ip="2.2.2.2"))
    bad = handler.handle(request("/api/protected", token="wrong", ip="3.3.3.3"))
    assert first.headers["X-Cache"] == "MISS"
    assert other.headers["X-Cache"] == "MISS"
    assert bad.status_code == 401 and bad.headers["X-Cache"] == "MISS"
    # Tokens are case-sensitive, so the key must be too.
    cased = handler.handle(request("/api/protected", token="VALID-TOKEN-123", ip="3.3.3.4"))
    assert cased.status_code == 401 and cased.headers["X-Cache"] == "MISS"


def test_full_stack_still_caches_for_the_same_credential_and_for_anonymous_public_paths():
    # Regression guard: passes on old code too.
    handler = mw.create_middleware_stack(mw.ApplicationHandler())
    assert handler.handle(request("/api/protected", token="valid-token-123", ip="1.1.1.1")).headers["X-Cache"] == "MISS"
    assert handler.handle(request("/api/protected", token="valid-token-123", ip="1.1.1.1")).headers["X-Cache"] == "HIT"
    assert handler.handle(request("/api/users", ip="4.4.4.4")).headers["X-Cache"] == "MISS"
    assert handler.handle(request("/api/users", ip="4.4.4.4")).headers["X-Cache"] == "HIT"


def test_cache_key_separates_credentials_on_the_caching_middleware_alone():
    handler = mw.CachingMiddleware(mw.ApplicationHandler())
    assert handler.handle(request("/api/users", token="valid-token-123")).headers["X-Cache"] == "MISS"
    assert handler.handle(request("/api/users")).headers["X-Cache"] == "MISS"
    assert handler.handle(request("/api/users", token="valid-token-123")).headers["X-Cache"] == "HIT"
    assert handler.handle(request("/api/users")).headers["X-Cache"] == "HIT"


class _EchoHandler(mw.RequestHandler):
    """Answers 200 for any path and counts calls."""

    def __init__(self):
        self.calls = 0

    def handle(self, req):
        self.calls += 1
        return mw.HttpResponse(body="n=%d" % self.calls)


def test_cache_key_uses_the_path_and_the_whole_credential_without_ambiguity():
    echo = _EchoHandler()
    handler = mw.CachingMiddleware(echo)
    # Different paths, same credential: separate entries.
    handler.handle(request("/a", token="same"))
    assert handler.handle(request("/b", token="same")).headers["X-Cache"] == "MISS"
    # Credentials that differ only after the tenth character: separate entries.
    handler.handle(request("/a", token="aaaaaaaaaaaa1"))
    assert handler.handle(request("/a", token="aaaaaaaaaaaa2")).headers["X-Cache"] == "MISS"
    # ... or only in the middle, or only at the start.
    handler.handle(request("/a", token="aaaaa1aaaaaaaa"))
    assert handler.handle(request("/a", token="aaaaa2aaaaaaaa")).headers["X-Cache"] == "MISS"
    handler.handle(request("/a", token="1zzzzzzzzzzzzz"))
    assert handler.handle(request("/a", token="2zzzzzzzzzzzzz")).headers["X-Cache"] == "MISS"
    # Path and credential cannot be re-split: "/p" + "Bearer q" is not "/pBearer" + " q".
    one = request("/p", token="q")
    two = mw.HttpRequest("GET", "/pBearer")
    two.headers["Authorization"] = " q"
    handler.handle(one)
    assert handler.handle(two).headers["X-Cache"] == "MISS"


def test_cache_key_keeps_the_first_characters_of_the_header_and_the_case_of_the_path():
    handler = mw.CachingMiddleware(_EchoHandler())
    one = mw.HttpRequest("GET", "/a")
    one.headers["Authorization"] = "Aaaaaaa token"
    handler.handle(one)
    # Differs only in the first character, only in the seventh, only by outer whitespace.
    for other in ("Baaaaaa token", "Aaaaaab token", " Aaaaaaa token", "Aaaaaaa token "):
        two = mw.HttpRequest("GET", "/a")
        two.headers["Authorization"] = other
        assert handler.handle(two).headers["X-Cache"] == "MISS", other
    handler.handle(mw.HttpRequest("GET", "/Path"))
    assert handler.handle(mw.HttpRequest("GET", "/path")).headers["X-Cache"] == "MISS"
    # Paths that differ only in the first character, or by a trailing slash.
    handler.handle(mw.HttpRequest("GET", "/q"))
    assert handler.handle(mw.HttpRequest("GET", "x/q")).headers["X-Cache"] == "MISS"
    assert handler.handle(mw.HttpRequest("GET", "/q/")).headers["X-Cache"] == "MISS"
    assert handler.handle(mw.HttpRequest("GET", "|q")).headers["X-Cache"] == "MISS"
    assert handler.handle(mw.HttpRequest("GET", "/Path")).headers["X-Cache"] == "HIT"


def test_a_bare_token_header_does_not_share_the_entry_of_the_bearer_header():
    handler = mw.create_middleware_stack(mw.ApplicationHandler())
    first = handler.handle(request("/api/protected", token="valid-token-123", ip="1.1.1.1"))
    bare = mw.HttpRequest("GET", "/api/protected")
    bare.headers["Authorization"] = "valid-token-123"
    bare.headers["X-Client-IP"] = "2.2.2.2"
    second = handler.handle(bare)
    assert first.status_code == 200
    assert second.status_code == 401 and second.headers["X-Cache"] == "MISS"


def test_cache_key_keeps_the_query_string_and_the_whole_long_path():
    handler = mw.CachingMiddleware(_EchoHandler())
    handler.handle(mw.HttpRequest("GET", "/search?q=1"))
    assert handler.handle(mw.HttpRequest("GET", "/search?q=2")).headers["X-Cache"] == "MISS"
    assert handler.handle(mw.HttpRequest("GET", "/search")).headers["X-Cache"] == "MISS"
    assert handler.handle(mw.HttpRequest("GET", "/search?q=1")).headers["X-Cache"] == "HIT"
    handler.handle(mw.HttpRequest("GET", "/api/users/1001"))
    assert handler.handle(mw.HttpRequest("GET", "/api/users/1002")).headers["X-Cache"] == "MISS"
    assert handler.handle(mw.HttpRequest("GET", "/api/users/1001")).headers["X-Cache"] == "HIT"
    long_path = "/" + "segment/" * 12
    handler.handle(mw.HttpRequest("GET", long_path + "a"))
    assert handler.handle(mw.HttpRequest("GET", long_path + "b")).headers["X-Cache"] == "MISS"
