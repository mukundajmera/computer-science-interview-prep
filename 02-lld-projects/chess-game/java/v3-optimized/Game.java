import java.util.ArrayList;
import java.util.List;

/**
 * Chess Game - V3 Optimized.
 * Game controller with full legal move generation (castling, en passant,
 * promotion, check evasion) on the table-driven board. Legality is tested
 * by make/undo against the precomputed attack tables, so no board copies
 * are ever made. {@link #perft(int)} validates move generation against
 * known node counts.
 */
public final class Game {
    /** Castling rights bitmask: K=1, Q=2, k=4, q=8. */
    private static final int K_SIDE_W = 1, Q_SIDE_W = 2, K_SIDE_B = 4, Q_SIDE_B = 8;
    private static final PieceType[] PROMOTION_TYPES = {
        PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT};

    private Board board;
    private final Player whitePlayer;
    private final Player blackPlayer;
    private Color currentTurn;
    private GameState gameState;
    private int castlingMask;
    private int epSquare;      // -1 when none
    private int halfmoveClock;
    private int fullmoveNumber;
    private final List<Move> moveHistory = new ArrayList<>();
    private final List<UndoInfo> undoHistory = new ArrayList<>();

    public static final class Player {
        private final String name;
        private final Color color;

        public Player(String name, Color color) {
            this.name = name;
            this.color = color;
        }

        public String getName() { return name; }
        public Color getColor() { return color; }

        @Override
        public String toString() { return name + " (" + color + ")"; }
    }

    public Game() { this("White", "Black"); }

    public Game(String whiteName, String blackName) {
        this.whitePlayer = new Player(whiteName, Color.WHITE);
        this.blackPlayer = new Player(blackName, Color.BLACK);
        this.currentTurn = Color.WHITE;
        this.gameState = GameState.ACTIVE;
        this.castlingMask = K_SIDE_W | Q_SIDE_W | K_SIDE_B | Q_SIDE_B;
        this.epSquare = -1;
        this.halfmoveClock = 0;
        this.fullmoveNumber = 1;
        this.board = new Board();
        this.board.setupInitialPosition();
    }

    /** Load a position from a FEN string (standard 6-field form). */
    public void setupFen(String fen) {
        String[] fields = fen.split(" ");
        this.board = new Board();
        String[] ranks = fields[0].split("/");
        for (int i = 0; i < 8; i++) {
            int row = 7 - i, col = 0;
            for (char ch : ranks[i].toCharArray()) {
                if (Character.isDigit(ch)) {
                    col += ch - '0';
                } else {
                    board.placePiece(row * 8 + col, Piece.fromFenLetter(ch));
                    col++;
                }
            }
        }
        this.currentTurn = fields[1].equals("w") ? Color.WHITE : Color.BLACK;
        this.castlingMask = 0;
        if (!fields[2].equals("-")) {
            for (char ch : fields[2].toCharArray()) {
                switch (ch) {
                    case 'K': castlingMask |= K_SIDE_W; break;
                    case 'Q': castlingMask |= Q_SIDE_W; break;
                    case 'k': castlingMask |= K_SIDE_B; break;
                    case 'q': castlingMask |= Q_SIDE_B; break;
                    default: break;
                }
            }
        }
        this.epSquare = fields[3].equals("-") ? -1 : Position.fromAlgebraic(fields[3]).toIndex();
        this.halfmoveClock = fields.length > 4 ? Integer.parseInt(fields[4]) : 0;
        this.fullmoveNumber = fields.length > 5 ? Integer.parseInt(fields[5]) : 1;
        this.moveHistory.clear();
        this.undoHistory.clear();
        this.gameState = GameState.ACTIVE;
        refreshState();
    }

