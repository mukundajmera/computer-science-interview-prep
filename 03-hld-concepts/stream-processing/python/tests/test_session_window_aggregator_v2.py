import importlib.util
import os

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, "..", "v2-extended", "session_window_aggregator.py")
_SPEC = importlib.util.spec_from_file_location("session_window_aggregator_v2", _PATH)
v2 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v2)
SessionWindowAggregator, SessionResult = v2.SessionWindowAggregator, v2.SessionResult


def test_events_within_the_gap_form_one_session():
    a = SessionWindowAggregator(gap=5)
    for t in (1, 3, 7):
        assert a.process_event("u", t, 10) is True
    # Session covers [1, 7 + 5) = [1, 12). Closes at watermark 12.
    assert a.advance_watermark(11) == []
    assert a.advance_watermark(12) == [SessionResult("u", 1, 12, 3, 30.0)]
    assert a.open_session_count() == 0


def test_an_event_exactly_gap_later_starts_a_new_session():
    a = SessionWindowAggregator(gap=5)
    a.process_event("u", 1)
    a.process_event("u", 6)  # 1 + 5 = 6: the first session already ended
    assert a.open_session_count() == 2
    assert a.advance_watermark(100) == [SessionResult("u", 1, 6, 1, 1.0), SessionResult("u", 6, 11, 1, 1.0)]


def test_an_event_one_before_the_gap_still_joins():
    a = SessionWindowAggregator(gap=5)
    a.process_event("u", 1)
    a.process_event("u", 5)
    assert a.open_session_count() == 1
    assert a.advance_watermark(100) == [SessionResult("u", 1, 10, 2, 2.0)]


def test_a_late_event_before_a_session_joins_it_and_moves_the_start():
    a = SessionWindowAggregator(gap=5)
    a.process_event("u", 10)
    a.process_event("u", 6)  # 6 + 5 = 11 > 10: overlaps [10, 15)
    assert a.advance_watermark(100) == [SessionResult("u", 6, 15, 2, 2.0)]
    b = SessionWindowAggregator(gap=5)
    b.process_event("u", 10)
    b.process_event("u", 5)  # 5 + 5 = 10: not overlapping
    assert b.open_session_count() == 2


def test_a_bridging_event_merges_two_sessions():
    a = SessionWindowAggregator(gap=5)
    a.process_event("u", 1, 1)
    a.process_event("u", 8, 2)
    assert a.open_session_count() == 2
    a.process_event("u", 5, 4)  # covers [5, 10): overlaps [1, 6) and [8, 13)
    assert a.open_session_count() == 1
    assert a.advance_watermark(100) == [SessionResult("u", 1, 13, 3, 7.0)]


def test_keys_are_independent_and_results_sorted_by_start_then_key():
    a = SessionWindowAggregator(gap=5)
    a.process_event("b", 2)
    a.process_event("a", 2)
    a.process_event("a", 20)
    out = a.advance_watermark(100)
    assert [(r.key, r.start) for r in out] == [("a", 2), ("b", 2), ("a", 20)]


def test_watermark_only_moves_forward_and_closed_state_is_removed():
    a = SessionWindowAggregator(gap=5)
    a.process_event("u", 1)
    assert a.advance_watermark(20) == [SessionResult("u", 1, 6, 1, 1.0)]
    assert a.advance_watermark(20) == []
    assert a.advance_watermark(10) == []
    assert a.watermark == 20
    assert a.sessions == {}


def test_late_events_are_dropped_by_watermark_minus_lateness():
    a = SessionWindowAggregator(gap=5, allowed_lateness=3)
    a.process_event("u", 20)
    a.advance_watermark(30)
    assert a.process_event("u", 26) is False  # 26 < 30 - 3
    assert a.process_event("u", 27) is True  # not older than watermark - lateness
    assert a.open_session_count() == 1


def test_allowed_lateness_delays_closing():
    a = SessionWindowAggregator(gap=5, allowed_lateness=3)
    a.process_event("u", 1)
    assert a.advance_watermark(8) == []  # end 6, plus lateness 3 = 9
    assert a.advance_watermark(9) == [SessionResult("u", 1, 6, 1, 1.0)]


def test_value_defaults_to_one_and_is_summed_as_float():
    a = SessionWindowAggregator(gap=5)
    a.process_event("u", 1)
    a.process_event("u", 2, 2)
    r = a.advance_watermark(50)[0]
    assert (r.count, r.total) == (2, 3.0)
    assert isinstance(r.total, float)


def test_validation():
    with pytest.raises(ValueError, match="gap must be positive"):
        SessionWindowAggregator(0)
    with pytest.raises(ValueError, match="allowed_lateness must not be negative"):
        SessionWindowAggregator(5, -1)


def test_fuzz_sessions_match_a_sorted_sweep():
    import random
    rng = random.Random(5)
    for _ in range(40):
        gap = rng.randint(1, 6)
        times = [rng.randint(0, 60) for _ in range(rng.randint(1, 25))]
        a = SessionWindowAggregator(gap)
        for t in times:
            a.process_event("k", t)
        got = [(r.start, r.end, r.count) for r in a.advance_watermark(10 ** 6)]
        want = []
        for t in sorted(times):
            if want and t < want[-1][1]:
                want[-1] = (want[-1][0], t + gap, want[-1][2] + 1)
            else:
                want.append((t, t + gap, 1))
        assert got == want


def test_partial_close_keeps_the_open_session_and_does_not_re_emit_closed_ones():
    a = SessionWindowAggregator(gap=5)
    a.process_event("u", 1)
    a.process_event("u", 20)
    assert a.advance_watermark(10) == [SessionResult("u", 1, 6, 1, 1.0)]
    assert a.open_session_count() == 1
    assert a.advance_watermark(30) == [SessionResult("u", 20, 25, 1, 1.0)]


def test_negative_timestamp_before_any_watermark_is_accepted():
    a = SessionWindowAggregator(gap=5)
    assert a.process_event("u", -3) is True
    assert a.advance_watermark(100) == [SessionResult("u", -3, 2, 1, 1.0)]


def test_gap_of_one_is_accepted():
    a = SessionWindowAggregator(gap=1)
    a.process_event("u", 4)
    assert a.advance_watermark(5) == [SessionResult("u", 4, 5, 1, 1.0)]
