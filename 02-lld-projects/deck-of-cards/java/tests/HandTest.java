import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class HandTest {

    @Test
    public void testAddAndGetCards() {
        Hand hand = new Hand();
        Card card = new Card(Suit.HEARTS, Rank.ACE);
        hand.addCard(card);
        
        List<Card> cards = hand.getCards();
        Assertions.assertEquals(1, cards.size());
        Assertions.assertEquals(Rank.ACE, cards.get(0).getRank());
        Assertions.assertEquals(Suit.HEARTS, cards.get(0).getSuit());
    }

    @Test
    public void testEmptyHand() {
        Hand hand = new Hand();
        Assertions.assertEquals(0, hand.getCards().size());
        
        hand.clear();
        Assertions.assertEquals(0, hand.getCards().size());
    }

    @Test
    public void testReadOnlyListThrowsException() {
        Hand hand = new Hand();
        hand.addCard(new Card(Suit.SPADES, Rank.KING));
        
        List<Card> readOnly = hand.getCardsReadOnly();
        Assertions.assertThrows(UnsupportedOperationException.class, () -> {
            readOnly.add(new Card(Suit.CLUBS, Rank.TWO));
        });
    }
}
