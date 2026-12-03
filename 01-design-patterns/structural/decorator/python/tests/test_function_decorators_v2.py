import importlib.util
from pathlib import Path

import pytest

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


fd = load_module("function_decorators_v2", "python/v2-pythonic/function_decorators.py")


def test_cached_calls_the_function_once_per_argument_tuple():
    calls = []

    @fd.cached
    def double(n):
        calls.append(n)
        return n * 2

    assert double(5) == 10
    assert double(5) == 10
    assert double(6) == 12
    assert calls == [5, 6]


def test_wraps_preserves_name_and_docstring():
    @fd.logged
    @fd.timed
    def documented():
        """doc text"""
        return 1

    assert documented.__name__ == "documented"
    assert documented.__doc__ == "doc text"
    assert documented() == 1


def test_logged_prints_call_and_return(capsys):
    @fd.logged
    def add(a, b):
        return a + b

    assert add(1, 2) == 3
    out = capsys.readouterr().out
    assert "[LOG] Calling add" in out and "[LOG] add returned 3" in out


def test_validate_types_accepts_valid_and_rejects_invalid_arguments():
    @fd.validate_types(str, int)
    def repeat(s, times):
        return s * times

    assert repeat("Hi", 3) == "HiHiHi"
    with pytest.raises(TypeError, match="Argument 0 must be str, got int"):
        repeat(123, "three")


def test_validate_types_only_checks_positional_arguments():
    @fd.validate_types(int)
    def echo(value):
        return value

    assert echo(value="not an int") == "not an int"


def test_count_calls_counts_each_call_and_keeps_result():
    @fd.CountCalls
    def hello():
        return "result"

    assert hello() == "result"
    hello()
    hello()
    assert hello.count == 3


def test_retry_returns_after_transient_failures():
    attempts = []

    @fd.retry(max_attempts=3, delay=0)
    def flaky():
        attempts.append(1)
        if len(attempts) < 3:
            raise ValueError("not yet")
        return "ok"

    assert flaky() == "ok"
    assert len(attempts) == 3


def test_retry_raises_the_last_error_after_max_attempts():
    attempts = []

    @fd.retry(max_attempts=2, delay=0)
    def always_fails():
        attempts.append(1)
        raise ValueError("boom %d" % len(attempts))

    with pytest.raises(ValueError, match="boom 2"):
        always_fails()
    assert len(attempts) == 2


def test_deprecated_warns_and_still_runs():
    @fd.Deprecated("use new_api")
    def old_api():
        return 42

    with pytest.warns(DeprecationWarning, match="old_api is deprecated. use new_api"):
        assert old_api() == 42


def test_stacked_decorators_apply_outermost_first(capsys):
    assert fd.complex_calculation(2, 5) == 32
    out = capsys.readouterr().out
    assert "[LOG] Calling complex_calculation" in out
