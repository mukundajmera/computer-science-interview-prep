"""
Chess Game - V3 Optimized

Array board (flat 64 squares) with precomputed attack tables.
Cheap check detection: `is_square_attacked` answers an attack query from
precomputed knight/king/pawn tables plus ray scans, instead of generating
every opponent move.
"""
from typing import Dict, List, Optional
from position import Position, Color
from piece import Piece, PieceType
from move import Move, UndoInfo

KNIGHT_OFFSETS = ((-2, -1), (-2, 1), (-1, -2), (-1, 2), (1, -2), (1, 2), (2, -1), (2, 1))
KING_OFFSETS = ((-1, -1), (-1, 0), (-1, 1), (0, -1), (0, 1), (1, -1), (1, 0), (1, 1))
BISHOP_DIRS = ((-1, -1), (-1, 1), (1, -1), (1, 1))
ROOK_DIRS = ((-1, 0), (1, 0), (0, -1), (0, 1))

BACK_RANK = (PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
             PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK)


def _build_tables():
    knight, king = [], []
    pawn_attacks = {Color.WHITE: [], Color.BLACK: []}
    for sq in range(64):
        row, col = divmod(sq, 8)
        knight.append([(row + dr) * 8 + (col + dc) for dr, dc in KNIGHT_OFFSETS
                       if 0 <= row + dr < 8 and 0 <= col + dc < 8])
        king.append([(row + dr) * 8 + (col + dc) for dr, dc in KING_OFFSETS
                     if 0 <= row + dr < 8 and 0 <= col + dc < 8])
        for color, step in ((Color.WHITE, 1), (Color.BLACK, -1)):
            pawn_attacks[color].append(
                [(row + step) * 8 + (col + dc) for dc in (-1, 1)
                 if 0 <= row + step < 8 and 0 <= col + dc < 8])
    return knight, king, pawn_attacks


KNIGHT_ATTACKS, KING_ATTACKS, PAWN_ATTACKS = _build_tables()


class Board:
    """Flat 64-square array board with make/undo (no board copying)."""

    def __init__(self):
        self.squares: List[Optional[Piece]] = [None] * 64
        self.king_squares: Dict[Color, Optional[int]] = {Color.WHITE: None, Color.BLACK: None}

    # --- basic accessors -------------------------------------------------
    def piece_at(self, sq: int) -> Optional[Piece]:
        return self.squares[sq]

    def get_piece(self, pos: Position) -> Optional[Piece]:
        return self.squares[pos.to_index()]

    def place_piece(self, sq: int, piece: Piece):
        self.squares[sq] = piece
        if piece.piece_type == PieceType.KING:
            self.king_squares[piece.color] = sq

    def setup_initial_position(self):
        self.squares = [None] * 64
        for col, ptype in enumerate(BACK_RANK):
            self.place_piece(col, Piece(Color.WHITE, ptype))
            self.place_piece(56 + col, Piece(Color.BLACK, ptype))
            self.place_piece(8 + col, Piece(Color.WHITE, PieceType.PAWN))
            self.place_piece(48 + col, Piece(Color.BLACK, PieceType.PAWN))

    # --- attack queries (cheap check detection) --------------------------
    def is_square_attacked(self, sq: int, by_color: Color) -> bool:
        """True if `by_color` attacks `sq`. Uses tables + ray scans."""
        for t in KNIGHT_ATTACKS[sq]:
            p = self.squares[t]
            if p and p.color == by_color and p.piece_type == PieceType.KNIGHT:
                return True
        for t in KING_ATTACKS[sq]:
            p = self.squares[t]
            if p and p.color == by_color and p.piece_type == PieceType.KING:
                return True
        # A white pawn attacks 'up' (+1 row); squares attacking `sq` with
        # white pawns are the squares a black pawn on `sq` would attack.
        for t in PAWN_ATTACKS[by_color.opposite()][sq]:
            p = self.squares[t]
            if p and p.color == by_color and p.piece_type == PieceType.PAWN:
                return True
        row, col = divmod(sq, 8)
        for dirs, attackers in ((BISHOP_DIRS, (PieceType.BISHOP, PieceType.QUEEN)),
                                (ROOK_DIRS, (PieceType.ROOK, PieceType.QUEEN))):
            for dr, dc in dirs:
                r, c = row + dr, col + dc
                while 0 <= r < 8 and 0 <= c < 8:
                    p = self.squares[r * 8 + c]
                    if p is not None:
                        if p.color == by_color and p.piece_type in attackers:
                            return True
                        break
                    r, c = r + dr, c + dc
        return False

    # --- make / undo ------------------------------------------------------
    def push(self, move: Move, castling_rights, ep_square: Optional[int],
             halfmove_clock: int):
        """Apply a move, returning the UndoInfo that reverts it."""
        undo = UndoInfo()
        undo.castling_rights = castling_rights
        undo.ep_square = ep_square
        undo.halfmove_clock = halfmove_clock

        piece = self.squares[move.from_sq]
        undo.moved_piece = piece
        undo.captured_sq = move.to_sq
        undo.captured = self.squares[move.to_sq]

        self.squares[move.from_sq] = None
        if move.is_en_passant:
            # Captured pawn sits beside the moving pawn, not on to_sq.
            cap_sq = move.to_sq - 8 if piece.color == Color.WHITE else move.to_sq + 8
            undo.captured_sq = cap_sq
            undo.captured = self.squares[cap_sq]
            self.squares[cap_sq] = None

        placed = Piece(piece.color, move.promotion) if move.promotion else piece
        self.squares[move.to_sq] = placed
        if piece.piece_type == PieceType.KING:
            self.king_squares[piece.color] = move.to_sq
            if move.is_castling:
                row = 0 if piece.color == Color.WHITE else 7
                if move.to_sq == row * 8 + 6:        # kingside: rook h -> f
                    self.squares[row * 8 + 5] = self.squares[row * 8 + 7]
                    self.squares[row * 8 + 7] = None
                else:                                 # queenside: rook a -> d
                    self.squares[row * 8 + 3] = self.squares[row * 8]
                    self.squares[row * 8] = None
        return undo

    def pop(self, move: Move, undo: UndoInfo):
        """Revert `push` exactly using the UndoInfo."""
        self.squares[move.from_sq] = undo.moved_piece
        self.squares[move.to_sq] = None
        if undo.captured is not None:
            self.squares[undo.captured_sq] = undo.captured
        if undo.moved_piece.piece_type == PieceType.KING:
            self.king_squares[undo.moved_piece.color] = move.from_sq
            if move.is_castling:
                color = undo.moved_piece.color
                row = 0 if color == Color.WHITE else 7
                if move.to_sq == row * 8 + 6:
                    self.squares[row * 8 + 7] = self.squares[row * 8 + 5]
                    self.squares[row * 8 + 5] = None
                else:
                    self.squares[row * 8] = self.squares[row * 8 + 3]
                    self.squares[row * 8 + 3] = None

    # --- display -----------------------------------------------------------
    def display(self):
        print("  a b c d e f g h")
        print("  ----------------")
        for row in range(7, -1, -1):
            print(f"{row + 1}|", end="")
            for col in range(8):
                piece = self.squares[row * 8 + col]
                print(f"{piece.get_symbol() if piece else '.'} ", end="")
            print(f"|{row + 1}")
        print("  ----------------")
        print("  a b c d e f g h")
