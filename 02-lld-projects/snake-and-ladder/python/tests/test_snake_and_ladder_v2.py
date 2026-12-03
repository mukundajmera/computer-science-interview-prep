"""
Tests for the v2-extended track of Snake and Ladder.

v2 replaces the plain snake/ladder maps with a TileEffectStrategy hierarchy
(SnakeEffectStrategy, LadderEffectStrategy) and a generic add_effect hook on
the board.
"""
import unittest
import sys
import os
import importlib.util

def load_module(version_dir, module_name):
    base_path = os.path.join(os.path.dirname(__file__), '..', version_dir)
    file_path = os.path.join(base_path, f'{module_name}.py')
    spec = importlib.util.spec_from_file_location(module_name, file_path)
    module = importlib.util.module_from_spec(spec)

    # Store old sys.modules to prevent pollution across versions
    old_mod = sys.modules.get(module_name)
    sys.modules[module_name] = module

    # Temporary prepend path to allow intra-module imports for this specific version
    sys.path.insert(0, base_path)

    try:
        spec.loader.exec_module(module)
    finally:
        sys.path.pop(0)
        if old_mod is not None:
            sys.modules[module_name] = old_mod
        else:
            del sys.modules[module_name]

    return module


def load_v2_board():
    """Load the v2 board module with the v2 game_entities on sys.modules."""
    ge_mod = load_module('v2-extended', 'game_entities')
    old_ge = sys.modules.get('game_entities')
    sys.modules['game_entities'] = ge_mod
    try:
        board_mod = load_module('v2-extended', 'board')
    finally:
        if old_ge is not None:
            sys.modules['game_entities'] = old_ge
        else:
            del sys.modules['game_entities']
    return ge_mod, board_mod


class TestV2ExtendedSnakeAndLadder(unittest.TestCase):
    """Tests for V2 Extended Snake and Ladder (Strategy Pattern)"""

    def test_strategy_pattern_snake(self):
        """Test snake effect strategy directly"""
        mod = load_module('v2-extended', 'game_entities')
        strategy = mod.SnakeEffectStrategy(20, 10)
        self.assertEqual(strategy.apply_effect(20), 10)
        self.assertEqual(strategy.apply_effect(15), 15)  # No effect if not head

    def test_strategy_pattern_ladder(self):
        """Test ladder effect strategy directly"""
        mod = load_module('v2-extended', 'game_entities')
        strategy = mod.LadderEffectStrategy(10, 20)
        self.assertEqual(strategy.apply_effect(10), 20)
        self.assertEqual(strategy.apply_effect(15), 15)  # No effect if not bottom

    def test_board_with_strategies(self):
        """Test board uses strategies correctly"""
        ge_mod, board_mod = load_v2_board()
        board = board_mod.Board(100)
        board.add_snake(16, 6)
        board.add_ladder(4, 14)

        self.assertEqual(board.get_next_position(10, 6), 6)  # Snake
        self.assertEqual(board.get_next_position(0, 4), 14)  # Ladder

    def test_snake_strategy_rejects_inverted_positions(self):
        """Failure case: a snake whose head is not above its tail raises."""
        mod = load_module('v2-extended', 'game_entities')
        with self.assertRaises(ValueError):
            mod.SnakeEffectStrategy(10, 20)
        with self.assertRaises(ValueError):
            mod.SnakeEffectStrategy(10, 10)

    def test_ladder_strategy_rejects_inverted_positions(self):
        """Failure case: a ladder whose bottom is not below its top raises."""
        mod = load_module('v2-extended', 'game_entities')
        with self.assertRaises(ValueError):
            mod.LadderEffectStrategy(20, 10)
        with self.assertRaises(ValueError):
            mod.LadderEffectStrategy(10, 10)

    def test_custom_effect_via_add_effect(self):
        """v2's add_effect hooks any TileEffectStrategy into the board."""
        ge_mod, board_mod = load_v2_board()

        class BoostEffect(ge_mod.TileEffectStrategy):
            """Test-local effect: boosts the piece three squares forward."""
            def apply_effect(self, position: int) -> int:
                return position + 3

        board = board_mod.Board(100)
        board.add_effect(10, BoostEffect())
        self.assertEqual(board.get_next_position(7, 3), 13)

    def test_add_effect_rejects_out_of_range_positions(self):
        """Edge case: effects must live on the board."""
        ge_mod, board_mod = load_v2_board()
        board = board_mod.Board(100)
        with self.assertRaises(ValueError):
            board.add_effect(0, ge_mod.SnakeEffectStrategy(5, 2))
        with self.assertRaises(ValueError):
            board.add_effect(101, ge_mod.SnakeEffectStrategy(5, 2))

    def test_has_snake_and_ladder_at(self):
        """The v2 board answers type queries from the strategy map."""
        ge_mod, board_mod = load_v2_board()
        board = board_mod.Board(100)
        board.add_snake(16, 6)
        board.add_ladder(4, 14)

        self.assertTrue(board.has_snake_at(16))
        self.assertFalse(board.has_ladder_at(16))
        self.assertTrue(board.has_ladder_at(4))
        self.assertFalse(board.has_snake_at(4))
        self.assertFalse(board.has_snake_at(50))

    def test_board_rejects_out_of_range_snake(self):
        """Failure case: a snake head beyond the board raises."""
        ge_mod, board_mod = load_v2_board()
        board = board_mod.Board(100)
        with self.assertRaises(ValueError):
            board.add_snake(101, 5)


if __name__ == "__main__":
    unittest.main()
