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


sql_v3 = load_module("type_safe_builder_v3", "python/v3-advanced/type_safe_builder.py")
Builder = sql_v3.StagedQueryBuilder


def test_full_query_renders_all_clauses_in_order():
    query = Builder.select("id", "name").from_table("users").where("age > 18").limit(25).build()
    assert query.to_sql() == "SELECT id, name FROM users WHERE age > 18 LIMIT 25"
    assert query.columns == ("id", "name")
    assert query.table == "users"
    assert query.limit == 25


def test_optional_clauses_can_be_skipped():
    assert Builder.select("id").from_table("t").build().to_sql() == "SELECT id FROM t"
    assert (
        Builder.select("id").from_table("t").limit(5).build().to_sql()
        == "SELECT id FROM t LIMIT 5"
    )


def test_blank_inputs_are_trimmed_or_rejected():
    with pytest.raises(ValueError):
        Builder.select()
    with pytest.raises(ValueError):
        Builder.select("  ", "")
    with pytest.raises(ValueError):
        Builder.select("id").from_table("   ")
    query = Builder.select(" id ", "").from_table(" users ").where("   ").build()
    assert query.columns == ("id",)
    assert query.to_sql() == "SELECT id FROM users"


def test_limit_must_be_positive_including_zero():
    stage = Builder.select("id").from_table("t")
    for bad in (0, -1):
        with pytest.raises(ValueError):
            stage.limit(bad)


def test_where_condition_is_trimmed_and_columns_are_immutable():
    query = Builder.select("a").from_table("t").where("  x = 1  ").build()
    assert query.to_sql() == "SELECT a FROM t WHERE x = 1"
    with pytest.raises(TypeError):
        query.columns[0] = "b"
