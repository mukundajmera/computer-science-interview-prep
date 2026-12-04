"""Tests for the v2-extended CAP simulator (per-operation CP or AP).
The module is loaded under its own name so these tests never exercise v1."""
import importlib.util
import os
import sys
import unittest

_PATH = os.path.join(os.path.dirname(__file__), '..', 'v2-extended', 'cap_mode.py')
_spec = importlib.util.spec_from_file_location('cap_mode_v2', _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
CapDecision = _module.CapDecision
CapSystem = _module.CapSystem

CP = CapDecision("CP")
AP = CapDecision("AP")


class TestCapSystemV2(unittest.TestCase):
    def test_operations_without_an_override_use_the_default_mode(self):
        self.assertEqual(CapSystem(CP).mode_for("anything"), "CP")
        self.assertEqual(CapSystem(AP).mode_for("anything"), "AP")

    def test_an_override_wins_over_the_default(self):
        system = CapSystem(AP, {"charge_card": CP})
        self.assertEqual(system.mode_for("charge_card"), "CP")
        self.assertEqual(system.mode_for("read_feed"), "AP")
        system = CapSystem(CP, {"read_feed": AP})
        self.assertEqual(system.mode_for("read_feed"), "AP")
        self.assertEqual(system.mode_for("charge_card"), "CP")

    def test_during_a_partition_each_operation_follows_its_own_mode(self):
        system = CapSystem(AP, {"charge_card": CP})
        self.assertEqual(system.read("charge_card", True), "REJECTED_FOR_CONSISTENCY")
        self.assertEqual(system.read("read_feed", True), "STALE_OK")

    def test_without_a_partition_every_operation_succeeds(self):
        system = CapSystem(AP, {"charge_card": CP})
        self.assertEqual(system.read("charge_card", False), "OK")
        self.assertEqual(system.read("read_feed", False), "OK")

    def test_blank_or_non_string_operations_are_rejected(self):
        system = CapSystem(AP)
        for operation in ("", "   ", "\t\n", "\u00a0", "\u2003", "\u0085", None, 5):
            with self.assertRaises(ValueError):
                system.mode_for(operation)
            with self.assertRaises(ValueError):
                system.read(operation, True)

    def test_a_bad_default_or_override_is_rejected(self):
        with self.assertRaises(ValueError):
            CapSystem("CP")
        with self.assertRaises(ValueError):
            CapSystem(AP, {"charge_card": "CP"})
        with self.assertRaises(ValueError):
            CapSystem(AP, {" ": CP})
        for mode in ("CA", "cp", "", None, 1, ["CP"]):
            with self.assertRaises(ValueError):
                CapDecision(mode)

    def test_changing_the_callers_dict_afterwards_changes_nothing(self):
        overrides = {"charge_card": CP}
        system = CapSystem(AP, overrides)
        overrides["charge_card"] = AP
        overrides["read_feed"] = CP
        self.assertEqual(system.mode_for("charge_card"), "CP")
        self.assertEqual(system.mode_for("read_feed"), "AP")


if __name__ == '__main__':
    unittest.main()
