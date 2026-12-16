import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PositionTest {

    @Test
    public void testAlgebraicConversion() {
        Position pos = Position.fromAlgebraic("e4");
        Assertions.assertEquals(3, pos.getRow(), "Row for e4 should be 3");
        Assertions.assertEquals(4, pos.getCol(), "Col for e4 should be 4");
        Assertions.assertEquals(28, pos.toIndex(), "Index for e4 should be 28");
    }

    @Test
    public void testBoundaryPositions() {
        Position a1 = Position.fromIndex(0);
        Assertions.assertEquals(0, a1.getRow());
        Assertions.assertEquals(0, a1.getCol());
        
        Position h8 = new Position(7, 7);
        Assertions.assertEquals("h8", h8.toAlgebraic());
        Assertions.assertTrue(h8.isValid());
    }

    @Test
    public void testInvalidAlgebraicInputThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            Position.fromAlgebraic("z9");
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            Position.fromAlgebraic(null);
        });
    }
}
