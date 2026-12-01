/**
 * Chess Game - V3 Optimized.
 * Move value object plus the undo record that lets the board revert a move
 * without copying the whole position.
 */
public final class Move {
    private final int fromSq;
    private final int toSq;
    private final PieceType promotion;  // null unless promoting
    private final boolean castling;
    private final boolean enPassant;

    public Move(int fromSq, int toSq) {
        this(fromSq, toSq, null, false, false);
    }

    public Move(int fromSq, int toSq, PieceType promotion, boolean castling, boolean enPassant) {
        this.fromSq = fromSq;
        this.toSq = toSq;
        this.promotion = promotion;
        this.castling = castling;
        this.enPassant = enPassant;
    }

    public int getFromSq() { return fromSq; }
    public int getToSq() { return toSq; }
    public PieceType getPromotion() { return promotion; }
    public boolean isCastling() { return castling; }
    public boolean isEnPassant() { return enPassant; }

    public Position fromPosition() { return Position.fromIndex(fromSq); }
    public Position toPosition() { return Position.fromIndex(toSq); }

    @Override
    public String toString() {
        return fromPosition().toAlgebraic() + toPosition().toAlgebraic()
                + (promotion != null ? "=" + promotion : "");
    }
}

/** Everything needed to revert one move (replaces board copying). */
final class UndoInfo {
    Piece captured;
    int capturedSq;
    int castlingMask;
    int epSquare;       // -1 when none
    int halfmoveClock;
    Piece movedPiece;
}
