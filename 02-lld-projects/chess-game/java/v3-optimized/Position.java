/**
 * Chess Game - V3 Optimized.
 * Position value object plus the shared enums (same semantics as v1).
 */
public final class Position {
    private final int row;  // 0-7 (rank 1-8)
    private final int col;  // 0-7 (file a-h)

    public Position(int row, int col) {
        this.row = row;
        this.col = col;
    }

    public int getRow() { return row; }
    public int getCol() { return col; }

    public boolean isValid() { return row >= 0 && row < 8 && col >= 0 && col < 8; }

    public String toAlgebraic() {
        return "" + (char) ('a' + col) + (row + 1);
    }

    public static Position fromAlgebraic(String notation) {
        if (notation == null || notation.length() != 2) {
            throw new IllegalArgumentException("Invalid notation: " + notation);
        }
        int col = notation.charAt(0) - 'a';
        int row = notation.charAt(1) - '1';
        Position pos = new Position(row, col);
        if (!pos.isValid()) {
            throw new IllegalArgumentException("Invalid position: " + notation);
        }
        return pos;
    }

    /** Flat 0-63 board index (row-major, a1 == 0). */
    public int toIndex() { return row * 8 + col; }

    /** Inverse of toIndex. */
    public static Position fromIndex(int index) { return new Position(index / 8, index % 8); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Position)) return false;
        Position other = (Position) o;
        return row == other.row && col == other.col;
    }

    @Override
    public int hashCode() { return 31 * row + col; }

    @Override
    public String toString() { return toAlgebraic(); }
}

enum Color {
    WHITE, BLACK;

    public Color opposite() { return this == WHITE ? BLACK : WHITE; }
}

enum GameState {
    ACTIVE, CHECK, CHECKMATE, STALEMATE, RESIGNED
}
