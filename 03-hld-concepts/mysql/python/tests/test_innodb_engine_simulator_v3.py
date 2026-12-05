"""Tests for the v3 InnoDB simulator: the v2 behavior (including per-transaction isolation levels) plus crash recovery.
The module is loaded under its own name so these tests never exercise another version."""
import importlib.util
import os
import sys

import pytest
import time

_PATH = os.path.join(os.path.dirname(__file__), "..", "v3-optimized", "innodb_engine_simulator.py")
_spec = importlib.util.spec_from_file_location("innodb_engine_simulator_v3", _PATH)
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


def test_row_and_pool_defaults():
    row = _module.Row(7, {"a": 1})
    assert row.transaction_id == 0
    assert row.deleted is False
    assert _module.BufferPool().capacity == 10
    assert make_engine().buffer_pool.capacity == 100


def test_transaction_ids_count_up_from_one():
    engine = make_engine()
    assert (engine.start_transaction(), engine.start_transaction()) == (1, 2)


def test_buffer_pool_get_counts_as_a_use():
    pool = _module.BufferPool(2)
    pool.put(1, _module.Row(1, {}), is_dirty=False)
    pool.put(2, _module.Row(2, {}), is_dirty=False)
    pool.get(1)  # 1 is now the most recently used
    pool.put(3, _module.Row(3, {}), is_dirty=False)
    assert 1 in pool.pages and 3 in pool.pages and 2 not in pool.pages
    assert pool.get(99) is None


def test_buffer_pool_rewriting_a_key_counts_as_a_use():
    pool = _module.BufferPool(2)
    pool.put(1, _module.Row(1, {}), is_dirty=False)
    pool.put(2, _module.Row(2, {}), is_dirty=False)
    pool.put(1, _module.Row(1, {"v": 9}), is_dirty=True)
    pool.put(3, _module.Row(3, {}), is_dirty=False)
    assert 2 not in pool.pages and 1 in pool.pages


def test_evicted_pages_leave_the_dirty_set():
    pool = _module.BufferPool(2)
    pool.put(1, _module.Row(1, {}), is_dirty=True)
    pool.put(2, _module.Row(2, {}), is_dirty=True)
    pool.put(3, _module.Row(3, {}), is_dirty=True)  # evicts 1
    assert 1 not in pool.dirty_pages


def test_write_returns_true_and_logs_redo():
    engine = make_engine()
    tx = engine.start_transaction()
    assert engine.write(tx, 1, {"val": 1}) is True
    assert len(engine.redo_log.log_entries) == 1
    entry = engine.redo_log.log_entries[0]
    assert entry["tx_id"] == tx
    assert entry["operation"] == "WRITE"
    assert entry["primary_key"] == 1
    assert entry["data"] == {"val": 1}


def test_reads_fall_back_to_disk_and_cache_the_page():
    engine = make_engine()
    committed(engine, 1, {"val": 100})
    engine.flush_dirty_pages()
    engine.buffer_pool = _module.BufferPool(1)
    committed(engine, 2, {"val": 2})  # fills the pool, evicting 1
    assert 1 not in engine.buffer_pool.pages
    reader = engine.start_transaction("READ COMMITTED")
    assert engine.read(reader, 1) == {"val": 100}
    assert 1 in engine.buffer_pool.pages


def test_uncommitted_insert_is_invisible_to_both_levels():
    engine = make_engine()
    writer = engine.start_transaction()
    engine.write(writer, 9, {"val": 1})
    assert engine.read(engine.start_transaction("READ COMMITTED"), 9) is None
    assert engine.read(engine.start_transaction("REPEATABLE READ"), 9) is None


def test_rr_reader_sees_its_own_committed_version_under_an_uncommitted_writer():
    engine = make_engine()
    reader_tx = engine.start_transaction()
    engine.write(reader_tx, 1, {"val": "mine"})
    engine.commit(reader_tx)
    writer = engine.start_transaction()
    engine.write(writer, 1, {"val": "theirs"})
    assert engine.read(reader_tx, 1) == {"val": "mine"}  # boundary: old version tx == reader tx


def test_rr_reader_snapshot_ignores_a_younger_committed_version():
    engine = make_engine()
    committed(engine, 1, {"val": "v1"})
    reader = engine.start_transaction("REPEATABLE READ")
    writer = engine.start_transaction()
    engine.write(writer, 1, {"val": "v2"})
    engine.write(writer, 1, {"val": "v3"})
    engine.commit(writer)
    assert engine.read(reader, 1) == {"val": "v1"}


def test_rollback_releases_locks_marks_inactive_and_logs():
    engine = make_engine()
    committed(engine, 1, {"val": 100})
    tx = engine.start_transaction()
    engine.write(tx, 1, {"val": 200})
    engine.rollback(tx)
    assert tx not in engine.active_transactions
    assert engine.redo_log.log_entries[-1]["operation"] == "ROLLBACK_RESTORE"
    other = engine.start_transaction()
    assert engine.write(other, 1, {"val": 300}) is True  # lock was released, no timeout


