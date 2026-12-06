import importlib.util
import os
import random

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, "..", "v2-extended", "indexed_query_engine.py")
_SPEC = importlib.util.spec_from_file_location("indexed_query_engine_v2", _PATH)
v2 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v2)
Column, Table, Database = v2.Column, v2.Table, v2.Database


def _db(n=6):
    db = Database()
    db.create_table(Table("users", [
        Column("id", int, primary_key=True), Column("email", str, unique=True),
        Column("city", str), Column("age", int)]))
    for i in range(n):
        db.insert("users", {"id": i, "email": "u%d@x" % i, "city": "A" if i % 2 else "B", "age": 20 + i})
    return db


def test_index_lookup_scans_only_matches_and_keeps_scan_order():
    db = _db()
    t = db.tables["users"]
    scan = db.select_eq("users", "city", "A")
    assert t.rows_scanned == 6
    db.create_index("users", "city")
    t.rows_scanned = 0
    assert db.select_eq("users", "city", "A") == scan
    assert [r["id"] for r in scan] == [1, 3, 5]
    assert t.rows_scanned == 3
    t.rows_scanned = 0
    assert db.select_eq("users", "city", "Z") == []
    assert t.rows_scanned == 0


def test_unique_index_lookup_is_single_row():
    db = _db()
    t = db.tables["users"]
    t.rows_scanned = 0
    assert db.select_eq("users", "id", 4) == [{"id": 4, "email": "u4@x", "city": "B", "age": 24}]
    assert t.rows_scanned == 1


def test_index_maintained_on_update_and_delete():
    db = _db()
    db.create_index("users", "city")
    db.update("users", lambda r: r["id"] == 1, {"city": "B"})
    assert [r["id"] for r in db.select_eq("users", "city", "B")] == [0, 1, 2, 4]
    assert [r["id"] for r in db.select_eq("users", "city", "A")] == [3, 5]
    db.delete("users", lambda r: r["id"] in (3, 5))
    assert db.select_eq("users", "city", "A") == []
    assert "A" not in db.tables["users"].indexes["city"]


def test_create_index_on_existing_rows_and_idempotent():
    db = _db()
    db.create_index("users", "age")
    idx = db.tables["users"].indexes["age"]
    assert idx[22] == {2}
    db.create_index("users", "age")
    assert db.tables["users"].indexes["age"] is idx
    with pytest.raises(ValueError, match="Unknown column 'nope'"):
        db.create_index("users", "nope")
    with pytest.raises(ValueError, match="Unknown column 'nope'"):
        db.select_eq("users", "nope", 1)


def test_drop_index():
    db = _db()
    db.create_index("users", "city")
    db.tables["users"].drop_index("city")
    assert "city" not in db.tables["users"].indexes
    db.tables["users"].drop_index("city")
    with pytest.raises(ValueError, match="Cannot drop index on unique column 'email'"):
        db.tables["users"].drop_index("email")


def test_constraints_use_the_index():
    db = _db(2)
    with pytest.raises(ValueError, match="Unique constraint failed for column 'email'"):
        db.insert("users", {"id": 9, "email": "u0@x"})
    with pytest.raises(ValueError, match="Primary key 'id' cannot be null"):
        db.insert("users", {"email": "n@x"})
    with pytest.raises(ValueError, match="expects int, got str"):
        db.insert("users", {"id": "9"})
    db.insert("users", {"id": 7, "email": None})
    db.insert("users", {"id": 8, "email": None})
    # Updating a row to its own value is fine; stealing another row's value is not.
    db.update("users", lambda r: r["id"] == 0, {"email": "u0@x"})
    with pytest.raises(ValueError, match="Unique constraint failed"):
        db.update("users", lambda r: r["id"] == 0, {"email": "u1@x"})
    assert db.select_eq("users", "email", "u0@x")[0]["id"] == 0
    assert [r["id"] for r in db.select_eq("users", "email", "u1@x")] == [1]


def test_failed_insert_leaves_no_trace():
    db = _db(2)
    with pytest.raises(ValueError):
        db.insert("users", {"id": 5, "email": "u0@x"})
    t = db.tables["users"]
    assert len(t.rows) == 2 and t.next_id == 2
    assert 5 not in t.indexes["id"]


def test_select_returns_copies():
    db = _db(1)
    db.select_eq("users", "id", 0)[0]["city"] = "HACK"
    db.select("users")[0]["city"] = "HACK"
    assert db.select_eq("users", "id", 0)[0]["city"] == "B"


def test_index_join_matches_nested_loop_and_probes():
    db = Database()
    db.create_table(Table("o", [Column("id", int, primary_key=True), Column("uid", int)]))
    db.create_table(Table("u", [Column("id", int, primary_key=True), Column("n", str)]))
    for i in range(3):
        db.insert("u", {"id": i, "n": "n%d" % i})
    for i, uid in enumerate([2, 0, 2, 9]):
        db.insert("o", {"id": i, "uid": uid})
    out = db.index_join("o", "u", "uid", "id")
    assert [(r["o.id"], r["u.n"]) for r in out] == [(0, "n2"), (1, "n0"), (2, "n2")]
    assert set(out[0]) == {"o.id", "o.uid", "u.id", "u.n"}
    assert db.tables["u"].rows_scanned == 3


