import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;

// Tests for the deck-of-cards v2-extended track (round state machine, betting, settlement).
public class BlackjackV2Test {

    private static Card c(Rank r) {
        return new Card(Suit.SPADES, r);
    }

    private static void setHand(BlackjackHand h, Rank... ranks) {
        h.clear();
        for (Rank r : ranks) {
            h.addCard(c(r));
        }
    }

    // Starts a round with one player, then replaces the random deal with known hands.
    private static BlackjackGame round(Player p, Rank[] player, Rank[] dealer) {
        BlackjackGame g = new BlackjackGame();
        g.addPlayer(p);
        p.placeBet(10);
        g.startRound();
        setHand(p.getHand(), player);
        setHand(g.getDealerHand(), dealer);
        return g;
    }

    private static void finish(BlackjackGame g) {
        g.advanceToDealer();
        g.playDealerTurn();
        g.settleBets();
    }

    @Test
    public void testStartRoundDealsTwoCardsToEachSide() {
        BlackjackGame g = new BlackjackGame();
        Player p = new Player("A", 100);
        g.addPlayer(p);
        g.startRound();
        assertEquals(2, p.getHand().getCards().size());
        assertEquals(2, g.getDealerHand().getCards().size());
    }

    @Test
    public void testStartRoundTwiceWithoutSettlingFails() {
        BlackjackGame g = new BlackjackGame();
        g.addPlayer(new Player("A", 100));
        g.startRound();
        assertThrows(IllegalStateException.class, g::startRound);
    }

    @Test
    public void testHitBeforeRoundStartsFails() {
        BlackjackGame g = new BlackjackGame();
        Player p = new Player("A", 100);
        g.addPlayer(p);
        assertThrows(IllegalStateException.class, () -> g.hit(p));
        assertThrows(IllegalStateException.class, () -> g.stand(p));
        assertThrows(IllegalStateException.class, () -> g.doubleDown(p));
    }

    @Test
    public void testHitAddsOneCardAndBustedPlayerCannotHit() {
        Player p = new Player("A", 100);
        BlackjackGame g = round(p, new Rank[]{Rank.TEN, Rank.NINE}, new Rank[]{Rank.TEN, Rank.SEVEN});
        g.hit(p);
        assertEquals(3, p.getHand().getCards().size());
        setHand(p.getHand(), Rank.TEN, Rank.NINE, Rank.FIVE);
        assertTrue(p.getHand().isBust());
        g.hit(p);
        assertEquals(3, p.getHand().getCards().size());
    }

    @Test
    public void testDoubleDownDoublesBetAndDealsOneCard() {
        Player p = new Player("A", 100);
        BlackjackGame g = round(p, new Rank[]{Rank.FIVE, Rank.SIX}, new Rank[]{Rank.TEN, Rank.SEVEN});
        assertEquals(90, p.getBalance());
        g.doubleDown(p);
        assertEquals(80, p.getBalance());
        assertEquals(3, p.getHand().getCards().size());
    }

    @Test
    public void testDoubleDownAfterAHitIsRejected() {
        Player p = new Player("A", 100);
        BlackjackGame g = round(p, new Rank[]{Rank.TWO, Rank.THREE}, new Rank[]{Rank.TEN, Rank.SEVEN});
        g.hit(p);
        assertThrows(IllegalStateException.class, () -> g.doubleDown(p));
        assertEquals(90, p.getBalance());
    }

    @Test
    public void testDoubleDownWithoutEnoughBalanceFails() {
        Player p = new Player("A", 15);
        BlackjackGame g = round(p, new Rank[]{Rank.FIVE, Rank.SIX}, new Rank[]{Rank.TEN, Rank.SEVEN});
        assertEquals(5, p.getBalance());
        assertThrows(IllegalArgumentException.class, () -> g.doubleDown(p));
    }

    @Test
    public void testBetLargerThanBalanceIsRejected() {
        Player p = new Player("A", 10);
        assertThrows(IllegalArgumentException.class, () -> p.placeBet(11));
        assertEquals(10, p.getBalance());
        p.placeBet(10);
        assertEquals(0, p.getBalance());
    }

    @Test
    public void testPlayerBlackjackPaysThreeToTwo() {
        Player p = new Player("A", 100);
        BlackjackGame g = round(p, new Rank[]{Rank.ACE, Rank.KING}, new Rank[]{Rank.TEN, Rank.SEVEN});
        finish(g);
        assertEquals(115, p.getBalance());
    }

    @Test
    public void testBlackjackPayoutTruncatesOddBets() {
        // Pinned as current behavior: (int) (5 * 2.5) = 12, so the half unit is dropped.
        Player p = new Player("A", 100);
        BlackjackGame g = new BlackjackGame();
        g.addPlayer(p);
        p.placeBet(5);
        g.startRound();
        setHand(p.getHand(), Rank.ACE, Rank.KING);
        setHand(g.getDealerHand(), Rank.TEN, Rank.SEVEN);
        finish(g);
        assertEquals(107, p.getBalance());
    }

