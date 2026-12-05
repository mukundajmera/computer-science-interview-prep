"""Tests for the v3 LSM key store: the v2 behavior plus an LRU read cache.
The module is loaded under its own name so these tests never exercise another version."""
import importlib.util
import json
import os
import sys

import pytest

_PATH = os.path.join(os.path.dirname(__file__), "..", "v3-optimized", "lsm_key_store.py")
_spec = importlib.util.spec_from_file_location("lsm_key_store_v3", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
LsmKeyStore = _module.LsmKeyStore
BloomFilter = _module.BloomFilter
SSTable = _module.SSTable


@pytest.fixture
def store(tmp_path):
    return LsmKeyStore(memtable_threshold=3, data_dir=str(tmp_path / "lsm"))


def fill_three_tables(s):
    # table 0 (oldest): a, b, c   table 1: a=A2, d, e   table 2: b deleted, f, g
    s.put("a", "1")
    s.put("b", "2")
    s.put("c", "3")
    s.put("a", "A2")
    s.put("d", "4")
    s.put("e", "5")
    s.delete("b")
    s.put("f", "6")
    s.put("g", "7")
    assert len(s.sstables) == 3 and len(s.memtable) == 0


def table_files(s):
    return sorted(n for n in os.listdir(s.data_dir) if n.startswith("sstable_"))


def test_bloom_filter():
    bf = BloomFilter(size=100, hash_count=3)
    bf.add("test_key")
    assert bf.might_contain("test_key") is True
    assert bf.might_contain("missing_key") is False


def test_put_and_get(store):
    store.put("key1", "value1")
    store.put("key2", "value2")
    assert store.get("key1") == "value1"
    assert store.get("key2") == "value2"
    assert store.get("missing") is None


def test_delete(store):
    store.put("key1", "value1")
    store.delete("key1")
    assert store.get("key1") is None


def test_sstable_flush(store):
    store.put("k1", "v1")
    store.put("k2", "v2")
    store.put("k3", "v3")
    assert len(store.sstables) == 1
    assert len(store.memtable) == 0
    assert not os.path.exists(store.wal_filename)
    assert store.get("k1") == "v1"
    assert store.get("k3") == "v3"


def test_scan(store):
    store.put("a", "1")
    store.put("b", "2")
    store.put("c", "3")
    store.put("d", "4")
    store.put("e", "5")
    store.put("c", "33")
    store.delete("d")
    assert store.scan("b", "e") == [("b", "2"), ("c", "33"), ("e", "5")]


def test_wal_recovery(tmp_path):
    directory = str(tmp_path / "recovery")
    s1 = LsmKeyStore(memtable_threshold=5, data_dir=directory)
    s1.put("r1", "rv1")
    s1.put("r2", "rv2")
    assert os.path.exists(s1.wal_filename)
    s2 = LsmKeyStore(memtable_threshold=5, data_dir=directory)
    assert s2.get("r1") == "rv1"
    assert s2.get("r2") == "rv2"


def test_compact_merges_all_tables_into_one(store):
    fill_three_tables(store)
    merged = store.compact()
    assert merged == 2
    assert len(store.sstables) == 1


def test_bloom_filter_defaults():
    bf = BloomFilter()
    assert bf.size == 1000
    assert bf.hash_count == 3


def test_sstable_read_from_disk_returns_empty_when_the_file_is_gone(tmp_path):
    sst = SSTable(str(tmp_path / "t.json"), [("k", "v")])
    os.remove(sst.filename)
    assert sst.read_from_disk() == []


def test_sstable_get_with_a_stale_index_returns_not_found(tmp_path):
    sst = SSTable(str(tmp_path / "t.json"), [("k", "v")])
    with open(sst.filename, "w") as f:
        json.dump([], f)
    assert sst.get("k") == (False, None)


def write_wal(directory, entries):
    os.makedirs(directory)
    with open(os.path.join(directory, "wal.log"), "w") as f:
        for entry in entries:
            f.write(json.dumps(entry) + "\n")


def test_wal_recovery_skips_blank_lines(tmp_path):
    d = str(tmp_path / "wal")
    write_wal(d, [["a", "1"]])
    with open(os.path.join(d, "wal.log"), "a") as f:
        f.write("\n" + json.dumps(["b", "2"]) + "\n")
    s = LsmKeyStore(memtable_threshold=5, data_dir=d)
    assert s.get("a") == "1"
    assert s.get("b") == "2"


def test_wal_recovery_flushes_a_full_memtable(tmp_path):
    d = str(tmp_path / "wal")
    write_wal(d, [["k0", "v"], ["k1", "v"], ["k2", "v"]])
    s = LsmKeyStore(memtable_threshold=3, data_dir=d)
    assert len(s.sstables) == 1
    assert s.get("k0") == "v"
    assert s.get("k2") == "v"


def test_wal_recovery_keeps_a_partial_memtable_in_memory(tmp_path):
    d = str(tmp_path / "wal")
    write_wal(d, [["k0", "v"]])
    s = LsmKeyStore(memtable_threshold=3, data_dir=d)
    assert len(s.sstables) == 0
    assert s.get("k0") == "v"


def test_flush_memtable_without_entries_is_a_noop(store):
    store._flush_memtable()
    assert len(store.sstables) == 0
    assert table_files(store) == []


def test_wal_recovery_replays_deletes(tmp_path):
    d = str(tmp_path / "recovery")
    s1 = LsmKeyStore(memtable_threshold=5, data_dir=d)
    s1.put("r1", "rv1")
    s1.delete("r1")
    s2 = LsmKeyStore(memtable_threshold=5, data_dir=d)
    assert s2.get("r1") is None


def test_compact_keeps_empty_string_values(store):
    store.put("e", "")
    store.put("f", "1")
    store.put("g", "2")
    store.put("h", "3")
    store.put("i", "4")
    store.put("j", "5")
    assert len(store.sstables) == 2
    store.compact()
    assert store.get("e") == ""
    assert ["e", ""] in store.sstables[0].read_from_disk()


def test_compact_keeps_the_newest_value(store):
    fill_three_tables(store)
    store.compact()
    assert store.get("a") == "A2"
    assert store.get("c") == "3"
    assert store.get("g") == "7"


def test_compact_drops_tombstones_and_shadowed_values(store):
    fill_three_tables(store)
    store.compact()
    assert store.get("b") is None
    data = store.sstables[0].read_from_disk()
    assert [k for k, v in data] == ["a", "c", "d", "e", "f", "g"]  # sorted, no b, one entry per key
    assert all(v is not None for k, v in data)


def test_compact_removes_the_old_table_files(store):
    fill_three_tables(store)
    assert table_files(store) == ["sstable_0.json", "sstable_1.json", "sstable_2.json"]
    store.compact()
    assert table_files(store) == ["sstable_3.json"]
    assert store.sstable_counter == 4


def test_compact_does_nothing_with_fewer_than_two_tables(store):
    assert store.compact() == 0
    store.put("a", "1")
    store.put("b", "2")
    store.put("c", "3")
    assert len(store.sstables) == 1
    assert store.compact() == 0
    assert table_files(store) == ["sstable_0.json"]


def test_compact_leaves_the_memtable_in_charge(store):
    fill_three_tables(store)
    store.put("a", "newest")
    store.delete("c")
    store.compact()
    assert store.get("a") == "newest"
    assert store.get("c") is None
    assert store.scan("a", "c") == [("a", "newest")]


def test_scan_is_unchanged_by_compaction(store):
    fill_three_tables(store)
    before = store.scan("a", "z")
    store.compact()
    assert store.scan("a", "z") == before == [("a", "A2"), ("c", "3"), ("d", "4"), ("e", "5"), ("f", "6"), ("g", "7")]


def test_compact_everything_deleted_leaves_an_empty_table(store):
    store.put("a", "1")
    store.put("b", "2")
    store.put("c", "3")
    store.delete("a")
    store.delete("b")
    store.delete("c")
    assert len(store.sstables) == 2
    store.compact()
    assert len(store.sstables) == 1
    assert store.sstables[0].read_from_disk() == []
    assert store.get("a") is None and store.scan("a", "z") == []


def test_writes_after_compaction_flush_into_a_new_table(store):
    fill_three_tables(store)
    store.compact()
    store.put("x", "1")
    store.put("y", "2")
    store.put("z", "3")
    assert len(store.sstables) == 2
    assert store.get("x") == "1" and store.get("a") == "A2"
    assert table_files(store) == ["sstable_3.json", "sstable_4.json"]


def test_compacted_table_file_is_valid_json(store):
    fill_three_tables(store)
    store.compact()
    with open(store.sstables[0].filename) as f:
        assert json.load(f)[0] == ["a", "A2"]


def test_get_caches_sstable_reads(store):
    fill_three_tables(store)
    assert store.get("a") == "A2"
    assert store.cache_hits == 0
    assert store.get("a") == "A2"
    assert store.cache_hits == 1
    assert store.get("c") == "3"
    assert store.cache_hits == 1


def test_put_invalidates_the_cached_key(store):
    fill_three_tables(store)
    assert store.get("a") == "A2"
    store.put("a", "A3")
    store.put("x", "1")
    store.put("y", "2")  # flush carries a=A3 into a new table
    assert store.get("a") == "A3"
    assert store.cache_hits == 0


def test_delete_invalidates_the_cached_key(store):
    fill_three_tables(store)
    assert store.get("a") == "A2"
    store.delete("a")
    store.put("x", "1")
    store.put("y", "2")  # flush carries the tombstone into a new table
    assert store.get("a") is None
    assert store.get("a") is None
    assert store.cache_hits == 1  # the tombstone is cached as a negative


def test_memtable_wins_over_the_cache(store):
    fill_three_tables(store)
    assert store.get("a") == "A2"  # now cached
    store.put("a", "newest")
    assert store.get("a") == "newest"
    assert store.cache_hits == 0  # served by the memtable, not the cache


def test_compact_clears_the_cache(store):
    fill_three_tables(store)
    assert store.get("a") == "A2"
    assert len(store.read_cache) == 1
    store.compact()
    assert len(store.read_cache) == 0
    assert store.get("a") == "A2"
    assert store.cache_hits == 0


def test_deleted_keys_are_cached_as_negatives(store):
    fill_three_tables(store)  # b is deleted in the newest table
    assert store.get("b") is None
    assert store.get("b") is None
    assert store.cache_hits == 1


def test_cache_survives_an_unrelated_write(store):
    fill_three_tables(store)
    assert store.get("a") == "A2"
    store.put("z", "9")
    assert store.get("a") == "A2"
    assert store.cache_hits == 1


def test_empty_string_values_are_cached(store):
    store.put("e", "")
    store.put("f", "1")
    store.put("g", "2")
    assert store.get("e") == ""
    assert store.get("e") == ""
    assert store.cache_hits == 1


def test_lru_evicts_the_least_recently_used_key(tmp_path):
    s = LsmKeyStore(memtable_threshold=3, data_dir=str(tmp_path / "lru"), cache_capacity=2)
    fill_three_tables(s)
    s.get("a")
    s.get("c")
    assert s.cache_hits == 0
    s.get("a")  # hit; c is now the eldest
    assert s.cache_hits == 1
    s.get("d")  # miss; evicts c
    assert "c" not in s.read_cache and "a" in s.read_cache
    assert s.cache_hits == 1
    s.get("c")  # miss; evicts a
    assert "a" not in s.read_cache and "d" in s.read_cache
    assert s.cache_hits == 1
    s.get("d")  # both survivors are still cached
    s.get("c")
    assert s.cache_hits == 3


def test_compact_writes_a_sorted_table(tmp_path):
    s = LsmKeyStore(memtable_threshold=2, data_dir=str(tmp_path / "sorted"))
    s.put("b", "1")
    s.put("d", "2")  # table0: b, d
    s.put("a", "3")
    s.put("c", "4")  # table1: a, c; insertion order into compact's merged dict is b, d, a, c
    s.compact()
    assert [k for k, v in s.sstables[0].read_from_disk()] == ["a", "b", "c", "d"]
    assert s.scan("a", "z") == [("a", "3"), ("b", "1"), ("c", "4"), ("d", "2")]


def test_flush_writes_entries_in_sorted_order(tmp_path):
    s = LsmKeyStore(memtable_threshold=3, data_dir=str(tmp_path / "flush"))
    s.put("d", "1")
    s.put("b", "2")
    s.put("a", "3")
    assert [k for k, v in s.sstables[0].read_from_disk()] == ["a", "b", "d"]


def test_scan_sorts_table_and_memtable_keys(store):
    store.put("d", "1")
    store.put("e", "2")
    store.put("f", "3")  # flushed
    store.put("a", "4")  # stays in the memtable and sorts before every table key
    assert store.scan("a", "z") == [("a", "4"), ("d", "1"), ("e", "2"), ("f", "3")]


def test_default_cache_capacity_is_100(tmp_path):
    s = LsmKeyStore(memtable_threshold=3, data_dir=str(tmp_path / "cap"))
    assert s.cache_capacity == 100


def test_default_capacity_holds_several_keys(tmp_path):
    s = LsmKeyStore(memtable_threshold=3, data_dir=str(tmp_path / "cap"))
    fill_three_tables(s)
    for key in ("a", "c", "d"):
        s.get(key)
    for key in ("a", "c", "d"):
        s.get(key)
    assert s.cache_hits == 3  # nothing evicted: the default capacity fits all three