    /** Serialize the position back to FEN (used by undo/restore tests). */
    public String toFen() {
        StringBuilder sb = new StringBuilder();
        for (int row = 7; row >= 0; row--) {
            int empty = 0;
            for (int col = 0; col < 8; col++) {
                Piece piece = board.squares[row * 8 + col];
                if (piece == null) {
                    empty++;
                } else {
                    if (empty > 0) { sb.append(empty); empty = 0; }
                    sb.append(piece.toFenLetter());
                }
            }
            if (empty > 0) sb.append(empty);
            if (row > 0) sb.append('/');
        }
        sb.append(currentTurn == Color.WHITE ? " w " : " b ");
        String rights = ""
                + ((castlingMask & K_SIDE_W) != 0 ? "K" : "")
                + ((castlingMask & Q_SIDE_W) != 0 ? "Q" : "")
                + ((castlingMask & K_SIDE_B) != 0 ? "k" : "")
                + ((castlingMask & Q_SIDE_B) != 0 ? "q" : "");
        sb.append(rights.isEmpty() ? "-" : rights).append(' ');
        sb.append(epSquare < 0 ? "-" : Position.fromIndex(epSquare).toAlgebraic());
        sb.append(' ').append(halfmoveClock).append(' ').append(fullmoveNumber);
        return sb.toString();
    }

    // --- move generation --------------------------------------------------
    private List<Move> pseudoMoves(Color color) {
        List<Move> moves = new ArrayList<>();
        for (int sq = 0; sq < 64; sq++) {
            Piece piece = board.squares[sq];
            if (piece == null || piece.getColor() != color) continue;
            int row = sq / 8, col = sq % 8;
            switch (piece.getPieceType()) {
                case KNIGHT:
                    addSteps(moves, sq, Board.KNIGHT_ATTACKS[sq], color);
                    break;
                case KING:
                    addSteps(moves, sq, Board.KING_ATTACKS[sq], color);
                    moves.addAll(castleMoves(color));
                    break;
                case PAWN:
                    pawnMoves(moves, sq, piece);
                    break;
                case BISHOP:
                    addRays(moves, row, col, Board.BISHOP_DIRS, color);
                    break;
                case ROOK:
                    addRays(moves, row, col, Board.ROOK_DIRS, color);
                    break;
                default:  // QUEEN
                    addRays(moves, row, col, Board.BISHOP_DIRS, color);
                    addRays(moves, row, col, Board.ROOK_DIRS, color);
                    break;
            }
        }
        return moves;
    }

    private void addSteps(List<Move> moves, int sq, int[] targets, Color color) {
        for (int t : targets) {
            Piece target = board.squares[t];
            if (target == null || target.getColor() != color) moves.add(new Move(sq, t));
        }
    }

    private void addRays(List<Move> moves, int row, int col, int[][] dirs, Color color) {
        for (int[] d : dirs) {
            int r = row + d[0], c = col + d[1];
            while (r >= 0 && r < 8 && c >= 0 && c < 8) {
                int t = r * 8 + c;
                Piece target = board.squares[t];
                if (target == null) {
                    moves.add(new Move(row * 8 + col, t));
                } else {
                    if (target.getColor() != color) moves.add(new Move(row * 8 + col, t));
                    break;
                }
                r += d[0];
                c += d[1];
            }
        }
    }

    private void pawnMoves(List<Move> moves, int sq, Piece pawn) {
        int row = sq / 8, col = sq % 8;
        int step = pawn.getColor() == Color.WHITE ? 1 : -1;
        int startRow = pawn.getColor() == Color.WHITE ? 1 : 6;
        int lastRow = pawn.getColor() == Color.WHITE ? 7 : 0;

        int one = (row + step) * 8 + col;
        if (board.squares[one] == null) {
            if (row + step == lastRow) {
                for (PieceType promo : PROMOTION_TYPES) moves.add(new Move(sq, one, promo, false, false));
            } else {
                moves.add(new Move(sq, one));
                int two = (row + 2 * step) * 8 + col;
                if (row == startRow && board.squares[two] == null) moves.add(new Move(sq, two));
            }
        }
        for (int dc : new int[] {-1, 1}) {
            if (col + dc < 0 || col + dc >= 8) continue;
            int t = (row + step) * 8 + (col + dc);
            Piece target = board.squares[t];
            if (target != null && target.getColor() != pawn.getColor()) {
                if (row + step == lastRow) {
                    for (PieceType promo : PROMOTION_TYPES) moves.add(new Move(sq, t, promo, false, false));
                } else {
                    moves.add(new Move(sq, t));
                }
            } else if (t == epSquare) {
                moves.add(new Move(sq, t, null, false, true));
            }
        }
    }

