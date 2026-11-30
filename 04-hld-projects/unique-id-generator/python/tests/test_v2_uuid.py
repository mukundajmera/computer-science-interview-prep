import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-scaled')))

from v2_uuid import UUIDGen  # noqa: E402


class TestUUID(unittest.TestCase):
    def test_next_id_not_none(self):
        self.assertIsNotNone(UUIDGen().next_id())

    def test_consecutive_ids_differ(self):
        gen = UUIDGen()
        self.assertNotEqual(gen.next_id(), gen.next_id())

    def test_version_4(self):
        self.assertEqual(UUIDGen().next_id().version, 4)

    def test_unique_across_many(self):
        gen = UUIDGen()
        seen = {gen.next_id() for _ in range(1000)}
        self.assertEqual(len(seen), 1000)


if __name__ == "__main__":
    unittest.main()
