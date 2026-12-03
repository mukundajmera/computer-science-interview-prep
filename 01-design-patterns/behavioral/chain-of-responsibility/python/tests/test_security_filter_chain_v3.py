"""Tests for the v3-advanced priority-ordered security filter chain."""
from pathlib import Path
import importlib.util

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


security_v3 = load_module("security_v3", "python/v3-advanced/security_filter_chain.py")


def build_chain(required_role="ADMIN"):
    chain = security_v3.SecurityFilterChain()
    # Insert in reverse priority order; the chain must re-sort by order.
    chain.add_filter(security_v3.RoleValidationFilter(required_role))
    chain.add_filter(security_v3.BlacklistFilter())
    return chain


def test_filters_run_in_priority_order_and_all_pass_returns_true():
    chain = build_chain()
    ctx = security_v3.SecurityContext("alice", ["ADMIN", "DEV"])
    assert chain.execute(ctx) is True
    # BlacklistFilter (order 10) must audit before RoleValidationFilter (order 20),
    # even though it was added second.
    assert "not in blacklist" in ctx.audit_trail[0]
    assert "Role verified" in ctx.audit_trail[1]
    assert all("PASSED" in entry for entry in ctx.audit_trail)


def test_blacklisted_user_is_blocked_and_short_circuits():
    chain = build_chain()
    ctx = security_v3.SecurityContext("banned_user_1", ["ADMIN"])
    assert chain.execute(ctx) is False
    assert any("BLOCKED: User is blacklisted" in entry for entry in ctx.audit_trail)
    # The block short-circuits: the role filter never runs.
    assert len(ctx.audit_trail) == 1


def test_missing_required_role_is_blocked():
    chain = build_chain(required_role="ADMIN")
    ctx = security_v3.SecurityContext("bob", ["GUEST"])
    assert chain.execute(ctx) is False
    assert any("Missing required role: ADMIN" in entry for entry in ctx.audit_trail)


def test_empty_chain_allows_everything():
    chain = security_v3.SecurityFilterChain()
    ctx = security_v3.SecurityContext("banned_user_1", [])
    assert chain.execute(ctx) is True
    assert ctx.audit_trail == []
