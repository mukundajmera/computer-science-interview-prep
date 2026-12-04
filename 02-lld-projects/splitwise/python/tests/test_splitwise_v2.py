"""
Tests for the v2-extended track of Splitwise.

v2 adds groups (create_group, add_member_to_group, group-scoped expenses)
and suggest_settlements, a greedy netting of the balance sheet.
"""
import unittest
import sys
from pathlib import Path


TEST_DIR = Path(__file__).resolve().parent
HELPER_DIR = TEST_DIR.parents[2] / "test_helpers"
if str(HELPER_DIR) not in sys.path:
    sys.path.insert(0, str(HELPER_DIR))

from imports import import_modules_from


SPLITWISE_MODULES = ["expense_manager", "expense", "split", "user", "group"]


def version_path(version: str) -> Path:
    return TEST_DIR.parent / version


class TestSplitwiseV2(unittest.TestCase):
    """Tests for v2 extended Splitwise implementation."""

    def setUp(self):
        """Set up test fixtures."""
        modules = import_modules_from(
            version_path("v2-extended"),
            ["expense_manager"],
            purge_modules=SPLITWISE_MODULES,
        )
        expense_manager = modules["expense_manager"]

        self.User = expense_manager.User
        self.ExpenseManager = expense_manager.ExpenseManager
        self.SplitType = expense_manager.SplitType

        self.manager = self.ExpenseManager()
        self.alice = self.User("U1", "Alice", "alice@email.com")
        self.bob = self.User("U2", "Bob", "bob@email.com")
        self.charlie = self.User("U3", "Charlie", "charlie@email.com")

        self.manager.add_user(self.alice)
        self.manager.add_user(self.bob)
        self.manager.add_user(self.charlie)

    def test_create_group(self):
        """Test group creation."""
        group = self.manager.create_group("Trip Group", "U1")

        self.assertIsNotNone(group)
        self.assertEqual(group.name, "Trip Group")
        self.assertIn(self.alice, group.members)

    def test_group_ids_are_sequential(self):
        """Each new group takes the next GRP number."""
        first = self.manager.create_group("One", "U1")
        second = self.manager.create_group("Two", "U2")

        self.assertEqual(first.group_id, "GRP1")
        self.assertEqual(second.group_id, "GRP2")

    def test_create_group_with_unknown_creator_returns_none(self):
        """Failure case: the creator must be a registered user."""
        self.assertIsNone(self.manager.create_group("Ghost", "U99"))

    def test_add_member_to_group(self):
        """Test adding members to group."""
        group = self.manager.create_group("Test Group", "U1")
        result = self.manager.add_member_to_group(group.group_id, "U2")

        self.assertTrue(result)
        self.assertIn(self.bob, group.members)

    def test_add_member_with_unknown_ids_returns_false(self):
        """Edge case: unknown group or user cannot be paired."""
        group = self.manager.create_group("Test Group", "U1")

        self.assertFalse(self.manager.add_member_to_group("GRP99", "U2"))
        self.assertFalse(self.manager.add_member_to_group(group.group_id, "U99"))

    def test_group_expense(self):
        """Test adding expense to a group."""
        group = self.manager.create_group("Dinner Group", "U1")
        self.manager.add_member_to_group(group.group_id, "U2")
        self.manager.add_member_to_group(group.group_id, "U3")

        expense = self.manager.add_expense(
            amount=90.0,
            description="Group Dinner",
            paid_by_id="U1",
            split_type=self.SplitType.EQUAL,
            participant_ids=["U1", "U2", "U3"],
            group_id=group.group_id
        )

        self.assertIsNotNone(expense)
        self.assertEqual(expense.group_id, group.group_id)
        self.assertIn(expense.expense_id, group.expense_ids)

    def test_group_expense_rejects_a_non_member_participant(self):
        """Failure case: every participant must belong to the group."""
        group = self.manager.create_group("Duo", "U1")

        expense = self.manager.add_expense(
            amount=50.0,
            description="Dinner",
            paid_by_id="U1",
            split_type=self.SplitType.EQUAL,
            participant_ids=["U1", "U2"],
            group_id=group.group_id
        )
        self.assertIsNone(expense)

        expense = self.manager.add_expense(
            amount=50.0,
            description="Dinner",
            paid_by_id="U1",
            split_type=self.SplitType.EQUAL,
            participant_ids=["U1"],
            group_id="GRP99"
        )
        self.assertIsNone(expense)

    def test_settlement_suggestions(self):
        """Settlements net the balance sheet greedily."""
        self.manager.add_expense(
            amount=90.0,
            description="Dinner",
            paid_by_id="U1",
            split_type=self.SplitType.EQUAL,
            participant_ids=["U1", "U2", "U3"]
        )

        settlements = self.manager.suggest_settlements()

        # Bob and Charlie each owe Alice 30.0; the order follows the
        # balance sheet's insertion order.
        self.assertEqual([("U2", "U1", 30.0), ("U3", "U1", 30.0)], settlements)

    def test_settlement_suggestions_empty_without_expenses(self):
        """Edge case: no expenses, nothing to settle."""
        self.assertEqual([], self.manager.suggest_settlements())


if __name__ == '__main__':
    unittest.main()
