import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class WinCheckerTest {

    @Test
    public void testCheckWinNormalCase() {
        Board board = new Board(3);
        WinChecker checker = new WinChecker();
        
        // Place X in a row
        Position p1 = new Position(0, 0);
        Position p2 = new Position(0, 1);
        Position p3 = new Position(0, 2);
        
        board.placeMark(p1, Mark.X);
        board.placeMark(p2, Mark.X);
        board.placeMark(p3, Mark.X);
        
        Assertions.assertTrue(checker.checkWin(board, p3), "Should detect a win when a row is filled");
    }

    @Test
    public void testCheckWinEmptyBoard() {
        Board board = new Board(3);
        WinChecker checker = new WinChecker();
        
        // No moves made
        Assertions.assertFalse(checker.checkWin(board, new Position(0, 0)), "Should return false for empty board");
    }

    @Test
    public void testCheckWinNullInput() {
        Board board = new Board(3);
        WinChecker checker = new WinChecker();
        
        // The class handles null lastMove by returning false
        Assertions.assertFalse(checker.checkWin(board, null), "Should return false when lastMove is null");
    }
}
