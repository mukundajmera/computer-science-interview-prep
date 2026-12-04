"""Tests for the v2 DNS resolver: negative caching.
The module is loaded under its own name so these tests never exercise another version."""
import importlib.util
import os
import sys
import time
import unittest

_PATH = os.path.join(os.path.dirname(__file__), "..", "v2-extended", "dns_resolver.py")
_spec = importlib.util.spec_from_file_location("dns_resolver_v2", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
DnsResolver = _module.DnsResolver


class Clock:
    def __init__(self):
        self.now = 1000.0

    def __call__(self):
        return self.now


class CountingRecords(dict):
    """A records dict that counts lookups of each name."""

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        self.lookups = []

    def get(self, key, default=None):
        self.lookups.append(key)
        return super().get(key, default)


class TestResolverV2(unittest.TestCase):
    def setUp(self):
        self.clock = Clock()
        self.records = CountingRecords({"a.com": ["1.1.1.1", "1.1.1.2"], "b.com": ["2.2.2.2"]})

    def make(self, **kw):
        return DnsResolver(self.records, clock=self.clock, **kw)

    def test_cache_hit_until_ttl_then_round_robin(self):
        r = self.make()
        self.assertEqual("1.1.1.1", r.resolve("a.com", ttl_seconds=10))
        self.clock.now += 9.9
        self.assertEqual("1.1.1.1", r.resolve("a.com", ttl_seconds=10))
        self.assertEqual(1, self.records.lookups.count("a.com"))
        self.clock.now += 0.1
        self.assertEqual("1.1.1.2", r.resolve("a.com", ttl_seconds=10))
        self.clock.now += 10
        self.assertEqual("1.1.1.1", r.resolve("a.com", ttl_seconds=10))

    def test_rotation_visits_every_address_in_order(self):
        self.records["many.com"] = ["3.3.3.1", "3.3.3.2", "3.3.3.3"]
        r = self.make()
        seen = []
        for _ in range(4):
            seen.append(r.resolve("many.com", ttl_seconds=1))
            self.clock.now += 1
        self.assertEqual(["3.3.3.1", "3.3.3.2", "3.3.3.3", "3.3.3.1"], seen)

    def test_default_ttl_is_sixty_seconds(self):
        r = self.make()
        r.resolve("a.com")
        self.clock.now += 59.9
        self.assertEqual("1.1.1.1", r.resolve("a.com"))
        self.clock.now += 0.2
        self.assertEqual("1.1.1.2", r.resolve("a.com"))

    def test_each_domain_has_its_own_cache_and_rotation(self):
        r = self.make()
        self.assertEqual("1.1.1.1", r.resolve("a.com"))
        self.assertEqual("2.2.2.2", r.resolve("b.com"))
        self.assertEqual("1.1.1.1", r.resolve("a.com"))

    def test_empty_records_are_rejected(self):
        for bad in ({}, None):
            with self.assertRaises(ValueError) as ctx:
                DnsResolver(bad)
            self.assertEqual("records cannot be empty", str(ctx.exception))

    def test_an_empty_address_list_is_a_miss(self):
        self.records["c.com"] = []
        self.assertIsNone(self.make().resolve("c.com"))

    def test_negative_ttl_must_be_a_non_negative_number(self):
        for bad in (-1, -0.1, True, False):
            with self.subTest(bad=bad):
                with self.assertRaises(ValueError) as ctx:
                    self.make(negative_ttl_seconds=bad)
                self.assertEqual("negative_ttl_seconds must be >= 0", str(ctx.exception))
        self.make(negative_ttl_seconds=0)

    def test_a_miss_is_cached_for_the_negative_ttl(self):
        r = self.make(negative_ttl_seconds=30)
        self.assertIsNone(r.resolve("x.com"))
        self.clock.now += 29.9
        self.assertIsNone(r.resolve("x.com"))
        self.assertIsNone(r.resolve("x.com"))
        self.assertEqual(1, self.records.lookups.count("x.com"))
        self.clock.now += 0.1
        self.assertIsNone(r.resolve("x.com"))
        self.assertEqual(2, self.records.lookups.count("x.com"))

    def test_a_cached_miss_hides_a_record_added_later_until_it_expires(self):
        r = self.make(negative_ttl_seconds=30)
        self.assertIsNone(r.resolve("new.com"))
        self.records["new.com"] = ["9.9.9.9"]
        self.assertIsNone(r.resolve("new.com"))
        self.clock.now += 30
        self.assertEqual("9.9.9.9", r.resolve("new.com"))
        self.assertEqual("9.9.9.9", r.resolve("new.com"))

    def test_zero_negative_ttl_never_caches_a_miss(self):
        r = self.make(negative_ttl_seconds=0)
        self.assertIsNone(r.resolve("x.com"))
        self.assertIsNone(r.resolve("x.com"))
        self.assertEqual(2, self.records.lookups.count("x.com"))

    def test_default_negative_ttl_is_thirty_seconds(self):
        r = self.make()
        r.resolve("x.com")
        self.clock.now += 29.9
        r.resolve("x.com")
        self.assertEqual(1, self.records.lookups.count("x.com"))
        self.clock.now += 0.2
        r.resolve("x.com")
        self.assertEqual(2, self.records.lookups.count("x.com"))

    def test_a_miss_for_one_name_does_not_affect_another(self):
        r = self.make()
        self.assertIsNone(r.resolve("x.com"))
        self.assertEqual("2.2.2.2", r.resolve("b.com"))

    def test_a_positive_answer_clears_the_miss(self):
        r = self.make(negative_ttl_seconds=30)
        self.assertIsNone(r.resolve("late.com"))
        self.records["late.com"] = ["8.8.8.8"]
        self.clock.now += 30
        self.assertEqual("8.8.8.8", r.resolve("late.com", ttl_seconds=5))
        del self.records["late.com"]
        self.clock.now += 5
        self.assertIsNone(r.resolve("late.com"))
        self.records["late.com"] = ["8.8.4.4"]
        self.assertIsNone(r.resolve("late.com"))

    def test_a_cached_answer_wins_over_a_miss_entry(self):
        r = self.make(negative_ttl_seconds=30)
        self.assertEqual("2.2.2.2", r.resolve("b.com", ttl_seconds=100))
        del self.records["b.com"]
        self.assertEqual("2.2.2.2", r.resolve("b.com"))

    def test_the_real_clock_is_the_default(self):
        r = DnsResolver({"a.com": ["1.1.1.1"]})
        self.assertIs(time.time, r._clock)
        self.assertEqual("1.1.1.1", r.resolve("a.com", ttl_seconds=60))
        self.assertIsNone(r.resolve("zzz.com"))


if __name__ == "__main__":
    unittest.main()
