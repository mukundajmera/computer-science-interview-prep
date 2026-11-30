import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;

/**
 * Tests for the real v3-optimized chess engine (AT-090).
 * These fail on the old v3 (an exact copy of v1): v1 has no perft, no
 * castling, no en passant, no promotion, and no FEN support.
 */
public class ChessV3Test {

    private static void play(Game game, String... moves) {
        for (String move : moves) {
            assertTrue(game.makeMove(
                    Position.fromAlgebraic(move.substring(0, 2)),
                    Position.fromAlgebraic(move.substring(2, 4))),
                    "move rejected: " + move);
        }
    }

    @Test
    @DisplayName("V3: perft start position depths 1-3")
    void testPerftStartpos() {
        Game game = new Game();
        assertEquals(20L, game.perft(1));
        assertEquals(400L, game.perft(2));
        assertEquals(8902L, game.perft(3));
    }

    @Test
    @DisplayName("V3: start position has 20 legal white moves")
    void testStartposLegalMoves() {
        Game game = new Game();
        int total = 0;
        for (int sq = 0; sq < 64; sq++) {
            Piece piece = game.getBoard().squares[sq];
            if (piece != null && piece.getColor() == Color.WHITE) {
                total += game.getValidMoves(Position.fromIndex(sq)).size();
            }
        }
        assertEquals(20, total);
    }

    @Test
    @DisplayName("V3: castling kingside moves the rook")
    void testCastleKingside() {
        Game game = new Game();
        play(game, "e2e4", "e7e5", "g1f3", "b8c6", "f1c4", "f8c5", "e1g1");
        assertEquals(PieceType.KING, game.getBoard().getPiece(Position.fromAlgebraic("g1")).getPieceType());
        assertEquals(PieceType.ROOK, game.getBoard().getPiece(Position.fromAlgebraic("f1")).getPieceType());
    }

    @Test
    @DisplayName("V3: castling through check is illegal")
    void testCastleThroughCheck() {
        // Bishop on a6 covers f1, so kingside castling is illegal; queenside is fine.
        Game game = new Game();
        game.setupFen("r3k2r/8/b7/8/8/8/8/R3K2R w KQkq - 0 1");
        Set<String> dests = new HashSet<>();
        for (Position p : game.getValidMoves(Position.fromAlgebraic("e1"))) dests.add(p.toAlgebraic());
        assertFalse(dests.contains("g1"));
        assertTrue(dests.contains("c1"));
    }

    @Test
    @DisplayName("V3: en passant capture removes the pawn")
    void testEnPassant() {
        Game game = new Game();
        play(game, "e2e4", "a7a6", "e4e5", "d7d5", "e5d6");
        assertNull(game.getBoard().getPiece(Position.fromAlgebraic("d5")));
        assertEquals(PieceType.PAWN, game.getBoard().getPiece(Position.fromAlgebraic("d6")).getPieceType());
    }

    @Test
    @DisplayName("V3: en passant while pinned is illegal")
    void testEnPassantPinned() {
        // Capturing e.p. would expose the white king on c5 to the rook on h5.
        Game game = new Game();
        game.setupFen("8/8/8/2KPp2r/8/8/8/7k w - e6 0 1");
        Set<String> dests = new HashSet<>();
        for (Position p : game.getValidMoves(Position.fromAlgebraic("d5"))) dests.add(p.toAlgebraic());
        assertFalse(dests.contains("e6"));
    }

    @Test
    @DisplayName("V3: promotion defaults to queen, knight selectable")
    void testPromotion() {
        Game game = new Game();
        game.setupFen("8/P7/8/8/8/8/k6K/8 w - - 0 1");
        play(game, "a7a8");
        assertEquals(PieceType.QUEEN, game.getBoard().getPiece(Position.fromAlgebraic("a8")).getPieceType());

        Game under = new Game();
        under.setupFen("8/P7/8/8/8/8/k6K/8 w - - 0 1");
        assertTrue(under.makeMove(Position.fromAlgebraic("a7"),
                Position.fromAlgebraic("a8"), PieceType.KNIGHT));
        assertEquals(PieceType.KNIGHT, under.getBoard().getPiece(Position.fromAlgebraic("a8")).getPieceType());
    }

    @Test
    @DisplayName("V3: fool's mate is checkmate")
    void testFoolsMate() {
        Game game = new Game();
        play(game, "f2f3", "e7e5", "g2g4", "d8h4");
        assertEquals(GameState.CHECKMATE, game.getGameState());
        assertTrue(game.isCheckmate(Color.WHITE));
    }

    @Test
    @DisplayName("V3: stalemate detected")
    void testStalemate() {
        Game game = new Game();
        game.setupFen("k7/8/1Q6/8/8/8/8/K7 b - - 0 1");
        assertEquals(GameState.STALEMATE, game.getGameState());
        assertTrue(game.isStalemate(Color.BLACK));
    }

    @Test
    @DisplayName("V3: undo restores the exact position, rights and turn")
    void testUndoRestores() {
        Game game = new Game();
        String fen0 = game.toFen();
        play(game, "e2e4", "e7e5", "g1f3");
        assertTrue(game.undoMove());
        assertTrue(game.undoMove());
        assertTrue(game.undoMove());
        assertEquals(fen0, game.toFen());
    }
}
