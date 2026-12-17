import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class GameTest {

    @Test
    public void testMakeMoveUpdatesGameStateCorrectly() {
        Player p1 = new Player("P1", DiscColor.RED);
        Player p2 = new Player("P2", DiscColor.YELLOW);
        Game game = new Game(p1, p2);

        boolean moved = game.makeMove(p1, 0);
        
        Assertions.assertTrue(moved);
        Assertions.assertEquals(p2, game.getCurrentPlayer());
        Assertions.assertEquals(1, game.getMoveHistory().size());
    }

    @Test
    public void testMakeMoveReturnsFalseForInvalidPlayerTurn() {
        Player p1 = new Player("P1", DiscColor.RED);
        Player p2 = new Player("P2", DiscColor.YELLOW);
        Game game = new Game(p1, p2);

        // Attempt to move with p2 when it is p1's turn
        boolean moved = game.makeMove(p2, 0);
        
        Assertions.assertFalse(moved);
        Assertions.assertEquals(p1, game.getCurrentPlayer());
    }

    @Test
    public void testUndoLastMoveRestoresState() {
        Player p1 = new Player("P1", DiscColor.RED);
        Player p2 = new Player("P2", DiscColor.YELLOW);
        Game game = new Game(p1, p2);

        game.makeMove(p1, 0);
        boolean undone = game.undoLastMove();
        
        Assertions.assertTrue(undone);
        Assertions.assertEquals(p1, game.getCurrentPlayer());
        Assertions.assertEquals(0, game.getMoveHistory().size());
    }
}
