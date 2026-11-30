import os
import sys
import time
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-scaled')))

from v2_lock import LockV2  # noqa: E402


class TestLockV2(unittest.TestCase):
    def test_acquire_free_lock(self):
        self.assertTrue(LockV2().acquire())

    def test_second_acquire_fails_while_held(self):
        lock = LockV2()
        self.assertTrue(lock.acquire())
        self.assertFalse(lock.acquire())

    def test_acquire_after_release(self):
        lock = LockV2()
        lock.acquire()
        lock.release()
        self.assertTrue(lock.acquire())

    def test_expired_lock_can_be_reacquired(self):
        lock = LockV2()
        self.assertTrue(lock.acquire())
        time.sleep(1.1)  # past the 1 s lease
        self.assertTrue(lock.acquire())  # expired lease is taken over without release


if __name__ == "__main__":
    unittest.main()