    @Test
    public void testBothBlackjackIsAPush() {
        Player p = new Player("A", 100);
        BlackjackGame g = round(p, new Rank[]{Rank.ACE, Rank.KING}, new Rank[]{Rank.ACE, Rank.QUEEN});
        finish(g);
        assertEquals(100, p.getBalance());
    }

    @Test
    public void testDealerBlackjackBeatsPlayerThreeCard21() {
        Player p = new Player("A", 100);
        BlackjackGame g = round(p, new Rank[]{Rank.SEVEN, Rank.SEVEN, Rank.SEVEN}, new Rank[]{Rank.ACE, Rank.KING});
        finish(g);
        assertEquals(90, p.getBalance());
    }

    @Test
    public void testPlayerBustLosesEvenWhenDealerBusts() {
        Player p = new Player("A", 100);
        BlackjackGame g = round(p, new Rank[]{Rank.TEN, Rank.NINE, Rank.FIVE}, new Rank[]{Rank.TEN, Rank.SIX});
        g.advanceToDealer();
        setHand(g.getDealerHand(), Rank.TEN, Rank.SIX, Rank.NINE);
        assertTrue(g.getDealerHand().isBust());
        g.settleBets();
        assertEquals(90, p.getBalance());
    }

    @Test
    public void testDealerBustPaysEvenMoney() {
        Player p = new Player("A", 100);
        BlackjackGame g = round(p, new Rank[]{Rank.TEN, Rank.TWO}, new Rank[]{Rank.TEN, Rank.SIX, Rank.NINE});
        g.settleBets();
        assertEquals(110, p.getBalance());
    }

    @Test
    public void testHigherScoreWinsLowerLosesEqualPushes() {
        Player win = new Player("W", 100);
        finish(round(win, new Rank[]{Rank.TEN, Rank.NINE}, new Rank[]{Rank.TEN, Rank.EIGHT}));
        assertEquals(110, win.getBalance());
        Player lose = new Player("L", 100);
        finish(round(lose, new Rank[]{Rank.TEN, Rank.SEVEN}, new Rank[]{Rank.TEN, Rank.EIGHT}));
        assertEquals(90, lose.getBalance());
        Player push = new Player("P", 100);
        finish(round(push, new Rank[]{Rank.TEN, Rank.EIGHT}, new Rank[]{Rank.TEN, Rank.EIGHT}));
        assertEquals(100, push.getBalance());
    }

    @Test
    public void testDealerHitsSoft17AndStopsOnHard17() {
        Player p = new Player("A", 100);
        BlackjackGame g = round(p, new Rank[]{Rank.TEN, Rank.NINE}, new Rank[]{Rank.TEN, Rank.SEVEN});
        g.advanceToDealer();
        g.playDealerTurn();
        assertEquals(2, g.getDealerHand().getCards().size());
        Player q = new Player("B", 100);
        BlackjackGame g2 = round(q, new Rank[]{Rank.TEN, Rank.NINE}, new Rank[]{Rank.ACE, Rank.SIX});
        g2.advanceToDealer();
        g2.playDealerTurn();
        assertTrue(g2.getDealerHand().getCards().size() > 2);
        assertTrue(g2.getDealerHand().getScore() >= 17);
    }

    @Test
    public void testSettlementResetsStateSoAnotherRoundCanStart() {
        Player p = new Player("A", 100);
        BlackjackGame g = round(p, new Rank[]{Rank.TEN, Rank.NINE}, new Rank[]{Rank.TEN, Rank.EIGHT});
        finish(g);
        g.startRound();
        assertEquals(2, p.getHand().getCards().size());
    }

    @Test
    public void testDeckHas52UniqueCardsAndRunsOut() {
        Deck d = new Deck();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 52; i++) {
            seen.add(d.dealCard().toString());
        }
        assertEquals(52, seen.size());
        assertEquals(0, d.remainingCards());
        assertThrows(IllegalStateException.class, d::dealCard);
    }

    @Test
    public void testShuffleResetsTheDealPosition() {
        Deck d = new Deck();
        d.dealCard();
        d.dealCard();
        d.shuffle();
        assertEquals(52, d.remainingCards());
    }

    @Test
    public void testAceCountsAsElevenUntilItWouldBust() {
        BlackjackHand h = new BlackjackHand();
        setHand(h, Rank.ACE, Rank.SIX);
        assertEquals(17, h.getScore());
        assertTrue(h.isSoft());
        setHand(h, Rank.ACE, Rank.SIX, Rank.KING);
        assertEquals(17, h.getScore());
        assertFalse(h.isSoft());
        setHand(h, Rank.ACE, Rank.ACE, Rank.NINE);
        assertEquals(21, h.getScore());
    }

    @Test
    public void testBlackjackNeedsExactlyTwoCards() {
        BlackjackHand h = new BlackjackHand();
        setHand(h, Rank.ACE, Rank.KING);
        assertTrue(h.isBlackjack());
        setHand(h, Rank.SEVEN, Rank.SEVEN, Rank.SEVEN);
        assertEquals(21, h.getScore());
        assertFalse(h.isBlackjack());
    }
}
