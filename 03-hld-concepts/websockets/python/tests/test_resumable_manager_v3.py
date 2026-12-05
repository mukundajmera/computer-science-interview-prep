import importlib.util
import os

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, "..", "v3-optimized", "resumable_manager.py")
_SPEC = importlib.util.spec_from_file_location("resumable_manager_v3", _PATH)
v3 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v3)
Manager, Resume = v3.ResumableConnectionManager, v3.Resume


def test_sequence_numbers_start_at_one_and_count_per_room():
    m = Manager(history_limit=5)
    assert m.publish("a", "x") == 1
    assert m.publish("a", "y") == 2
    assert m.publish("b", "z") == 1


def test_reconnect_receives_only_messages_after_last_seq():
    m = Manager(history_limit=5)
    for text in ("a", "b", "c"):
        m.publish("r", text)
    assert m.connect("r", "u1", last_seq=1) == Resume([(2, "b"), (3, "c")], False)
    assert m.connect("r", "u2", last_seq=3) == Resume([], False)
    assert m.connect("r", "u3") == Resume([(1, "a"), (2, "b"), (3, "c")], False)


def test_history_is_bounded_and_a_gap_is_reported():
    m = Manager(history_limit=2)
    for text in ("a", "b", "c", "d"):
        m.publish("r", text)
    # Kept: 3 and 4. A client at 2 missed nothing that was dropped; a client at 1 missed message 2.
    assert m.connect("r", "u1", last_seq=2) == Resume([(3, "c"), (4, "d")], False)
    assert m.connect("r", "u2", last_seq=1) == Resume([(3, "c"), (4, "d")], True)
    assert m.connect("r", "u3", last_seq=0) == Resume([(3, "c"), (4, "d")], True)
    assert m.connect("r", "u4", last_seq=4) == Resume([], False)


def test_history_survives_an_empty_room():
    m = Manager(history_limit=3)
    m.connect("r", "u1")
    m.publish("r", "a")
    m.disconnect("r", "u1")
    assert m.broadcast_targets("r") == []
    assert m.connect("r", "u1", last_seq=0) == Resume([(1, "a")], False)


def test_new_room_with_no_messages_has_no_gap():
    m = Manager(history_limit=3)
    assert m.connect("r", "u1") == Resume([], False)


def test_membership_matches_v1_behaviour():
    m = Manager(history_limit=3)
    m.connect("r", "u1")
    m.connect("r", "u1")
    m.connect("r", "u2")
    assert m.broadcast_targets("r") == ["u1", "u2"]
    m.disconnect("r", "u1")
    m.disconnect("r", "ghost")
    assert m.broadcast_targets("r") == ["u2"]


def test_last_seq_must_be_in_range():
    m = Manager(history_limit=3)
    m.publish("r", "a")
    for bad in (-1, 2):
        with pytest.raises(ValueError, match="last_seq must be between 0 and the latest sequence of the room"):
            m.connect("r", "u1", last_seq=bad)
    assert m.broadcast_targets("r") == []


def test_history_limit_must_be_positive():
    for bad in (0, -1):
        with pytest.raises(ValueError, match="history_limit must be positive"):
            Manager(history_limit=bad)


def test_history_limit_one_keeps_only_the_latest():
    m = Manager(history_limit=1)
    m.publish("r", "a")
    m.publish("r", "b")
    assert m.connect("r", "u1", last_seq=1) == Resume([(2, "b")], False)
    assert m.connect("r", "u2", last_seq=0) == Resume([(2, "b")], True)


def test_never_published_room_rejects_any_positive_last_seq():
    m = Manager(history_limit=3)
    with pytest.raises(ValueError, match="last_seq must be between 0 and the latest sequence of the room"):
        m.connect("fresh", "u1", last_seq=1)
    assert m.broadcast_targets("fresh") == []
