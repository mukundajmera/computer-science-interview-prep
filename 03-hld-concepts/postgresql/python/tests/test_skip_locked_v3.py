"""Tests for the v3-expert SkipLockedQueue: FIFO order, empty dequeue, and
interleaved operations.

(Converted from the pre-existing one-case stub test_skip_locked.py; the
original assertion survives as test_fifo_order.)
"""

import sys, os
import unittest
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-expert'))
from skip_locked import SkipLockedQueue


class TestSkipLockedV3(unittest.TestCase):
    def test_fifo_order(self):
        q = SkipLockedQueue()
        q.enqueue(1)
        q.enqueue(2)
        q.enqueue(3)
        self.assertEqual(q.dequeue(), 1)
        self.assertEqual(q.dequeue(), 2)
        self.assertEqual(q.dequeue(), 3)

    def test_empty_dequeue_returns_none(self):
        q = SkipLockedQueue()
        self.assertIsNone(q.dequeue())
        q.enqueue(1)
        self.assertEqual(q.dequeue(), 1)
        self.assertIsNone(q.dequeue())  # drained again

    def test_interleaved_enqueue_dequeue(self):
        q = SkipLockedQueue()
        q.enqueue("a")
        self.assertEqual(q.dequeue(), "a")
        q.enqueue("b")
        q.enqueue("c")
        self.assertEqual(q.dequeue(), "b")
        q.enqueue("d")
        self.assertEqual([q.dequeue(), q.dequeue()], ["c", "d"])
        self.assertIsNone(q.dequeue())


if __name__ == "__main__":
    unittest.main()
