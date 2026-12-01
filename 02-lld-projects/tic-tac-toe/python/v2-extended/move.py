"""
Move for Tic-Tac-Toe - v2 Extended.
Encapsulates a single game move for history/undo (Command pattern).
"""
import time

from mark import Mark
from position import Position
from player import Player


class Move:
    """A mark placed by a player at a position, with its timestamp."""

    def __init__(self, position: Position, player: Player, mark: Mark):
        self._position = position
        self._player = player
        self._mark = mark
        self._timestamp = int(time.time() * 1000)

    @property
    def position(self) -> Position:
        return self._position

    @property
    def player(self) -> Player:
        return self._player

    @property
    def mark(self) -> Mark:
        return self._mark

    @property
    def timestamp(self) -> int:
        return self._timestamp

    def __str__(self) -> str:
        return f"{self._player.name} placed {self._mark} at {self._position}"
