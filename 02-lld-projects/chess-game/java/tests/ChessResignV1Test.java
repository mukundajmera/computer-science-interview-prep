import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

/** A resigned game accepts no more moves (v1). */
public class ChessResignV1Test {

    private static Position pos(String text) {
        return Position.fromAlgebraic(text);
    }

    private static boolean quietMove(Game game, String from, String to) {
        PrintStream original = System.out;
        System.setOut(new PrintStream(new ByteArrayOutputStream()));
        try {
            return game.makeMove(pos(from), pos(to));
        } finally {
            System.setOut(original);
        }
    }

    private static void quietResign(Game game) {
        PrintStream original = System.out;
        System.setOut(new PrintStream(new ByteArrayOutputStream()));
        try {
            game.resign();
        } finally {
            System.setOut(original);
        }
    }

    @Test
    @DisplayName("A resigned game rejects a legal move and changes nothing")
    void testResignedRejectsMove() {
        Game game = new Game("W", "B");
        quietResign(game);
        assertEquals(GameState.RESIGNED, game.getGameState());
        assertFalse(quietMove(game, "e2", "e4"));
        assertNotNull(game.getBoard().getPiece(pos("e2")));
        assertNull(game.getBoard().getPiece(pos("e4")));
    }

    @Test
    @DisplayName("A game resigned mid-game rejects moves for both colors")
    void testResignedMidGame() {
        Game game = new Game("W", "B");
        assertTrue(quietMove(game, "e2", "e4"));
        quietResign(game);
        assertFalse(quietMove(game, "e7", "e5"));
        assertFalse(quietMove(game, "d2", "d4"));
        assertEquals(GameState.RESIGNED, game.getGameState());
    }

    @Test
    @DisplayName("Regression guard (passes on old code too): moves work before resignation")
    void testMovesBeforeResignation() {
        Game game = new Game("W", "B");
        assertTrue(quietMove(game, "e2", "e4"));
        assertTrue(quietMove(game, "e7", "e5"));
    }

    @Test
    @DisplayName("A rejected move on a resigned game prints the game is over message")
    void testResignedMessage() {
        Game game = new Game("W", "B");
        quietResign(game);
        PrintStream original = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured));
        try {
            game.makeMove(pos("e2"), pos("e4"));
        } finally {
            System.setOut(original);
        }
        assertEquals("Game is over!" + System.lineSeparator(), captured.toString());
    }
}