    private List<Move> castleMoves(Color color) {
        List<Move> moves = new ArrayList<>();
        int row = color == Color.WHITE ? 0 : 7;
        int kingFrom = row * 8 + 4;
        Color enemy = color.opposite();
        int kingside = color == Color.WHITE ? K_SIDE_W : K_SIDE_B;
        int queenside = color == Color.WHITE ? Q_SIDE_W : Q_SIDE_B;

        if ((castlingMask & kingside) != 0 && rookAt(row * 8 + 7, color)
                && board.squares[row * 8 + 5] == null && board.squares[row * 8 + 6] == null
                && !board.isSquareAttacked(kingFrom, enemy)
                && !board.isSquareAttacked(row * 8 + 5, enemy)
                && !board.isSquareAttacked(row * 8 + 6, enemy)) {
            moves.add(new Move(kingFrom, row * 8 + 6, null, true, false));
        }
        if ((castlingMask & queenside) != 0 && rookAt(row * 8, color)
                && board.squares[row * 8 + 1] == null && board.squares[row * 8 + 2] == null
                && board.squares[row * 8 + 3] == null
                && !board.isSquareAttacked(kingFrom, enemy)
                && !board.isSquareAttacked(row * 8 + 3, enemy)
                && !board.isSquareAttacked(row * 8 + 2, enemy)) {
            moves.add(new Move(kingFrom, row * 8 + 2, null, true, false));
        }
        return moves;
    }

    private boolean rookAt(int sq, Color color) {
        Piece p = board.squares[sq];
        return p != null && p.getColor() == color && p.getPieceType() == PieceType.ROOK;
    }

    private List<Move> legalMoves(Color color) {
        List<Move> legal = new ArrayList<>();
        for (Move move : pseudoMoves(color)) {
            UndoInfo undo = board.push(move, castlingMask, epSquare, halfmoveClock);
            if (!board.isSquareAttacked(board.kingSquare(color), color.opposite())) legal.add(move);
            board.pop(move, undo);
        }
        return legal;
    }

    // --- state updates -----------------------------------------------------
    private void updateRightsAndClocks(Move move, UndoInfo undo) {
        Piece piece = undo.movedPiece;
        if (piece.getPieceType() == PieceType.KING) {
            castlingMask &= piece.getColor() == Color.WHITE ? ~(K_SIDE_W | Q_SIDE_W) : ~(K_SIDE_B | Q_SIDE_B);
        }
        // A rook leaving or being captured on its home square drops that right.
        if (move.getFromSq() == 0) castlingMask &= ~Q_SIDE_W;
        if (move.getFromSq() == 7) castlingMask &= ~K_SIDE_W;
        if (move.getFromSq() == 56) castlingMask &= ~Q_SIDE_B;
        if (move.getFromSq() == 63) castlingMask &= ~K_SIDE_B;
        if (undo.captured != null) {
            if (undo.capturedSq == 0) castlingMask &= ~Q_SIDE_W;
            if (undo.capturedSq == 7) castlingMask &= ~K_SIDE_W;
            if (undo.capturedSq == 56) castlingMask &= ~Q_SIDE_B;
            if (undo.capturedSq == 63) castlingMask &= ~K_SIDE_B;
        }
        epSquare = -1;
        if (piece.getPieceType() == PieceType.PAWN && Math.abs(move.getToSq() - move.getFromSq()) == 16) {
            epSquare = (move.getToSq() + move.getFromSq()) / 2;
        }
        halfmoveClock = (piece.getPieceType() == PieceType.PAWN || undo.captured != null)
                ? 0 : halfmoveClock + 1;
    }

    private void pushMove(Move move) {
        UndoInfo undo = board.push(move, castlingMask, epSquare, halfmoveClock);
        updateRightsAndClocks(move, undo);
        if (currentTurn == Color.BLACK) fullmoveNumber++;
        currentTurn = currentTurn.opposite();
        moveHistory.add(move);
        undoHistory.add(undo);
        refreshState();
    }

    private void popMove() {
        Move move = moveHistory.remove(moveHistory.size() - 1);
        UndoInfo undo = undoHistory.remove(undoHistory.size() - 1);
        currentTurn = currentTurn.opposite();
        if (currentTurn == Color.BLACK) fullmoveNumber--;
        castlingMask = undo.castlingMask;
        epSquare = undo.epSquare;
        halfmoveClock = undo.halfmoveClock;
        board.pop(move, undo);
        refreshState();
    }

