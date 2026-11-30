import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v1-basic')))

from v1_lock import LockV1  # noqa: E402


class TestLockV1(unittest.TestCase):
    def test_acquire_free_lock(self):
        self.assertTrue(LockV1().acquire())

    def test_second_acquire_fails_while_held(self):
        lock = LockV1()
        self.assertTrue(lock.acquire())
        self.assertFalse(lock.acquire())

    def test_acquire_after_release(self):
        lock = LockV1()
        lock.acquire()
        lock.release()
        self.assertTrue(lock.acquire())

    def test_repeated_cycles(self):
        lock = LockV1()
        for _ in range(3):
            self.assertTrue(lock.acquire())
            lock.release()


if __name__ == "__main__":
    unittest.main()
