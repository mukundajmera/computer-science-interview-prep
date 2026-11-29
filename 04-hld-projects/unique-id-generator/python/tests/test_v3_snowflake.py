import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-distributed')))

from v3_snowflake import Snowflake  # noqa: E402


class TestSnowflake(unittest.TestCase):
    def test_ids_are_unique_across_many(self):
        snowflake = Snowflake(1)
        seen = {snowflake.next_id() for _ in range(5000)}  # spans same-ms rollovers
        self.assertEqual(len(seen), 5000)

    def test_ids_are_monotonic(self):
        snowflake = Snowflake(1)
        prev = -1
        for _ in range(1000):
            current = snowflake.next_id()
            self.assertGreater(current, prev)
            prev = current

    def test_worker_id_bits_are_encoded(self):
        snowflake_id = Snowflake(7).next_id()
        self.assertEqual((snowflake_id >> 12) & 0x3FF, 7)  # worker id occupies bits 12..21

    def test_clock_backwards_raises(self):
        snowflake = Snowflake(1)
        snowflake.next_id()
        snowflake.last_timestamp = 10**15  # far future: wall clock now looks backwards
        with self.assertRaises(Exception) as ctx:
            snowflake.next_id()
        self.assertIn("Clock moved backwards", str(ctx.exception))


if __name__ == "__main__":
    unittest.main()
