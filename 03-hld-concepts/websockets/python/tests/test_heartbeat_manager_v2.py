import importlib.util
import os

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, "..", "v2-extended", "heartbeat_manager.py")
_SPEC = importlib.util.spec_from_file_location("heartbeat_manager_v2", _PATH)
v2 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v2)
Manager = v2.HeartbeatConnectionManager


def test_idle_client_is_evicted_exactly_at_the_timeout():
    m = Manager(timeout=30)
    m.connect("r", "u1", now=0)
    assert m.evict_stale(now=29) == []
    assert m.broadcast_targets("r") == ["u1"]
    assert m.evict_stale(now=30) == ["u1"]
    assert m.broadcast_targets("r") == []
    assert m.connected_count() == 0


def test_heartbeat_keeps_a_client_alive_and_returns_true():
    m = Manager(timeout=30)
    m.connect("r", "u1", now=0)
    m.connect("r", "u2", now=0)
    assert m.heartbeat("u1", now=20) is True
    assert m.evict_stale(now=35) == ["u2"]
    assert m.broadcast_targets("r") == ["u1"]
    assert m.evict_stale(now=49) == []
    assert m.evict_stale(now=50) == ["u1"]


def test_heartbeat_for_unknown_client_returns_false_and_adds_nothing():
    m = Manager(timeout=30)
    assert m.heartbeat("ghost", now=5) is False
    assert m.connected_count() == 0


def test_an_older_heartbeat_never_moves_last_seen_backwards():
    m = Manager(timeout=10)
    m.connect("r", "u1", now=50)
    m.heartbeat("u1", now=40)
    assert m.evict_stale(now=59) == []
    assert m.evict_stale(now=60) == ["u1"]


def test_eviction_removes_the_client_from_every_room_and_sorts_ids():
    m = Manager(timeout=10)
    m.connect("a", "u2", now=0)
    m.connect("b", "u2", now=0)
    m.connect("a", "u1", now=0)
    m.connect("a", "u3", now=8)
    assert m.evict_stale(now=10) == ["u1", "u2"]
    assert m.broadcast_targets("a") == ["u3"]
    assert m.broadcast_targets("b") == []


def test_client_in_two_rooms_stays_tracked_until_it_leaves_both():
    m = Manager(timeout=10)
    m.connect("a", "u1", now=0)
    m.connect("b", "u1", now=0)
    m.disconnect("a", "u1")
    assert m.connected_count() == 1
    m.disconnect("b", "u1")
    assert m.connected_count() == 0


def test_duplicate_connect_refreshes_last_seen_without_duplicating():
    m = Manager(timeout=10)
    m.connect("r", "u1", now=0)
    m.connect("r", "u1", now=8)
    assert m.broadcast_targets("r") == ["u1"]
    assert m.evict_stale(now=17) == []
    assert m.evict_stale(now=18) == ["u1"]


def test_broadcast_targets_is_a_snapshot():
    m = Manager(timeout=10)
    m.connect("r", "u1", now=0)
    targets = m.broadcast_targets("r")
    m.disconnect("r", "u1")
    assert targets == ["u1"]
    assert m.broadcast_targets("r") == []


def test_timeout_must_be_positive():
    for bad in (0, -1):
        with pytest.raises(ValueError, match="timeout must be positive"):
            Manager(timeout=bad)


def test_disconnect_of_an_unknown_room_or_client_changes_nothing():
    m = Manager(timeout=10)
    m.disconnect("nowhere", "u1")
    m.connect("r", "u1", now=0)
    m.disconnect("r", "ghost")
    m.disconnect("other", "u1")
    assert m.broadcast_targets("r") == ["u1"]
    assert m.connected_count() == 1


def test_connected_count_counts_clients_not_rooms():
    m = Manager(timeout=10)
    m.connect("r", "u1", now=0)
    m.connect("r", "u2", now=0)
    assert m.connected_count() == 2
    m2 = Manager(timeout=10)
    m2.connect("a", "u1", now=0)
    m2.connect("b", "u1", now=0)
    assert m2.connected_count() == 1


def test_timeout_of_one_is_accepted():
    m = Manager(timeout=1)
    m.connect("r", "u1", now=5)
    assert m.evict_stale(now=5) == []
    assert m.evict_stale(now=6) == ["u1"]


def test_known_behavior_connect_with_an_older_time_moves_last_seen_backwards():
    # Unlike heartbeat(), connect() assigns the time it is given.
    m = Manager(timeout=10)
    m.connect("r", "u1", now=50)
    m.connect("r", "u1", now=0)
    assert m.evict_stale(now=9) == []
    assert m.evict_stale(now=10) == ["u1"]
