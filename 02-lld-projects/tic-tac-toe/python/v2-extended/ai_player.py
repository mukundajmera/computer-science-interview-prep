"""
AI Player for Tic-Tac-Toe - v2 Extended.
Uses the minimax algorithm to pick the optimal move.
"""
from typing import List, Optional

from mark import Mark
from position import Position
from board import Board
from player import Player


class AIPlayer(Player):
    """AI player that computes optimal moves with minimax."""

    def __init__(self, name: str, mark: Mark):
        super().__init__(name, mark)
        self._opponent_mark = Mark.O if mark == Mark.X else Mark.X

    def make_move(self, board: Board) -> Optional[Position]:
        """Return the best position found by minimax."""
        print(f"{self.name} is thinking...")

        best_score = float("-inf")
        best_move: Optional[Position] = None

        for move in self._available_moves(board):
            board.place_mark(move, self.mark)
            score = self._minimax(board, 0, False)
            board.remove_mark(move)

            if score > best_score:
                best_score = score
                best_move = move

        return best_move

    def _minimax(self, board: Board, depth: int, is_maximizing: bool) -> int:
        """Minimax over the remaining game tree."""
        if self._check_win(board, self.mark):
            return 10 - depth  # AI wins (prefer quicker wins)
        if self._check_win(board, self._opponent_mark):
            return depth - 10  # Opponent wins (prefer slower losses)
        if board.is_full():
            return 0  # Draw

        moves = self._available_moves(board)

        if is_maximizing:
            best_score = float("-inf")
            for move in moves:
                board.place_mark(move, self.mark)
                best_score = max(best_score, self._minimax(board, depth + 1, False))
                board.remove_mark(move)
            return best_score

        best_score = float("inf")
        for move in moves:
            board.place_mark(move, self._opponent_mark)
            best_score = min(best_score, self._minimax(board, depth + 1, True))
            board.remove_mark(move)
        return best_score

    def _available_moves(self, board: Board) -> List[Position]:
        """All empty positions on the board."""
        moves = []
        for row in range(board.size):
            for col in range(board.size):
                pos = Position(row, col)
                if board.is_empty(pos):
                    moves.append(pos)
        return moves

    def _check_win(self, board: Board, mark: Mark) -> bool:
        """True if the given mark has a completed line."""
        size = board.size

        for i in range(size):
            if (self._check_line(board, mark, i, 0, 0, 1)        # row
                    or self._check_line(board, mark, 0, i, 1, 0)):  # column
                return True

        return (self._check_line(board, mark, 0, 0, 1, 1)              # main diagonal
                or self._check_line(board, mark, 0, size - 1, 1, -1))  # anti diagonal

    def _check_line(self, board: Board, mark: Mark,
                    start_row: int, start_col: int,
                    row_delta: int, col_delta: int) -> bool:
        """True if a straight line is entirely the given mark."""
        for i in range(board.size):
            pos = Position(start_row + i * row_delta, start_col + i * col_delta)
            if board.get_mark(pos) != mark:
                return False
        return True
