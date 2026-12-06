import importlib.util
import os
import random

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, "..", "v3-optimized", "transactional_engine.py")
_SPEC = importlib.util.spec_from_file_location("transactional_engine_v3", _PATH)
v3 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v3)
Column, Table, Database = v3.Column, v3.Table, v3.Database


def _db(n=4):
    db = Database()
    db.create_table(Table("acct", [Column("id", int, primary_key=True), Column("owner", str, unique=True),
                                   Column("bal", int)]))
    for i in range(n):
        db.insert("acct", {"id": i, "owner": "o%d" % i, "bal": 100})
    return db


def test_commit_keeps_changes():
    db = _db()
    db.begin()
    assert db.in_transaction is True
    db.update("acct", lambda r: r["id"] == 0, {"bal": 50})
    db.commit()
    assert db.in_transaction is False
    assert db.select("acct", lambda r: r["id"] == 0)[0]["bal"] == 50
    with pytest.raises(RuntimeError, match="No active transaction"):
        db.rollback()


def test_rollback_restores_rows_and_order():
    db = _db()
    before = db.select("acct")
    db.begin()
    db.delete("acct", lambda r: r["id"] in (1, 2))
    db.update("acct", lambda r: True, {"bal": 0})
    db.insert("acct", {"id": 9, "owner": "o9", "bal": 1})
    db.delete("acct", lambda r: r["id"] == 0)
    assert [r["id"] for r in db.select("acct")] == [3, 9]
    db.rollback()
    assert db.in_transaction is False
    assert db.select("acct") == before
    assert [r["id"] for r in db.select("acct")] == [0, 1, 2, 3]


def test_rollback_frees_unique_values():
    db = _db(1)
    db.begin()
    db.insert("acct", {"id": 5, "owner": "new", "bal": 1})
    db.rollback()
    db.insert("acct", {"id": 5, "owner": "new", "bal": 2})
    assert db.select("acct", lambda r: r["id"] == 5)[0]["bal"] == 2


def test_begin_twice_and_commit_without_begin_fail():
    db = _db(1)
    with pytest.raises(RuntimeError, match="No active transaction"):
        db.commit()
    db.begin()
    with pytest.raises(RuntimeError, match="Transaction already active"):
        db.begin()
    db.commit()
    db.begin()
    db.rollback()


def test_failed_statement_is_atomic_outside_a_transaction():
    db = _db()
    with pytest.raises(ValueError, match="Unique constraint failed for column 'owner'"):
        db.update("acct", lambda r: True, {"owner": "same"})
    assert [r["owner"] for r in db.select("acct")] == ["o0", "o1", "o2", "o3"]


def test_failed_statement_inside_transaction_keeps_earlier_work():
    db = _db()
    db.begin()
    db.update("acct", lambda r: r["id"] == 0, {"bal": 7})
    with pytest.raises(ValueError):
        db.update("acct", lambda r: True, {"owner": "same"})
    assert [r["owner"] for r in db.select("acct")] == ["o0", "o1", "o2", "o3"]
    assert db.select("acct")[0]["bal"] == 7
    db.commit()
    assert db.select("acct")[0]["bal"] == 7


def test_failed_insert_validation_messages():
    db = _db(1)
    with pytest.raises(ValueError, match="Primary key 'id' cannot be null"):
        db.insert("acct", {"owner": "x"})
    with pytest.raises(ValueError, match="expects int, got str"):
        db.insert("acct", {"id": "1"})
    with pytest.raises(ValueError, match="Unique constraint failed for column 'id'"):
        db.insert("acct", {"id": 0, "owner": "z"})
    assert len(db.select("acct")) == 1


def test_savepoints():
    db = _db()
    db.begin()
    db.update("acct", lambda r: r["id"] == 0, {"bal": 1})
    db.savepoint("a")
    db.update("acct", lambda r: r["id"] == 0, {"bal": 2})
    db.savepoint("b")
    db.delete("acct", lambda r: r["id"] == 3)
    db.rollback_to("a")
    assert db.select("acct")[0]["bal"] == 1
    assert len(db.select("acct")) == 4
    with pytest.raises(KeyError, match="Unknown savepoint 'b'"):
        db.rollback_to("b")
    db.update("acct", lambda r: r["id"] == 0, {"bal": 3})
    db.rollback_to("a")  # the savepoint stays usable
    assert db.select("acct")[0]["bal"] == 1
    db.commit()
    assert db.select("acct")[0]["bal"] == 1


def test_savepoint_needs_transaction():
    db = _db(1)
    with pytest.raises(RuntimeError, match="No active transaction"):
        db.savepoint("a")
    with pytest.raises(RuntimeError, match="No active transaction"):
        db.rollback_to("a")


def test_new_transaction_does_not_see_old_savepoints():
    db = _db(1)
    db.begin()
    db.savepoint("a")
    db.commit()
    db.begin()
    with pytest.raises(KeyError):
        db.rollback_to("a")


def test_same_named_savepoint_rolls_back_to_latest():
    db = _db()
    db.begin()
    db.savepoint("s")
    db.update("acct", lambda r: r["id"] == 0, {"bal": 1})
    db.savepoint("s")
    db.update("acct", lambda r: r["id"] == 0, {"bal": 2})
    db.rollback_to("s")
    assert db.select("acct")[0]["bal"] == 1


def test_select_returns_copies_and_duplicate_rows_roll_back_by_identity():
    db = Database()
    db.create_table(Table("t", [Column("v", int)]))
    db.insert("t", {"v": 1})
    db.begin()
    db.insert("t", {"v": 1})
    db.select("t")[0]["v"] = 99
    db.rollback()
    assert db.select("t") == [{"v": 1}]


