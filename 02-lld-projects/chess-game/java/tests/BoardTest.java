import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class BoardTest {

    @Test
    public void testSetupInitialPositionPopulatesBoard() {
        Board board = new Board();
        board.setupInitialPosition();
        
        // Check a few known pieces from the initial setup
        Assertions.assertEquals(PieceType.ROOK, board.pieceAt(0).getPieceType());
        Assertions.assertEquals(Color.WHITE, board.pieceAt(0).getColor());
        Assertions.assertEquals(PieceType.PAWN, board.pieceAt(8).getPieceType());
        Assertions.assertEquals(PieceType.KING, board.pieceAt(4).getPieceType());
    }

    @Test
    public void testEmptyBoardHasNoPieces() {
        Board board = new Board();
        // Board is initialized with nulls in the squares array
        for (int i = 0; i < 64; i++) {
            Assertions.assertNull(board.pieceAt(i), "Square " + i + " should be empty");
        }
    }

    @Test
    public void testPieceAtOutOfBoundsThrowsException() {
        Board board = new Board();
        // The array is size 64, so index 64 is out of bounds
        Assertions.assertThrows(ArrayIndexOutOfBoundsException.class, () -> {
            board.pieceAt(64);
        });
    }
}
