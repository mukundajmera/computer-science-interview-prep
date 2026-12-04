"""Tests for Flyweight Pattern implementations."""
import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "v1-basic"))


class TestV1TreeForest(unittest.TestCase):
    """Tests for V1 Basic tree flyweights."""

    def test_factory_reuses_tree_type_for_same_intrinsic_state(self):
        from flyweight_demo import TreeTypeFactory

        TreeTypeFactory.reset()

        oak_a = TreeTypeFactory.get_tree_type("Oak", "Green", "rough-bark")
        oak_b = TreeTypeFactory.get_tree_type("Oak", "Green", "rough-bark")
        pine = TreeTypeFactory.get_tree_type("Pine", "DarkGreen", "needles")

        self.assertIs(oak_a, oak_b)
        self.assertIsNot(oak_a, pine)
        self.assertEqual(TreeTypeFactory.get_type_count(), 2)


if __name__ == "__main__":
    unittest.main()
