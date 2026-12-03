"""
Tests for Tic-Tac-Toe v3 Optimized: the policy-based GameFlowCoordinator
on top of the shared game core (Board, WinChecker).

v3 drops the v2 minimax AI modules (ai_player.py, move.py) and adds
game_flow_coordinator.py: a coordinator that delegates turn order and win
resolution to pluggable policies and returns an immutable transition object.
The remaining v3 modules are identical to v2, so the core pins here are
deliberately light; the v1 suite already covers Board and WinChecker in
depth. Loads v3-optimized with the same evict-and-prepend pattern as the
sibling v2 suite, because the v3 modules import each other by plain module
names.
"""
import unittest
import sys
import os

from dataclasses import FrozenInstanceError

# v3-optimized modules share names with v1/v2 (already imported by the other
# suites), so evict any cached copies before importing v3.
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-optimized'))
for _name in ["mark", "position", "game_state", "board", "win_checker",
              "player", "game", "game_flow_coordinator"]:
    sys.modules.pop(_name, None)

from mark import Mark
from position import Position
from board import Board
from win_checker import WinChecker
from game_flow_coordinator import GameFlowCoordinator, GameStateTransition


class _RecordingTurnPolicy:
    """Turn policy that records what it was called with."""

    def __init__(self, answer):
        self.answer = answer
        self.seen_states = []

    def next_turn(self, game_state):
        self.seen_states.append(game_state)
        return self.answer


class _RecordingWinPolicy:
    """Win-resolution policy that records what it was called with."""

    def __init__(self, answer):
        self.answer = answer
        self.seen = []

    def is_winning_move(self, game_state, position):
        self.seen.append((game_state, position))
        return self.answer


class _WinCheckerPolicy:
    """Win-resolution policy backed by the real v3 WinChecker."""

    def __init__(self):
        self._checker = WinChecker()

    def is_winning_move(self, game_state, position):
        return self._checker.check_win(game_state, position)


def _play(board, row, col, mark):
    assert board.place_mark(Position(row, col), mark)
    return Position(row, col)


class TestGameFlowCoordinator(unittest.TestCase):

    def test_on_move_combines_both_policies(self):
        turn = _RecordingTurnPolicy(answer="player-two")
        win = _RecordingWinPolicy(answer=False)
        coordinator = GameFlowCoordinator(turn, win)

        state = object()
        position = Position(1, 1)
        transition = coordinator.on_move(state, position)

        self.assertIsInstance(transition, GameStateTransition)
        self.assertEqual("player-two", transition.next_turn)
        self.assertFalse(transition.has_winner)
        # Both policies saw the exact objects the caller passed in.
        self.assertEqual([state], turn.seen_states)
        self.assertEqual([(state, position)], win.seen)

    def test_on_move_reports_a_winning_move(self):
        win = _RecordingWinPolicy(answer=True)
        coordinator = GameFlowCoordinator(_RecordingTurnPolicy("next"), win)

        transition = coordinator.on_move(object(), Position(0, 0))

        self.assertTrue(transition.has_winner)

    def test_transition_is_immutable(self):
        transition = GameStateTransition(next_turn="p2", has_winner=True)

        with self.assertRaises(FrozenInstanceError):
            transition.next_turn = "p3"
        with self.assertRaises(FrozenInstanceError):
            transition.has_winner = False

    def test_policy_errors_propagate(self):
        class BrokenPolicy:
            def next_turn(self, game_state):
                raise RuntimeError("no legal turns")

        coordinator = GameFlowCoordinator(BrokenPolicy(), _RecordingWinPolicy(False))

        with self.assertRaises(RuntimeError):
            coordinator.on_move(object(), Position(2, 2))


class TestCoordinatorWithRealWinChecker(unittest.TestCase):

    def setUp(self):
        self.board = Board(3)
        self.coordinator = GameFlowCoordinator(
            _RecordingTurnPolicy(answer=Mark.O), _WinCheckerPolicy())

    def test_row_completion_is_a_winning_transition(self):
        _play(self.board, 0, 0, Mark.X)
        _play(self.board, 0, 1, Mark.X)
        last = _play(self.board, 0, 2, Mark.X)

        transition = self.coordinator.on_move(self.board, last)

        self.assertTrue(transition.has_winner)
        self.assertEqual(Mark.O, transition.next_turn)

    def test_ordinary_move_is_not_a_winning_transition(self):
        last = _play(self.board, 1, 1, Mark.X)

        transition = self.coordinator.on_move(self.board, last)

        self.assertFalse(transition.has_winner)

    def test_anti_diagonal_completion_is_a_winning_transition(self):
        _play(self.board, 0, 2, Mark.O)
        _play(self.board, 1, 1, Mark.O)
        last = _play(self.board, 2, 0, Mark.O)

        transition = self.coordinator.on_move(self.board, last)

        self.assertTrue(transition.has_winner)

    def test_main_diagonal_completion_is_a_winning_transition(self):
        _play(self.board, 0, 0, Mark.X)
        _play(self.board, 1, 1, Mark.X)
        last = _play(self.board, 2, 2, Mark.X)

        transition = self.coordinator.on_move(self.board, last)

        self.assertTrue(transition.has_winner)

    def test_column_completion_is_a_winning_transition(self):
        _play(self.board, 0, 1, Mark.O)
        _play(self.board, 1, 1, Mark.O)
        last = _play(self.board, 2, 1, Mark.O)

        transition = self.coordinator.on_move(self.board, last)

        self.assertTrue(transition.has_winner)


