"""Tests for the v3 idempotency key manager: retry after failure (inherited from v2) and in-progress lease takeover.
The module is loaded under its own name so these tests never exercise another version."""
import hashlib
import importlib.util
import os
import sys
import time
import unittest

_PATH = os.path.join(os.path.dirname(__file__), "..", "v3-optimized", "idempotency_key_manager.py")
_spec = importlib.util.spec_from_file_location("idempotency_key_manager_v3", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
IdempotencyKeyManager = _module.IdempotencyKeyManager
Record = _module.Record
Status = _module.Status
ConflictException = _module.ConflictException
InProgressException = _module.InProgressException


class Clock:
    def __init__(self, now=1000.0):
        self.now = now

    def __call__(self):
        return self.now


class SpyLock:
    def __init__(self):
        self.entered = 0
        self.exited = 0

    def __enter__(self):
        self.entered += 1

    def __exit__(self, *exc):
        self.exited += 1
        return False


class TestManagerV3(unittest.TestCase):
    def setUp(self):
        self.clock = Clock()
        self.m = IdempotencyKeyManager(10.0, self.clock, 30.0)

    def test_a_new_key_starts_an_in_progress_record(self):
        record = self.m.begin_request("k", "p")
        self.assertEqual(("k", Status.IN_PROGRESS, None, 1, 1010.0), (record.key, record.status, record.response,
                                                                       record.attempts, record.expires_at))
        self.assertEqual(hashlib.sha256(b"p").hexdigest(), record.payload_hash)
        self.assertIs(record, self.m.store["k"])

    def test_known_payload_hash(self):
        self.assertEqual("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                         self.m.begin_request("k", "abc").payload_hash)

    def test_a_none_payload_hashes_to_an_empty_string(self):
        self.assertEqual("", self.m.begin_request("k", None).payload_hash)
        with self.assertRaises(InProgressException):
            self.m.begin_request("k", None)

    def test_completing_a_request_makes_later_calls_replay_it(self):
        first = self.m.begin_request("k", "p")
        self.m.complete_request("k", "resp")
        again = self.m.begin_request("k", "p")
        self.assertIs(first, again)
        self.assertEqual((Status.COMPLETED, "resp", 1), (again.status, again.response, again.attempts))
        self.assertIs(first, self.m.begin_request("k", "p"))

    def test_a_different_payload_conflicts_whatever_the_status(self):
        self.m.begin_request("a", "p")
        self.m.begin_request("b", "p")
        self.m.complete_request("b", "r")
        self.m.begin_request("c", "p")
        self.m.fail_request("c")
        for key in ("a", "b", "c"):
            with self.assertRaises(ConflictException) as caught:
                self.m.begin_request(key, "other")
            self.assertIs(ConflictException, type(caught.exception))
            self.assertEqual("Payload mismatch for idempotency key", str(caught.exception))
        self.assertEqual(Status.FAILED, self.m.store["c"].status)
        self.assertEqual(1, self.m.store["c"].attempts)

    def test_the_same_payload_while_in_progress_is_rejected(self):
        self.m.begin_request("k", "p")
        with self.assertRaises(InProgressException) as caught:
            self.m.begin_request("k", "p")
        self.assertIs(InProgressException, type(caught.exception))
        self.assertEqual("Request is already in progress", str(caught.exception))

    def test_a_failed_request_can_be_retried_as_a_new_attempt(self):
        first = self.m.begin_request("k", "p")
        self.m.fail_request("k")
        self.assertEqual(Status.FAILED, first.status)
        self.clock.now = 1004.0
        retry = self.m.begin_request("k", "p")
        self.assertIsNot(first, retry)
        self.assertEqual((Status.IN_PROGRESS, None, 2, 1014.0), (retry.status, retry.response, retry.attempts,
                                                                  retry.expires_at))
        self.assertIs(retry, self.m.store["k"])
        self.assertEqual(Status.FAILED, first.status)

    def test_each_failure_adds_an_attempt_and_a_success_ends_the_retries(self):
        for expected in (1, 2, 3):
            record = self.m.begin_request("k", "p")
            self.assertEqual(expected, record.attempts)
            self.m.fail_request("k")
        record = self.m.begin_request("k", "p")
        self.assertEqual(4, record.attempts)
        self.m.complete_request("k", "ok")
        replay = self.m.begin_request("k", "p")
        self.assertEqual((Status.COMPLETED, "ok", 4), (replay.status, replay.response, replay.attempts))

    def test_a_record_is_live_until_strictly_after_its_expiry(self):
        self.m.begin_request("k", "p")
        self.clock.now = 1010.0
        with self.assertRaises(InProgressException):
            self.m.begin_request("k", "p")
        self.clock.now = 1010.5
        fresh = self.m.begin_request("k", "other")
        self.assertEqual((Status.IN_PROGRESS, 1, 1020.5), (fresh.status, fresh.attempts, fresh.expires_at))

    def test_an_expired_failed_record_restarts_at_attempt_one(self):
        self.m.begin_request("k", "p")
        self.m.fail_request("k")
        self.m.begin_request("k", "p")
        self.m.fail_request("k")
        self.clock.now = 1011.0
        self.assertEqual(1, self.m.begin_request("k", "p").attempts)

    def test_a_record_restarted_after_expiry_is_the_stored_one(self):
        self.m.begin_request("k", "p")
        self.clock.now = 1011.0
        fresh = self.m.begin_request("k", "p")
        self.assertIs(fresh, self.m.store["k"])
        self.m.complete_request("k", "resp")
        self.assertEqual((Status.COMPLETED, "resp"), (fresh.status, fresh.response))
        self.assertIs(fresh, self.m.begin_request("k", "p"))
        other = self.m.begin_request("j", "p")
        self.clock.now = 1030.0
        again = self.m.begin_request("j", "p")
        self.assertIsNot(other, again)
        with self.assertRaises(InProgressException):
            self.m.begin_request("j", "p")

    def test_cleanup_removes_only_records_past_their_expiry(self):
        self.m.begin_request("old", "p")
        self.clock.now = 1005.0
        self.m.begin_request("mid", "p")
        self.clock.now = 1010.0
        self.m.cleanup()
        self.assertEqual({"old", "mid"}, set(self.m.store))
        self.clock.now = 1010.5
        self.m.cleanup()
        self.assertEqual({"mid"}, set(self.m.store))

    def test_complete_and_fail_ignore_unknown_keys(self):
        self.m.complete_request("nope", "r")
        self.m.fail_request("nope")
        self.assertEqual({}, self.m.store)

    def test_complete_and_fail_touch_only_their_own_key(self):
        a = self.m.begin_request("a", "p")
        b = self.m.begin_request("b", "p")
        self.m.complete_request("a", "r")
        self.assertEqual((Status.COMPLETED, Status.IN_PROGRESS), (a.status, b.status))
        self.m.fail_request("b")
        self.assertEqual((Status.COMPLETED, Status.FAILED, None), (a.status, b.status, b.response))

    def test_every_public_method_holds_the_lock_once_and_releases_it(self):
        spy = SpyLock()
        self.m.lock = spy
        self.m.begin_request("k", "p")
        self.assertEqual((1, 1), (spy.entered, spy.exited))
        self.m.complete_request("k", "r")
        self.assertEqual((2, 2), (spy.entered, spy.exited))
        self.m.fail_request("k")
        self.assertEqual((3, 3), (spy.entered, spy.exited))
        self.m.cleanup()
        self.assertEqual((4, 4), (spy.entered, spy.exited))
        with self.assertRaises(ConflictException):
            self.m.begin_request("k", "other")
        self.assertEqual((5, 5), (spy.entered, spy.exited))

    def test_defaults(self):
        self.assertIs(time.time, IdempotencyKeyManager(1.0)._clock)
        record = Record("k", "h", 5.0)
        self.assertEqual((1, Status.IN_PROGRESS, None), (record.attempts, record.status, record.response))
        self.assertEqual(10.0, self.m.ttl_seconds)

    def test_defaults_of_the_lease(self):
        self.assertEqual(30.0, IdempotencyKeyManager(1.0).lease_seconds)
        self.assertEqual(0.0, Record("k", "h", 5.0).started_at)

    def test_every_new_record_remembers_when_it_started(self):
        self.assertEqual(1000.0, self.m.begin_request("a", "p").started_at)
        self.m.begin_request("b", "p")
        self.m.fail_request("b")
        self.clock.now = 1003.0
        self.assertEqual(1003.0, self.m.begin_request("b", "p").started_at)
        self.clock.now = 1011.0
        self.assertEqual(1011.0, self.m.begin_request("a", "q").started_at)

    def test_an_attempt_inside_its_lease_is_still_in_progress(self):
        self.m.begin_request("k", "p")
        self.clock.now = 1009.9
        with self.assertRaises(InProgressException):
            self.m.begin_request("k", "p")

    def test_an_attempt_past_its_lease_is_taken_over(self):
        lease = IdempotencyKeyManager(100.0, self.clock, 5.0)
        first = lease.begin_request("k", "p")
        self.clock.now = 1004.9
        with self.assertRaises(InProgressException):
            lease.begin_request("k", "p")
        self.clock.now = 1005.0
        taken = lease.begin_request("k", "p")
        self.assertIsNot(first, taken)
        self.assertEqual((Status.IN_PROGRESS, 2, 1005.0, 1105.0), (taken.status, taken.attempts, taken.started_at,
                                                                    taken.expires_at))
        self.assertIs(taken, lease.store["k"])

    def test_the_lease_restarts_after_a_takeover(self):
        lease = IdempotencyKeyManager(100.0, self.clock, 5.0)
        lease.begin_request("k", "p")
        self.clock.now = 1006.0
        lease.begin_request("k", "p")
        self.clock.now = 1010.0
        with self.assertRaises(InProgressException):
            lease.begin_request("k", "p")
        self.clock.now = 1011.0
        self.assertEqual(3, lease.begin_request("k", "p").attempts)

    def test_a_stale_attempt_with_another_payload_is_a_conflict_not_a_takeover(self):
        lease = IdempotencyKeyManager(100.0, self.clock, 5.0)
        first = lease.begin_request("k", "p")
        self.clock.now = 1050.0
        with self.assertRaises(ConflictException):
            lease.begin_request("k", "other")
        self.assertIs(first, lease.store["k"])

    def test_an_expired_record_wins_over_the_lease(self):
        lease = IdempotencyKeyManager(3.0, self.clock, 50.0)
        lease.begin_request("k", "p")
        self.clock.now = 1004.0
        record = lease.begin_request("k", "other")
        self.assertEqual((1, 1004.0), (record.attempts, record.started_at))

    def test_a_completed_record_is_never_taken_over(self):
        lease = IdempotencyKeyManager(100.0, self.clock, 5.0)
        first = lease.begin_request("k", "p")
        lease.complete_request("k", "r")
        self.clock.now = 1050.0
        self.assertIs(first, lease.begin_request("k", "p"))

    def test_completing_after_a_takeover_completes_the_new_attempt(self):
        lease = IdempotencyKeyManager(100.0, self.clock, 5.0)
        old = lease.begin_request("k", "p")
        self.clock.now = 1006.0
        new = lease.begin_request("k", "p")
        lease.complete_request("k", "r")
        self.assertEqual((Status.IN_PROGRESS, Status.COMPLETED), (old.status, new.status))


if __name__ == "__main__":
    unittest.main()