def test_a_transaction_relocks_its_own_row():
    engine = make_engine()
    tx = engine.start_transaction()
    engine.write(tx, 1, {"val": 1})
    assert engine.write(tx, 1, {"val": 2}) is True  # re-entrant, no deadlock


def test_lock_conflict_times_out_with_a_deadlock_error():
    engine = make_engine()
    tx1 = engine.start_transaction()
    engine.write(tx1, 1, {"val": 1})
    tx2 = engine.start_transaction()
    start = time.time()
    with pytest.raises(Exception, match="Deadlock detected or lock timeout"):
        engine.write(tx2, 1, {"val": 2})
    assert time.time() - start >= 0.9  # a real ~1s timeout, not an early failure


def test_write_after_disk_read_miss_logs_undo():
    engine = make_engine()
    committed(engine, 1, {"val": 100})
    engine.flush_dirty_pages()
    engine.buffer_pool = _module.BufferPool(1)
    committed(engine, 2, {"val": 2})  # evicts 1 from the pool
    writer = engine.start_transaction()
    engine.write(writer, 1, {"val": 200})  # old version comes from disk
    engine.rollback(writer)
    reader = engine.start_transaction("READ COMMITTED")
    assert engine.read(reader, 1) == {"val": 100}


def test_read_committed_tx_reads_its_own_uncommitted_write():
    engine = make_engine()
    writer = engine.start_transaction("READ COMMITTED")
    engine.write(writer, 1, {"val": "mine"})
    assert engine.read(writer, 1) == {"val": "mine"}
    other = engine.start_transaction("READ COMMITTED")
    assert engine.read(other, 1) is None  # another RC tx must not see the uncommitted write


def test_rollback_marks_the_restored_page_dirty():
    engine = make_engine()
    committed(engine, 1, {"val": 0})
    engine.flush_dirty_pages()
    tx = engine.start_transaction()
    engine.write(tx, 1, {"val": 9})
    engine.flush_dirty_pages()  # the uncommitted value reaches disk in this simulator
    engine.rollback(tx)
    assert 1 in engine.buffer_pool.dirty_pages  # restored row must be dirty so a flush persists it
    engine.flush_dirty_pages()
    assert engine.disk_storage[1].data == {"val": 0}


def test_read_miss_loads_the_page_clean():
    engine = make_engine()
    committed(engine, 1, {"val": 0})
    engine.flush_dirty_pages()
    engine.buffer_pool.pages.pop(1)  # force a buffer miss
    tx = engine.start_transaction()
    assert engine.read(tx, 1) == {"val": 0}
    assert 1 in engine.buffer_pool.pages
    assert 1 not in engine.buffer_pool.dirty_pages  # a read must not dirty the page


def test_start_transaction_rejects_none_isolation():
    engine = make_engine()
    with pytest.raises(ValueError):
        engine.start_transaction(None)


def test_rc_read_of_committed_row_returns_a_copy():
    engine = make_engine()
    committed(engine, 1, {"val": 0})
    rc = engine.start_transaction("READ COMMITTED")
    result = engine.read(rc, 1)
    result["val"] = "mutated"
    assert engine.read(rc, 1) == {"val": 0}


def test_rc_read_of_undo_version_returns_a_copy():
    engine = make_engine()
    committed(engine, 1, {"val": 0})
    writer = engine.start_transaction()
    engine.write(writer, 1, {"val": 1})  # uncommitted
    rc = engine.start_transaction("READ COMMITTED")
    result = engine.read(rc, 1)
    assert result == {"val": 0}
    result["val"] = "mutated"
    assert engine.read(rc, 1) == {"val": 0}


def test_rr_read_of_committed_row_returns_a_copy():
    engine = make_engine()
    committed(engine, 1, {"val": 0})
    reader = engine.start_transaction()
    result = engine.read(reader, 1)
    result["val"] = "mutated"
    assert engine.read(reader, 1) == {"val": 0}


def test_rr_read_of_undo_version_returns_a_copy():
    engine = make_engine()
    committed(engine, 1, {"val": 0})
    reader = engine.start_transaction()
    writer = engine.start_transaction()
    engine.write(writer, 1, {"val": 1})  # younger, uncommitted
    result = engine.read(reader, 1)
    assert result == {"val": 0}
    result["val"] = "mutated"
    assert engine.read(reader, 1) == {"val": 0}


def test_write_and_redo_copy_the_callers_dict():
    engine = make_engine()
    caller = {"val": 5}
    tx = engine.start_transaction()
    engine.write(tx, 2, caller)
    caller["val"] = 999  # mutating the caller's dict must not change stored state
    assert engine.read(tx, 2) == {"val": 5}
    assert engine.redo_log.log_entries[-1]["data"] == {"val": 5}


