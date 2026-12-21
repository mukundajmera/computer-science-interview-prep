import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Scanner;

public class HumanPlayerTest {

    @Test
    public void testMakeMoveNormalCase() {
        // Input "5" corresponds to center of a 3x3 board (row 1, col 1)
        Scanner scanner = new Scanner("5\n");
        HumanPlayer player = new HumanPlayer("TestPlayer", Mark.X, scanner);
        Board board = new Board(3);
        
        Position move = player.makeMove(board);
        
        Assertions.assertEquals(1, move.getRow());
        Assertions.assertEquals(1, move.getCol());
    }

    @Test
    public void testMakeMoveBoundaryInput() {
        // Input "9" is the last position on a 3x3 board (row 2, col 2)
        Scanner scanner = new Scanner("9\n");
        HumanPlayer player = new HumanPlayer("TestPlayer", Mark.X, scanner);
        Board board = new Board(3);
        
        Position move = player.makeMove(board);
        
        Assertions.assertEquals(2, move.getRow());
        Assertions.assertEquals(2, move.getCol());
    }

    @Test
    public void testMakeMoveRejectsInvalidInputAndOccupiedCell() {
        // Input "0" (invalid), "10" (out of bounds), "1" (occupied), then "2" (valid)
        String input = "0\n10\n1\n2\n";
        Scanner scanner = new Scanner(input);
        HumanPlayer player = new HumanPlayer("TestPlayer", Mark.X, scanner);
        Board board = new Board(3);
        
        // Pre-occupy position 1
        board.placeMark(new Position(0, 0), Mark.O);
        
        Position move = player.makeMove(board);
        
        // Should eventually return position 2 (row 0, col 1)
        Assertions.assertEquals(0, move.getRow());
        Assertions.assertEquals(1, move.getCol());
        Assertions.assertEquals(0, move.getRow());
    }
}
