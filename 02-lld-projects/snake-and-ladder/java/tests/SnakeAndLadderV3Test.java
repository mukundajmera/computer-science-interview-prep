import java.util.*;
import java.io.*;

/**
 * Custom assertions for the v3 tests, kept distinct from the v1
 * Assertions class so all test files can be compiled together.
 */
class V3Assertions {
    public static void assertTrue(boolean condition) {
        if (!condition) throw new AssertionError("Expected true, got false");
    }
    public static void assertFalse(boolean condition) {
        if (condition) throw new AssertionError("Expected false, got true");
    }
    public static void assertEquals(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }
}

/**
 * Tests for the v3-optimized track of Snake and Ladder.
 *
 * Java v3 branches off v1 (not v2): it adds a quiet mode on the game and
 * board, a quiet playTurn overload, and the MonteCarloSimulation engine.
 * The v2 tile types (trampoline, elevator ladder, crooked snake) do not
 * exist in v3.
 */
public class SnakeAndLadderV3Test {

    public static void main(String[] args) {
        System.out.println("Running SnakeAndLadderV3Test...");
        SnakeAndLadderV3Test test = new SnakeAndLadderV3Test();
        test.testBoardQuietFlagSuppressesOutput();
        test.testGameQuietModeSuppressesTurnOutput();
        test.testQuietPlayTurnOverloadStillMoves();
        test.testV3HasNoV2TileTypes();
        test.testMonteCarloSimulationReportsWinRates();
        System.out.println("All SnakeAndLadderV3Test tests passed.");
    }

    private static String captureOutput(Runnable r) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer));
        try {
            r.run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString();
    }

    void testBoardQuietFlagSuppressesOutput() {
        BoardV3 board = new BoardV3(100);
        board.addSnake(new SnakeV3(20, 5));

        String loud = captureOutput(() -> board.getNextPosition(18, 2, false));
        V3Assertions.assertTrue(loud.contains("Snake"));

        String quiet = captureOutput(() -> board.getNextPosition(18, 2, true));
        V3Assertions.assertEquals("", quiet);
    }

    void testGameQuietModeSuppressesTurnOutput() {
        GameV3 game = new GameV3(new BoardV3(100));
        game.addPlayer("Alice");
        game.addPlayer("Bob");
        game.setQuietMode(true);
        game.startGame();

        String quiet = captureOutput(() -> game.playTurn());
        V3Assertions.assertEquals("", quiet);

        game.setQuietMode(false);
        String loud = captureOutput(() -> game.playTurn());
        V3Assertions.assertTrue(loud.contains("rolls"));
    }

    void testQuietPlayTurnOverloadStillMoves() {
        // The quiet overload exists only in v3 and plays a normal turn.
        GameV3 game = new GameV3(new BoardV3(100));
        PlayerV3 alice = game.addPlayer("Alice");
        game.addPlayer("Bob");
        game.startGame();

        String out = captureOutput(() -> game.playTurn(true));
        V3Assertions.assertEquals("", out);
        V3Assertions.assertTrue(alice.getPosition() > 0);
    }

    void testV3HasNoV2TileTypes() {
        // Structural pin: v3 was built from v1, so the v2 tile classes
        // are absent when only the v3 folder is compiled.
        for (String name : new String[] {"Trampoline", "ElevatorLadder", "CrookedSnake"}) {
            boolean found;
            try {
                Class.forName(name);
                found = true;
            } catch (ClassNotFoundException e) {
                found = false;
            }
            V3Assertions.assertFalse(found);
        }
    }

    void testMonteCarloSimulationReportsWinRates() {
        // A small empty board keeps the simulated games short.
        MonteCarloSimulation sim = new MonteCarloSimulation(new BoardV3(10), 5);
        String out = captureOutput(() -> sim.runSimulation(2));
        V3Assertions.assertTrue(out.contains("Simulation Results"));
        V3Assertions.assertTrue(out.contains("Player 1 Win Rate"));
        V3Assertions.assertTrue(out.contains("Player 2 Win Rate"));
        V3Assertions.assertTrue(out.contains("Average turns per game"));
        // Every simulated game has a winner, so the win rates cannot all be 0.
        V3Assertions.assertFalse(out.contains("Player 1 Win Rate: 0.00%")
                && out.contains("Player 2 Win Rate: 0.00%"));
    }
}
