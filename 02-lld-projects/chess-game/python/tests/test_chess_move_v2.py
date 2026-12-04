"""Tests for the chess-game v2-extended track: the Move command with undo and notation."""
import io
import sys
import unittest
from contextlib import redirect_stdout
from pathlib import Path

TEST_DIR = Path(__file__).resolve().parent
HELPER_DIR = TEST_DIR.parents[2] / "test_helpers"
if str(HELPER_DIR) not in sys.path:
    sys.path.insert(0, str(HELPER_DIR))

from imports import import_modules_from

MODULES = ["position", "piece", "board", "game", "move"]
V2 = import_modules_from(TEST_DIR.parent / "v2-extended", MODULES, purge_modules=MODULES)
Position = V2["position"].Position
Color = V2["position"].Color
GameState = V2["position"].GameState
Board = V2["board"].Board
Game = V2["game"].Game
Pawn = V2["piece"].Pawn
Knight = V2["piece"].Knight
Rook = V2["piece"].Rook
King = V2["piece"].King
Move = V2["move"].Move
MoveType = V2["move"].MoveType


def pos(text):
    return Position.from_algebraic(text)


def quiet(fn, *args):
    with redirect_stdout(io.StringIO()):
        return fn(*args)


class TestMoveCommandV2(unittest.TestCase):
    def setUp(self):
        # Move.to_algebraic imports piece lazily, so keep this track's modules importable during each test.
        self._saved = {name: sys.modules.get(name) for name in MODULES}
        sys.modules.update(V2)
        self.board = Board()

    def tearDown(self):
        for name, module in self._saved.items():
            if module is None:
                sys.modules.pop(name, None)
            else:
                sys.modules[name] = module

    def place(self, piece_class, color, square):
        piece = piece_class(color, pos(square))
        self.board.set_piece(pos(square), piece)
        return piece

    def test_execute_moves_the_piece(self):
        knight = self.place(Knight, Color.WHITE, "b1")
        move = Move(knight, pos("b1"), pos("c3"), None, MoveType.NORMAL, True)
        move.execute(self.board)
        self.assertIsNone(self.board.get_piece(pos("b1")))
        self.assertIs(self.board.get_piece(pos("c3")), knight)

    def test_undo_restores_a_captured_piece(self):
        rook = self.place(Rook, Color.WHITE, "a1")
        victim = self.place(Pawn, Color.BLACK, "a5")
        move = Move(rook, pos("a1"), pos("a5"), victim, MoveType.CAPTURE, False)
        move.execute(self.board)
        self.assertIs(self.board.get_piece(pos("a5")), rook)
        move.undo(self.board)
        self.assertIs(self.board.get_piece(pos("a1")), rook)
        self.assertIs(self.board.get_piece(pos("a5")), victim)

    def test_undo_of_a_first_move_clears_has_moved(self):
        pawn = self.place(Pawn, Color.WHITE, "e2")
        pawn.has_moved = True
        move = Move(pawn, pos("e2"), pos("e4"), None, MoveType.NORMAL, True)
        move.execute(self.board)
        move.undo(self.board)
        self.assertFalse(pawn.has_moved)

    def test_undo_of_a_later_move_keeps_has_moved(self):
        pawn = self.place(Pawn, Color.WHITE, "e4")
        pawn.has_moved = True
        move = Move(pawn, pos("e4"), pos("e5"), None, MoveType.NORMAL, False)
        move.execute(self.board)
        move.undo(self.board)
        self.assertTrue(pawn.has_moved)

    def test_algebraic_notation_variants(self):
        knight = self.place(Knight, Color.WHITE, "g1")
        pawn = self.place(Pawn, Color.WHITE, "e4")
        victim = self.place(Pawn, Color.BLACK, "d5")
        king = self.place(King, Color.WHITE, "e1")
        self.assertEqual("Nf3", Move(knight, pos("g1"), pos("f3"), None, MoveType.NORMAL, True).to_algebraic())
        self.assertEqual("e5", Move(pawn, pos("e4"), pos("e5"), None, MoveType.NORMAL, False).to_algebraic())
        self.assertEqual("exd5", Move(pawn, pos("e4"), pos("d5"), victim, MoveType.CAPTURE, False).to_algebraic())
        self.assertEqual("Kxd5", Move(king, pos("e1"), pos("d5"), victim, MoveType.CAPTURE, False).to_algebraic())

    def test_castling_notation_ignores_squares(self):
        king = self.place(King, Color.WHITE, "e1")
        short = Move(king, pos("e1"), pos("g1"), None, MoveType.CASTLING_KINGSIDE, True)
        long_ = Move(king, pos("e1"), pos("c1"), None, MoveType.CASTLING_QUEENSIDE, True)
        self.assertEqual("O-O", str(short))
        self.assertEqual("O-O-O", str(long_))

    def test_move_type_values(self):
        self.assertEqual(
            ["NORMAL", "CAPTURE", "CASTLING_KINGSIDE", "CASTLING_QUEENSIDE", "EN_PASSANT", "PROMOTION"],
            [m.value for m in MoveType],
        )


class TestGameV2(unittest.TestCase):
    def test_game_rejects_wrong_turn_empty_square_and_illegal_move(self):
        game = Game()
        self.assertFalse(quiet(game.make_move, pos("e7"), pos("e5")))
        self.assertFalse(quiet(game.make_move, pos("e4"), pos("e5")))
        self.assertFalse(quiet(game.make_move, pos("e2"), pos("e5")))
        self.assertEqual(Color.WHITE, game.current_turn)

    def test_valid_move_passes_the_turn_and_double_step_works(self):
        game = Game()
        self.assertTrue(quiet(game.make_move, pos("e2"), pos("e4")))
        self.assertEqual(Color.BLACK, game.current_turn)
        self.assertIsNotNone(game.board.get_piece(pos("e4")))
        self.assertIsNone(game.board.get_piece(pos("e2")))

    def test_resign_sets_state_and_game_state_is_not_blocked(self):
        # Pinned as current behavior: make_move only blocks after CHECKMATE or STALEMATE, not RESIGNED.
        game = Game()
        quiet(game.resign)
        self.assertEqual(GameState.RESIGNED, game.game_state)
        self.assertTrue(quiet(game.make_move, pos("e2"), pos("e4")))

    def test_game_does_not_record_moves_with_the_move_class(self):
        # Pinned as current behavior: Game.make_move calls Board.move_piece directly; Move is not wired in.
        game = Game()
        quiet(game.make_move, pos("e2"), pos("e4"))
        self.assertFalse(hasattr(game, "move_history"))


if __name__ == "__main__":
    unittest.main()
