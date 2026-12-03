import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;

/**
 * Tests for Tic-Tac-Toe v3 Optimized: the alpha-beta AIPlayer, the
 * GameSession manager, the gameId on Game, and the policy-based
 * GameFlowCoordinator. The remaining v3 classes match v2 except TicTacToeDemo and are covered
 * by TicTacToeTest and TicTacToeV2Test.
 */
public class TicTacToeV3Test {

    private Board board;

    @BeforeEach
    void setUp() {
        board = new Board(3);
    }

    private void play(int row, int col, Mark mark) {
        assertTrue(board.placeMark(new Position(row, col), mark));
    }

    @Test
    @DisplayName("Alpha-beta AI takes an immediate winning move")
    void testAiTakesWinningMove() {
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
    @DisplayName("Alpha-beta AI blocks the opponent's immediate winning move")
    void testAiBlocksOpponent() {
        play(0, 0, Mark.X);
        play(0, 1, Mark.X);
        play(1, 1, Mark.O);
        AIPlayer ai = new AIPlayer("AI", Mark.O);

        assertEquals(new Position(0, 2), ai.makeMove(board));
    }

    @Test
    @DisplayName("Two perfect alpha-beta players draw")
    void testAiVsAiDraws() {
        AIPlayer aiX = new AIPlayer("X-Bot", Mark.X);
        AIPlayer aiO = new AIPlayer("O-Bot", Mark.O);
        WinChecker checker = new WinChecker();

        while (!board.isFull()) {
            AIPlayer current = (board.getEmptyCells() % 2 == 1) ? aiX : aiO;
            Position move = current.makeMove(board);
            assertNotNull(move);
            board.placeMark(move, current.getMark());
            assertFalse(checker.checkWin(board, move));
        }

        assertTrue(board.isFull());
    }

    @Test
    @DisplayName("AI on a full board returns null")
    void testAiOnFullBoardReturnsNull() {
        int[][] xs = {{0, 0}, {0, 2}, {1, 0}, {1, 1}, {2, 1}};
        int[][] os = {{0, 1}, {1, 2}, {2, 0}, {2, 2}};
        for (int[] rc : xs) play(rc[0], rc[1], Mark.X);
        for (int[] rc : os) play(rc[0], rc[1], Mark.O);
        assertTrue(board.isFull());

        assertNull(new AIPlayer("AI", Mark.X).makeMove(board));
    }

    @Test
    @DisplayName("GameSession creates, finds, counts and removes games")
    void testGameSessionLifecycle() {
        GameSession session = GameSession.getInstance();
        int before = session.getActiveGameCount();

        Game game = session.createGame(
                new HumanPlayer("A", Mark.X), new HumanPlayer("B", Mark.O), 3);

        String id = game.getGameId();
        assertNotNull(id);
        assertTrue(id.startsWith("GAME-"));
        assertSame(game, session.getGame(id));
        assertEquals(before + 1, session.getActiveGameCount());
        assertTrue(Arrays.asList(session.getActiveGameIds()).contains(id));

        session.removeGame(id);
        assertNull(session.getGame(id));
        assertEquals(before, session.getActiveGameCount());
    }

    @Test
    @DisplayName("GameSession hands out unique ids")
    void testGameSessionIdsUnique() {
        GameSession session = GameSession.getInstance();

        Game first = session.createGame(
                new HumanPlayer("A", Mark.X), new HumanPlayer("B", Mark.O), 3);
        Game second = session.createGame(
                new HumanPlayer("C", Mark.X), new HumanPlayer("D", Mark.O), 3);

        assertNotEquals(first.getGameId(), second.getGameId());

        session.removeGame(first.getGameId());
        session.removeGame(second.getGameId());
    }

    @Test
    @DisplayName("Games built without the session carry a null id")
    void testDirectGameHasNullId() {
        Game game = new Game(new HumanPlayer("A", Mark.X), new HumanPlayer("B", Mark.O));

        assertNull(game.getGameId());
    }

    @Test
    @DisplayName("GameFlowCoordinator combines both policies into a transition")
    void testFlowCoordinator() {
        GameFlowCoordinator winning = new GameFlowCoordinator(
                state -> "player-two",
                (state, position) -> true);

        GameStateTransition transition = winning.onMove("any-state", "any-position");

        assertEquals("player-two", transition.nextTurn());
        assertTrue(transition.hasWinner());

        GameFlowCoordinator notWinning = new GameFlowCoordinator(
                state -> "player-one",
                (state, position) -> false);
        assertFalse(notWinning.onMove("s", "p").hasWinner());
    }
}
