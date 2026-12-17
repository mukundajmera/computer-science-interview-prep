import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class BlackjackHandTest {

    @Test
    public void testCalculateScoreWithAceAsElevenAndOne() {
        BlackjackHand hand = new BlackjackHand();
        hand.addCard(new Card(Suit.HEARTS, Rank.ACE));
        hand.addCard(new Card(Suit.SPADES, Rank.NINE));
        // 11 + 9 = 20
        Assertions.assertEquals(20, hand.getScore(), "Score should be 20 with Ace as 11");

        hand.addCard(new Card(Suit.CLUBS, Rank.FIVE));
        // 11 + 9 + 5 = 25 -> Ace becomes 1 -> 1 + 9 + 5 = 15
        Assertions.assertEquals(15, hand.getScore(), "Score should adjust Ace to 1 when busting");
    }

    @Test
    public void testEmptyHandScoreIsZero() {
        BlackjackHand hand = new BlackjackHand();
        Assertions.assertEquals(0, hand.getScore(), "Empty hand should have a score of 0");
        Assertions.assertFalse(hand.isBust(), "Empty hand should not be bust");
        Assertions.assertFalse(hand.isBlackjack(), "Empty hand should not be blackjack");
    }

    @Test
    public void testCompareToLogic() {
        BlackjackHand hand1 = new BlackjackHand();
        hand1.addCard(new Card(Suit.HEARTS, Rank.TEN));
        hand1.addCard(new Card(Suit.HEARTS, Rank.TWO)); // 12

        BlackjackHand hand2 = new BlackjackHand();
        hand2.addCard(new Card(Suit.SPADES, Rank.TEN));
        hand2.addCard(new Card(Suit.SPADES, Rank.FIVE)); // 15

        Assertions.assertTrue(hand1.compareTo(hand2) < 0, "Hand with 12 should be less than hand with 15");
        
        BlackjackHand blackjack = new BlackjackHand();
        blackjack.addCard(new Card(Suit.DIAMONDS, Rank.ACE));
        blackjack.addCard(new Card(Suit.DIAMONDS, Rank.KING));
        
        Assertions.assertTrue(blackjack.compareTo(hand2) > 0, "Blackjack should be greater than 15");
    }
}
