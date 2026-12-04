"""Tests for the v3-advanced script evaluator with variables, functions and memoization."""
from pathlib import Path
import importlib.util
import pytest

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


script_v3 = load_module("script_v3", "python/v3-advanced/script_evaluator.py")


def build_ctx():
    ctx = script_v3.ExecutionContext()
    ctx.set_variable("x", 10.0)
    ctx.set_variable("y", 4.0)
    return ctx


def test_formula_with_variables_and_function_call():
    """max(x * 2, y + 20) evaluates to 24.0 with x=10, y=4."""
    ctx = build_ctx()
    formula = script_v3.FunctionCall("max", [
        script_v3.BinaryOperation(script_v3.VariableReference("x"), "*", script_v3.NumberLiteral(2.0)),
        script_v3.BinaryOperation(script_v3.VariableReference("y"), "+", script_v3.NumberLiteral(20.0)),
    ])
    assert formula.evaluate(ctx) == 24.0


def test_memoized_expression_avoids_reevaluation():
    """A memoized expression evaluates its inner tree only once."""
    ctx = build_ctx()
    formula = script_v3.FunctionCall("max", [
        script_v3.BinaryOperation(script_v3.VariableReference("x"), "*", script_v3.NumberLiteral(2.0)),
        script_v3.BinaryOperation(script_v3.VariableReference("y"), "+", script_v3.NumberLiteral(20.0)),
    ])
    memo = script_v3.MemoizedExpression(formula)

    memo.evaluate(ctx)
    count_after_first = ctx.evaluation_count
    assert count_after_first > 0

    assert memo.evaluate(ctx) == 24.0
    # Second evaluation was served from the memo cache.
    assert ctx.evaluation_count == count_after_first


def test_set_variable_invalidates_memo_cache():
    """Changing a variable clears the cache so results stay correct."""
    ctx = build_ctx()
    expr = script_v3.MemoizedExpression(
        script_v3.BinaryOperation(script_v3.VariableReference("x"), "*", script_v3.NumberLiteral(2.0))
    )
    assert expr.evaluate(ctx) == 20.0

    ctx.set_variable("x", 100.0)
    assert expr.evaluate(ctx) == 200.0


def test_division_by_zero_raises():
    ctx = build_ctx()
    div_zero = script_v3.BinaryOperation(
        script_v3.NumberLiteral(10.0), "/", script_v3.NumberLiteral(0.0)
    )
    with pytest.raises(ZeroDivisionError):
        div_zero.evaluate(ctx)


def test_undefined_variable_and_unknown_function_raise():
    ctx = build_ctx()
    with pytest.raises(ValueError):
        script_v3.VariableReference("missing").evaluate(ctx)
    with pytest.raises(ValueError):
        script_v3.FunctionCall("nosuchfn", [script_v3.NumberLiteral(1.0)]).evaluate(ctx)
