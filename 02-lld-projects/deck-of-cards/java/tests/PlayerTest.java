import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PlayerTest {

    @Test
    public void testPlayerInitialization() {
        Player player = new Player("TestPlayer", 500.0);
        Assertions.assertEquals("TestPlayer", player.getName());
        Assertions.assertEquals(500.0, player.getBalance());
        Assertions.assertEquals(1, player.getHands().size());
    }

    @Test
    public void testPlaceBetReducesBalance() {
        Player player = new Player("TestPlayer", 100.0);
        player.placeBet(40.0, 0);
        Assertions.assertEquals(60.0, player.getBalance());
        Assertions.assertEquals(40.0, player.getHands().get(0).getBet());
    }

    @Test
    public void testPlaceBetThrowsExceptionOnInsufficientFunds() {
        Player player = new Player("TestPlayer", 50.0);
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            player.placeBet(100.0, 0);
        });
    }
}
