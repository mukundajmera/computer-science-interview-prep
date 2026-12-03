import importlib.util
from pathlib import Path

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


ast_v3 = load_module("code_metrics_visitor_v3", "python/v3-advanced/code_metrics_visitor.py")


def build_function():
    return ast_v3.FunctionDef("handle_request", ["req"], [
        ast_v3.Assignment("user", "req.get_user()"),
        ast_v3.IfStatement(
            "user is None",
            then_branch=[ast_v3.CallExpression("log_error", ["Unauthorized"])],
            else_branch=[
                ast_v3.LoopStatement(
                    "while", body=[ast_v3.CallExpression("eval", ["req.code"])]
                )
            ],
        ),
    ])


def test_metrics_count_functions_statements_and_complexity():
    metrics = ast_v3.MetricsVisitor()
    build_function().accept(metrics)
    assert metrics.function_count == 1
    # Complexity: 1 (function) + 1 (if) + 1 (loop) = 3
    assert metrics.cyclomatic_complexity == 3
    # Statements: assignment, if, call, loop, call = 5
    assert metrics.statement_count == 5


def test_security_visitor_flags_only_dangerous_calls():
    security = ast_v3.SecurityAuditVisitor()
    build_function().accept(security)
    assert len(security.security_alerts) == 1
    assert "eval" in security.security_alerts[0]
    assert "req.code" in security.security_alerts[0]


def test_both_if_branches_are_traversed():
    tree = ast_v3.IfStatement(
        "c",
        then_branch=[ast_v3.CallExpression("exec", ["a"])],
        else_branch=[ast_v3.CallExpression("system", ["b"])],
    )
    security = ast_v3.SecurityAuditVisitor()
    tree.accept(security)
    assert len(security.security_alerts) == 2


def test_empty_function_and_safe_code_have_no_alerts():
    metrics = ast_v3.MetricsVisitor()
    security = ast_v3.SecurityAuditVisitor()
    empty = ast_v3.FunctionDef("noop")
    empty.accept(metrics)
    empty.accept(security)
    assert (metrics.function_count, metrics.statement_count) == (1, 0)
    assert metrics.cyclomatic_complexity == 1
    assert security.security_alerts == []


def test_two_visitors_over_one_tree_do_not_share_state():
    first = ast_v3.MetricsVisitor()
    second = ast_v3.MetricsVisitor()
    tree = build_function()
    tree.accept(first)
    assert second.function_count == 0
    tree.accept(second)
    assert first.cyclomatic_complexity == second.cyclomatic_complexity == 3
