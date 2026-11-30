"""Tests for the real v3-optimized chess engine (AT-090).

These fail on the old v3 (an exact copy of v1): v1 has no perft, no
castling, no en passant, no promotion, and no FEN support.
"""
import unittest
import sys
from pathlib import Path

TEST_DIR = Path(__file__).resolve().parent
HELPER_DIR = TEST_DIR.parents[2] / "test_helpers"
if str(HELPER_DIR) not in sys.path:
    sys.path.insert(0, str(HELPER_DIR))

from imports import import_modules_from

V3 = import_modules_from(
    TEST_DIR.parent / "v3-optimized",
    ["position", "piece", "board", "game", "move"],
    purge_modules=["position", "piece", "board", "game", "move"],
)
Position = V3["position"].Position
Color = V3["position"].Color
GameState = V3["position"].GameState
PieceType = V3["piece"].PieceType
Game = V3["game"].Game


def play(game, *moves):
    for move in moves:
        ok = game.make_move(Position.from_algebraic(move[:2]),
                            Position.from_algebraic(move[2:]))
        if not ok:
            raise AssertionError(f"move rejected: {move}")


class TestV3Perft(unittest.TestCase):
    """Known node counts for the start position; a copied v1 cannot pass."""

    def test_perft_startpos_depths_1_to_3(self):
        game = Game()
        self.assertEqual(20, game.perft(1))
        self.assertEqual(400, game.perft(2))
        self.assertEqual(8902, game.perft(3))


class TestV3LegalMoves(unittest.TestCase):
    def test_startpos_twenty_legal_moves(self):
        game = Game()
        total = sum(
            len(game.get_valid_moves(Position.from_index(sq)))
            for sq in range(64)
            if game.board.squares[sq] is not None and game.board.squares[sq].color == Color.WHITE
        )
        self.assertEqual(20, total)

    def test_castle_kingside_moves_rook(self):
        game = Game()
        play(game, "e2e4", "e7e5", "g1f3", "b8c6", "f1c4", "f8c5", "e1g1")
        self.assertEqual(PieceType.KING, game.board.get_piece(Position.from_algebraic("g1")).piece_type)
        self.assertEqual(PieceType.ROOK, game.board.get_piece(Position.from_algebraic("f1")).piece_type)

    def test_castling_through_check_is_illegal(self):
        # Bishop on a6 covers f1, so kingside castling is illegal; queenside is fine.
        game = Game(fen="r3k2r/8/b7/8/8/8/8/R3K2R w KQkq - 0 1")
        dests = {p.to_algebraic() for p in game.get_valid_moves(Position.from_algebraic("e1"))}
        self.assertNotIn("g1", dests)
        self.assertIn("c1", dests)

    def test_en_passant_capture_removes_pawn(self):
        game = Game()
        play(game, "e2e4", "a7a6", "e4e5", "d7d5", "e5d6")
        self.assertIsNone(game.board.get_piece(Position.from_algebraic("d5")))
        self.assertEqual(PieceType.PAWN, game.board.get_piece(Position.from_algebraic("d6")).piece_type)

    def test_en_passant_pinned_is_illegal(self):
        # Capturing e.p. would expose the white king on c5 to the rook on h5.
        game = Game(fen="8/8/8/2KPp2r/8/8/8/7k w - e6 0 1")
        dests = {p.to_algebraic() for p in game.get_valid_moves(Position.from_algebraic("d5"))}
        self.assertNotIn("e6", dests)

    def test_promotion_defaults_to_queen(self):
        game = Game(fen="8/P7/8/8/8/8/k6K/8 w - - 0 1")
        play(game, "a7a8")
        self.assertEqual(PieceType.QUEEN, game.board.get_piece(Position.from_algebraic("a8")).piece_type)

    def test_knight_promotion(self):
        game = Game(fen="8/P7/8/8/8/8/k6K/8 w - - 0 1")
        self.assertTrue(game.make_move(Position.from_algebraic("a7"),
                                       Position.from_algebraic("a8"), PieceType.KNIGHT))
        self.assertEqual(PieceType.KNIGHT, game.board.get_piece(Position.from_algebraic("a8")).piece_type)


class TestV3GameEndings(unittest.TestCase):
    def test_fools_mate_is_checkmate(self):
        game = Game()
        play(game, "f2f3", "e7e5", "g2g4", "d8h4")
        self.assertEqual(GameState.CHECKMATE, game.game_state)
        self.assertTrue(game.is_checkmate(Color.WHITE))

    def test_stalemate_detected(self):
        game = Game(fen="k7/8/1Q6/8/8/8/8/K7 b - - 0 1")
        self.assertEqual(GameState.STALEMATE, game.game_state)
        self.assertTrue(game.is_stalemate(Color.BLACK))


class TestV3Undo(unittest.TestCase):
    """Move-undo (no board copying) restores the exact position."""

    def test_undo_restores_position_rights_and_turn(self):
        game = Game()
        fen0 = game.to_fen()
        play(game, "e2e4", "e7e5", "g1f3")
        game.undo_move()
        game.undo_move()
        game.undo_move()
        self.assertEqual(fen0, game.to_fen())
        self.assertEqual(Color.WHITE, game.current_turn)

    def test_castling_rights_restored_after_undo(self):
        game = Game()
        play(game, "e2e4", "e7e5")
        self.assertTrue(game.undo_move())
        self.assertTrue(game.undo_move())
        self.assertIn("K", game.castling_rights)
        self.assertIn("q", game.castling_rights)


if __name__ == "__main__":
    unittest.main()
