import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-distributed')))

from v3_fencing_lock import FencingLock, Resource  # noqa: E402


class TestFencingLock(unittest.TestCase):
    def test_acquire_returns_positive_fencing_token(self):
        self.assertGreater(FencingLock().acquire(), 0)

    def test_tokens_increase_across_holders(self):
        lock = FencingLock()
        t1 = lock.acquire()
        lock.release()
        t2 = lock.acquire()
        self.assertGreater(t2, t1)

    def test_second_acquire_while_held_returns_zero(self):
        lock = FencingLock()
        lock.acquire()
        self.assertEqual(lock.acquire(), 0)

    def test_resource_rejects_stale_token(self):
        lock = FencingLock()
        resource = Resource()
        t1 = lock.acquire()
        lock.release()
        t2 = lock.acquire()
        self.assertTrue(resource.write(t2, "val2"))
        self.assertFalse(resource.write(t1, "val1"))  # stale holder rejected


if __name__ == "__main__":
    unittest.main()