    private void refreshState() {
        if (gameState == GameState.RESIGNED) return;
        if (board.kingSquare(Color.WHITE) < 0 || board.kingSquare(Color.BLACK) < 0) {
            gameState = GameState.ACTIVE;
            return;
        }
        boolean inCheck = isCheck(currentTurn);
        boolean hasMoves = !legalMoves(currentTurn).isEmpty();
        if (inCheck && !hasMoves) gameState = GameState.CHECKMATE;
        else if (!inCheck && !hasMoves) gameState = GameState.STALEMATE;
        else if (inCheck) gameState = GameState.CHECK;
        else gameState = GameState.ACTIVE;
    }

    // --- public API (mirrors v1 shape) --------------------------------------
    public boolean makeMove(Position fromPos, Position toPos) {
        return makeMove(fromPos, toPos, null);
    }

    public boolean makeMove(Position fromPos, Position toPos, PieceType promotion) {
        if (gameState == GameState.CHECKMATE || gameState == GameState.STALEMATE || gameState == GameState.RESIGNED) {
            System.out.println("Game is over!");
            return false;
        }
        Piece piece = board.getPiece(fromPos);
        if (piece == null) {
            System.out.println("No piece at " + fromPos);
            return false;
        }
        if (piece.getColor() != currentTurn) {
            System.out.println("It's " + currentTurn + "'s turn!");
            return false;
        }
        Move chosen = null;
        for (Move move : legalMoves(currentTurn)) {
            if (move.getFromSq() == fromPos.toIndex() && move.getToSq() == toPos.toIndex()) {
                if (move.getPromotion() == null && promotion == null) { chosen = move; break; }
                if (move.getPromotion() != null
                        && move.getPromotion() == (promotion != null ? promotion : PieceType.QUEEN)) {
                    chosen = move;
                    break;
                }
            }
        }
        if (chosen == null) {
            System.out.println("Invalid move for " + piece.getPieceType());
            return false;
        }
        Piece captured = board.squares[chosen.getToSq()];
        if (captured != null || chosen.isEnPassant()) {
            System.out.println("Captured " + (captured != null ? captured : "pawn (en passant)"));
        }
        pushMove(chosen);
        return true;
    }

    /** Legal destinations for the piece at {@code pos} (empty list if none). */
    public List<Position> getValidMoves(Position pos) {
        List<Position> out = new ArrayList<>();
        Piece piece = board.getPiece(pos);
        if (piece == null) return out;
        for (Move move : legalMoves(piece.getColor())) {
            if (move.getFromSq() == pos.toIndex()) out.add(move.toPosition());
        }
        return out;
    }

    /** Revert the last move, restoring castling rights and clocks. */
    public boolean undoMove() {
        if (moveHistory.isEmpty()) return false;
        popMove();
        return true;
    }

    public boolean isCheck(Color color) {
        return board.isSquareAttacked(board.kingSquare(color), color.opposite());
    }

    public boolean isCheckmate(Color color) {
        return isCheck(color) && legalMoves(color).isEmpty();
    }

    public boolean isStalemate(Color color) {
        return !isCheck(color) && legalMoves(color).isEmpty();
    }

    /** Count leaf nodes of the legal move tree at {@code depth} (validates movegen). */
    public long perft(int depth) {
        if (depth == 0) return 1;
        long total = 0;
        for (Move move : legalMoves(currentTurn)) {
            pushMove(move);
            GameState saved = gameState;
            gameState = GameState.ACTIVE;
            total += perft(depth - 1);
            gameState = saved;
            popMove();
        }
        return total;
    }

    public Player getCurrentPlayer() {
        return currentTurn == Color.WHITE ? whitePlayer : blackPlayer;
    }

    public GameState getGameState() { return gameState; }

    public Board getBoard() { return board; }

    public void displayBoard() { board.display(); }

    public void resign() {
        gameState = GameState.RESIGNED;
        System.out.println(getCurrentPlayer().getName() + " resigned!");
        System.out.println(currentTurn.opposite() + " wins!");
    }
}
