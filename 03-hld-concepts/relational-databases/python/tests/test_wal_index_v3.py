import importlib.util
import os

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, "..", "v3-optimized", "wal_index.py")
_SPEC = importlib.util.spec_from_file_location("wal_index_v3", _PATH)
wal = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(wal)


def _filled():
    idx = wal.WalIndex()
    for k in (5, 1, 3):
        idx.put(k, "v%d" % k)
    return idx


def test_put_logs_before_state_and_numbers_lsn_from_one():
    idx = wal.WalIndex()
    assert idx.put(7, "a") == 1
    assert idx.put(8, "b") == 2
    assert len(idx.log) == 2
    assert wal.decode_record(idx.log[0]) == (1, "P", 7, "a")
    assert idx.last_lsn == 2


def test_get_and_range_scan_are_sorted_and_inclusive():
    idx = _filled()
    assert idx.get(3) == "v3"
    assert idx.get(4) is None
    assert idx.range_scan(1, 5) == [(1, "v1"), (3, "v3"), (5, "v5")]
    assert idx.range_scan(2, 4) == [(3, "v3")]
    assert idx.range_scan(5, 1) == []
    assert len(idx) == 3


def test_update_in_place_keeps_one_key():
    idx = _filled()
    idx.put(3, "new")
    assert idx.get(3) == "new"
    assert len(idx) == 3
    assert idx.range_scan(0, 9) == [(1, "v1"), (3, "new"), (5, "v5")]


def test_delete_returns_exact_bool_and_logs_only_real_deletes():
    idx = _filled()
    assert idx.delete(9) is False
    assert len(idx.log) == 3
    assert idx.delete(3) is True
    assert len(idx.log) == 4
    assert wal.decode_record(idx.log[-1]) == (4, "D", 3, "")
    assert idx.get(3) is None
    assert idx.range_scan(0, 9) == [(1, "v1"), (5, "v5")]


def test_recover_from_log_only_matches_live_state():
    idx = _filled()
    idx.delete(1)
    idx.put(5, "five")
    snap, lsn, log = idx.crash_copy()
    back = wal.WalIndex.recover(snap, lsn, log)
    assert back.range_scan(0, 99) == idx.range_scan(0, 99)
    assert back.last_lsn == idx.last_lsn == 5
    assert back.put(2, "x") == 6


def test_checkpoint_truncates_log_and_recovery_uses_snapshot_plus_tail():
    idx = _filled()
    assert idx.checkpoint() == 3
    assert idx.log == []
    assert idx.snapshot == {1: "v1", 3: "v3", 5: "v5"}
    idx.put(9, "nine")
    idx.delete(1)
    snap, lsn, log = idx.crash_copy()
    assert lsn == 3 and len(log) == 2
    back = wal.WalIndex.recover(snap, lsn, log)
    assert back.range_scan(0, 99) == [(3, "v3"), (5, "v5"), (9, "nine")]
    assert back.last_lsn == 5


def test_recovery_stops_at_torn_record():
    idx = _filled()
    snap, lsn, log = idx.crash_copy()
    log[1] = log[1][:-1] + ("0" if log[1][-1] != "0" else "1")
    back = wal.WalIndex.recover(snap, lsn, log)
    assert back.range_scan(0, 99) == [(5, "v5")]
    assert back.last_lsn == 1
    assert len(back.log) == 1


def test_recovery_stops_at_lsn_gap():
    idx = _filled()
    snap, lsn, log = idx.crash_copy()
    back = wal.WalIndex.recover(snap, lsn, [log[0], log[2]])
    assert back.range_scan(0, 99) == [(5, "v5")]
    assert back.last_lsn == 1


def test_recovery_skips_records_already_in_snapshot():
    idx = _filled()
    idx.checkpoint()
    idx.put(7, "seven")
    snap, lsn, tail = idx.crash_copy()
    stale = [wal.encode_record(1, "D", 1, "")] + tail
    back = wal.WalIndex.recover(snap, lsn, stale)
    assert back.get(1) == "v1"
    assert back.get(7) == "seven"
    assert back.last_lsn == 4


def test_replay_is_idempotent():
    idx = _filled()
    idx.delete(3)
    snap, lsn, log = idx.crash_copy()
    once = wal.WalIndex.recover(snap, lsn, log)
    twice = wal.WalIndex.recover(snap, lsn, log + log)
    assert twice.range_scan(0, 99) == once.range_scan(0, 99)
    assert twice.last_lsn == once.last_lsn


def test_decode_rejects_damaged_records():
    good = wal.encode_record(1, "P", 4, "h|i\n")
    assert wal.decode_record(good) == (1, "P", 4, "h|i\n")
    assert wal.decode_record("") is None
    assert wal.decode_record("garbage") is None
    bad_op = "1|X|4|00"
    assert wal.decode_record(bad_op + "|" + wal._crc(bad_op)) is None
    short = "1|P|4"
    assert wal.decode_record(short + "|" + wal._crc(short)) is None
    nonint = "x|P|4|00"
    assert wal.decode_record(nonint + "|" + wal._crc(nonint)) is None
    nothex = "1|P|4|zz"
    assert wal.decode_record(nothex + "|" + wal._crc(nothex)) is None


def test_unicode_value_round_trips_through_log():
    idx = wal.WalIndex()
    idx.put(1, "caf\u00e9")
    snap, lsn, log = idx.crash_copy()
    assert wal.WalIndex.recover(snap, lsn, log).get(1) == "caf\u00e9"


def test_crash_copy_is_a_copy():
    idx = _filled()
    snap, lsn, log = idx.crash_copy()
    log.clear()
    snap[99] = "x"
    assert len(idx.log) == 3
    assert idx.snapshot == {}


def test_record_format_is_pinned_with_exact_crc():
    assert wal.encode_record(1, "P", 7, "a") == "1|P|7|61|dff4f38f"
    assert wal.decode_record("1|P|7|61|dff4f38f") == (1, "P", 7, "a")
    assert wal.decode_record("1|P|7|61|dff4f38e") is None


def test_single_point_range_scan_returns_the_key():
    idx = _filled()
    assert idx.range_scan(3, 3) == [(3, "v3")]


def test_recovered_index_keeps_snapshot_state_for_the_next_crash():
    idx = _filled()
    idx.checkpoint()
    idx.put(9, "nine")
    snap, lsn, log = idx.crash_copy()
    back = wal.WalIndex.recover(snap, lsn, log)
    assert back.snapshot == {1: "v1", 3: "v3", 5: "v5"}
    assert back.snapshot_lsn == 3
    again = back.crash_copy()
    assert again[0] == snap and again[1] == 3 and again[2] == log


def test_record_at_exactly_the_snapshot_lsn_is_skipped_not_replayed():
    idx = _filled()
    idx.checkpoint()
    idx.put(7, "seven")
    snap, lsn, tail = idx.crash_copy()
    at_snapshot = [wal.encode_record(3, "D", 3, "")] + tail
    back = wal.WalIndex.recover(snap, lsn, at_snapshot)
    assert back.get(3) == "v3"
    assert back.get(7) == "seven"
    assert back.last_lsn == 4
