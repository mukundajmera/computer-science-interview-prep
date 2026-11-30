import java.util.ArrayList;
import java.util.List;

/**
 * Chess Game - V3 Optimized.
 * Flat 64-square array board with precomputed attack tables and
 * make/undo (no board copying).
 */
public final class Board {
    static final int[][] KNIGHT_OFFSETS = {
        {-2, -1}, {-2, 1}, {-1, -2}, {-1, 2}, {1, -2}, {1, 2}, {2, -1}, {2, 1}};
    static final int[][] KING_OFFSETS = {
        {-1, -1}, {-1, 0}, {-1, 1}, {0, -1}, {0, 1}, {1, -1}, {1, 0}, {1, 1}};
    static final int[][] BISHOP_DIRS = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};
    static final int[][] ROOK_DIRS = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

    static final PieceType[] BACK_RANK = {
        PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
        PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK};

    /** Precomputed attack tables: knight, king, and pawn (per color). */
    static final int[][] KNIGHT_ATTACKS = new int[64][];
    static final int[][] KING_ATTACKS = new int[64][];
    static final int[][][] PAWN_ATTACKS = new int[2][64][];  // [0]=WHITE, [1]=BLACK

    static {
        for (int sq = 0; sq < 64; sq++) {
            int row = sq / 8, col = sq % 8;
            KNIGHT_ATTACKS[sq] = targets(row, col, KNIGHT_OFFSETS);
            KING_ATTACKS[sq] = targets(row, col, KING_OFFSETS);
            PAWN_ATTACKS[0][sq] = pawnTargets(row, col, 1);
            PAWN_ATTACKS[1][sq] = pawnTargets(row, col, -1);
        }
    }

    private static int[] targets(int row, int col, int[][] offsets) {
        List<Integer> out = new ArrayList<>();
        for (int[] o : offsets) {
            int r = row + o[0], c = col + o[1];
            if (r >= 0 && r < 8 && c >= 0 && c < 8) out.add(r * 8 + c);
        }
        return out.stream().mapToInt(Integer::intValue).toArray();
    }

    private static int[] pawnTargets(int row, int col, int step) {
        List<Integer> out = new ArrayList<>();
        for (int dc : new int[] {-1, 1}) {
            int r = row + step, c = col + dc;
            if (r >= 0 && r < 8 && c >= 0 && c < 8) out.add(r * 8 + c);
        }
        return out.stream().mapToInt(Integer::intValue).toArray();
    }

    final Piece[] squares = new Piece[64];
    int whiteKingSq = -1;
    int blackKingSq = -1;

    public Piece pieceAt(int sq) { return squares[sq]; }

    public Piece getPiece(Position pos) { return squares[pos.toIndex()]; }

    void placePiece(int sq, Piece piece) {
        squares[sq] = piece;
        if (piece.getPieceType() == PieceType.KING) {
            if (piece.getColor() == Color.WHITE) whiteKingSq = sq; else blackKingSq = sq;
        }
    }

    int kingSquare(Color color) { return color == Color.WHITE ? whiteKingSq : blackKingSq; }

    public void setupInitialPosition() {
        for (int i = 0; i < 64; i++) squares[i] = null;
        for (int col = 0; col < 8; col++) {
            placePiece(col, new Piece(Color.WHITE, BACK_RANK[col]));
            placePiece(56 + col, new Piece(Color.BLACK, BACK_RANK[col]));
            placePiece(8 + col, new Piece(Color.WHITE, PieceType.PAWN));
            placePiece(48 + col, new Piece(Color.BLACK, PieceType.PAWN));
        }
    }

    /**
     * Cheap check detection: true if {@code byColor} attacks {@code sq}.
     * Uses the precomputed knight/king/pawn tables plus ray scans, instead
     * of generating every opponent move.
     */
    public boolean isSquareAttacked(int sq, Color byColor) {
        for (int t : KNIGHT_ATTACKS[sq]) {
            Piece p = squares[t];
            if (p != null && p.getColor() == byColor && p.getPieceType() == PieceType.KNIGHT) return true;
        }
        for (int t : KING_ATTACKS[sq]) {
            Piece p = squares[t];
            if (p != null && p.getColor() == byColor && p.getPieceType() == PieceType.KING) return true;
        }
        // A white pawn attacks 'up' (+1 row); squares attacking `sq` with
        // white pawns are the squares a black pawn on `sq` would attack.
        int opp = byColor == Color.WHITE ? 1 : 0;
        for (int t : PAWN_ATTACKS[opp][sq]) {
            Piece p = squares[t];
            if (p != null && p.getColor() == byColor && p.getPieceType() == PieceType.PAWN) return true;
        }
        int row = sq / 8, col = sq % 8;
        if (rayAttacked(row, col, BISHOP_DIRS, byColor, PieceType.BISHOP)) return true;
        return rayAttacked(row, col, ROOK_DIRS, byColor, PieceType.ROOK);
    }

    private boolean rayAttacked(int row, int col, int[][] dirs, Color byColor, PieceType slider) {
        for (int[] d : dirs) {
            int r = row + d[0], c = col + d[1];
            while (r >= 0 && r < 8 && c >= 0 && c < 8) {
                Piece p = squares[r * 8 + c];
                if (p != null) {
                    if (p.getColor() == byColor
                            && (p.getPieceType() == slider || p.getPieceType() == PieceType.QUEEN)) {
                        return true;
                    }
                    break;
                }
                r += d[0];
                c += d[1];
            }
        }
        return false;
    }

    /** Apply a move, returning the UndoInfo that reverts it. */
    UndoInfo push(Move move, int castlingMask, int epSquare, int halfmoveClock) {
        UndoInfo undo = new UndoInfo();
        undo.castlingMask = castlingMask;
        undo.epSquare = epSquare;
        undo.halfmoveClock = halfmoveClock;

        Piece piece = squares[move.getFromSq()];
        undo.movedPiece = piece;
        undo.capturedSq = move.getToSq();
        undo.captured = squares[move.getToSq()];

        squares[move.getFromSq()] = null;
        if (move.isEnPassant()) {
            // Captured pawn sits beside the moving pawn, not on toSq.
            int capSq = piece.getColor() == Color.WHITE ? move.getToSq() - 8 : move.getToSq() + 8;
            undo.capturedSq = capSq;
            undo.captured = squares[capSq];
            squares[capSq] = null;
        }

        squares[move.getToSq()] = move.getPromotion() != null
                ? new Piece(piece.getColor(), move.getPromotion()) : piece;
        if (piece.getPieceType() == PieceType.KING) {
            if (piece.getColor() == Color.WHITE) whiteKingSq = move.getToSq();
            else blackKingSq = move.getToSq();
            if (move.isCastling()) {
                int row = piece.getColor() == Color.WHITE ? 0 : 7;
                if (move.getToSq() == row * 8 + 6) {        // kingside: rook h -> f
                    squares[row * 8 + 5] = squares[row * 8 + 7];
                    squares[row * 8 + 7] = null;
                } else {                                     // queenside: rook a -> d
                    squares[row * 8 + 3] = squares[row * 8];
                    squares[row * 8] = null;
                }
            }
        }
        return undo;
    }

    /** Revert {@link #push} exactly using the UndoInfo. */
    void pop(Move move, UndoInfo undo) {
        squares[move.getFromSq()] = undo.movedPiece;
        squares[move.getToSq()] = null;
        if (undo.captured != null) squares[undo.capturedSq] = undo.captured;
        if (undo.movedPiece.getPieceType() == PieceType.KING) {
            if (undo.movedPiece.getColor() == Color.WHITE) whiteKingSq = move.getFromSq();
            else blackKingSq = move.getFromSq();
            if (move.isCastling()) {
                int row = undo.movedPiece.getColor() == Color.WHITE ? 0 : 7;
                if (move.getToSq() == row * 8 + 6) {
                    squares[row * 8 + 7] = squares[row * 8 + 5];
                    squares[row * 8 + 5] = null;
                } else {
                    squares[row * 8] = squares[row * 8 + 3];
                    squares[row * 8 + 3] = null;
                }
            }
        }
    }

    public void display() {
        System.out.println("  a b c d e f g h");
        System.out.println("  ----------------");
        for (int row = 7; row >= 0; row--) {
            System.out.print((row + 1) + "|");
            for (int col = 0; col < 8; col++) {
                Piece piece = squares[row * 8 + col];
                System.out.print((piece != null ? piece.getSymbol() : '.') + " ");
            }
            System.out.println("|" + (row + 1));
        }
        System.out.println("  ----------------");
        System.out.println("  a b c d e f g h");
    }
}
