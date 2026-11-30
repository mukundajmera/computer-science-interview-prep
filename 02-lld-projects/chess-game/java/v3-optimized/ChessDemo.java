/**
 * Chess Game - V3 Optimized demo.
 * Shows legal move generation (with castling, en passant, promotion),
 * checkmate detection, and perft node counts for the start position.
 */
public final class ChessDemo {
    public static void main(String[] args) {
        Game game = new Game();
        game.displayBoard();
        for (int depth = 1; depth <= 3; depth++) {
            System.out.println("perft(" + depth + ") = " + game.perft(depth));
        }

        // Fool's mate: 1. f3 e5 2. g4 Qh4#
        Game mate = new Game();
        String[] moves = {"f2f3", "e7e5", "g2g4", "d8h4"};
        for (String m : moves) {
            boolean ok = mate.makeMove(
                    Position.fromAlgebraic(m.substring(0, 2)),
                    Position.fromAlgebraic(m.substring(2, 4)));
            if (!ok) throw new IllegalStateException("Move rejected: " + m);
        }
        System.out.println("After 1.f3 e5 2.g4 Qh4: state=" + mate.getGameState());
    }
}
