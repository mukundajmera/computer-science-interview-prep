"""
Chess Game - V3 Optimized

Move value object plus the undo record that lets the board revert a move
without copying the whole position.
"""
from typing import Optional
from position import Position
from piece import Piece, PieceType


class Move:
    """A fully described move. `promotion` is a PieceType or None."""

    __slots__ = ('from_sq', 'to_sq', 'promotion', 'is_castling', 'is_en_passant')

    def __init__(self, from_sq: int, to_sq: int,
                 promotion: Optional[PieceType] = None,
                 is_castling: bool = False, is_en_passant: bool = False):
        self.from_sq = from_sq
        self.to_sq = to_sq
        self.promotion = promotion
        self.is_castling = is_castling
        self.is_en_passant = is_en_passant

    def from_position(self) -> Position:
        return Position.from_index(self.from_sq)

    def to_position(self) -> Position:
        return Position.from_index(self.to_sq)

    def __eq__(self, other) -> bool:
        return (isinstance(other, Move) and (self.from_sq, self.to_sq, self.promotion)
                == (other.from_sq, other.to_sq, other.promotion))

    def __hash__(self) -> int:
        return hash((self.from_sq, self.to_sq, self.promotion))

    def __repr__(self) -> str:
        promo = f"={self.promotion.value}" if self.promotion else ""
        return f"{self.from_position()}{self.to_position()}{promo}"


class UndoInfo:
    """Everything needed to revert one move (replaces board copying)."""

    __slots__ = ('captured', 'captured_sq', 'castling_rights', 'ep_square',
                 'halfmove_clock', 'moved_piece')

    def __init__(self):
        self.captured = None          # type: Optional[Piece]
        self.captured_sq = None       # type: Optional[int]
        self.castling_rights = frozenset()
        self.ep_square = None         # type: Optional[int]
        self.halfmove_clock = 0
        self.moved_piece = None       # type: Optional[Piece]
