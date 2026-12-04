"""
Tests for Vending Machine v3 Optimized.

v3 adds over v2: a transaction lock on VendingMachine (insert_money
acquires it, dispense and cancel_transaction release it), a machine id,
Coin.value_in_cents, and the DispenseWorkflowPolicy composition contracts.
The remaining v3 modules match v2, so the pins here focus on those deltas.
"""
import unittest
import sys
import os
from types import SimpleNamespace

# v3 modules share names with v1/v2 (already imported by the other
# suites), so evict any cached copies before importing v3.
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-optimized'))
for _name in ["coin", "currency", "inventory", "product", "slot",
              "vending_machine", "vending_machine_state",
              "dispense_workflow_policy"]:
    sys.modules.pop(_name, None)

from coin import Coin
from product import Product
from slot import Slot
from vending_machine import VendingMachine
from dispense_workflow_policy import DispenseWorkflowPolicy


class TestV3ValueInCents(unittest.TestCase):
    def test_value_in_cents_rounds_to_int(self):
        self.assertEqual(Coin.PENNY.value_in_cents, 1)
        self.assertEqual(Coin.NICKEL.value_in_cents, 5)
        self.assertEqual(Coin.DIME.value_in_cents, 10)
        self.assertEqual(Coin.QUARTER.value_in_cents, 25)
        self.assertEqual(Coin.HALF_DOLLAR.value_in_cents, 50)
        self.assertEqual(Coin.DOLLAR.value_in_cents, 100)

    def test_value_in_cents_is_int(self):
        for coin in Coin:
            self.assertIsInstance(coin.value_in_cents, int)


class TestV3DispenseWorkflowPolicy(unittest.TestCase):
    def _recording_policy(self, calls, reserve_ok):
        def try_reserve(slot):
            calls.append("reserve")
            return reserve_ok

        def apply(machine):
            calls.append("pay")

        def move(machine, next_state):
            calls.append("move:" + next_state)

        return DispenseWorkflowPolicy(
            SimpleNamespace(move=move),
            SimpleNamespace(apply=apply),
            SimpleNamespace(try_reserve=try_reserve))

    def test_execute_runs_reserve_pay_move_in_order(self):
        calls = []
        policy = self._recording_policy(calls, reserve_ok=True)
        self.assertTrue(policy.execute(object(), object()))
        self.assertEqual(calls, ["reserve", "pay", "move:DISPENSING"])

    def test_failed_reservation_short_circuits(self):
        calls = []
        policy = self._recording_policy(calls, reserve_ok=False)
        self.assertFalse(policy.execute(object(), object()))
        # payment must not be applied and no state move happens
        self.assertEqual(calls, ["reserve"])


class TestV3MachineId(unittest.TestCase):
    def test_default_machine_id(self):
        self.assertEqual(VendingMachine()._machine_id, "VM-001")

    def test_custom_machine_id(self):
        self.assertEqual(VendingMachine("VM-77")._machine_id, "VM-77")


class TestV3TransactionLock(unittest.TestCase):
    def _machine_with_product(self):
        machine = VendingMachine()
        machine.inventory.add_slot(Slot("A1", Product("A1", "Chips", 1.50), 5, 10))
        machine.inventory.add_coins(Coin.QUARTER, 20)
        return machine

    def test_insert_money_acquires_and_cancel_releases(self):
        machine = VendingMachine()
        machine.insert_money(Coin.DOLLAR)
        # the transaction lock is held by this thread after insert_money
        self.assertFalse(machine._transaction_lock.acquire(blocking=False))
        machine.cancel_transaction()
        self.assertTrue(machine._transaction_lock.acquire(blocking=False))
        machine._transaction_lock.release()

    def test_select_product_acquires_the_lock(self):
        machine = VendingMachine()
        # select_product acquires the transaction lock and does not
        # release it; on a fresh machine the idle state only prints,
        # so the lock stays held by this thread after the call
        machine.select_product("A1")
        self.assertFalse(machine._transaction_lock.acquire(blocking=False))
        machine.cancel_transaction()
        self.assertTrue(machine._transaction_lock.acquire(blocking=False))
        machine._transaction_lock.release()

    def test_dispense_releases_the_lock(self):
        machine = self._machine_with_product()
        machine.insert_money(Coin.DOLLAR)
        machine.insert_money(Coin.QUARTER)
        machine.insert_money(Coin.QUARTER)
        machine.select_product("A1")
        self.assertIsNotNone(machine.dispense())
        self.assertTrue(machine._transaction_lock.acquire(blocking=False))
        machine._transaction_lock.release()

    def test_same_thread_reentry_does_not_deadlock(self):
        machine = VendingMachine()
        machine.insert_money(Coin.DOLLAR)
        machine.insert_money(Coin.QUARTER)  # same thread must not block
        self.assertEqual(len(machine.cancel_transaction()), 2)

    def test_insert_none_coin_raises(self):
        machine = VendingMachine()
        with self.assertRaises(ValueError):
            machine.insert_money(None)
        # the failed insert must not leave the lock held
        self.assertTrue(machine._transaction_lock.acquire(blocking=False))
        machine._transaction_lock.release()


class TestV3AddSlot(unittest.TestCase):
    def test_add_slot_with_category(self):
        machine = VendingMachine()
        machine.add_slot("A1", "Chips", 0.75, category="SNACK", quantity=3)
        slot = machine.inventory.get_slot("A1")
        self.assertIsNotNone(slot)
        self.assertEqual(slot.quantity, 3)


if __name__ == "__main__":
    unittest.main()
