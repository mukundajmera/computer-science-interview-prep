/**
 * Chess Game - V3 Optimized.
 * Piece as a lightweight (color, type) value; movement logic lives in the
 * board's precomputed attack tables instead of per-piece polymorphism.
 */
public final class Piece {
    private final Color color;
    private final PieceType pieceType;

    public Piece(Color color, PieceType pieceType) {
        this.color = color;
        this.pieceType = pieceType;
    }

    public Color getColor() { return color; }
    public PieceType getPieceType() { return pieceType; }

    public char getSymbol() {
        char s;
        switch (pieceType) {
            case KING:   s = 'K'; break;
            case QUEEN:  s = 'Q'; break;
            case ROOK:   s = 'R'; break;
            case BISHOP: s = 'B'; break;
            case KNIGHT: s = 'N'; break;
            default:     s = 'P'; break;
        }
        return color == Color.WHITE ? s : Character.toLowerCase(s);
    }

    static Piece fromFenLetter(char letter) {
        Color color = Character.isUpperCase(letter) ? Color.WHITE : Color.BLACK;
        switch (Character.toLowerCase(letter)) {
            case 'k': return new Piece(color, PieceType.KING);
            case 'q': return new Piece(color, PieceType.QUEEN);
            case 'r': return new Piece(color, PieceType.ROOK);
            case 'b': return new Piece(color, PieceType.BISHOP);
            case 'n': return new Piece(color, PieceType.KNIGHT);
            case 'p': return new Piece(color, PieceType.PAWN);
            default: throw new IllegalArgumentException("Bad FEN letter: " + letter);
        }
    }

    char toFenLetter() { return getSymbol(); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Piece)) return false;
        Piece other = (Piece) o;
        return color == other.color && pieceType == other.pieceType;
    }

    @Override
    public int hashCode() { return 31 * color.hashCode() + pieceType.hashCode(); }

    @Override
    public String toString() { return "Piece(" + color + "," + pieceType + ")"; }
}

enum PieceType {
    KING, QUEEN, ROOK, BISHOP, KNIGHT, PAWN
}
