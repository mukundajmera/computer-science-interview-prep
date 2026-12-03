import os
import sys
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


interp_v1 = load_module("interp_v1", "python/v1-basic/interpreter_demo.py")


def test_individual_expressions():
    n4 = interp_v1.NumberExpression(4)
    n2 = interp_v1.NumberExpression(2)

    assert n4.interpret() == 4
    assert interp_v1.AddExpression(n4, n2).interpret() == 6
    assert interp_v1.SubtractExpression(n4, n2).interpret() == 2
    assert interp_v1.MultiplyExpression(n4, n2).interpret() == 8


def test_expression_parser_evaluation():
    parser = interp_v1.ExpressionParser()

    assert parser.parse("3 4 +").interpret() == 7
    assert parser.parse("10 5 -").interpret() == 5
    assert parser.parse("6 7 *").interpret() == 42
    assert parser.parse("3 4 + 5 *").interpret() == 35
    assert parser.parse("10 2 3 + *").interpret() == 50


def test_parser_raises_on_invalid_operator():
    parser = interp_v1.ExpressionParser()
    with pytest.raises(ValueError):
        parser.parse("3 4 /")