class TestV3GameCore(unittest.TestCase):
    """The v3 core is byte-identical to v2; light pins only."""

    def test_board_rejects_invalid_and_occupied_cells(self):
        board = Board(3)

        self.assertFalse(board.place_mark(Position(3, 0), Mark.X))  # off board
        self.assertTrue(board.place_mark(Position(0, 0), Mark.X))
        self.assertFalse(board.place_mark(Position(0, 0), Mark.O))  # occupied
        self.assertEqual(8, board.empty_cells)

    def test_board_full_after_nine_marks_and_reset_clears(self):
        board = Board(3)
        for row in range(3):
            for col in range(3):
                board.place_mark(Position(row, col), Mark.X)

        self.assertTrue(board.is_full())
        self.assertEqual(0, board.empty_cells)

        board.reset()
        self.assertFalse(board.is_full())
        self.assertEqual(Mark.EMPTY, board.get_mark(Position(0, 0)))



class TestWinCheckerNegatives(unittest.TestCase):
    """Negative win checks through the real WinChecker, plus the is_full
    boundary. Each test here kills a mutant that survived the positive
    suite: shortened line scans, a removed EMPTY guard, a relaxed is_full
    comparison, and forced diagonal gates."""

    def test_two_in_a_row_is_not_a_win(self):
        board = Board(3)
        checker = WinChecker()
        board.place_mark(Position(0, 0), Mark.X)
        board.place_mark(Position(0, 1), Mark.X)
        self.assertFalse(checker.check_win(board, Position(0, 1)))

    def test_two_in_a_column_is_not_a_win(self):
        board = Board(3)
        checker = WinChecker()
        board.place_mark(Position(0, 0), Mark.X)
        board.place_mark(Position(1, 0), Mark.X)
        self.assertFalse(checker.check_win(board, Position(1, 0)))

    def test_two_on_main_diagonal_is_not_a_win(self):
        board = Board(3)
        checker = WinChecker()
        board.place_mark(Position(0, 0), Mark.X)
        board.place_mark(Position(1, 1), Mark.X)
        self.assertFalse(checker.check_win(board, Position(1, 1)))

    def test_two_on_anti_diagonal_is_not_a_win(self):
        board = Board(3)
        checker = WinChecker()
        board.place_mark(Position(0, 2), Mark.X)
        board.place_mark(Position(1, 1), Mark.X)
        self.assertFalse(checker.check_win(board, Position(1, 1)))

    def test_blocked_row_is_not_a_win(self):
        board = Board(3)
        checker = WinChecker()
        board.place_mark(Position(0, 0), Mark.X)
        board.place_mark(Position(0, 1), Mark.X)
        board.place_mark(Position(0, 2), Mark.O)
        self.assertFalse(checker.check_win(board, Position(0, 1)))

    def test_empty_cell_is_never_a_winning_move(self):
        board = Board(3)
        checker = WinChecker()
        # every cell is EMPTY, so a missing EMPTY guard would "win" any line
        self.assertFalse(checker.check_win(board, Position(0, 0)))

    def test_off_diagonal_move_not_credited_for_main_diagonal(self):
        board = Board(3)
        checker = WinChecker()
        board.place_mark(Position(0, 0), Mark.X)
        board.place_mark(Position(1, 1), Mark.X)
        board.place_mark(Position(2, 2), Mark.X)
        board.place_mark(Position(0, 1), Mark.X)
        # the diagonal was completed by the (2,2) move; the off-diagonal
        # move at (0,1) wins nothing of its own
        self.assertFalse(checker.check_win(board, Position(0, 1)))

    def test_off_diagonal_move_not_credited_for_anti_diagonal(self):
        board = Board(3)
        checker = WinChecker()
        board.place_mark(Position(0, 2), Mark.X)
        board.place_mark(Position(1, 1), Mark.X)
        board.place_mark(Position(2, 0), Mark.X)
        board.place_mark(Position(0, 1), Mark.X)
        self.assertFalse(checker.check_win(board, Position(0, 1)))

    def test_one_empty_cell_is_not_full(self):
        board = Board(3)
        for row in range(3):
            for col in range(3):
                if (row, col) != (2, 2):
                    board.place_mark(Position(row, col), Mark.X)
        self.assertFalse(board.is_full())
        self.assertEqual(1, board.empty_cells)
        board.place_mark(Position(2, 2), Mark.O)
        self.assertTrue(board.is_full())


if __name__ == "__main__":
    unittest.main()
