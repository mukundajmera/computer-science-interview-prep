import importlib.util
import os

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, "..", "v3-optimized", "config_watcher.py")
_SPEC = importlib.util.spec_from_file_location("config_watcher_v3", _PATH)
v3 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v3)
SimZk, ConfigWatcher = v3.SimZk, v3.ConfigWatcher


def _watch(zk, path="/config"):
    events = []
    w = ConfigWatcher(zk, path, lambda data, version: events.append((data, version)))
    return w, events


def test_start_reports_the_current_value_and_every_later_update_in_order():
    zk = SimZk()
    zk.create("/config", "a")
    w, events = _watch(zk)
    w.start()
    zk.set("/config", "b")
    zk.set("/config", "c")
    zk.set("/config", "d")
    assert events == [("a", 0), ("b", 1), ("c", 2), ("d", 3)]
    assert w.last == ("d", 3)


def test_refresh_without_a_change_reports_nothing():
    zk = SimZk()
    zk.create("/config", "a")
    w, events = _watch(zk)
    w.start()
    w.refresh()
    w.refresh()
    assert events == [("a", 0)]
    zk.set("/config", "b")
    assert events == [("a", 0), ("b", 1)]


def test_delete_reports_none_and_recreate_is_noticed():
    zk = SimZk()
    zk.create("/config", "a")
    w, events = _watch(zk)
    w.start()
    zk.delete("/config")
    zk.create("/config", "z")
    assert events == [("a", 0), (None, -1), ("z", 0)]


def test_starting_on_a_missing_node_waits_for_it_to_appear():
    zk = SimZk()
    w, events = _watch(zk)
    w.start()
    assert events == [(None, -1)]
    zk.create("/config", "x")
    assert events == [(None, -1), ("x", 0)]


def test_session_expiry_of_an_ephemeral_config_node_is_reported():
    zk = SimZk()
    zk.create("/config", "a", session="s")
    w, events = _watch(zk)
    w.start()
    zk.expire("s")
    assert events == [("a", 0), (None, -1)]


def test_stop_ends_notifications_and_start_resumes_with_the_current_value():
    zk = SimZk()
    zk.create("/config", "a")
    w, events = _watch(zk)
    w.start()
    w.stop()
    zk.set("/config", "b")
    assert events == [("a", 0)]
    w.refresh()
    assert events == [("a", 0)]
    w.start()
    assert events == [("a", 0), ("b", 1)]


def test_start_twice_is_rejected():
    zk = SimZk()
    zk.create("/config", "a")
    w, _ = _watch(zk)
    w.start()
    with pytest.raises(RuntimeError, match="already started"):
        w.start()


def test_two_watchers_on_different_paths_do_not_interfere():
    zk = SimZk()
    zk.create("/a", "1")
    zk.create("/b", "2")
    wa, ea = _watch(zk, "/a")
    wb, eb = _watch(zk, "/b")
    wa.start()
    wb.start()
    zk.set("/a", "3")
    assert ea == [("1", 0), ("3", 1)]
    assert eb == [("2", 0)]


def test_simzk_rules():
    zk = SimZk()
    assert zk.get("/missing") is None
    zk.create("/n", "x")
    assert zk.get("/n") == ("x", 0)
    assert zk.set("/n", "y") == 1
    assert zk.set("/n", "z") == 2
    assert zk.get("/n") == ("z", 2)
    with pytest.raises(ValueError, match="node already exists"):
        zk.create("/n")
    with pytest.raises(ValueError, match="node does not exist"):
        zk.set("/missing", "v")


def test_expire_deletes_a_sessions_nodes_in_sorted_path_order():
    zk = SimZk()
    order = []
    for path in ["/node-9", "/node-10", "/node-2"]:
        zk.create(path, "x", "s1")
        zk.get(path, lambda p=path: order.append(p))
    zk.create("/other", "y", "s2")
    zk.expire("s1")
    assert order == ["/node-10", "/node-2", "/node-9"]
    assert zk.get("/other") == ("y", 0)


def test_start_after_stop_reports_a_node_recreated_at_the_same_version():
    zk = SimZk()
    zk.create("/c", "a")
    w, events = _watch(zk, "/c")
    w.start()
    w.stop()
    zk.delete("/c")
    zk.create("/c", "NEW")
    w.start()
    assert events == [("a", 0), ("NEW", 0)]
    assert w.last == ("NEW", 0)


def test_stop_clears_the_remembered_value():
    zk = SimZk()
    zk.create("/c", "a")
    w, events = _watch(zk, "/c")
    assert w.last is None
    w.start()
    assert w.last == ("a", 0)
    w.stop()
    assert w.last is None
    w.start()
    assert events == [("a", 0), ("a", 0)]


def test_same_data_at_a_new_version_is_still_reported():
    zk = SimZk()
    zk.create("/c", "a")
    w, events = _watch(zk, "/c")
    w.start()
    zk.set("/c", "a")
    assert events == [("a", 0), ("a", 1)]


def test_set_keeps_the_owning_session_so_expire_still_deletes_the_node():
    zk = SimZk()
    zk.create("/c", "a", session="s")
    zk.set("/c", "b")
    zk.expire("s")
    assert zk.get("/c") is None


def test_watches_on_one_path_fire_in_registration_order():
    zk = SimZk()
    zk.create("/c", "a")
    order = []
    zk.get("/c", watch=lambda: order.append(1))
    zk.get("/c", watch=lambda: order.append(2))
    zk.get("/c", watch=lambda: order.append(3))
    zk.set("/c", "b")
    assert order == [1, 2, 3]
