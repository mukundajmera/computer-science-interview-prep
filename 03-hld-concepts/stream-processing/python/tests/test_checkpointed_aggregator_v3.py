import importlib.util
import os
import random

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, "..", "v3-optimized", "checkpointed_aggregator.py")
_SPEC = importlib.util.spec_from_file_location("checkpointed_aggregator_v3", _PATH)
v3 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v3)
CheckpointedAggregator, WindowTotal = v3.CheckpointedAggregator, v3.WindowTotal


def test_windows_are_tumbling_and_close_at_end_plus_lateness():
    a = CheckpointedAggregator(10)
    assert a.process_event("a", 0, 1) == "counted"
    assert a.process_event("b", 9, 2) == "counted"
    assert a.process_event("c", 10, 4) == "counted"
    assert a.advance_watermark(9) == []
    assert a.advance_watermark(10) == [WindowTotal(0, 10, 2, 3.0)]
    assert a.advance_watermark(20) == [WindowTotal(10, 20, 1, 4.0)]
    assert a.windows == {} and a.seen == {}


def test_duplicate_ids_in_the_same_window_are_ignored():
    a = CheckpointedAggregator(10)
    assert a.process_event("a", 1, 5) == "counted"
    assert a.process_event("a", 1, 5) == "duplicate"
    assert a.advance_watermark(10) == [WindowTotal(0, 10, 1, 5.0)]


def test_late_events_are_dropped_and_lateness_delays_closing():
    a = CheckpointedAggregator(10, allowed_lateness=3)
    a.process_event("a", 5, 1)
    assert a.advance_watermark(12) == []  # end 10 + 3
    assert a.process_event("b", 9, 1) == "counted"  # 9 >= 12 - 3
    assert a.process_event("c", 8, 1) == "late"  # 8 < 12 - 3
    assert a.advance_watermark(13) == [WindowTotal(0, 10, 2, 2.0)]


def test_watermark_only_moves_forward():
    a = CheckpointedAggregator(10)
    a.process_event("a", 1, 1)
    assert a.advance_watermark(5) == []
    assert a.advance_watermark(5) == []
    assert a.advance_watermark(3) == []
    assert a.watermark == 5


def test_snapshot_is_a_deep_copy_and_restore_does_not_alias():
    a = CheckpointedAggregator(10)
    a.process_event("a", 1, 5)
    snap = a.snapshot()
    a.process_event("b", 2, 7)
    assert snap["windows"] == {0: [1, 5.0]}
    assert snap["seen"] == {0: {"a"}}
    assert snap["watermark"] is None
    b = CheckpointedAggregator(10)
    b.restore(snap)
    b.process_event("c", 3, 1)
    assert snap["windows"] == {0: [1, 5.0]}
    assert snap["seen"] == {0: {"a"}}


def test_restore_replaces_watermark_windows_and_seen_ids():
    a = CheckpointedAggregator(10)
    a.process_event("a", 1, 5)
    a.advance_watermark(1)
    snap = a.snapshot()
    a.process_event("b", 2, 1)
    a.advance_watermark(50)
    a.restore(snap)
    assert a.watermark == 1
    assert a.windows == {0: [1, 5.0]}
    assert a.process_event("a", 1, 5) == "duplicate"
    assert a.process_event("b", 2, 1) == "counted"


def test_replay_after_a_crash_gives_the_same_totals_as_no_crash():
    events = [("e%d" % i, t, float(i + 1)) for i, t in enumerate([1, 4, 12, 3, 15, 25, 22, 8, 31])]
    clean = CheckpointedAggregator(10)
    want = []
    for eid, t, v in events:
        clean.process_event(eid, t, v)
    want += clean.advance_watermark(100)

    crashed = CheckpointedAggregator(10)
    for eid, t, v in events[:4]:
        crashed.process_event(eid, t, v)
    snap = crashed.snapshot()
    for eid, t, v in events[4:7]:  # work after the snapshot is lost in the crash
        crashed.process_event(eid, t, v)
    crashed.restore(snap)
    for eid, t, v in events[2:]:  # the source replays from before the snapshot position
        crashed.process_event(eid, t, v)
    assert crashed.advance_watermark(100) == want


def test_validation():
    with pytest.raises(ValueError, match="window_size must be positive"):
        CheckpointedAggregator(0)
    with pytest.raises(ValueError, match="allowed_lateness must not be negative"):
        CheckpointedAggregator(10, -1)


def test_fuzz_random_crash_points_never_change_the_totals():
    rng = random.Random(3)
    for _ in range(40):
        events = [("e%d" % i, rng.randint(0, 50), float(rng.randint(1, 9))) for i in range(rng.randint(1, 20))]
        clean = CheckpointedAggregator(10)
        for e in events:
            clean.process_event(*e)
        want = clean.advance_watermark(1000)
        k = rng.randint(0, len(events))
        r = CheckpointedAggregator(10)
        for e in events[:k]:
            r.process_event(*e)
        snap = r.snapshot()
        for e in events[k:]:
            r.process_event(*e)
        r.restore(snap)
        for e in events[rng.randint(0, k):]:
            r.process_event(*e)
        assert r.advance_watermark(1000) == want


def test_negative_timestamp_uses_floor_for_the_window_start():
    a = CheckpointedAggregator(10)
    assert a.process_event("a", -1, 1) == "counted"
    assert a.advance_watermark(0) == [WindowTotal(-10, 0, 1, 1.0)]


def test_closed_windows_come_out_in_start_order():
    a = CheckpointedAggregator(10)
    a.process_event("a", 15, 1)
    a.process_event("b", 5, 1)
    assert a.advance_watermark(100) == [WindowTotal(0, 10, 1, 1.0), WindowTotal(10, 20, 1, 1.0)]


def test_window_size_one_is_accepted():
    a = CheckpointedAggregator(1)
    a.process_event("a", 3, 2)
    assert a.advance_watermark(4) == [WindowTotal(3, 4, 1, 2.0)]


def test_known_limit_restore_rewinds_the_watermark_so_replay_can_differ_from_a_clean_run():
    # Clean run: the watermark reaches 7 before e7 (ts 3) arrives, so that copy is late; the copy at ts 9 counts.
    clean = CheckpointedAggregator(10)
    clean.process_event("e0", 1, 1)
    clean.process_event("e4", 22, 1)
    clean.advance_watermark(7)
    assert clean.process_event("e7", 3, 5) == "late"
    assert clean.process_event("e7", 9, 2) == "counted"
    assert clean.advance_watermark(100) == [WindowTotal(0, 10, 2, 3.0), WindowTotal(20, 30, 1, 1.0)]
    # Crash run: snapshot after e0, advance the watermark, crash, restore, replay from e4.
    crashed = CheckpointedAggregator(10)
    crashed.process_event("e0", 1, 1)
    snap = crashed.snapshot()
    crashed.process_event("e4", 22, 1)
    crashed.advance_watermark(7)
    crashed.restore(snap)
    assert crashed.watermark is None
    assert crashed.process_event("e4", 22, 1) == "counted"
    assert crashed.process_event("e7", 3, 5) == "counted"  # no longer late, because the watermark was rewound
    assert crashed.process_event("e7", 9, 2) == "duplicate"
    assert crashed.advance_watermark(100) == [WindowTotal(0, 10, 2, 6.0), WindowTotal(20, 30, 1, 1.0)]
