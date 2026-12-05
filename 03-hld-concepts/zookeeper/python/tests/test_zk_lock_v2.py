import importlib.util
import os

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, "..", "v2-extended", "zk_lock.py")
_SPEC = importlib.util.spec_from_file_location("zk_lock_v2", _PATH)
v2 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v2)
SimZk, ZkLock = v2.SimZk, v2.ZkLock


def test_first_waiter_holds_the_lock_at_once():
    zk = SimZk()
    a = ZkLock(zk, "/lock", "s1")
    assert a.acquire() is True
    assert a.held is True
    assert a.node == "/lock/l_0000000000"


def test_waiters_get_the_lock_in_queue_order():
    zk = SimZk()
    a, b, c = (ZkLock(zk, "/lock", s) for s in ("s1", "s2", "s3"))
    assert [a.acquire(), b.acquire(), c.acquire()] == [True, False, False]
    a.release()
    assert (a.held, b.held, c.held) == (False, True, False)
    b.release()
    assert (b.held, c.held) == (False, True)


def test_each_waiter_watches_only_its_predecessor():
    zk = SimZk()
    a, b, c = (ZkLock(zk, "/lock", s) for s in ("s1", "s2", "s3"))
    for lock in (a, b, c):
        lock.acquire()
    assert {path: len(cbs) for path, cbs in zk._watches.items()} == {"/lock/l_0000000000": 1, "/lock/l_0000000001": 1}


def test_a_waiter_that_leaves_the_middle_passes_the_watch_to_its_successor():
    zk = SimZk()
    a, b, c = (ZkLock(zk, "/lock", s) for s in ("s1", "s2", "s3"))
    for lock in (a, b, c):
        lock.acquire()
    b.release()
    assert (a.held, c.held) == (True, False)
    # b's old watch on a stays registered but is dead: it must not revive b when a releases.
    assert {path: len(cbs) for path, cbs in zk._watches.items()} == {"/lock/l_0000000000": 2}
    a.release()
    assert (b.held, b.node, c.held) == (False, None, True)
    assert zk.children("/lock") == ["l_0000000002"]


def test_holder_session_expiry_hands_the_lock_on():
    zk = SimZk()
    a, b = ZkLock(zk, "/lock", "s1"), ZkLock(zk, "/lock", "s2")
    a.acquire()
    b.acquire()
    zk.expire("s1")
    assert b.held is True
    assert zk.children("/lock") == ["l_0000000001"]


def test_release_is_safe_twice_and_reacquire_goes_to_the_back():
    zk = SimZk()
    a, b = ZkLock(zk, "/lock", "s1"), ZkLock(zk, "/lock", "s2")
    a.acquire()
    b.acquire()
    a.release()
    a.release()
    assert a.node is None
    assert a.acquire() is False
    assert a.node == "/lock/l_0000000002"
    assert b.held is True
    b.release()
    assert a.held is True


def test_acquire_twice_is_rejected_and_keeps_the_first_node():
    zk = SimZk()
    a = ZkLock(zk, "/lock", "s1")
    a.acquire()
    with pytest.raises(RuntimeError, match="already acquiring or holding"):
        a.acquire()
    assert zk.children("/lock") == ["l_0000000000"]


def test_two_locks_on_one_path_share_the_queue_and_two_paths_do_not():
    zk = SimZk()
    x1, y1 = ZkLock(zk, "/x", "s1"), ZkLock(zk, "/y", "s1")
    assert x1.acquire() is True
    assert y1.acquire() is True
    assert x1.node == "/x/l_0000000000" and y1.node == "/y/l_0000000000"


def test_simzk_create_rules_and_per_parent_sequences():
    zk = SimZk()
    zk.create("/p")
    zk.create("/q")
    assert zk.create("/p/n_", sequential=True) == "/p/n_0000000000"
    assert zk.create("/p/n_", sequential=True) == "/p/n_0000000001"
    assert zk.create("/q/n_", sequential=True) == "/q/n_0000000000"
    with pytest.raises(ValueError, match="parent does not exist"):
        zk.create("/missing/x")
    with pytest.raises(ValueError, match="node already exists"):
        zk.create("/p")


def test_simzk_children_are_sorted_direct_names_only():
    zk = SimZk()
    zk.create("/p")
    zk.create("/p/b")
    zk.create("/p/a")
    zk.create("/p/a/deep")
    zk.create("/pp")
    assert zk.children("/p") == ["a", "b"]
    assert zk.children("/") == ["p", "pp"]


def test_simzk_watches_fire_once_and_expire_deletes_in_path_order():
    zk = SimZk()
    zk.create("/p")
    zk.create("/p/b", session="s")
    zk.create("/p/a", session="s")
    zk.create("/p/c", session="other")
    seen = []
    zk.exists("/p/a", watch=lambda: seen.append("a"))
    zk.exists("/p/b", watch=lambda: seen.append("b"))
    zk.expire("s")
    assert seen == ["a", "b"]
    assert zk.children("/p") == ["c"]
    zk.create("/p/a")
    zk.delete("/p/a")
    assert seen == ["a", "b"]


def test_children_ignore_odd_paths_and_names_that_only_share_a_prefix():
    zk = SimZk()
    zk.create("/p")
    zk.create("/p/")
    zk.create("/p//x")
    zk.create("/pab")
    assert zk.children("/p") == []
    assert zk.children("/") == ["p", "pab"]


def test_exists_on_a_missing_path_is_false_and_still_registers_the_watch():
    zk = SimZk()
    assert zk.exists("/nope") is False
    assert zk._watches == {}
    assert zk.exists("/nope", watch=lambda: None) is False
    assert len(zk._watches["/nope"]) == 1
    assert zk.exists("/") is True


def test_watches_on_one_path_fire_in_registration_order():
    zk = SimZk()
    zk.create("/p")
    zk.create("/p/a")
    order = []
    for n in (1, 2, 3):
        zk.exists("/p/a", watch=lambda n=n: order.append(n))
    zk.delete("/p/a")
    assert order == [1, 2, 3]
