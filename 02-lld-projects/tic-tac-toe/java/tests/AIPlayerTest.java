import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class AIPlayerTest {

    @Test
    public void testAIPlayerMakesValidMoveOnEmptyBoard() {
        Board board = new Board(3);
        AIPlayer ai = new AIPlayer("AI", Mark.X);
        Position move = ai.makeMove(board);
        
        Assertions.assertNotNull(move);
        Assertions.assertTrue(move.getRow() >= 0 && move.getRow() < 3);
        Assertions.assertTrue(move.getCol() >= 0 && move.getCol() < 3);
    }

    @Test
    public void testAIPlayerBlocksWinningMove() {
        Board board = new Board(3);
        // Setup: O has two in a row, AI (X) must block
        board.placeMark(new Position(0, 0), Mark.O);
        board.placeMark(new Position(0, 1), Mark.O);
        
        AIPlayer ai = new AIPlayer("AI", Mark.X);
        Position move = ai.makeMove(board);
        
        // AI should block at (0, 2)
        Assertions.assertEquals(0, move.getRow());
        Assertions.assertEquals(2, move.getCol());
    }

    @Test
    public void testAIPlayerConstructorRejectsEmptyMark() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new AIPlayer("InvalidAI", Mark.EMPTY);
        });
    }
}
