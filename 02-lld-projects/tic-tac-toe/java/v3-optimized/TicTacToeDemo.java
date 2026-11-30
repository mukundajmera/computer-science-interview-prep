/**
 * Demo for Tic-Tac-Toe v3 Optimized (AIPlayer with Alpha-Beta Pruning & GameSession).
 */
public class TicTacToeDemo {

    public static void main(String[] args) {
        System.out.println("============================================");
        System.out.println("       TIC-TAC-TOE - v3 Optimized");
        System.out.println("============================================");

        // Create AI players to demonstrate non-interactive Alpha-Beta Pruning gameplay
        Player player1 = new AIPlayer("AI Player 1", Mark.X);
        Player player2 = new AIPlayer("AI Player 2", Mark.O);

        // Create and play game via GameSession
        GameSession session = GameSession.getInstance();
        Game game = session.createGame(player1, player2, Board.DEFAULT_SIZE);
        game.play();
        session.removeGame(game.getGameId());

        System.out.println("\nThanks for playing!");
    }
}
