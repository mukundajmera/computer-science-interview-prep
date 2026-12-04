"""Tests for the v2-advanced PostgresPartitioner: month-bucket partition names
derived from the date prefix, including short and dash-less inputs.

(Converted from the pre-existing one-case stub test_partitioning.py; the
original assertion survives as test_full_date_gets_month_bucket.)
"""

import sys, os
import unittest
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-advanced'))
from partitioning import PostgresPartitioner


class TestPartitionerV2(unittest.TestCase):
    def test_full_date_gets_month_bucket(self):
        p = PostgresPartitioner()
        self.assertEqual(p.get_partition("2023-10-15"), "part_2023_10")

    def test_same_month_same_partition_regardless_of_day(self):
        p = PostgresPartitioner()
        self.assertEqual(p.get_partition("2023-10-01"),
                         p.get_partition("2023-10-31"))
        self.assertNotEqual(p.get_partition("2023-10-15"),
                            p.get_partition("2023-11-15"))

    def test_short_and_dashless_inputs_pinned(self):
        # Pinned as current behavior: Python slicing never raises on short
        # input (unlike the Java version, which throws - see findings), and
        # only literal '-' characters become underscores.
        p = PostgresPartitioner()
        self.assertEqual(p.get_partition("2023-1"), "part_2023_1")
        self.assertEqual(p.get_partition(""), "part_")
        self.assertEqual(p.get_partition("20231015"), "part_2023101")


if __name__ == "__main__":
    unittest.main()
