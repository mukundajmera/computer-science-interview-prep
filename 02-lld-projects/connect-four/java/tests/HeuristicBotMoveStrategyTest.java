import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class HeuristicBotMoveStrategyTest {

    @Test
    public void testSelectColumnReturnsWinningMove() {
        Board board = new Board(6, 7);
        HeuristicBotMoveStrategy strategy = new HeuristicBotMoveStrategy();
        
        // Set up 3 in a row for RED
        board.placeDisc(0, DiscColor.RED);
        board.placeDisc(1, DiscColor.RED);
        board.placeDisc(2, DiscColor.RED);
        
        // Bot should pick column 3 to win
        int column = strategy.selectColumn(board, DiscColor.RED);
        Assertions.assertEquals(3, column, "Bot should identify the winning move");
    }

    @Test
    public void testSelectColumnReturnsBlockingMove() {
        Board board = new Board(6, 7);
        HeuristicBotMoveStrategy strategy = new HeuristicBotMoveStrategy();
        
        // Opponent has 3 in a row
        board.placeDisc(0, DiscColor.YELLOW);
        board.placeDisc(1, DiscColor.YELLOW);
        board.placeDisc(2, DiscColor.YELLOW);
        
        // Bot (RED) should block column 3
        int column = strategy.selectColumn(board, DiscColor.RED);
        Assertions.assertEquals(3, column, "Bot should block the opponent's winning move");
    }

    @Test
    public void testSelectColumnReturnsFallbackWhenBoardFull() {
        Board board = new Board(4, 4);
        HeuristicBotMoveStrategy strategy = new HeuristicBotMoveStrategy();
        
        // Fill the board
        for (int c = 0; c < 4; c++) {
            for (int r = 0; r < 4; r++) {
                board.placeDisc(c, DiscColor.RED);
            }
        }
        
        // No moves possible
        int column = strategy.selectColumn(board, DiscColor.RED);
        Assertions.assertEquals(-1, column, "Bot should return -1 when no moves are available");
    }
}
