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


db_v2 = load_module("database_factory_v2", "python/v2-variant/database_factory.py")


def test_postgres_family_is_dialect_coherent():
    factory = db_v2.PostgresFactory()
    conn = factory.create_connection()
    assert conn.get_dialect() == "POSTGRESQL"
    assert conn.is_open() is False
    conn.open()
    assert conn.is_open() is True
    assert factory.create_command().execute("SELECT 1") == "[PostgreSQL Executed]: SELECT 1"


def test_mysql_family_is_dialect_coherent():
    factory = db_v2.MySqlFactory()
    assert factory.create_connection().get_dialect() == "MYSQL"
    assert factory.create_command().execute("SELECT 1") == "[MySQL Executed]: SELECT 1"


@pytest.mark.parametrize("factory_name", ["PostgresFactory", "MySqlFactory"])
def test_transaction_commit_and_rollback_end_the_transaction(factory_name):
    tx = getattr(db_v2, factory_name)().create_transaction()
    assert tx.is_active() is False
    tx.begin()
    assert tx.is_active() is True
    tx.commit()
    assert tx.is_active() is False
    tx.begin()
    tx.rollback()
    assert tx.is_active() is False


def test_factories_return_fresh_independent_products():
    factory = db_v2.PostgresFactory()
    first = factory.create_connection()
    second = factory.create_connection()
    first.open()
    assert first is not second
    assert second.is_open() is False


def test_abstract_factory_cannot_be_instantiated():
    with pytest.raises(TypeError):
        db_v2.DatabaseFactory()