def test_fuzz_index_equals_scan():
    rng = random.Random(7)
    db = _db(0)
    db.create_index("users", "city")
    db.create_index("users", "age")
    nxt = 0
    for _ in range(300):
        op = rng.choice(["ins", "ins", "upd", "del"])
        if op == "ins":
            try:
                db.insert("users", {"id": nxt, "email": "e%d" % rng.randint(0, 40),
                                    "city": rng.choice("ABC"), "age": rng.randint(18, 22)})
            except ValueError:
                pass
            nxt += 1
        elif op == "upd":
            k = rng.randint(0, nxt)
            try:
                db.update("users", lambda r: r["id"] == k, {"city": rng.choice("ABC"), "age": rng.randint(18, 22)})
            except ValueError:
                pass
        else:
            k = rng.randint(0, nxt)
            db.delete("users", lambda r: r["id"] % 7 == k % 7 and r["id"] <= k)
        for col, vals in (("city", "ABC"), ("age", range(18, 23)), ("id", range(0, 5))):
            for v in vals:
                assert db.select_eq("users", col, v) == db.select("users", lambda r: r[col] == v)


def test_index_join_builds_missing_index_on_right_column():
    db = _db(4)
    db.create_table(Table("t", [Column("k", int, primary_key=True), Column("city", str)]))
    db.insert("t", {"k": 1, "city": "A"})
    db.insert("t", {"k": 2, "city": "B"})
    assert "city" not in db.tables["users"].indexes
    db.tables["users"].rows_scanned = 0
    out = db.index_join("t", "users", "city", "city")
    assert "city" in db.tables["users"].indexes
    assert [(r["t.k"], r["users.id"]) for r in out] == [(1, 1), (1, 3), (2, 0), (2, 2)]
    # 2 probes return 2 rows each; a scan fallback would touch 4 rows per probe.
    assert db.tables["users"].rows_scanned == 4


def test_update_cannot_null_a_primary_key():
    db = _db(2)
    with pytest.raises(ValueError, match="Primary key 'id' cannot be null"):
        db.update("users", lambda r: r["id"] == 1, {"id": None})
    assert db.select_eq("users", "email", "u1@x")[0]["id"] == 1
    assert [r["id"] for r in db.select("users")] == [0, 1]


def test_null_in_one_unique_column_does_not_skip_the_next_one():
    db = Database()
    db.create_table(Table("t", [Column("id", int, primary_key=True), Column("a", str, unique=True),
                                Column("b", str, unique=True)]))
    db.insert("t", {"id": 1, "a": "x", "b": "y"})
    with pytest.raises(ValueError, match="Unique constraint failed for column 'b'"):
        db.insert("t", {"id": 2, "a": None, "b": "y"})
    assert len(db.select("t")) == 1


def test_selective_delete_keeps_the_other_rows():
    db = _db(5)
    db.delete("users", lambda r: r["id"] in (1, 3))
    assert [r["id"] for r in db.select("users")] == [0, 2, 4]
    assert [r["id"] for r in db.select_eq("users", "email", "u2@x")] == [2]
    assert db.select_eq("users", "email", "u1@x") == []


def test_primary_key_alone_gets_an_index():
    db = Database()
    db.create_table(Table("t", [Column("id", int, primary_key=True), Column("v", int)]))
    assert "id" in db.tables["t"].indexes
    assert "v" not in db.tables["t"].indexes


def test_join_does_not_match_null_keys_to_null_keys_like_sql():
    # SQL never matches NULL = NULL, so only the non-null keys (5 = 5) join.
    db = Database()
    db.create_table(Table("a", [Column("id", int, primary_key=True), Column("k", int)]))
    db.create_table(Table("b", [Column("id", int, primary_key=True), Column("k", int)]))
    db.insert("a", {"id": 1, "k": None})
    db.insert("a", {"id": 2, "k": 5})
    db.insert("b", {"id": 10, "k": None})
    db.insert("b", {"id": 11, "k": 5})
    out = db.index_join("a", "b", "k", "k")
    assert [(r["a.id"], r["b.id"]) for r in out] == [(2, 11)]


def test_index_join_null_keys_match_nothing():
    db = Database()
    db.create_table(Table("o", [Column("id", int, primary_key=True), Column("uid", int)]))
    db.create_table(Table("u", [Column("id", int, primary_key=True), Column("code", int)]))
    for i, uid in [(1, 10), (2, None), (3, 99)]:
        db.insert("o", {"id": i, "uid": uid})
    for i, code in [(10, 1), (11, None), (12, None)]:
        db.insert("u", {"id": i, "code": code})
    # Hand-worked: only o.id 1 has a key (10) and it matches u.id 10; nulls on both sides match nothing.
    assert [(r["o.id"], r["u.id"]) for r in db.index_join("o", "u", "uid", "id")] == [(1, 10)]
    assert db.index_join("o", "u", "uid", "code") == []


def test_index_join_non_null_keys_still_match_when_right_side_has_nulls():
    db = Database()
    db.create_table(Table("o", [Column("id", int, primary_key=True), Column("uid", int)]))
    db.create_table(Table("u", [Column("id", int, primary_key=True), Column("code", int)]))
    db.insert("o", {"id": 1, "uid": 7})
    db.insert("u", {"id": 10, "code": 7})
    db.insert("u", {"id": 11, "code": None})
    assert [(r["o.id"], r["u.id"]) for r in db.index_join("o", "u", "uid", "code")] == [(1, 10)]
