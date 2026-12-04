"""Tests for the v2-realistic async replication.

Pins read routing and consistency behaviour with bounded replication delays:
reads happen well inside the delay window, so no test depends on a race.
"""

import os
import sys
import time
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-realistic'))

from async_replication import AsyncReplication


class TestAsyncReplicationV2(unittest.TestCase):
    def tearDown(self):
        db = getattr(self, "db", None)
        if db is not None:
            db.shutdown()

    def test_read_eventual_before_replication_returns_none(self):
        # Delay far longer than the read, so the replica cannot have the data.
        self.db = AsyncReplication(replica_count=2, replication_delay_ms=1500)
        self.db.write("k", "v")
        self.assertIsNone(self.db.read_eventual("k"))

    def test_read_consistent_falls_back_to_primary_before_replication(self):
        self.db = AsyncReplication(replica_count=2, replication_delay_ms=1500)
        self.db.write("k", "v")
        # No replica can be caught up inside the delay window, so the value
        # comes from the primary fallback.
        self.assertEqual(self.db.read_consistent("k"), "v")

    def test_read_consistent_unknown_key_uses_eventual_path(self):
        self.db = AsyncReplication(replica_count=2, replication_delay_ms=1500)
        # Never written: read_consistent delegates to read_eventual, which
        # reads a (still empty) replica.
        self.assertIsNone(self.db.read_consistent("never-written"))

    def test_first_eventual_read_uses_second_replica(self):
        # Pinned as current behavior: the round-robin index is incremented before the
        # replica is picked, so the first read hits replicas[1], not
        # replicas[0]. (Java v2 picks replica-0 first; see findings log.)
        self.db = AsyncReplication(replica_count=2, replication_delay_ms=1500)
        with self.db._replicas[0]._lock:
            self.db._replicas[0]._data["k"] = _entry("from-replica-0")
        with self.db._replicas[1]._lock:
            self.db._replicas[1]._data["k"] = _entry("from-replica-1")

        self.assertEqual(self.db.read_eventual("k"), "from-replica-1")
        self.assertEqual(self.db.read_eventual("k"), "from-replica-0")
        self.assertEqual(self.db.read_eventual("k"), "from-replica-1")

    def test_eventual_read_sees_value_after_replication(self):
        self.db = AsyncReplication(replica_count=1, replication_delay_ms=50)
        self.db.write("k", "v")
        deadline = time.time() + 5.0
        value = None
        while time.time() < deadline:
            value = self.db.read_eventual("k")
            if value is not None:
                break
            time.sleep(0.05)
        self.assertEqual(value, "v")


def _entry(value):
    from async_replication import Entry
    return Entry(value, time.time())


if __name__ == "__main__":
    unittest.main()
