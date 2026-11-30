"""
Chess Game - V3 Optimized

Pieces as lightweight (color, type) values. Movement logic lives in the
board's precomputed attack tables instead of per-piece polymorphism.
"""
from enum import Enum
from position import Color


class PieceType(Enum):
    KING = "KING"
    QUEEN = "QUEEN"
    ROOK = "ROOK"
    BISHOP = "BISHOP"
    KNIGHT = "KNIGHT"
    PAWN = "PAWN"


# Promotion choices in a stable order so Java and Python generate
# promotion moves identically.
PROMOTION_TYPES = (PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)

_SYMBOLS = {
    PieceType.KING: 'K', PieceType.QUEEN: 'Q', PieceType.ROOK: 'R',
    PieceType.BISHOP: 'B', PieceType.KNIGHT: 'N', PieceType.PAWN: 'P',
}

_FEN_LETTERS = {
    'k': PieceType.KING, 'q': PieceType.QUEEN, 'r': PieceType.ROOK,
    'b': PieceType.BISHOP, 'n': PieceType.KNIGHT, 'p': PieceType.PAWN,
}


class Piece:
    """An immutable-feeling chess piece value (color + type)."""

    __slots__ = ('color', 'piece_type')

    def __init__(self, color: Color, piece_type: PieceType):
        self.color = color
        self.piece_type = piece_type

    def get_symbol(self) -> str:
        symbol = _SYMBOLS[self.piece_type]
        return symbol if self.color == Color.WHITE else symbol.lower()

    @classmethod
    def from_fen_letter(cls, letter: str) -> 'Piece':
        color = Color.WHITE if letter.isupper() else Color.BLACK
        return cls(color, _FEN_LETTERS[letter.lower()])

    def __repr__(self) -> str:
        return f"Piece({self.color.value},{self.piece_type.value})"

    def __eq__(self, other) -> bool:
        return (isinstance(other, Piece) and other.color == self.color
                and other.piece_type == self.piece_type)

    def __hash__(self) -> int:
        return hash((self.color, self.piece_type))
