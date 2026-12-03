"""Tests for the v2-variant boolean filter rule interpreter."""
from pathlib import Path
import importlib.util

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


filter_v2 = load_module("filter_v2", "python/v2-variant/boolean_filter_interpreter.py")

RECORDS = [
    {"id": 1, "role": "admin", "age": 35, "email": "alice@corp.com"},
    {"id": 2, "role": "developer", "age": 28, "email": "bob@contractor.org"},
    {"id": 3, "role": "admin", "age": 22, "email": "carol@corp.com"},
]


def test_and_with_equals_and_greater_than():
    """role == 'admin' AND age > 30 matches only the senior admin."""
    rule = filter_v2.AndExpression(
        filter_v2.EqualsExpression("role", "admin"),
        filter_v2.GreaterThanExpression("age", 30),
    )
    res = filter_v2.filter_records(RECORDS, rule)
    assert len(res) == 1
    assert res[0]["id"] == 1


def test_or_expression_matches_either_side():
    """role == 'admin' OR age > 30 matches both admins and the senior."""
    rule = filter_v2.OrExpression(
        filter_v2.EqualsExpression("role", "admin"),
        filter_v2.GreaterThanExpression("age", 30),
    )
    res = filter_v2.filter_records(RECORDS, rule)
    assert [r["id"] for r in res] == [1, 3]


def test_contains_with_not_expression():
    """email contains '@corp.com' AND NOT (role == 'developer')."""
    rule = filter_v2.AndExpression(
        filter_v2.ContainsExpression("email", "@corp.com"),
        filter_v2.NotExpression(filter_v2.EqualsExpression("role", "developer")),
    )
    res = filter_v2.filter_records(RECORDS, rule)
    assert len(res) == 2


def test_missing_field_and_null_record_do_not_match():
    """Comparisons against absent fields or None records return False, not errors."""
    greater = filter_v2.GreaterThanExpression("age", 30)
    assert greater.interpret({"role": "admin"}) is False
    assert greater.interpret(None) is False

    contains = filter_v2.ContainsExpression("email", "@corp.com")
    assert contains.interpret({"id": 9}) is False

    equals = filter_v2.EqualsExpression("role", "admin")
    assert equals.interpret(None) is False

    # Non-numeric values never satisfy a GreaterThan comparison.
    assert greater.interpret({"age": "thirty"}) is False
