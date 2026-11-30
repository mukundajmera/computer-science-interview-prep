"""
Tests for Tic-Tac-Toe v2 Extended: the minimax AIPlayer and the Move
value type ported from the Java v2 (AT-096).
"""
import unittest
import sys
import os

# v2-extended modules share names with v1-basic (already imported by the
# onboarding suite), so evict any cached copies before importing v2.
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-extended'))
for _name in ["mark", "position", "game_state", "board", "win_checker",
              "player", "ai_player", "move", "game"]:
    sys.modules.pop(_name, None)

from mark import Mark
from position import Position
from board import Board
from player import HumanPlayer
from ai_player import AIPlayer
from move import Move


def _play(board, row, col, mark):
    assert board.place_mark(Position(row, col), mark)


class TestAIPlayer(unittest.TestCase):
    def test_takes_immediate_win(self):
        board = Board(3)
        _play(board, 0, 0, Mark.X)
        _play(board, 0, 1, Mark.X)
        _play(board, 1, 0, Mark.O)
        ai = AIPlayer("AI", Mark.X)
        self.assertEqual(Position(0, 2), ai.make_move(board))

    def test_blocks_opponent_win(self):
        board = Board(3)
        _play(board, 0, 0, Mark.O)
        _play(board, 0, 1, Mark.O)
        _play(board, 1, 1, Mark.X)
        ai = AIPlayer("AI", Mark.X)
        self.assertEqual(Position(0, 2), ai.make_move(board))

    def test_prefers_quicker_win(self):
        # X can win now at (0,2); any delay must score lower.
        board = Board(3)
        _play(board, 0, 0, Mark.X)
        _play(board, 0, 1, Mark.X)
        _play(board, 2, 0, Mark.O)
        _play(board, 2, 1, Mark.O)
        ai = AIPlayer("AI", Mark.X)
        move = ai.make_move(board)
        board.place_mark(move, Mark.X)
        self.assertEqual(Mark.X, board.get_mark(Position(0, 2)))

    def test_perfect_vs_perfect_is_draw(self):
        board = Board(3)
        ai_x = AIPlayer("AI-X", Mark.X)
        ai_o = AIPlayer("AI-O", Mark.O)
        current, other = ai_x, ai_o
        while not board.is_full():
            move = current.make_move(board)
            board.place_mark(move, current.mark)
            if current._check_win(board, current.mark):
                self.fail("minimax vs minimax must not produce a winner")
            current, other = other, current
        self.assertTrue(board.is_full())

    def test_board_unchanged_after_thinking(self):
        board = Board(3)
        _play(board, 1, 1, Mark.X)
        ai = AIPlayer("AI", Mark.O)
        ai.make_move(board)
        self.assertEqual(8, board.empty_cells)
        self.assertEqual(Mark.X, board.get_mark(Position(1, 1)))


class TestMove(unittest.TestCase):
    def test_records_position_player_mark_and_time(self):
        player = HumanPlayer("P1", Mark.X)
        pos = Position(1, 2)
        move = Move(pos, player, Mark.X)
        self.assertEqual(pos, move.position)
        self.assertIs(player, move.player)
        self.assertEqual(Mark.X, move.mark)
        self.assertGreater(move.timestamp, 0)
        self.assertIn("P1", str(move))


if __name__ == "__main__":
    unittest.main()
