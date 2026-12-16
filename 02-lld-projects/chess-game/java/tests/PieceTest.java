import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PieceTest {

    @Test
    public void testPieceCreationAndGetters() {
        Piece whiteKnight = new Piece(Color.WHITE, PieceType.KNIGHT);
        Assertions.assertEquals(Color.WHITE, whiteKnight.getColor());
        Assertions.assertEquals(PieceType.KNIGHT, whiteKnight.getPieceType());
        Assertions.assertEquals('N', whiteKnight.getSymbol());
    }

    @Test
    public void testFromFenLetterEdgeCases() {
        Piece blackPawn = Piece.fromFenLetter('p');
        Piece whiteKing = Piece.fromFenLetter('K');
        
        Assertions.assertEquals(Color.BLACK, blackPawn.getColor());
        Assertions.assertEquals(PieceType.PAWN, blackPawn.getPieceType());
        Assertions.assertEquals(Color.WHITE, whiteKing.getColor());
        Assertions.assertEquals(PieceType.KING, whiteKing.getPieceType());
    }

    @Test
    public void testInvalidFenLetterThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            Piece.fromFenLetter('x');
        });
    }
}
