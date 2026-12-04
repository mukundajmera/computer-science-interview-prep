"""Tests for the v2 InnoDB simulator: the v1 behavior plus per-transaction isolation levels.
The module is loaded under its own name so these tests never exercise another version."""
import importlib.util
import os
import sys

import pytest

_PATH = os.path.join(os.path.dirname(__file__), "..", "v2-extended", "innodb_engine_simulator.py")
_spec = importlib.util.spec_from_file_location("innodb_engine_simulator_v2", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
InnoDBEngineSimulator = _module.InnoDBEngineSimulator


def make_engine():
    return InnoDBEngineSimulator()


def committed(engine, primary_key, data):
    tx = engine.start_transaction()
    engine.write(tx, primary_key, data)
    engine.commit(tx)


def test_buffer_pool_and_flush():
    engine = make_engine()
    engine.buffer_pool.capacity = 2
    tx = engine.start_transaction()
    engine.write(tx, 1, {"val": 1})
    engine.write(tx, 2, {"val": 2})
    engine.write(tx, 3, {"val": 3})  # evicts 1
    assert 1 not in engine.buffer_pool.pages
    engine.flush_dirty_pages()
    assert len(engine.buffer_pool.dirty_pages) == 0
    assert 2 in engine.disk_storage and 3 in engine.disk_storage


def test_repeatable_read_keeps_its_snapshot():
    engine = make_engine()
    committed(engine, 1, {"val": 100})
    tx = engine.start_transaction()  # default level
    assert engine.read(tx, 1) == {"val": 100}
    committed(engine, 1, {"val": 200})
    assert engine.read(tx, 1) == {"val": 100}


def test_default_isolation_is_repeatable_read():
    engine = make_engine()
    tx = engine.start_transaction()
    assert engine.transaction_isolation[tx] == "REPEATABLE READ"


def test_read_committed_sees_new_committed_values():
    engine = make_engine()
    committed(engine, 1, {"val": 100})
    tx = engine.start_transaction("READ COMMITTED")
    assert engine.read(tx, 1) == {"val": 100}
    committed(engine, 1, {"val": 200})
    assert engine.read(tx, 1) == {"val": 200}  # a fresh read sees the latest commit


def test_read_committed_sees_a_younger_committed_transaction():
    engine = make_engine()
    committed(engine, 1, {"val": 100})
    reader = engine.start_transaction("READ COMMITTED")
    younger = engine.start_transaction()
    engine.write(younger, 1, {"val": 300})
    engine.commit(younger)
    assert engine.read(reader, 1) == {"val": 300}


def test_read_committed_skips_uncommitted_writes():
    engine = make_engine()
    committed(engine, 1, {"val": 100})
    writer = engine.start_transaction()
    engine.write(writer, 1, {"val": 200})
    reader = engine.start_transaction("READ COMMITTED")
    assert engine.read(reader, 1) == {"val": 100}  # falls back to the last committed version
    assert engine.read(writer, 1) == {"val": 200}  # a transaction always sees its own writes


def test_repeatable_read_also_skips_uncommitted_writes():
    engine = make_engine()
    committed(engine, 1, {"val": 100})
    writer = engine.start_transaction()
    engine.write(writer, 1, {"val": 200})
    reader = engine.start_transaction("REPEATABLE READ")
    assert engine.read(reader, 1) == {"val": 100}


def test_unknown_isolation_level_is_rejected():
    engine = make_engine()
    with pytest.raises(ValueError):
        engine.start_transaction("SNAPSHOT")
    with pytest.raises(ValueError):
        engine.start_transaction("")
    assert engine.active_transactions == set()  # nothing was started


def test_read_of_a_missing_key_returns_none_in_both_levels():
    engine = make_engine()
    for level in ("READ COMMITTED", "REPEATABLE READ"):
        tx = engine.start_transaction(level)
        assert engine.read(tx, 42) is None


def test_rollback_restores_the_previous_version():
    engine = make_engine()
    committed(engine, 1, {"val": 100})
    tx = engine.start_transaction()
    engine.write(tx, 1, {"val": 200})
    engine.rollback(tx)
    reader = engine.start_transaction("READ COMMITTED")
    assert engine.read(reader, 1) == {"val": 100}
