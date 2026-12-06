"""
Chess Game - V3 Optimized

Game controller with full legal move generation (castling, en passant,
promotion, check evasion) on top of the table-driven board. Legality is
tested by make/undo against the precomputed attack tables, so no board
copies are ever made. `perft(depth)` validates move generation against
known node counts.
"""
from typing import Dict, List, Optional
from position import Position, Color, GameState
from piece import Piece, PieceType, PROMOTION_TYPES
from board import Board, KNIGHT_ATTACKS, KING_ATTACKS, BISHOP_DIRS, ROOK_DIRS, BACK_RANK
from move import Move

_FEN_PIECES = {PieceType.KING: 'k', PieceType.QUEEN: 'q', PieceType.ROOK: 'r',
               PieceType.BISHOP: 'b', PieceType.KNIGHT: 'n', PieceType.PAWN: 'p'}


class Player:
    """Player representation."""

    def __init__(self, name: str, color: Color):
        self.name = name
        self.color = color

    def __str__(self) -> str:
        return f"{self.name} ({self.color.value})"


class Game:
    """Main chess game controller (optimized track)."""

    def __init__(self, white_name: str = "White", black_name: str = "Black",
                 fen: Optional[str] = None):
        self.board = Board()
        self.white_player = Player(white_name, Color.WHITE)
        self.black_player = Player(black_name, Color.BLACK)
        self.current_turn = Color.WHITE
        self.game_state = GameState.ACTIVE
        self.castling_rights = frozenset('KQkq')
        self.ep_square: Optional[int] = None
        self.halfmove_clock = 0
        self.fullmove_number = 1
        self.move_history: List = []
        if fen:
            self.setup_fen(fen)
        else:
            self.board.setup_initial_position()

    # --- FEN ------------------------------------------------------------
    def setup_fen(self, fen: str):
        """Load a position from a FEN string (standard 6-field form)."""
        fields = fen.split()
        placement, active = fields[0], fields[1]
        self.board = Board()
        row = 7
        for rank in placement.split('/'):
            col = 0
            for ch in rank:
                if ch.isdigit():
                    col += int(ch)
                else:
                    self.board.place_piece(row * 8 + col, Piece.from_fen_letter(ch))
                    col += 1
            row -= 1
        self.current_turn = Color.WHITE if active == 'w' else Color.BLACK
        self.castling_rights = frozenset() if fields[2] == '-' else frozenset(fields[2])
        self.ep_square = None if fields[3] == '-' else Position.from_algebraic(fields[3]).to_index()
        self.halfmove_clock = int(fields[4]) if len(fields) > 4 else 0
        self.fullmove_number = int(fields[5]) if len(fields) > 5 else 1
        self.move_history = []
        self._refresh_state()

    def to_fen(self) -> str:
        """Serialize the position back to FEN (used by undo/restore tests)."""
        ranks = []
        for row in range(7, -1, -1):
            rank, empty = '', 0
            for col in range(8):
                piece = self.board.squares[row * 8 + col]
                if piece is None:
                    empty += 1
                else:
                    if empty:
                        rank += str(empty)
                        empty = 0
                    rank += piece.get_symbol()
            if empty:
                rank += str(empty)
            ranks.append(rank)
        active = 'w' if self.current_turn == Color.WHITE else 'b'
        rights = ''.join(c for c in 'KQkq' if c in self.castling_rights) or '-'
        ep = Position.from_index(self.ep_square).to_algebraic() if self.ep_square is not None else '-'
        return f"{'/'.join(ranks)} {active} {rights} {ep} {self.halfmove_clock} {self.fullmove_number}"

    # --- move generation -------------------------------------------------
    def _pseudo_moves(self, color: Color) -> List[Move]:
        moves = []
        squares = self.board.squares
        for sq in range(64):
            piece = squares[sq]
            if piece is None or piece.color != color:
                continue
            row, col = divmod(sq, 8)
            ptype = piece.piece_type
            if ptype == PieceType.KNIGHT:
                for t in KNIGHT_ATTACKS[sq]:
                    target = squares[t]
                    if target is None or target.color != color:
                        moves.append(Move(sq, t))
            elif ptype == PieceType.KING:
                for t in KING_ATTACKS[sq]:
                    target = squares[t]
                    if target is None or target.color != color:
                        moves.append(Move(sq, t))
                moves.extend(self._castle_moves(color))
            elif ptype == PieceType.PAWN:
                moves.extend(self._pawn_moves(sq, piece))
            else:
                dirs = BISHOP_DIRS if ptype == PieceType.BISHOP else (
                    ROOK_DIRS if ptype == PieceType.ROOK else
                    BISHOP_DIRS + ROOK_DIRS)
                for dr, dc in dirs:
                    r, c = row + dr, col + dc
                    while 0 <= r < 8 and 0 <= c < 8:
                        t = r * 8 + c
                        target = squares[t]
                        if target is None:
                            moves.append(Move(sq, t))
                        else:
                            if target.color != color:
                                moves.append(Move(sq, t))
                            break
                        r, c = r + dr, c + dc
        return moves

    def _pawn_moves(self, sq: int, pawn: Piece) -> List[Move]:
        moves = []
        squares = self.board.squares
        row, col = divmod(sq, 8)
        step = 1 if pawn.color == Color.WHITE else -1
        start_row = 1 if pawn.color == Color.WHITE else 6
        last_row = 7 if pawn.color == Color.WHITE else 0

        one = (row + step) * 8 + col
        if squares[one] is None:
            if row + step == last_row:
                for promo in PROMOTION_TYPES:
                    moves.append(Move(sq, one, promotion=promo))
            else:
                moves.append(Move(sq, one))
                two = (row + 2 * step) * 8 + col
                if row == start_row and squares[two] is None:
                    moves.append(Move(sq, two))
        for dc in (-1, 1):
            if not 0 <= col + dc < 8:
                continue
            t = (row + step) * 8 + (col + dc)
            target = squares[t]
            if target is not None and target.color != pawn.color:
                if row + step == last_row:
                    for promo in PROMOTION_TYPES:
                        moves.append(Move(sq, t, promotion=promo))
                else:
                    moves.append(Move(sq, t))
            elif t == self.ep_square:
                moves.append(Move(sq, t, is_en_passant=True))
        return moves

    def _castle_moves(self, color: Color) -> List[Move]:
        moves = []
        row = 0 if color == Color.WHITE else 7
        king_from, enemy = row * 8 + 4, color.opposite()
        kingside = 'K' if color == Color.WHITE else 'k'
        queenside = 'Q' if color == Color.WHITE else 'q'
        squares = self.board.squares

        def rook_at(sq, ptype=PieceType.ROOK):
            p = squares[sq]
            return p is not None and p.color == color and p.piece_type == ptype

        if (kingside in self.castling_rights and rook_at(row * 8 + 7)
                and squares[row * 8 + 5] is None and squares[row * 8 + 6] is None
                and not self.board.is_square_attacked(king_from, enemy)
                and not self.board.is_square_attacked(row * 8 + 5, enemy)
                and not self.board.is_square_attacked(row * 8 + 6, enemy)):
            moves.append(Move(king_from, row * 8 + 6, is_castling=True))
        if (queenside in self.castling_rights and rook_at(row * 8)
                and squares[row * 8 + 1] is None and squares[row * 8 + 2] is None
                and squares[row * 8 + 3] is None
                and not self.board.is_square_attacked(king_from, enemy)
                and not self.board.is_square_attacked(row * 8 + 3, enemy)
                and not self.board.is_square_attacked(row * 8 + 2, enemy)):
            moves.append(Move(king_from, row * 8 + 2, is_castling=True))
        return moves

    def _legal_moves(self, color: Color) -> List[Move]:
        legal = []
        for move in self._pseudo_moves(color):
            undo = self.board.push(move, self.castling_rights, self.ep_square,
                                   self.halfmove_clock)
            king_sq = self.board.king_squares[color]
            if not self.board.is_square_attacked(king_sq, color.opposite()):
                legal.append(move)
            self.board.pop(move, undo)
        return legal

    # --- state updates ----------------------------------------------------
    def _update_rights_and_clocks(self, move: Move, undo):
        rights = set(self.castling_rights)
        piece = undo.moved_piece
        if piece.piece_type == PieceType.KING:
            rights -= {'K', 'Q'} if piece.color == Color.WHITE else {'k', 'q'}
        for sq, own, foe in ((0, 'Q', 'q'), (7, 'K', 'k'), (56, 'q', 'Q'), (63, 'k', 'K')):
            if move.from_sq == sq:
                rights.discard(own)
            if undo.captured is not None and undo.captured_sq == sq:
                rights.discard(own if undo.captured.color != piece.color else foe)
        self.castling_rights = frozenset(rights)
        self.ep_square = None
        if piece.piece_type == PieceType.PAWN and abs(move.to_sq - move.from_sq) == 16:
            self.ep_square = (move.to_sq + move.from_sq) // 2
        self.halfmove_clock = 0 if (piece.piece_type == PieceType.PAWN
                                    or undo.captured is not None) else self.halfmove_clock + 1

    def _push(self, move: Move):
        undo = self.board.push(move, self.castling_rights, self.ep_square,
                               self.halfmove_clock)
        self._update_rights_and_clocks(move, undo)
        if self.current_turn == Color.BLACK:
            self.fullmove_number += 1
        self.current_turn = self.current_turn.opposite()
        self.move_history.append((move, undo))
        self._refresh_state()

    def _pop(self):
        move, undo = self.move_history.pop()
        self.current_turn = self.current_turn.opposite()
        if self.current_turn == Color.BLACK:
            self.fullmove_number -= 1
        self.castling_rights = undo.castling_rights
        self.ep_square = undo.ep_square
        self.halfmove_clock = undo.halfmove_clock
        self.board.pop(move, undo)
        self._refresh_state()

    def _refresh_state(self):
        if self.game_state == GameState.RESIGNED:
            return
        if self.board.king_squares[Color.WHITE] is None or self.board.king_squares[Color.BLACK] is None:
            self.game_state = GameState.ACTIVE
            return
        in_check = self.is_check(self.current_turn)
        has_moves = bool(self._legal_moves(self.current_turn))
        if in_check and not has_moves:
            self.game_state = GameState.CHECKMATE
        elif not in_check and not has_moves:
            self.game_state = GameState.STALEMATE
        elif in_check:
            self.game_state = GameState.CHECK
        else:
            self.game_state = GameState.ACTIVE

    # --- public API (mirrors v1 shape) ------------------------------------
    def make_move(self, from_pos: Position, to_pos: Position,
                  promotion: Optional[PieceType] = None) -> bool:
        """Make a move from source to destination."""
        if self.game_state in (GameState.CHECKMATE, GameState.STALEMATE, GameState.RESIGNED):
            print("Game is over!")
            return False
        piece = self.board.get_piece(from_pos)
        if piece is None:
            print(f"No piece at {from_pos}")
            return False
        if piece.color != self.current_turn:
            print(f"It's {self.current_turn.value}'s turn!")
            return False
        chosen = None
        for move in self._legal_moves(self.current_turn):
            if move.from_sq == from_pos.to_index() and move.to_sq == to_pos.to_index():
                if move.promotion is None and promotion is None:
                    chosen = move
                    break
                if move.promotion is not None:
                    wanted = promotion or PieceType.QUEEN
                    if move.promotion == wanted:
                        chosen = move
                        break
        if chosen is None:
            print(f"Invalid move for {piece.piece_type.value}")
            return False
        if self.board.squares[chosen.to_sq] is not None or chosen.is_en_passant:
            print(f"Captured {self.board.squares[chosen.to_sq] or 'pawn (en passant)'}")
        self._push(chosen)
        return True

    def get_valid_moves(self, pos: Position) -> List[Position]:
        """Legal destinations for the piece at `pos` (empty list if none)."""
        piece = self.board.get_piece(pos)
        if piece is None:
            return []
        return [Position.from_index(m.to_sq) for m in self._legal_moves(piece.color)
                if m.from_sq == pos.to_index()]

    def undo_move(self) -> bool:
        """Revert the last move, restoring castling rights and clocks."""
        if not self.move_history:
            return False
        self._pop()
        return True

    def is_check(self, color: Color) -> bool:
        king_sq = self.board.king_squares[color]
        if king_sq is None:
            return False
        return self.board.is_square_attacked(king_sq, color.opposite())

    def is_checkmate(self, color: Color) -> bool:
        return self.is_check(color) and not self._legal_moves(color)

    def is_stalemate(self, color: Color) -> bool:
        return not self.is_check(color) and not self._legal_moves(color)

    def perft(self, depth: int) -> int:
        """Count leaf nodes of the legal move tree at `depth` (validates movegen)."""
        if depth == 0:
            return 1
        total = 0
        color = self.current_turn
        for move in self._legal_moves(color):
            self._push(move)
            saved, self.game_state = self.game_state, GameState.ACTIVE
            total += self.perft(depth - 1)
            self.game_state = saved
            self._pop()
        return total

    @property
    def current_player(self) -> Player:
        return self.white_player if self.current_turn == Color.WHITE else self.black_player

    def display_board(self):
        self.board.display()

    def resign(self):
        self.game_state = GameState.RESIGNED
        print(f"{self.current_player.name} resigned!")
        print(f"{self.current_turn.opposite().value} wins!")
