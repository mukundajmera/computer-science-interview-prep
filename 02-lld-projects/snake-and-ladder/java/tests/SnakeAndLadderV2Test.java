import java.util.*;

/**
 * Custom assertions for the v2 tests, kept distinct from the v1
 * Assertions class so all test files can be compiled together.
 */
class V2Assertions {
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
    public static void assertThrows(Class<? extends Exception> expectedType, Runnable executable) {
        try {
            executable.run();
        } catch (Exception e) {
            if (expectedType.isInstance(e)) {
                return;
            }
            throw new AssertionError("Expected " + expectedType.getName() + " but got " + e.getClass().getName());
        }
        throw new AssertionError("Expected " + expectedType.getName() + " to be thrown, but nothing was thrown.");
    }
}

/**
 * Tests for the v2-extended track of Snake and Ladder.
 *
 * V2 adds three tile types on top of snakes and ladders: trampolines
 * (bounce forward, capped at the board size), elevator ladders and
 * crooked snakes, and it chains effects until the piece rests on a
 * plain tile.
 */
public class SnakeAndLadderV2Test {

    public static void main(String[] args) {
        System.out.println("Running SnakeAndLadderV2Test...");
        SnakeAndLadderV2Test test = new SnakeAndLadderV2Test();
        test.testTrampolineBouncesForward();
        test.testTrampolineBounceIsCappedAtTheBoardSize();
        test.testElevatorLadderShootsUp();
        test.testCrookedSnakeTwistsDown();
        test.testEffectsChainUntilAPlainTile();
        test.testNewTilesRejectInvertedPositions();
        test.testOvershootStaysPut();
        System.out.println("All SnakeAndLadderV2Test tests passed.");
    }

    void testTrampolineBouncesForward() {
        BoardV2 board = new BoardV2(100);
        board.addTrampoline(new Trampoline(20, 5));
        V2Assertions.assertEquals(25, board.getNextPosition(18, 2));
    }

    void testTrampolineBounceIsCappedAtTheBoardSize() {
        // Edge case: a bounce that would leave the board stops at the last tile.
        BoardV2 board = new BoardV2(100);
        board.addTrampoline(new Trampoline(98, 5));
        V2Assertions.assertEquals(100, board.getNextPosition(96, 2));
    }

    void testElevatorLadderShootsUp() {
        BoardV2 board = new BoardV2(100);
        board.addElevatorLadder(new ElevatorLadder(30, 70));
        V2Assertions.assertEquals(70, board.getNextPosition(28, 2));
    }

    void testCrookedSnakeTwistsDown() {
        BoardV2 board = new BoardV2(100);
        board.addCrookedSnake(new CrookedSnake(50, 25));
        V2Assertions.assertEquals(25, board.getNextPosition(48, 2));
    }

    void testEffectsChainUntilAPlainTile() {
        // v2 keeps applying effects: a snake tail that is a ladder bottom
        // climbs again. v1 applied at most one effect per roll.
        BoardV2 board = new BoardV2(100);
        board.addSnake(new SnakeV2(20, 14));
        board.addLadder(new LadderV2(14, 30));
        V2Assertions.assertEquals(30, board.getNextPosition(18, 2));
    }

    void testNewTilesRejectInvertedPositions() {
        // Failure cases: each new tile type validates its geometry.
        V2Assertions.assertThrows(IllegalArgumentException.class, () -> new Trampoline(0, 5));
        V2Assertions.assertThrows(IllegalArgumentException.class, () -> new ElevatorLadder(10, 10));
        V2Assertions.assertThrows(IllegalArgumentException.class, () -> new ElevatorLadder(20, 10));
        V2Assertions.assertThrows(IllegalArgumentException.class, () -> new CrookedSnake(10, 20));
        V2Assertions.assertThrows(IllegalArgumentException.class, () -> new CrookedSnake(10, 10));
    }

    void testOvershootStaysPut() {
        BoardV2 board = new BoardV2(100);
        V2Assertions.assertEquals(99, board.getNextPosition(99, 5));
    }
}
