import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for Tic-Tac-Toe v2 Extended: the minimax AIPlayer and the Move
 * value type. Everything else in v2-extended is identical to v1-basic and
 * is covered by TicTacToeTest.
 */
public class TicTacToeV2Test {

    private Board board;

    @BeforeEach
    void setUp() {
        board = new Board(3);
    }

    private void play(int row, int col, Mark mark) {
        assertTrue(board.placeMark(new Position(row, col), mark),
                "setup move must be legal");
    }

    @Test
    @DisplayName("Move stores position, player, mark and a timestamp")
    void testMoveValueType() {
        HumanPlayer player = new HumanPlayer("Ada", Mark.X);
        Position position = new Position(1, 2);

        Move move = new Move(position, player, Mark.X);

        assertEquals(position, move.getPosition());
        assertSame(player, move.getPlayer());
        assertEquals(Mark.X, move.getMark());
        assertTrue(move.getTimestamp() > 0);
    }

    @Test
    @DisplayName("AI picks an empty cell and leaves the board untouched")
    void testAiReturnsLegalMove() {
        AIPlayer ai = new AIPlayer("AI", Mark.X);

        Position move = ai.makeMove(board);

        assertNotNull(move);
        assertTrue(board.isEmpty(move));
        assertEquals(9, board.getEmptyCells(),
                "exploration during minimax must be undone");
    }

    @Test
    @DisplayName("AI takes an immediate winning move")
    void testAiTakesWinningMove() {
        // O to move with (0,0) and (0,1) already held: (0,2) wins.
        play(0, 0, Mark.O);
        play(0, 1, Mark.O);
        play(1, 0, Mark.X);
        play(1, 1, Mark.X);
        AIPlayer ai = new AIPlayer("AI", Mark.O);

        Position move = ai.makeMove(board);

        assertEquals(new Position(0, 2), move);
        board.placeMark(move, Mark.O);
        assertTrue(new WinChecker().checkWin(board, move));
    }


    @Test
    @DisplayName("AI prefers an immediate win even when weaker moves scan first")
    void testAiPrefersWinOverOtherMoves() {
        // O completes row 1 at the edge cell (1,2); corner and other empty
        // cells are only draws, so move ordering must not matter.
        play(1, 0, Mark.O);
        play(1, 1, Mark.O);
        play(0, 0, Mark.X);
        play(2, 2, Mark.X);
        AIPlayer ai = new AIPlayer("AI", Mark.O);

        Position move = ai.makeMove(board);

        assertEquals(new Position(1, 2), move);
        board.placeMark(move, Mark.O);
        assertTrue(new WinChecker().checkWin(board, move));
    }

    @Test
    @DisplayName("AI blocks the opponent's immediate winning move")
    void testAiBlocksOpponent() {
        // X threatens (0,2); O has no faster win, so O must block there.
        play(0, 0, Mark.X);
        play(0, 1, Mark.X);
        play(1, 1, Mark.O);
        AIPlayer ai = new AIPlayer("AI", Mark.O);

        Position move = ai.makeMove(board);

        assertEquals(new Position(0, 2), move);
    }

    @Test
    @DisplayName("Two perfect minimax players draw")
    void testAiVsAiDraws() {
        AIPlayer aiX = new AIPlayer("X-Bot", Mark.X);
        AIPlayer aiO = new AIPlayer("O-Bot", Mark.O);
        WinChecker checker = new WinChecker();

        while (!board.isFull()) {
            AIPlayer current = (board.getEmptyCells() % 2 == 1) ? aiX : aiO;
            Position move = current.makeMove(board);
            assertNotNull(move);
            board.placeMark(move, current.getMark());
            // perfect play must never produce a loser
            assertFalse(checker.checkWin(board, move));
        }

        assertTrue(board.isFull());
    }

    @Test
    @DisplayName("AI on a full board returns null")
    void testAiOnFullBoardReturnsNull() {
        // A full board with no winner.
        int[][] rows = {
            {0, 0}, {0, 2}, {1, 0}, {1, 1}, {2, 1}
        };
        int[][] orows = {
            {0, 1}, {1, 2}, {2, 0}, {2, 2}
        };
        for (int[] rc : rows) play(rc[0], rc[1], Mark.X);
        for (int[] rc : orows) play(rc[0], rc[1], Mark.O);
        assertTrue(board.isFull());

        AIPlayer ai = new AIPlayer("AI", Mark.X);
        assertNull(ai.makeMove(board));
    }
}
