"""Tests for the v2-variant HTTP middleware pipeline (auth, rate limit, sanitization)."""
from pathlib import Path
import importlib.util

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


middleware_v2 = load_module("middleware_v2", "python/v2-variant/middleware_pipeline.py")


def build_pipeline(max_per_minute=2):
    pipeline = middleware_v2.AuthMiddleware()
    pipeline.link_with(middleware_v2.RateLimitMiddleware(max_per_minute)).link_with(
        middleware_v2.SanitizationMiddleware()
    )
    return pipeline


def test_valid_request_passes_full_pipeline():
    pipeline = build_pipeline()
    req = middleware_v2.HttpRequest("/api/users", "Bearer valid_key", "valid payload", "10.0.0.1")
    res = pipeline.handle(req)
    assert res.status_code == 200
    assert res.is_success is True


def test_missing_or_malformed_token_short_circuits_with_401():
    pipeline = build_pipeline()
    no_token = pipeline.handle(middleware_v2.HttpRequest("/api/users", None, "payload", "10.0.0.2"))
    assert no_token.status_code == 401
    assert no_token.is_success is False

    bad_scheme = pipeline.handle(
        middleware_v2.HttpRequest("/api/users", "Basic abc123", "payload", "10.0.0.3")
    )
    assert bad_scheme.status_code == 401


def test_script_tag_body_rejected_with_400():
    pipeline = build_pipeline()
    req = middleware_v2.HttpRequest("/api/users", "Bearer valid_key", "<script>bad</script>", "10.0.0.4")
    res = pipeline.handle(req)
    assert res.status_code == 400
    assert res.is_success is False


def test_rate_limit_trips_after_max_and_is_tracked_per_ip():
    pipeline = build_pipeline(max_per_minute=2)
    req = middleware_v2.HttpRequest("/api/users", "Bearer valid_key", "ok", "192.168.1.1")
    assert pipeline.handle(req).status_code == 200
    assert pipeline.handle(req).status_code == 200
    # Third request from the same IP exceeds the limit.
    assert pipeline.handle(req).status_code == 429

    # A different IP has its own counter and is unaffected.
    other = middleware_v2.HttpRequest("/api/users", "Bearer valid_key", "ok", "192.168.1.2")
    assert pipeline.handle(other).status_code == 200
