import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

public class GameSessionTest {

    private GameSession session;

    @BeforeEach
    void setUp() {
        session = GameSession.getInstance();
        // Clear existing games to ensure test isolation
        for (String id : session.getActiveGameIds()) {
            session.removeGame(id);
        }
    }

    @Test
    void testCreateAndRetrieveGame() {
        Player p1 = new AIPlayer("P1", Mark.X);
        Player p2 = new AIPlayer("P2", Mark.O);
        
        Game game = session.createGame(p1, p2, 3);
        String gameId = game.getGameId();
        
        Assertions.assertNotNull(gameId);
        Assertions.assertEquals(1, session.getActiveGameCount());
        Assertions.assertEquals(game, session.getGame(gameId));
    }

    @Test
    void testRemoveGame() {
        Player p1 = new AIPlayer("P1", Mark.X);
        Player p2 = new AIPlayer("P2", Mark.O);
        
        Game game = session.createGame(p1, p2, 3);
        String gameId = game.getGameId();
        
        session.removeGame(gameId);
        
        Assertions.assertEquals(0, session.getActiveGameCount());
        Assertions.assertNull(session.getGame(gameId));
    }

    @Test
    void testCreateGameWithSmallBoard() {
        Player p1 = new AIPlayer("P1", Mark.X);
        Player p2 = new AIPlayer("P2", Mark.O);
        
        // Testing boundary/edge case for board size
        Game game = session.createGame(p1, p2, 1);
        
        Assertions.assertEquals(1, game.getBoard().getSize());
        Assertions.assertNotNull(game);
    }
}
