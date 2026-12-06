"""A resigned game accepts no more moves (v1, v2 and v3)."""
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

MODULES = ["position", "piece", "board", "game"]
PURGE = MODULES + ["move"]


def load(version):
    return import_modules_from(TEST_DIR.parent / version, MODULES, purge_modules=PURGE)


def quiet(fn, *args):
    with redirect_stdout(io.StringIO()):
        return fn(*args)


class ResignTestsBase:
    version = ""

    def setUp(self):
        mods = load(self.version)
        self.Position = mods["position"].Position
        self.Color = mods["position"].Color
        self.GameState = mods["position"].GameState
        self.game = mods["game"].Game("W", "B")

    def move(self, text):
        return quiet(self.game.make_move,
                     self.Position.from_algebraic(text[:2]), self.Position.from_algebraic(text[2:]))

    def snapshot(self):
        return {text: repr(self.game.board.get_piece(self.Position.from_algebraic(text)))
                for text in ("e2", "e4", "e7", "e5", "d2", "d4")}

    def test_a_resigned_game_rejects_a_legal_move_and_changes_nothing(self):
        quiet(self.game.resign)
        before = self.snapshot()
        self.assertFalse(self.move("e2e4"))
        self.assertEqual(before, self.snapshot())
        self.assertEqual(self.Color.WHITE, self.game.current_turn)
        self.assertEqual(self.GameState.RESIGNED, self.game.game_state)

    def test_a_game_resigned_mid_game_rejects_moves_for_both_colors(self):
        self.assertTrue(self.move("e2e4"))
        quiet(self.game.resign)
        self.assertEqual(self.GameState.RESIGNED, self.game.game_state)
        self.assertFalse(self.move("e7e5"))
        self.assertEqual(self.Color.BLACK, self.game.current_turn)
        self.assertFalse(self.move("d2d4"))
        self.assertEqual(self.GameState.RESIGNED, self.game.game_state)

    def test_a_rejected_move_prints_the_game_is_over_message(self):
        quiet(self.game.resign)
        out = io.StringIO()
        with redirect_stdout(out):
            self.game.make_move(self.Position.from_algebraic("e2"), self.Position.from_algebraic("e4"))
        self.assertEqual("Game is over!\n", out.getvalue())

    def test_checkmate_and_stalemate_still_block_moves_and_check_does_not(self):
        # Regression guard: passes on old code too.
        for state in (self.GameState.CHECKMATE, self.GameState.STALEMATE):
            self.game.game_state = state
            self.assertFalse(self.move("e2e4"), state)
        self.game.game_state = self.GameState.CHECK
        self.assertTrue(self.move("e2e4"))

    def test_moves_still_work_before_resignation(self):
        # Regression guard: passes on old code too.
        self.assertTrue(self.move("e2e4"))
        self.assertTrue(self.move("e7e5"))
        self.assertEqual(self.Color.WHITE, self.game.current_turn)


class TestResignV1(ResignTestsBase, unittest.TestCase):
    version = "v1-basic"


class TestResignV2(ResignTestsBase, unittest.TestCase):
    version = "v2-extended"


class TestResignV3(ResignTestsBase, unittest.TestCase):
    version = "v3-optimized"


if __name__ == "__main__":
    unittest.main()