def test_commit_appends_a_commit_record():
    engine = make_engine()
    tx = engine.start_transaction()
    engine.write(tx, 1, {"val": 1})
    engine.commit(tx)
    entry = engine.redo_log.log_entries[-1]
    assert entry["operation"] == "COMMIT" and entry["tx_id"] == tx


def test_recover_replays_committed_writes():
    engine = make_engine()
    committed(engine, 1, {"val": 1})  # never flushed
    engine.recover()
    assert engine.disk_storage[1].data == {"val": 1}
    assert len(engine.buffer_pool.pages) == 0 and len(engine.buffer_pool.dirty_pages) == 0


def test_recover_skips_uncommitted_writes():
    engine = make_engine()
    committed(engine, 1, {"val": 1})
    tx = engine.start_transaction()
    engine.write(tx, 2, {"val": 2})  # no commit
    engine.recover()
    assert 1 in engine.disk_storage and 2 not in engine.disk_storage


def test_recover_skips_rolled_back_transactions():
    engine = make_engine()
    tx = engine.start_transaction()
    engine.write(tx, 3, {"val": 3})
    engine.rollback(tx)
    engine.recover()
    assert 3 not in engine.disk_storage


def test_recover_replays_in_log_order():
    engine = make_engine()
    committed(engine, 1, {"val": "first"})
    committed(engine, 1, {"val": "second"})
    engine.recover()
    assert engine.disk_storage[1].data == {"val": "second"}


def test_recover_restores_the_committing_transaction_id():
    engine = make_engine()
    tx = engine.start_transaction()
    engine.write(tx, 1, {"val": 1})
    engine.commit(tx)
    engine.recover()
    assert engine.disk_storage[1].transaction_id == tx


def test_recover_does_not_replay_a_rollback_restore_of_committed_data():
    engine = make_engine()
    committed(engine, 1, {"val": 1})
    tx = engine.start_transaction()
    engine.write(tx, 1, {"val": 9})
    engine.rollback(tx)  # logs ROLLBACK_RESTORE for the old value
    engine.recover()
    assert engine.disk_storage[1].data == {"val": 1}


def test_commit_after_rollback_logs_no_commit_record():
    engine = make_engine()
    tx = engine.start_transaction()
    engine.write(tx, 1, {"val": 9})
    engine.rollback(tx)
    engine.commit(tx)  # tx is no longer active
    assert all(e["operation"] != "COMMIT" for e in engine.redo_log.log_entries)
    engine.recover()
    assert 1 not in engine.disk_storage


def test_double_commit_logs_one_commit_record():
    engine = make_engine()
    tx = engine.start_transaction()
    engine.write(tx, 1, {"val": 1})
    engine.commit(tx)
    engine.commit(tx)
    assert [e["operation"] for e in engine.redo_log.log_entries].count("COMMIT") == 1


def test_recover_ignores_writes_logged_after_the_commit():
    engine = make_engine()
    tx = engine.start_transaction()
    engine.write(tx, 1, {"val": 1})
    engine.commit(tx)
    engine.write(tx, 2, {"val": 2})  # tx already finished
    engine.recover()
    assert 1 in engine.disk_storage and 2 not in engine.disk_storage


def test_commit_record_uses_the_sentinel_key():
    engine = make_engine()
    tx = engine.start_transaction()
    engine.commit(tx)
    entry = engine.redo_log.log_entries[-1]
    assert entry["operation"] == "COMMIT" and entry["primary_key"] == -1 and entry["data"] == {}


def test_recovered_row_does_not_alias_the_log_entry():
    engine = make_engine()
    committed(engine, 1, {"val": 1})
    engine.recover()
    engine.disk_storage[1].data["val"] = "mutated"
    write_entry = [e for e in engine.redo_log.log_entries if e["operation"] == "WRITE"][0]
    assert write_entry["data"] == {"val": 1}


def test_recover_handles_a_commit_with_no_writes():
    engine = make_engine()
    tx = engine.start_transaction()
    engine.commit(tx)  # a COMMIT record with no WRITE entries
    engine.recover()
    assert engine.disk_storage == {}


def test_commit_of_an_unknown_transaction_logs_nothing():
    engine = make_engine()
    engine.commit(999)  # never started
    assert engine.redo_log.log_entries == []


def test_second_recover_after_mutating_the_recovered_row_is_unchanged():
    engine = make_engine()
    committed(engine, 1, {"v": 1})
    engine.recover()
    engine.disk_storage[1].data["v"] = 99
    engine.recover()
    assert engine.disk_storage[1].data == {"v": 1}
    assert engine.redo_log.log_entries[0]["data"] == {"v": 1}


def test_recover_replays_every_write_of_a_multi_write_transaction_in_order():
    engine = make_engine()
    tx = engine.start_transaction()
    engine.write(tx, 1, {"val": "a"})
    engine.write(tx, 2, {"val": "b"})
    engine.write(tx, 1, {"val": "c"})
    engine.commit(tx)
    engine.recover()
    assert engine.disk_storage[1].data == {"val": "c"}
    assert engine.disk_storage[2].data == {"val": "b"}
