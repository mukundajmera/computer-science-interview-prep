"""Tests for the v3-optimized CAP simulator (AP reads within a staleness bound).
The module is loaded under its own name so these tests never exercise v1."""
import importlib.util
import os
import sys
import time
import unittest

_PATH = os.path.join(os.path.dirname(__file__), '..', 'v3-optimized', 'cap_mode.py')
_spec = importlib.util.spec_from_file_location('cap_mode_v3', _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
CapDecision = _module.CapDecision
CapSystem = _module.CapSystem

CP = CapDecision("CP")
AP = CapDecision("AP")


class FakeClock(object):
    def __init__(self):
        self.now = 1000

    def __call__(self):
        return self.now


def make(max_staleness_ms=100, overrides=None, default=AP):
    clock = FakeClock()
    return CapSystem(default, overrides, max_staleness_ms, clock), clock


class TestCapSystemV3(unittest.TestCase):
    def test_no_partition_means_ok_and_zero_staleness(self):
        system, clock = make()
        self.assertFalse(system.partitioned)
        self.assertEqual(system.read("read_feed"), "OK")
        clock.now += 10 ** 6
        self.assertEqual(system.staleness_ms(), 0)
        self.assertEqual(system.read("read_feed"), "OK")

    def test_an_ap_read_is_stale_ok_up_to_the_bound_and_rejected_after(self):
        system, clock = make(max_staleness_ms=100)
        system.start_partition()
        self.assertTrue(system.partitioned)
        self.assertEqual(system.read("read_feed"), "STALE_OK")
        clock.now += 100
        self.assertEqual(system.staleness_ms(), 100)
        self.assertEqual(system.read("read_feed"), "STALE_OK")
        clock.now += 1
        self.assertEqual(system.read("read_feed"), "REJECTED_STALENESS_EXCEEDED")

    def test_a_cp_operation_is_rejected_for_consistency_even_when_fresh(self):
        system, clock = make(overrides={"charge_card": CP})
        system.start_partition()
        self.assertEqual(system.read("charge_card"), "REJECTED_FOR_CONSISTENCY")
        clock.now += 10 ** 6
        self.assertEqual(system.read("charge_card"), "REJECTED_FOR_CONSISTENCY")

    def test_heal_clears_the_partition_and_the_staleness(self):
        system, clock = make()
        system.start_partition()
        clock.now += 500
        self.assertEqual(system.read("read_feed"), "REJECTED_STALENESS_EXCEEDED")
        system.heal()
        self.assertFalse(system.partitioned)
        self.assertEqual(system.read("read_feed"), "OK")
        system.start_partition()
        self.assertEqual(system.staleness_ms(), 0)
        self.assertEqual(system.read("read_feed"), "STALE_OK")

    def test_a_second_start_partition_keeps_the_first_start_time(self):
        system, clock = make(max_staleness_ms=100)
        system.start_partition()
        clock.now += 80
        system.start_partition()
        clock.now += 30
        self.assertEqual(system.staleness_ms(), 110)
        self.assertEqual(system.read("read_feed"), "REJECTED_STALENESS_EXCEEDED")

    def test_a_zero_bound_allows_only_the_instant_the_partition_starts(self):
        system, clock = make(max_staleness_ms=0)
        system.start_partition()
        self.assertEqual(system.read("read_feed"), "STALE_OK")
        clock.now += 1
        self.assertEqual(system.read("read_feed"), "REJECTED_STALENESS_EXCEEDED")

    def test_bad_arguments_are_rejected(self):
        with self.assertRaises(ValueError):
            CapSystem(AP, None, -1, FakeClock())
        with self.assertRaises(ValueError):
            CapSystem("AP")
        with self.assertRaises(ValueError):
            CapSystem(AP, {"charge_card": "CP"})
        system, _ = make()
        for operation in ("", "  ", "\t\n", "\u00a0", "\u2003", "\u0085", None):
            with self.assertRaises(ValueError):
                system.read(operation)
            with self.assertRaises(ValueError):
                system.mode_for(operation)

    def test_overrides_and_defaults_work_as_in_v2(self):
        system, _ = make(overrides={"charge_card": CP})
        self.assertEqual(system.mode_for("charge_card"), "CP")
        self.assertEqual(system.mode_for("read_feed"), "AP")
        system, _ = make(default=CP, overrides={"read_feed": AP})
        self.assertEqual(system.mode_for("read_feed"), "AP")
        self.assertEqual(system.mode_for("other"), "CP")

    def test_the_default_clock_is_a_running_clock_and_the_default_bound_is_5000(self):
        system = CapSystem(AP)
        self.assertEqual(system.max_staleness_ms, 5000)
        system.start_partition()
        self.assertEqual(system.read("read_feed"), "STALE_OK")
        time.sleep(0.05)
        self.assertTrue(40 <= system.staleness_ms() < 5000)
        clock = FakeClock()
        system = CapSystem(AP, None, clock=clock)
        system.start_partition()
        clock.now += 5000
        self.assertEqual(system.read("read_feed"), "STALE_OK")
        clock.now += 1
        self.assertEqual(system.read("read_feed"), "REJECTED_STALENESS_EXCEEDED")

    def test_changing_the_callers_dict_afterwards_changes_nothing(self):
        overrides = {"charge_card": CP}
        system, _ = make(overrides=overrides)
        overrides["charge_card"] = AP
        overrides["read_feed"] = CP
        self.assertEqual(system.mode_for("charge_card"), "CP")
        self.assertEqual(system.mode_for("read_feed"), "AP")

    def test_a_bad_mode_is_rejected(self):
        for mode in ("CA", "cp", "", None, 1, ["CP"]):
            with self.assertRaises(ValueError):
                CapDecision(mode)

    def test_the_staleness_bound_is_stored_and_must_be_a_non_negative_int(self):
        clock = FakeClock()
        self.assertEqual(CapSystem(AP, None, 250, clock).max_staleness_ms, 250)
        self.assertEqual(CapSystem(AP, None, 0, clock).max_staleness_ms, 0)
        for bound in (True, False, 1.5, "100", None, -1):
            with self.assertRaises(ValueError):
                CapSystem(AP, None, bound, clock)

    def test_a_clock_that_steps_backwards_counts_as_no_time_passed(self):
        system, clock = make(max_staleness_ms=100)
        system.start_partition()
        clock.now -= 500
        self.assertEqual(system.staleness_ms(), 0)
        self.assertEqual(system.read("read_feed"), "STALE_OK")
        clock.now += 700
        self.assertEqual(system.staleness_ms(), 200)
        self.assertEqual(system.read("read_feed"), "REJECTED_STALENESS_EXCEEDED")


if __name__ == '__main__':
    unittest.main()
