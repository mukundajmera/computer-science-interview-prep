"""Tests for the v3 distributed lock: a fair FIFO wait queue. Everything before the queue classes repeats the v2 rules and pins the v3 code inherits.
The module is loaded under its own name so these tests never exercise another version."""
import importlib.util
import os
import sys
import threading
import time
import unittest

_PATH = os.path.join(os.path.dirname(__file__), "..", "v3-optimized", "distributed_lock.py")
_spec = importlib.util.spec_from_file_location("distributed_lock_v3", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
LockServer = _module.LockServer
FencedStore = _module.FencedStore
DistributedLock = _module.DistributedLock


class FakeClock:
    def __init__(self):
        self.now = 100.0

    def __call__(self):
        return self.now


class TestFencedStoreV3(unittest.TestCase):
    def test_first_write_is_accepted_and_read_back(self):
        store = FencedStore()
        self.assertIs(True, store.write("k", 5, "a"))
        self.assertEqual("a", store.read("k"))
        self.assertEqual(5, store.highest_token("k"))

    def test_unknown_key_reads_none_and_token_zero(self):
        store = FencedStore()
        self.assertIsNone(store.read("nope"))
        self.assertEqual(0, store.highest_token("nope"))

    def test_older_token_is_rejected_and_value_is_kept(self):
        store = FencedStore()
        store.write("k", 5, "new")
        self.assertIs(False, store.write("k", 4, "stale"))
        self.assertEqual("new", store.read("k"))
        self.assertEqual(5, store.highest_token("k"))

    def test_equal_token_is_accepted(self):
        store = FencedStore()
        store.write("k", 5, "one")
        self.assertIs(True, store.write("k", 5, "two"))
        self.assertEqual("two", store.read("k"))

    def test_newer_token_is_accepted_and_raises_the_floor(self):
        store = FencedStore()
        store.write("k", 5, "one")
        self.assertIs(True, store.write("k", 9, "two"))
        self.assertEqual(9, store.highest_token("k"))
        self.assertIs(False, store.write("k", 8, "three"))

    def test_keys_are_fenced_independently(self):
        store = FencedStore()
        store.write("a", 9, "x")
        self.assertIs(True, store.write("b", 1, "y"))
        self.assertEqual("y", store.read("b"))
        self.assertEqual(1, store.highest_token("b"))

    def test_rejected_write_does_not_lower_the_floor(self):
        store = FencedStore()
        store.write("k", 5, "x")
        store.write("k", 2, "y")
        self.assertEqual(5, store.highest_token("k"))

    def test_token_must_be_a_positive_int(self):
        store = FencedStore()
        for bad in (0, -1, 1.5, True, None, "1"):
            with self.subTest(bad=bad):
                with self.assertRaises(ValueError) as ctx:
                    store.write("k", bad, "v")
                self.assertEqual("token must be a positive int", str(ctx.exception))

    def test_key_must_be_a_string(self):
        store = FencedStore()
        for bad in (None, 1, b"k"):
            with self.subTest(bad=bad):
                with self.assertRaises(ValueError) as ctx:
                    store.write(bad, 1, "v")
                self.assertEqual("key must be a string", str(ctx.exception))

    def test_invalid_write_changes_nothing(self):
        store = FencedStore()
        with self.assertRaises(ValueError):
            store.write("k", 0, "v")
        self.assertIsNone(store.read("k"))
        self.assertEqual(0, store.highest_token("k"))


class TestLeaseWithFencingV3(unittest.TestCase):
    def test_expired_holder_is_fenced_out_by_the_new_holder(self):
        clock = FakeClock()
        server = LockServer(clock=clock)
        store = FencedStore()
        old = server.acquire("r", "a", 5)
        self.assertEqual(1, old)
        clock.now += 6
        new = server.acquire("r", "b", 5)
        self.assertEqual(2, new)
        self.assertIs(True, store.write("r", new, "from b"))
        self.assertIs(False, store.write("r", old, "from a"))
        self.assertEqual("from b", store.read("r"))

    def test_lease_expires_exactly_at_its_ttl(self):
        clock = FakeClock()
        server = LockServer(clock=clock)
        server.acquire("r", "a", 5)
        clock.now += 4.9
        self.assertIsNone(server.acquire("r", "b", 5))
        clock.now += 0.1
        self.assertEqual(2, server.acquire("r", "b", 5))

    def test_same_client_reacquire_gets_a_fresh_larger_token(self):
        server = LockServer(clock=FakeClock())
        self.assertEqual(1, server.acquire("r", "a", 5))
        self.assertEqual(2, server.acquire("r", "a", 5))

    def test_tokens_grow_across_different_locks(self):
        server = LockServer(clock=FakeClock())
        self.assertEqual(1, server.acquire("r1", "a", 5))
        self.assertEqual(2, server.acquire("r2", "a", 5))

    def test_renew_checks_owner_token_and_expiry(self):
        clock = FakeClock()
        server = LockServer(clock=clock)
        token = server.acquire("r", "a", 5)
        self.assertIs(False, server.renew("missing", "a", 5, token))
        self.assertIs(False, server.renew("r", "b", 5, token))
        self.assertIs(False, server.renew("r", "a", 5, token + 1))
        clock.now += 5
        self.assertIs(True, server.renew("r", "a", 5, token))
        clock.now += 4.9
        self.assertIsNone(server.acquire("r", "b", 5))
        clock.now += 0.2
        self.assertIs(False, server.renew("r", "a", 5, token))

    def test_release_checks_owner_and_token(self):
        server = LockServer(clock=FakeClock())
        token = server.acquire("r", "a", 5)
        self.assertIs(False, server.release("missing", "a", token))
        self.assertIs(False, server.release("r", "b", token))
        self.assertIs(False, server.release("r", "a", token + 1))
        self.assertIs(True, server.release("r", "a", token))
        self.assertIs(False, server.release("r", "a", token))
        self.assertEqual(2, server.acquire("r", "b", 5))

    def test_client_acquire_and_release(self):
        server = LockServer(clock=FakeClock())
        lock = DistributedLock(server, "r", ttl=5, heartbeat_interval=60)
        self.assertEqual(1, lock.acquire(blocking=False))
        other = DistributedLock(server, "r", ttl=5, heartbeat_interval=60)
        self.assertIsNone(other.acquire(blocking=False))
        self.assertIsNone(other.acquire(blocking=True, timeout=0))
        self.assertIs(True, lock.release())
        self.assertIs(False, lock.release())
        self.assertEqual(2, other.acquire(blocking=False))
        other.release()


class CountingServer(LockServer):
    """Counts acquire calls so the polling rate of a blocking client can be pinned."""

    def __init__(self):
        super().__init__()
        self.acquire_calls = 0

    def acquire(self, lock_name, client_id, ttl, wait=False):
        self.acquire_calls += 1
        return super().acquire(lock_name, client_id, ttl, wait)


class SpyLock:
    """Wraps a real lock and counts how many times it is entered."""

    def __init__(self, inner):
        self._inner = inner
        self.entries = 0

    def __enter__(self):
        self.entries += 1
        return self._inner.__enter__()

    def __exit__(self, *exc):
        return self._inner.__exit__(*exc)


class RenewCountingServer(LockServer):
    def __init__(self):
        super().__init__()
        self.renew_calls = 0

    def renew(self, lock_name, client_id, ttl, token):
        self.renew_calls += 1
        return super().renew(lock_name, client_id, ttl, token)


class TestLocksAreUsedV3(unittest.TestCase):
    """Each shared-state method must run under its lock. A spy lock counts the entries."""

    def test_fenced_store_methods_take_the_lock(self):
        store = FencedStore()
        spy = SpyLock(store._lock)
        store._lock = spy
        store.write("k", 1, "v")
        self.assertEqual(1, spy.entries)
        store.read("k")
        self.assertEqual(2, spy.entries)
        store.highest_token("k")
        self.assertEqual(3, spy.entries)

    def test_lock_server_methods_take_the_lock(self):
        server = LockServer()
        spy = SpyLock(server._lock)
        server._lock = spy
        token = server.acquire("r", "a", 5)
        self.assertEqual(1, spy.entries)
        server.renew("r", "a", 5, token)
        self.assertEqual(2, spy.entries)
        server.release("r", "a", token)
        self.assertEqual(3, spy.entries)

    def test_client_acquire_and_release_take_the_local_lock(self):
        lock = DistributedLock(LockServer(), "r", ttl=5, heartbeat_interval=60)
        spy = SpyLock(lock._lock)
        lock._lock = spy
        lock.acquire(blocking=False)
        self.assertEqual(1, spy.entries)
        lock.release()
        self.assertEqual(2, spy.entries)

    def test_heartbeat_takes_the_local_lock_on_every_beat(self):
        lock = DistributedLock(LockServer(), "r", ttl=5, heartbeat_interval=0.1)
        spy = SpyLock(lock._lock)
        lock._lock = spy
        lock.acquire(blocking=False)
        time.sleep(0.55)
        beats = spy.entries - 1
        lock.release()
        self.assertGreaterEqual(beats, 3)


class TestHeartbeatAndTimeoutV3(unittest.TestCase):
    """These use the real clock with short intervals, so they depend on thread scheduling."""

    def test_heartbeat_keeps_the_lease_alive_past_its_ttl(self):
        server = LockServer()
        lock = DistributedLock(server, "r", ttl=0.5, heartbeat_interval=0.1)
        token = lock.acquire(blocking=False)
        time.sleep(1.2)
        self.assertEqual(token, lock.token)
        self.assertIsNone(server.acquire("r", "other", 5))
        self.assertIs(True, lock.release())

    def test_without_heartbeat_the_lease_expires(self):
        server = LockServer()
        lock = DistributedLock(server, "r", ttl=0.3, heartbeat_interval=60)
        lock.acquire(blocking=False)
        time.sleep(0.5)
        self.assertEqual(2, server.acquire("r", "other", 5))
        lock.release()

    def test_heartbeat_drops_the_token_when_the_lease_is_lost_and_stops(self):
        server = LockServer()
        lock = DistributedLock(server, "r", ttl=5, heartbeat_interval=0.1)
        token = lock.acquire(blocking=False)
        self.assertIs(True, server.release("r", lock.client_id, token))
        time.sleep(0.6)
        self.assertIsNone(lock.token)
        self.assertFalse(lock._heartbeat_thread.is_alive())
        self.assertIs(False, lock.release())

    def test_release_stops_the_heartbeat_thread(self):
        server = LockServer()
        lock = DistributedLock(server, "r", ttl=5, heartbeat_interval=0.1)
        lock.acquire(blocking=False)
        thread = lock._heartbeat_thread
        self.assertTrue(thread.is_alive())
        self.assertIs(True, lock.release())
        thread.join(1)
        self.assertFalse(thread.is_alive())
        self.assertIsNone(lock.token)

    def test_heartbeat_thread_is_a_daemon(self):
        lock = DistributedLock(LockServer(), "r", ttl=5, heartbeat_interval=60)
        lock.acquire(blocking=False)
        self.assertTrue(lock._heartbeat_thread.daemon)
        lock.release()

    def test_blocking_acquire_times_out_after_the_timeout(self):
        server = LockServer()
        server.acquire("r", "holder", 60)
        lock = DistributedLock(server, "r", ttl=5, heartbeat_interval=60)
        start = time.time()
        self.assertIsNone(lock.acquire(blocking=True, timeout=0.3))
        elapsed = time.time() - start
        self.assertGreaterEqual(elapsed, 0.3)
        self.assertLess(elapsed, 1.5)

    def test_blocking_acquire_without_timeout_waits_for_the_release(self):
        server = LockServer()
        token = server.acquire("r", "holder", 60)
        timer = threading.Timer(0.3, lambda: server.release("r", "holder", token))
        timer.start()
        lock = DistributedLock(server, "r", ttl=5, heartbeat_interval=60)
        start = time.time()
        self.assertEqual(2, lock.acquire())
        self.assertGreaterEqual(time.time() - start, 0.25)
        timer.join()
        lock.release()

    def test_blocking_acquire_polls_about_every_tenth_of_a_second(self):
        server = CountingServer()
        server.acquire("r", "holder", 60)
        server.acquire_calls = 0
        lock = DistributedLock(server, "r", ttl=5, heartbeat_interval=60)
        lock.acquire(blocking=True, timeout=1.05)
        self.assertGreaterEqual(server.acquire_calls, 8)
        self.assertLessEqual(server.acquire_calls, 12)

    def test_nonblocking_acquire_asks_the_server_once(self):
        server = CountingServer()
        server.acquire("r", "holder", 60)
        server.acquire_calls = 0
        lock = DistributedLock(server, "r", ttl=5, heartbeat_interval=60)
        self.assertIsNone(lock.acquire(blocking=False))
        self.assertEqual(1, server.acquire_calls)

    def test_reacquire_replaces_the_heartbeat_with_the_new_token(self):
        server = LockServer()
        lock = DistributedLock(server, "r", ttl=0.5, heartbeat_interval=0.1)
        lock.acquire(blocking=False)
        second = lock.acquire(blocking=False)
        time.sleep(0.8)
        self.assertEqual(second, lock.token)
        lock.release()


    def test_reacquire_after_release_keeps_the_heartbeat_running(self):
        server = LockServer()
        lock = DistributedLock(server, "r", ttl=0.4, heartbeat_interval=0.1)
        lock.acquire(blocking=False)
        lock.release()
        token = lock.acquire(blocking=False)
        time.sleep(1.0)
        self.assertEqual(token, lock.token)
        self.assertIsNone(server.acquire("r", "other", 5))
        lock.release()

    def test_release_stops_a_sleeping_heartbeat_before_it_returns(self):
        server = LockServer()
        lock = DistributedLock(server, "r", ttl=5, heartbeat_interval=60)
        lock.acquire(blocking=False)
        thread = lock._heartbeat_thread
        self.assertIs(True, lock.release())
        self.assertFalse(thread.is_alive())

    def test_heartbeat_renews_about_every_interval(self):
        server = RenewCountingServer()
        lock = DistributedLock(server, "r", ttl=5, heartbeat_interval=0.1)
        lock.acquire(blocking=False)
        time.sleep(1.0)
        lock.release()
        self.assertGreaterEqual(server.renew_calls, 6)
        self.assertLessEqual(server.renew_calls, 11)

    def test_heartbeat_waits_the_whole_interval_between_renews(self):
        server = RenewCountingServer()
        lock = DistributedLock(server, "r", ttl=5, heartbeat_interval=0.3)
        lock.acquire(blocking=False)
        time.sleep(1.4)
        lock.release()
        self.assertGreaterEqual(server.renew_calls, 3)
        self.assertLessEqual(server.renew_calls, 5)

    def test_release_after_the_lease_was_taken_over_returns_false(self):
        server = LockServer()
        lock = DistributedLock(server, "r", ttl=0.3, heartbeat_interval=60)
        lock.acquire(blocking=False)
        time.sleep(0.5)
        self.assertEqual(2, server.acquire("r", "other", 5))
        self.assertIs(False, lock.release())
        self.assertIsNone(lock.token)

    def test_release_without_a_token_does_nothing(self):
        server = LockServer()
        lock = DistributedLock(server, "r", ttl=5, heartbeat_interval=60)
        self.assertIs(False, lock.release())
        self.assertFalse(lock._stop_heartbeat.is_set())

    def test_heartbeat_thread_exits_right_after_it_loses_the_lease(self):
        server = LockServer()
        lock = DistributedLock(server, "r", ttl=5, heartbeat_interval=1.0)
        token = lock.acquire(blocking=False)
        thread = lock._heartbeat_thread
        server.release("r", lock.client_id, token)
        time.sleep(1.3)
        self.assertIsNone(lock.token)
        self.assertFalse(thread.is_alive())

class TestFairQueueV3(unittest.TestCase):
    def setUp(self):
        self.clock = FakeClock()
        self.server = LockServer(clock=self.clock, queue_timeout=10)
        self.server.acquire("r", "a", 5)

    def test_cancel_and_queue_length_take_the_server_lock(self):
        spy = SpyLock(self.server._lock)
        self.server._lock = spy
        self.server.cancel("r", "nobody")
        self.assertEqual(1, spy.entries)
        self.server.queue_length("r")
        self.assertEqual(2, spy.entries)
        self.server.acquire("r", "b", 5, wait=True)
        self.assertEqual(3, spy.entries)

    def test_waiter_joins_queue_and_nonwaiter_does_not(self):
        self.assertIsNone(self.server.acquire("r", "b", 5, wait=True))
        self.assertEqual(1, self.server.queue_length("r"))
        self.assertIsNone(self.server.acquire("r", "c", 5))
        self.assertIsNone(self.server.acquire("r", "c", 5, wait=False))
        self.assertEqual(1, self.server.queue_length("r"))

    def test_repeat_poll_keeps_a_single_place(self):
        self.server.acquire("r", "b", 5, wait=True)
        self.server.acquire("r", "b", 5, wait=True)
        self.assertEqual(1, self.server.queue_length("r"))

    def test_only_the_queue_head_takes_the_freed_lock(self):
        self.server.acquire("r", "b", 5, wait=True)
        self.server.acquire("r", "c", 5, wait=True)
        self.clock.now += 6
        self.assertIsNone(self.server.acquire("r", "c", 5, wait=True))
        self.assertIsNone(self.server.acquire("r", "d", 5, wait=True))
        self.assertEqual(2, self.server.acquire("r", "b", 5, wait=True))
        self.assertEqual(2, self.server.queue_length("r"))

    def test_latecomer_cannot_jump_the_queue_even_without_waiting(self):
        self.server.acquire("r", "b", 5, wait=True)
        self.clock.now += 6
        self.assertIsNone(self.server.acquire("r", "z", 5))
        self.assertIsNone(self.server.acquire("r", "z", 5, wait=True))
        self.assertEqual(2, self.server.acquire("r", "b", 5))

    def test_queue_is_served_in_arrival_order(self):
        for name in ("b", "c", "d"):
            self.server.acquire("r", name, 5, wait=True)
        order = []
        for name in ("b", "c", "d"):
            self.clock.now += 6
            token = self.server.acquire("r", name, 5, wait=True)
            order.append((name, token))
        self.assertEqual([("b", 2), ("c", 3), ("d", 4)], order)
        self.assertEqual(0, self.server.queue_length("r"))

    def test_free_lock_with_empty_queue_is_taken_at_once(self):
        self.clock.now += 6
        self.assertEqual(2, self.server.acquire("r", "z", 5, wait=True))
        self.assertEqual(0, self.server.queue_length("r"))

    def test_holder_can_reacquire_ahead_of_the_queue(self):
        self.server.acquire("r", "b", 5, wait=True)
        self.assertEqual(2, self.server.acquire("r", "a", 5, wait=True))
        self.assertEqual(1, self.server.queue_length("r"))

    def test_expired_holder_cannot_jump_ahead_of_a_queued_waiter(self):
        clock = FakeClock()
        server = LockServer(clock=clock, queue_timeout=10)
        server.acquire("r", "a", 5)
        server.acquire("r", "b", 5, wait=True)
        clock.now += 6
        self.assertIsNone(server.acquire("r", "a", 5))
        self.assertIsNone(server.acquire("r", "a", 5, wait=True))
        self.assertEqual(2, server.acquire("r", "b", 5, wait=True))

    def test_the_head_is_removed_from_the_queue_when_it_takes_the_lock(self):
        server = LockServer(clock=self.clock, queue_timeout=10)
        first = server.acquire("r", "a", 5)
        server.acquire("r", "b", 5, wait=True)
        server.acquire("r", "c", 5, wait=True)
        self.clock.now += 6
        token = server.acquire("r", "b", 5, wait=True)
        self.assertEqual(first + 1, token)
        self.assertEqual(1, server.queue_length("r"))
        self.assertIsNone(server.acquire("r", "c", 5, wait=True))
        self.assertIs(True, server.release("r", "b", token))
        self.assertEqual(token + 1, server.acquire("r", "c", 5, wait=True))
        self.assertEqual(0, server.queue_length("r"))

    def test_queues_are_per_lock(self):
        self.server.acquire("r", "b", 5, wait=True)
        self.assertEqual(2, self.server.acquire("other", "c", 5, wait=True))
        self.assertEqual(0, self.server.queue_length("other"))
        self.assertEqual(1, self.server.queue_length("r"))

    def test_stale_waiter_is_dropped_after_queue_timeout(self):
        self.server.acquire("r", "b", 5, wait=True)
        self.clock.now += 9.9
        self.assertEqual(1, self.server.queue_length("r"))
        self.clock.now += 0.1
        self.assertEqual(0, self.server.queue_length("r"))

    def test_polling_refreshes_the_waiter_and_keeps_its_place(self):
        held = self.server.acquire("r", "a", 1000)
        self.server.acquire("r", "b", 5, wait=True)
        self.server.acquire("r", "c", 5, wait=True)
        for _ in range(3):
            self.clock.now += 6
            self.server.acquire("r", "c", 5, wait=True)
            self.server.acquire("r", "b", 5, wait=True)
        # 18s since both joined, but both polled every 6s and b is still ahead of c
        self.assertEqual(2, self.server.queue_length("r"))
        self.assertIs(True, self.server.release("r", "a", held))
        self.assertIsNone(self.server.acquire("r", "c", 5, wait=True))
        self.assertEqual(3, self.server.acquire("r", "b", 5, wait=True))

    def test_dead_head_does_not_block_the_next_waiter(self):
        self.server.acquire("r", "b", 5, wait=True)
        self.clock.now += 6
        self.assertIsNone(self.server.acquire("r", "c", 5, wait=True))
        self.clock.now += 6
        self.assertEqual(2, self.server.acquire("r", "c", 5, wait=True))

    def test_cancel_removes_a_waiter(self):
        self.server.acquire("r", "b", 5, wait=True)
        self.server.acquire("r", "c", 5, wait=True)
        self.assertIs(True, self.server.cancel("r", "b"))
        self.assertIs(False, self.server.cancel("r", "b"))
        self.assertIs(False, self.server.cancel("r", "nobody"))
        self.assertIs(False, self.server.cancel("elsewhere", "c"))
        self.assertEqual(1, self.server.queue_length("r"))
        self.clock.now += 6
        self.assertEqual(2, self.server.acquire("r", "c", 5, wait=True))

    def test_cancel_of_an_expired_waiter_is_false(self):
        self.server.acquire("r", "b", 5, wait=True)
        self.clock.now += 10
        self.assertIs(False, self.server.cancel("r", "b"))

    def test_queue_timeout_must_be_positive_number(self):
        for bad in (0, -1, True, None, "5"):
            with self.subTest(bad=bad):
                with self.assertRaises(ValueError) as ctx:
                    LockServer(clock=self.clock, queue_timeout=bad)
                self.assertEqual("queue_timeout must be > 0", str(ctx.exception))
        self.assertIsNotNone(LockServer(clock=self.clock, queue_timeout=0.5))

    def test_default_queue_timeout_is_five_seconds(self):
        server = LockServer(clock=self.clock)
        server.acquire("r", "a", 100)
        server.acquire("r", "b", 5, wait=True)
        self.clock.now += 4.9
        self.assertEqual(1, server.queue_length("r"))
        self.clock.now += 0.1
        self.assertEqual(0, server.queue_length("r"))


class TestClientQueueV3(unittest.TestCase):
    def test_blocking_client_that_times_out_leaves_the_queue(self):
        server = LockServer(clock=FakeClock(), queue_timeout=10)
        server.acquire("r", "a", 5)
        waiter = DistributedLock(server, "r", ttl=5, heartbeat_interval=60)
        self.assertIsNone(waiter.acquire(blocking=True, timeout=0))
        self.assertEqual(0, server.queue_length("r"))

    def test_blocking_clients_wait_in_the_server_queue_in_order(self):
        server = LockServer(queue_timeout=10)
        holder = server.acquire("r", "holder", 60)
        first = DistributedLock(server, "r", ttl=5, heartbeat_interval=60)
        second = DistributedLock(server, "r", ttl=5, heartbeat_interval=60)
        results = {}
        a = threading.Thread(target=lambda: results.update(a=first.acquire(blocking=True, timeout=2.0)))
        b = threading.Thread(target=lambda: results.update(b=second.acquire(blocking=True, timeout=1.2)))
        a.start()
        self._wait_for_queue(server, 1)
        b.start()
        self._wait_for_queue(server, 2)
        self.assertIs(True, server.release("r", "holder", holder))
        a.join(3)
        b.join(3)
        self.assertEqual(2, results["a"])
        self.assertIsNone(results["b"])
        self.assertEqual(0, server.queue_length("r"))
        first.release()

    @staticmethod
    def _wait_for_queue(server, expected):
        deadline = time.time() + 2
        while time.time() < deadline and server.queue_length("r") != expected:
            time.sleep(0.02)
        assert server.queue_length("r") == expected, server.queue_length("r")

    def test_nonblocking_client_never_queues(self):
        server = LockServer(clock=FakeClock(), queue_timeout=10)
        server.acquire("r", "a", 5)
        client = DistributedLock(server, "r", ttl=5, heartbeat_interval=60)
        self.assertIsNone(client.acquire(blocking=False))
        self.assertEqual(0, server.queue_length("r"))

    def test_client_acquires_free_lock_and_releases(self):
        server = LockServer(clock=FakeClock())
        lock = DistributedLock(server, "r", ttl=5, heartbeat_interval=60)
        self.assertEqual(1, lock.acquire())
        self.assertIs(True, lock.release())
        self.assertIs(False, lock.release())


if __name__ == "__main__":
    unittest.main()