def test_fuzz_rollback_restores_snapshot():
    rng = random.Random(11)
    db = _db(6)
    for _ in range(60):
        snap = db.select("acct")
        db.begin()
        for _ in range(rng.randint(1, 6)):
            k = rng.randint(0, 12)
            op = rng.choice(["ins", "upd", "del", "sp"])
            try:
                if op == "ins":
                    db.insert("acct", {"id": k, "owner": "o%d" % rng.randint(0, 12), "bal": rng.randint(0, 9)})
                elif op == "upd":
                    db.update("acct", lambda r: r["id"] <= k, {"bal": rng.randint(0, 9), "owner": "o%d" % rng.randint(0, 12)})
                elif op == "del":
                    db.delete("acct", lambda r: r["id"] % 5 == k % 5)
                else:
                    db.savepoint("p")
            except ValueError:
                pass
        db.rollback()
        assert db.select("acct") == snap


def test_null_unique_values_do_not_collide():
    db = _db(0)
    db.insert("acct", {"id": 1, "owner": None})
    db.insert("acct", {"id": 2, "owner": None})
    db.update("acct", lambda r: True, {"owner": None})
    assert [r["owner"] for r in db.select("acct")] == [None, None]


def test_update_cannot_null_a_primary_key():
    db = _db(2)
    with pytest.raises(ValueError, match="Primary key 'id' cannot be null"):
        db.update("acct", lambda r: r["id"] == 1, {"id": None})
    assert [r["id"] for r in db.select("acct")] == [0, 1]


def test_rollback_removes_keys_an_update_added():
    db = _db(1)
    before = db.select("acct")
    db.begin()
    db.update("acct", lambda r: True, {"extra": 1})
    assert db.select("acct")[0]["extra"] == 1
    db.rollback()
    assert db.select("acct") == before
    assert "extra" not in db.select("acct")[0]


def test_savepoint_marks_stay_aligned_after_rollback_to():
    db = _db(1)
    bal = lambda: db.select("acct")[0]["bal"]
    db.begin()
    db.update("acct", lambda r: True, {"bal": 1})
    db.savepoint("a")
    db.update("acct", lambda r: True, {"bal": 2})
    db.savepoint("b")
    db.rollback_to("a")
    db.update("acct", lambda r: True, {"bal": 3})
    db.update("acct", lambda r: True, {"bal": 4})
    db.savepoint("c")
    db.update("acct", lambda r: True, {"bal": 5})
    db.rollback_to("c")
    assert bal() == 4


def test_savepoints_from_an_ended_transaction_leave_no_marks_behind():
    db = _db(1)
    db.begin()
    db.update("acct", lambda r: True, {"bal": 1})
    db.savepoint("x")
    db.commit()
    db.begin()
    db.update("acct", lambda r: True, {"bal": 2})
    db.update("acct", lambda r: True, {"bal": 3})
    db.savepoint("a")
    db.update("acct", lambda r: True, {"bal": 4})
    db.rollback_to("a")
    assert db.select("acct")[0]["bal"] == 3


def test_null_in_one_unique_column_does_not_skip_the_next_one():
    db = Database()
    db.create_table(Table("t", [Column("id", int, primary_key=True), Column("a", str, unique=True),
                                Column("b", str, unique=True)]))
    db.insert("t", {"id": 0, "a": "p", "b": "x"})
    db.insert("t", {"id": 1, "a": "q", "b": "y"})
    before = db.select("t")
    with pytest.raises(ValueError, match="Unique constraint failed for column 'b'"):
        db.update("t", lambda r: r["id"] == 0, {"a": None, "b": "y"})
    assert db.select("t") == before


def test_primary_key_alone_is_unique():
    db = Database()
    db.create_table(Table("t", [Column("id", int, primary_key=True), Column("v", int)]))
    db.insert("t", {"id": 1, "v": 1})
    with pytest.raises(ValueError, match="Unique constraint failed for column 'id'"):
        db.insert("t", {"id": 1, "v": 2})
    db.insert("t", {"id": 2, "v": 1})


def test_any_error_in_a_statement_restores_earlier_rows():
    db = _db()
    before = db.select("acct")

    def boom(row):
        return 1 // (row["id"] - 1) != 0  # ZeroDivisionError on id 1, after id 0 was changed

    with pytest.raises(ZeroDivisionError):
        db.update("acct", boom, {"bal": 0})
    assert db.select("acct") == before
    db.begin()
    with pytest.raises(ZeroDivisionError):
        db.update("acct", boom, {"bal": 0})
    db.rollback()
    assert db.select("acct") == before


def test_rollback_to_the_same_savepoint_twice_and_to_an_older_one():
    db = _db(1)
    bal = lambda: db.select("acct")[0]["bal"]
    db.begin()
    db.update("acct", lambda r: True, {"bal": 1})
    db.savepoint("a")
    db.update("acct", lambda r: True, {"bal": 2})
    db.savepoint("b")
    db.update("acct", lambda r: True, {"bal": 3})
    db.rollback_to("b")
    assert bal() == 2
    db.update("acct", lambda r: True, {"bal": 4})
    db.rollback_to("b")
    assert bal() == 2
    db.rollback_to("a")
    assert bal() == 1
    with pytest.raises(KeyError, match="Unknown savepoint 'b'"):
        db.rollback_to("b")
    db.rollback_to("a")
    db.rollback()
    assert bal() == 100
