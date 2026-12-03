"""
Tests for the v3-optimized track of Splitwise.

v3 builds on v1 (not v2): it adds a Currency enum, lock-protected expense
and balance updates, record_payment, and get_simplified_settlements. The
v2 group API does not exist in v3.
"""
import unittest
import sys
import threading
from pathlib import Path


TEST_DIR = Path(__file__).resolve().parent
HELPER_DIR = TEST_DIR.parents[2] / "test_helpers"
if str(HELPER_DIR) not in sys.path:
    sys.path.insert(0, str(HELPER_DIR))

from imports import import_modules_from


SPLITWISE_MODULES = ["expense_manager", "expense", "split", "user", "group"]


def version_path(version: str) -> Path:
    return TEST_DIR.parent / version


class TestSplitwiseV3(unittest.TestCase):
    """Tests for v3 optimized Splitwise implementation."""

    def setUp(self):
        """Set up test fixtures."""
        modules = import_modules_from(
            version_path("v3-optimized"),
            ["expense_manager"],
            purge_modules=SPLITWISE_MODULES,
        )
        expense_manager = modules["expense_manager"]

        self.User = expense_manager.User
        self.ExpenseManager = expense_manager.ExpenseManager
        self.SplitType = expense_manager.SplitType
        self.Currency = expense_manager.Currency

        self.manager = self.ExpenseManager()
        self.alice = self.User("U1", "Alice", "alice@email.com")
        self.bob = self.User("U2", "Bob", "bob@email.com")
        self.charlie = self.User("U3", "Charlie", "charlie@email.com")

        self.manager.add_user(self.alice)
        self.manager.add_user(self.bob)
        self.manager.add_user(self.charlie)

    def test_thread_safe_expense_addition(self):
        """Test concurrent expense addition."""
        def add_expense(i):
            self.manager.add_expense(
                amount=100.0,
                description=f"Expense {i}",
                paid_by_id="U1",
                split_type=self.SplitType.EQUAL,
                participant_ids=["U1", "U2"]
            )

        threads = [threading.Thread(target=add_expense, args=(i,)) for i in range(5)]

        for t in threads:
            t.start()
        for t in threads:
            t.join()

        # All expenses should be added without error
        # Check that balances are correct (5 expenses of $100 each, split equally)
        # Bob should owe Alice $50 * 5 = $250
        bob_balance = self.manager.get_balance("U2")
        self.assertAlmostEqual(bob_balance.get("U1", 0), 250.0, places=2)

    def test_concurrent_expense_ids_are_unique(self):
        """The lock-protected counter never hands out the same id twice."""
        expenses = []
        lock = threading.Lock()

        def add_expense(i):
            expense = self.manager.add_expense(
                amount=10.0,
                description=f"Expense {i}",
                paid_by_id="U1",
                split_type=self.SplitType.EQUAL,
                participant_ids=["U1", "U2"]
            )
            with lock:
                expenses.append(expense)

        threads = [threading.Thread(target=add_expense, args=(i,)) for i in range(40)]
        for t in threads:
            t.start()
        for t in threads:
            t.join()

        ids = [e.expense_id for e in expenses]
        self.assertEqual(40, len(ids))
        self.assertEqual(40, len(set(ids)))

    def test_record_payment(self):
        """Test recording settlement payments."""
        # Add an expense
        self.manager.add_expense(
            amount=100.0,
            description="Dinner",
            paid_by_id="U1",
            split_type=self.SplitType.EQUAL,
            participant_ids=["U1", "U2"]
        )

        # Bob owes Alice $50
        bob_balance = self.manager.get_balance("U2")
        self.assertAlmostEqual(bob_balance.get("U1", 0), 50.0, places=2)

        # Bob pays Alice $50
        result = self.manager.record_payment("U2", "U1", 50.0)
        self.assertTrue(result)

        # Balance should be zero now
        bob_balance = self.manager.get_balance("U2")
        self.assertAlmostEqual(bob_balance.get("U1", 0), 0.0, places=2)

    def test_record_payment_rejects_invalid_payments(self):
        """Failure cases: non-positive amounts, unknown users, no debt."""
        self.manager.add_expense(
            amount=100.0,
            description="Dinner",
            paid_by_id="U1",
            split_type=self.SplitType.EQUAL,
            participant_ids=["U1", "U2"]
        )

        self.assertFalse(self.manager.record_payment("U2", "U1", 0.0))
        self.assertFalse(self.manager.record_payment("U2", "U1", -10.0))
        self.assertFalse(self.manager.record_payment("U2", "U99", 10.0))
        self.assertFalse(self.manager.record_payment("U99", "U1", 10.0))
        # Alice owes Bob nothing, so a payment in that direction is refused.
        self.assertFalse(self.manager.record_payment("U1", "U2", 10.0))
        # Bob and Charlie have no balance relationship at all (exactly 0.0).
        self.assertFalse(self.manager.record_payment("U2", "U3", 10.0))

    def test_record_payment_caps_at_the_outstanding_debt(self):
        """Edge case: overpaying settles only what is owed."""
        self.manager.add_expense(
            amount=100.0,
            description="Dinner",
            paid_by_id="U1",
            split_type=self.SplitType.EQUAL,
            participant_ids=["U1", "U2"]
        )

        # Bob owes 50.0 and pays 80.0; only 50.0 is applied.
        self.assertTrue(self.manager.record_payment("U2", "U1", 80.0))
        bob_balance = self.manager.get_balance("U2")
        self.assertAlmostEqual(bob_balance.get("U1", 0), 0.0, places=2)

    def test_optimized_settlements(self):
        """Test optimized settlement calculation."""
        # Create a chain of debts that can be simplified
        # A -> B -> C can become A -> C directly
        self.manager.add_expense(
            amount=100.0,
            description="Expense 1",
            paid_by_id="U2",
            split_type=self.SplitType.EXACT,
            participant_ids=["U1", "U2"],
            split_details=[100.0, 0.0]
        )

        self.manager.add_expense(
            amount=100.0,
            description="Expense 2",
            paid_by_id="U3",
            split_type=self.SplitType.EXACT,
            participant_ids=["U2", "U3"],
            split_details=[100.0, 0.0]
        )

        settlements = self.manager.get_simplified_settlements()

        # U1 owes U2 100 and U2 owes U3 100, which nets to U1 -> U3 directly.
        self.assertEqual([("U1", "U3", 100.0)], settlements)

    def test_currency_enum(self):
        """v3 exposes its supported currencies."""
        self.assertEqual("USD", self.Currency.USD.value)
        self.assertEqual("EUR", self.Currency.EUR.value)
        self.assertEqual("INR", self.Currency.INR.value)

    def test_v3_has_no_group_api(self):
        """Structural pin: v3 branched off v1, so the v2 groups are absent."""
        self.assertFalse(hasattr(self.manager, "create_group"))
        with self.assertRaises(TypeError):
            self.manager.add_expense(
                amount=10.0,
                description="Dinner",
                paid_by_id="U1",
                split_type=self.SplitType.EQUAL,
                participant_ids=["U1", "U2"],
                group_id="GRP1"
            )


if __name__ == '__main__':
    unittest.main()
