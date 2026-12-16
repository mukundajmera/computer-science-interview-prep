import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class MoveTest {

    @Test
    public void testBasicMoveCreation() {
        // Normal case: Create a standard move without special flags
        Move move = new Move(12, 28);
        Assertions.assertEquals(12, move.getFromSq(), "From square should match");
        Assertions.assertEquals(28, move.getToSq(), "To square should match");
        Assertions.assertNull(move.getPromotion(), "Promotion should be null");
        Assertions.assertFalse(move.isCastling(), "Castling should be false");
        Assertions.assertFalse(move.isEnPassant(), "En passant should be false");
    }

    @Test
    public void testComplexMoveCreation() {
        // Edge case: Create a move with promotion, castling, and en passant flags
        // Note: In a real game, these flags wouldn't all be true simultaneously, 
        // but we are testing the data object's ability to store them.
        Move move = new Move(52, 60, PieceType.QUEEN, true, true);
        Assertions.assertEquals(52, move.getFromSq());
        Assertions.assertEquals(60, move.getToSq());
        Assertions.assertEquals(PieceType.QUEEN, move.getPromotion());
        Assertions.assertTrue(move.isCastling());
        Assertions.assertTrue(move.isEnPassant());
    }

    @Test
    public void testToStringFormat() {
        // Test that toString produces the expected algebraic notation
        // 0 is a1, 1 is b1
        Move move = new Move(0, 1);
        String result = move.toString();
        // a1b1
        Assertions.assertEquals("a1b1", result, "ToString should return algebraic notation");
        
        // Test with promotion
        Move promoMove = new Move(52, 60, PieceType.KNIGHT, false, false);
        String promoResult = promoMove.toString();
        // 52 is e7, 60 is e8
        Assertions.assertEquals("e7e8=KNIGHT", promoResult, "ToString should include promotion type");
    }
}
