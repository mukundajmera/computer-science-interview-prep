"""
Tests for the State Pattern v1 vending machine.
"""
import os
import sys
import unittest


sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "v1-basic"))


class TestV1VendingMachineState(unittest.TestCase):
    """Tests for V1 Basic Vending Machine State."""

    def test_paid_selection_dispenses_and_returns_to_idle(self):
        """Selecting with enough balance should dispense and reset."""
        from state_demo import IdleState, VendingMachine

        machine = VendingMachine()

        machine.insert_money(1.00)
        machine.insert_money(0.50)
        machine.select_product()

        self.assertEqual(machine.balance, 0)
        self.assertIsInstance(machine._state, IdleState)


if __name__ == "__main__":
    unittest.main()
