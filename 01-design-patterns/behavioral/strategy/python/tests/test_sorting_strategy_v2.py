"""Strategy pattern v2 tests: pluggable sorting functions."""
import importlib.util
from pathlib import Path
import unittest


PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, relative_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / relative_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module

sorting_v2 = load_module("sorting_strategy_v2", "python/v2-pythonic/sorting_strategy.py")

DATA = [5, -3, 9, 1, 1, -7, 4]


class TestSortingStrategyV2(unittest.TestCase):
    def test_each_named_strategy_sorts_correctly(self):
        expected = sorted(DATA)
        for name in ("bubble", "quick", "merge", "builtin"):
            with self.subTest(strategy=name):
                self.assertEqual(expected, sorting_v2.get_strategy(name)(DATA))
        self.assertEqual(sorted(DATA, reverse=True), sorting_v2.get_strategy("reverse")(DATA))

    def test_strategies_do_not_mutate_input(self):
        original = list(DATA)
        for fn in (sorting_v2.bubble_sort, sorting_v2.quick_sort, sorting_v2.merge_sort):
            fn(DATA)
            self.assertEqual(original, DATA)

    def test_set_strategy_swaps_behaviour_at_runtime(self):
        sorter = sorting_v2.SmartSorter()
        self.assertEqual(sorted(DATA), sorter.sort(DATA))
        sorter.set_strategy(sorting_v2.reverse_sort)
        self.assertEqual(sorted(DATA, reverse=True), sorter.sort(DATA))
        sorter.set_strategy(sorting_v2.absolute_sort)
        self.assertEqual([1, 1, -3, 4, 5, -7, 9], sorter.sort(DATA))

    def test_auto_select_picks_by_size(self):
        sorter = sorting_v2.SmartSorter()
        sorter.auto_select(9)
        self.assertIs(sorting_v2.bubble_sort, sorter._strategy)
        sorter.auto_select(10)
        self.assertIs(sorting_v2.quick_sort, sorter._strategy)
        sorter.auto_select(999)
        self.assertIs(sorting_v2.quick_sort, sorter._strategy)
        sorter.auto_select(1000)
        self.assertIs(sorting_v2.merge_sort, sorter._strategy)

    def test_unknown_strategy_name_and_empty_input(self):
        with self.assertRaisesRegex(ValueError, "Unknown strategy"):
            sorting_v2.get_strategy("heap")
        for fn in (sorting_v2.bubble_sort, sorting_v2.quick_sort, sorting_v2.merge_sort):
            self.assertEqual([], fn([]))


if __name__ == "__main__":
    unittest.main()
