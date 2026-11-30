"""Tests for the multi-region demo (mirrors ConflictResolutionDemoTest.java)."""

import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import conflict_resolution_demo as crd


class TestConflictResolution(unittest.TestCase):
    def test_lww_keeps_highest_timestamp(self):
        a = crd.LWWRegister("A")
        b = crd.LWWRegister("B")
        a.write("from-a", timestamp=200)
        b.write("from-b", timestamp=100)
        a.replicate_to(b)
        self.assertEqual("from-a", b.value)
        self.assertEqual(200, b.timestamp)
        # An older value arriving later is ignored.
        a.write("late-old", timestamp=150)
        self.assertEqual("from-a", a.value)

    def test_lww_clock_skew_silently_drops_newer_write(self):
        # THEORY.md: if A's clock runs ahead, A's older write overwrites
        # B's newer one. B writes at true t=100; A wrote 10ms earlier but
        # its clock is 50ms ahead, stamping 140.
        a = crd.LWWRegister("A")
        b = crd.LWWRegister("B")
        a.write("stale-write", timestamp=140)  # causally older
        b.write("newer-write", timestamp=100)  # causally newer
        a.replicate_to(b)
        self.assertEqual("stale-write", b.value)  # data lost to skew

    def test_crdt_counters_converge_and_survive_duplicates(self):
        # G-Counter: order and duplicate merges do not change the total.
        a = crd.GCounter("A")
        b = crd.GCounter("B")
        c = crd.GCounter("C")
        a.increment(3)
        b.increment(4)
        c.increment(1)
        a.merge(b)
        a.merge(c)
        c.merge(a)
        c.merge(b)   # different order
        b.merge(a)
        b.merge(c)
        b.merge(a)   # duplicate delivery
        self.assertEqual(8, a.value)
        self.assertEqual(8, b.value)
        self.assertEqual(8, c.value)
        # PN-Counter: presence-style counts support decrements.
        pn = crd.PNCounter("A")
        pn.increment(5)
        pn.decrement(2)
        peer = crd.PNCounter("B")
        peer.increment(1)
        pn.merge(peer)
        self.assertEqual(4, pn.value)


if __name__ == "__main__":
    unittest.main()
