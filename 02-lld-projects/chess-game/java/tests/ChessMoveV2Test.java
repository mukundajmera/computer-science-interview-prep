import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

// Production classes of v2-extended (default package). Compile with that folder only.
class ChessMoveV2Test {

    private Board board;

    private static Position pos(String text) {
        return Position.fromAlgebraic(text);
    }

    private <T extends Piece> T place(T piece, String square) {
        board.setPiece(pos(square), piece);
        return piece;
    }

    private boolean quietMove(Game game, String from, String to) {
        PrintStream original = System.out;
        System.setOut(new PrintStream(new ByteArrayOutputStream()));
        try {
            return game.makeMove(pos(from), pos(to));
        } finally {
            System.setOut(original);
        }
    }

    @BeforeEach
    void setUp() {
        board = new Board();
    }

    @Test
    @DisplayName("execute moves the piece")
    void testExecute() {
        Piece knight = place(new Knight(Color.WHITE, pos("b1")), "b1");
        new Move(knight, pos("b1"), pos("c3"), null, Move.MoveType.NORMAL, true).execute(board);
        assertNull(board.getPiece(pos("b1")));
        assertSame(knight, board.getPiece(pos("c3")));
    }

    @Test
    @DisplayName("undo restores a captured piece")
    void testUndoRestoresCapture() {
        Piece rook = place(new Rook(Color.WHITE, pos("a1")), "a1");
        Piece victim = place(new Pawn(Color.BLACK, pos("a5")), "a5");
        Move move = new Move(rook, pos("a1"), pos("a5"), victim, Move.MoveType.CAPTURE, false);
        move.execute(board);
        assertSame(rook, board.getPiece(pos("a5")));
        move.undo(board);
        assertSame(rook, board.getPiece(pos("a1")));
        assertSame(victim, board.getPiece(pos("a5")));
    }

    @Test
    @DisplayName("undo of a first move clears hasMoved; undo of a later move keeps it")
    void testUndoHasMoved() {
        Piece pawn = place(new Pawn(Color.WHITE, pos("e2")), "e2");
        Move first = new Move(pawn, pos("e2"), pos("e4"), null, Move.MoveType.NORMAL, true);
        first.execute(board);
        assertTrue(pawn.hasMoved());
        first.undo(board);
        assertFalse(pawn.hasMoved());

        Move later = new Move(pawn, pos("e2"), pos("e3"), null, Move.MoveType.NORMAL, false);
        later.execute(board);
        later.undo(board);
        assertTrue(pawn.hasMoved());
    }

    @Test
    @DisplayName("Algebraic notation for piece, pawn, capture and pawn capture")
    void testNotation() {
        Piece knight = place(new Knight(Color.WHITE, pos("g1")), "g1");
        Piece pawn = place(new Pawn(Color.WHITE, pos("e4")), "e4");
        Piece victim = place(new Pawn(Color.BLACK, pos("d5")), "d5");
        Piece king = place(new King(Color.WHITE, pos("e1")), "e1");
        assertEquals("Nf3", new Move(knight, pos("g1"), pos("f3"), null, Move.MoveType.NORMAL, true).toAlgebraic());
        assertEquals("e5", new Move(pawn, pos("e4"), pos("e5"), null, Move.MoveType.NORMAL, false).toAlgebraic());
        assertEquals("exd5", new Move(pawn, pos("e4"), pos("d5"), victim, Move.MoveType.CAPTURE, false).toAlgebraic());
        assertEquals("Kxd5", new Move(king, pos("e1"), pos("d5"), victim, Move.MoveType.CAPTURE, false).toAlgebraic());
    }

    @Test
    @DisplayName("Castling notation ignores the squares")
    void testCastlingNotation() {
        Piece king = place(new King(Color.WHITE, pos("e1")), "e1");
        assertEquals("O-O", new Move(king, pos("e1"), pos("g1"), null, Move.MoveType.CASTLING_KINGSIDE, true).toString());
        assertEquals("O-O-O", new Move(king, pos("e1"), pos("c1"), null, Move.MoveType.CASTLING_QUEENSIDE, true).toString());
    }

    @Test
    @DisplayName("Game rejects wrong turn, empty square and illegal move")
    void testGameRejections() {
        Game game = new Game("W", "B");
        assertFalse(quietMove(game, "e7", "e5"));
        assertFalse(quietMove(game, "e4", "e5"));
        assertFalse(quietMove(game, "e2", "e5"));
        assertEquals(Color.WHITE, game.getCurrentTurn());
    }

    @Test
    @DisplayName("A valid move passes the turn")
    void testValidMove() {
        Game game = new Game("W", "B");
        assertTrue(quietMove(game, "e2", "e4"));
        assertEquals(Color.BLACK, game.getCurrentTurn());
        assertNotNull(game.getBoard().getPiece(pos("e4")));
        assertNull(game.getBoard().getPiece(pos("e2")));
    }

    @Test
    @DisplayName("Resigned games accept no more moves")
    void testResignedBlocksMoves() {
        Game game = new Game("W", "B");
        PrintStream original = System.out;
        System.setOut(new PrintStream(new ByteArrayOutputStream()));
        try {
            game.resign();
        } finally {
            System.setOut(original);
        }
        assertEquals(GameState.RESIGNED, game.getGameState());
        assertFalse(quietMove(game, "e2", "e4"));
        assertNotNull(game.getBoard().getPiece(pos("e2")));
        assertNull(game.getBoard().getPiece(pos("e4")));
        assertEquals(Color.WHITE, game.getCurrentTurn());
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
        PrintStream orig0 = System.out;
        System.setOut(new PrintStream(new ByteArrayOutputStream()));
        try {
            game.resign();
        } finally {
            System.setOut(orig0);
        }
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
