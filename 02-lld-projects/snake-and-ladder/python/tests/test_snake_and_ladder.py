"""
Tests for Snake and Ladder Game
"""
import unittest
import sys
import os
import threading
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

class TestV1BasicSnakeAndLadder(unittest.TestCase):
    """Tests for V1 Basic Snake and Ladder"""
    
    def test_dice_roll_range(self):
        """Dice should roll within valid range"""
        mod = load_module('v1-basic', 'game_entities')
        dice = mod.Dice()
        for _ in range(100):
            roll = dice.roll()
            self.assertTrue(1 <= roll <= 6)
    
    def test_player_creation(self):
        """Player should be created with valid data"""
        mod = load_module('v1-basic', 'game_entities')
        player = mod.Player("P1", "Alice")
        self.assertEqual(player.id, "P1")
        self.assertEqual(player.name, "Alice")
        self.assertEqual(player.position, 0)
    
    def test_player_movement(self):
        """Player movement should work"""
        mod = load_module('v1-basic', 'game_entities')
        player = mod.Player("P1", "Alice")
        player.move_to(10)
        self.assertEqual(player.position, 10)
    
    def test_snake_creation(self):
        """Snake should be created with valid positions"""
        mod = load_module('v1-basic', 'game_entities')
        snake = mod.Snake(16, 6)
        self.assertEqual(snake.head, 16)
        self.assertEqual(snake.tail, 6)
    
    def test_snake_invalid_positions(self):
        """Snake should reject invalid positions"""
        mod = load_module('v1-basic', 'game_entities')
        with self.assertRaises(ValueError):
            mod.Snake(6, 16)
    
    def test_ladder_creation(self):
        """Ladder should be created with valid positions"""
        mod = load_module('v1-basic', 'game_entities')
        ladder = mod.Ladder(4, 14)
        self.assertEqual(ladder.bottom, 4)
        self.assertEqual(ladder.top, 14)
    
    def test_board_next_position(self):
        """Board should calculate next position correctly"""
        mod = load_module('v1-basic', 'board')
        board = mod.Board(100)
        self.assertEqual(board.get_next_position(0, 5), 5)
        self.assertEqual(board.get_next_position(10, 5), 15)
    
    def test_board_snake_effect(self):
        """Board should apply snake effect"""
        mod = load_module('v1-basic', 'board')
        board = mod.Board(100)
        board.add_snake(16, 6)
        self.assertEqual(board.get_next_position(10, 6), 6)
    
    def test_board_ladder_effect(self):
        """Board should apply ladder effect"""
        mod = load_module('v1-basic', 'board')
        board = mod.Board(100)
        board.add_ladder(4, 14)
        self.assertEqual(board.get_next_position(0, 4), 14)
    
    def test_board_beyond_size(self):
        """Board should prevent move beyond size"""
        mod = load_module('v1-basic', 'board')
        board = mod.Board(100)
        self.assertEqual(board.get_next_position(98, 5), 98)
    
    def test_game_minimum_players(self):
        """Game should require minimum 2 players"""
        mod = load_module('v1-basic', 'game')
        game = mod.Game()
        game.add_player("Alice")
        with self.assertRaises(RuntimeError):
            game.start_game()
    
    def test_game_adds_players(self):
        """Game should add players correctly"""
        mod = load_module('v1-basic', 'game')
        game = mod.Game()
        game.add_player("Alice")
        game.add_player("Bob")
        self.assertEqual(len(game.players), 2)

if __name__ == "__main__":
    unittest.main()
