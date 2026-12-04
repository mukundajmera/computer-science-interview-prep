"""Tests for the v3 chunked blob uploader: per-chunk checksums (from v2) and idle-session expiry.
The module is loaded under its own name so these tests never exercise another version."""
import hashlib
import importlib.util
import os
import sys
import time
import unittest

_PATH = os.path.join(os.path.dirname(__file__), "..", "v3-optimized", "chunked_blob_uploader.py")
_spec = importlib.util.spec_from_file_location("chunked_blob_uploader_v3", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
ChunkedBlobUploader = _module.ChunkedBlobUploader
UploadSession = _module.UploadSession

FULL = b"Hello, World!"
PART0 = b"Hello, "
PART1 = b"World!"


def sha(data):
    return hashlib.sha256(data).hexdigest()


class Clock:
    def __init__(self, now=1000.0):
        self.now = now

    def __call__(self):
        return self.now


class TestUploaderV3(unittest.TestCase):
    def setUp(self):
        self.clock = Clock()
        self.u = ChunkedBlobUploader(100.0, self.clock)

    def start(self, blob_id="b"):
        return self.u.initiate_session(blob_id, 2, len(FULL), sha(FULL))

    def test_upload_in_order_completes_and_stores_the_blob(self):
        sid = self.start()
        self.u.upload_chunk(sid, 0, PART0)
        self.assertEqual([1], self.u.get_missing_chunks(sid))
        self.u.upload_chunk(sid, 1, PART1)
        self.assertEqual([], self.u.get_missing_chunks(sid))
        self.assertIs(True, self.u.complete_session(sid))
        self.assertEqual(FULL, self.u.get_blob("b"))
        self.assertNotIn(sid, self.u.sessions)

    def test_out_of_order_chunks_are_assembled_by_index(self):
        sid = self.start()
        self.u.upload_chunk(sid, 1, PART1)
        self.u.upload_chunk(sid, 0, PART0)
        self.assertIs(True, self.u.complete_session(sid))
        self.assertEqual(FULL, self.u.get_blob("b"))

    def test_incomplete_session_does_not_complete(self):
        sid = self.start()
        self.u.upload_chunk(sid, 0, PART0)
        self.assertIs(False, self.u.complete_session(sid))
        self.assertIsNone(self.u.get_blob("b"))
        self.assertIn(sid, self.u.sessions)

    def test_whole_blob_checksum_mismatch_is_rejected(self):
        sid = self.u.initiate_session("b", 2, len(FULL), sha(b"other"))
        self.u.upload_chunk(sid, 0, PART0)
        self.u.upload_chunk(sid, 1, PART1)
        with self.assertRaises(ValueError) as caught:
            self.u.complete_session(sid)
        self.assertEqual("Checksum mismatch", str(caught.exception))
        self.assertIsNone(self.u.get_blob("b"))

    def test_invalid_session_and_chunk_index(self):
        for call in (lambda: self.u.upload_chunk("nope", 0, b"x"), lambda: self.u.get_missing_chunks("nope"),
                     lambda: self.u.complete_session("nope")):
            with self.assertRaises(ValueError) as caught:
                call()
            self.assertEqual("Invalid session ID", str(caught.exception))
        sid = self.start()
        for bad in (-1, 2):
            with self.assertRaises(ValueError) as caught:
                self.u.upload_chunk(sid, bad, b"x")
            self.assertEqual("Invalid chunk index", str(caught.exception))
        self.assertEqual([0, 1], self.u.get_missing_chunks(sid))

    def test_session_ids_are_unique(self):
        a, b = self.start("a"), self.start("b")
        self.assertNotEqual(a, b)
        self.assertEqual(2, len(self.u.sessions))

    def test_a_correct_chunk_checksum_is_accepted(self):
        sid = self.start()
        self.u.upload_chunk(sid, 0, PART0, sha(PART0))
        self.assertEqual([1], self.u.get_missing_chunks(sid))

    def test_a_wrong_chunk_checksum_is_rejected_and_nothing_is_stored(self):
        sid = self.start()
        with self.assertRaises(ValueError) as caught:
            self.u.upload_chunk(sid, 0, PART0, sha(b"other"))
        self.assertIs(ValueError, type(caught.exception))
        self.assertEqual("Chunk checksum mismatch", str(caught.exception))
        self.assertEqual([0, 1], self.u.get_missing_chunks(sid))
        self.u.upload_chunk(sid, 0, PART0, sha(PART0))
        self.assertEqual([1], self.u.get_missing_chunks(sid))

    def test_an_empty_chunk_with_its_checksum_is_checked_not_skipped(self):
        sid = self.start()
        self.u.upload_chunk(sid, 0, b"", sha(b""))
        with self.assertRaises(ValueError):
            self.u.upload_chunk(sid, 1, b"", sha(b"x"))

    def test_the_chunk_checksum_is_checked_before_the_chunk_index(self):
        sid = self.start()
        with self.assertRaises(ValueError) as caught:
            self.u.upload_chunk(sid, 9, PART0, sha(b"other"))
        self.assertEqual("Chunk checksum mismatch", str(caught.exception))

    def test_without_a_checksum_nothing_is_verified(self):
        sid = self.start()
        self.u.upload_chunk(sid, 0, b"anything")
        self.assertEqual([1], self.u.get_missing_chunks(sid))

    def test_a_session_keeps_the_values_it_was_created_with(self):
        session = UploadSession("s1", "blob", 3, 42, "abc")
        self.assertEqual(("s1", "blob", 3, 42, "abc", {}, False),
                         (session.session_id, session.blob_id, session.total_chunks, session.total_size,
                          session.expected_sha256, session.chunks, session.is_completed))

    def test_a_completed_session_rejects_more_chunks_and_assembly_needs_all_chunks(self):
        session = UploadSession("s", "b", 1, 1, sha(b"x"))
        session.add_chunk(0, b"x")
        session.assemble()
        with self.assertRaises(ValueError) as caught:
            session.add_chunk(0, b"x")
        self.assertEqual("Session already completed", str(caught.exception))
        with self.assertRaises(ValueError) as caught:
            UploadSession("s", "b", 2, 1, "h").assemble()
        self.assertEqual("Cannot assemble, missing chunks", str(caught.exception))

    def test_defaults(self):
        default = ChunkedBlobUploader()
        self.assertEqual(3600.0, default.session_ttl_seconds)
        self.assertIs(time.time, default._clock)
        self.assertEqual(0.0, UploadSession("s", "b", 1, 1, "h").last_activity)

    def test_a_new_session_is_stamped_with_the_clock(self):
        sid = self.start()
        self.assertEqual(1000.0, self.u.sessions[sid].last_activity)

    def test_an_idle_session_expires_strictly_after_the_ttl(self):
        sid = self.start()
        self.clock.now = 1100.0
        self.assertEqual([0, 1], self.u.get_missing_chunks(sid))
        self.clock.now = 1100.5
        with self.assertRaises(ValueError) as caught:
            self.u.get_missing_chunks(sid)
        self.assertIs(ValueError, type(caught.exception))
        self.assertEqual("Session expired", str(caught.exception))
        self.assertNotIn(sid, self.u.sessions)
        with self.assertRaises(ValueError) as caught:
            self.u.get_missing_chunks(sid)
        self.assertEqual("Invalid session ID", str(caught.exception))

    def test_every_operation_checks_expiry(self):
        for op in (lambda s: self.u.upload_chunk(s, 0, PART0), lambda s: self.u.get_missing_chunks(s),
                   lambda s: self.u.complete_session(s)):
            self.clock.now = 1000.0
            sid = self.start()
            self.clock.now = 1200.0
            with self.assertRaises(ValueError) as caught:
                op(sid)
            self.assertEqual("Session expired", str(caught.exception))

    def test_an_accepted_chunk_restarts_the_idle_clock(self):
        sid = self.start()
        self.clock.now = 1090.0
        self.u.upload_chunk(sid, 0, PART0)
        self.assertEqual(1090.0, self.u.sessions[sid].last_activity)
        self.clock.now = 1180.0
        self.u.upload_chunk(sid, 1, PART1)
        self.clock.now = 1270.0
        self.assertIs(True, self.u.complete_session(sid))

    def test_a_rejected_chunk_does_not_restart_the_idle_clock(self):
        sid = self.start()
        self.clock.now = 1050.0
        with self.assertRaises(ValueError):
            self.u.upload_chunk(sid, 0, PART0, sha(b"other"))
        with self.assertRaises(ValueError):
            self.u.upload_chunk(sid, 7, PART0)
        self.assertEqual(1000.0, self.u.sessions[sid].last_activity)

    def test_reading_missing_chunks_does_not_restart_the_idle_clock(self):
        sid = self.start()
        self.clock.now = 1050.0
        self.u.get_missing_chunks(sid)
        self.assertEqual(1000.0, self.u.sessions[sid].last_activity)

    def test_cleanup_drops_only_idle_sessions_and_counts_them(self):
        old = self.start("old")
        self.clock.now = 1060.0
        fresh = self.start("fresh")
        self.clock.now = 1100.0
        self.assertEqual(0, self.u.cleanup())
        self.clock.now = 1101.0
        self.assertEqual(1, self.u.cleanup())
        self.assertEqual({fresh}, set(self.u.sessions))
        self.assertNotIn(old, self.u.sessions)
        self.assertEqual(0, self.u.cleanup())

    def test_completed_blobs_survive_cleanup(self):
        sid = self.start()
        self.u.upload_chunk(sid, 0, PART0)
        self.u.upload_chunk(sid, 1, PART1)
        self.u.complete_session(sid)
        self.clock.now = 9999.0
        self.u.cleanup()
        self.assertEqual(FULL, self.u.get_blob("b"))


if __name__ == "__main__":
    unittest.main()
