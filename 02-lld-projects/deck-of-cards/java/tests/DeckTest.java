import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class DeckTest {

    @Test
    public void testDeckInitializesWithFiftyTwoCards() {
        Deck deck = new Deck();
        Assertions.assertEquals(52, deck.remainingCards(), "A new deck should have 52 cards.");
    }

    @Test
    public void testDealCardReducesRemainingCount() {
        Deck deck = new Deck();
        deck.dealCard();
        Assertions.assertEquals(51, deck.remainingCards(), "Remaining cards should be 51 after dealing one card.");
    }

    @Test
    public void testDealCardThrowsExceptionWhenEmpty() {
        Deck deck = new Deck();
        // Exhaust the deck
        for (int i = 0; i < 52; i++) {
            deck.dealCard();
        }
        Assertions.assertEquals(0, deck.remainingCards());
        Assertions.assertThrows(IllegalStateException.class, () -> {
            deck.dealCard();
        }, "Dealing from an empty deck should throw IllegalStateException.");
    }
}
