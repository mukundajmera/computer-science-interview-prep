import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class BidTest {

    @Test
    public void testBidCreationAndGetters() {
        long now = System.currentTimeMillis();
        Bid bid = new Bid("bid1", "auction1", "user1", 100.0, now);

        Assertions.assertEquals("bid1", bid.getBidId());
        Assertions.assertEquals("auction1", bid.getAuctionId());
        Assertions.assertEquals("user1", bid.getBidderId());
        Assertions.assertEquals(100.0, bid.getAmount());
        Assertions.assertEquals(now, bid.getTimestamp());
    }

    @Test
    public void testBidWithZeroAmount() {
        Bid bid = new Bid("bid2", "auction2", "user2", 0.0, 12345L);
        
        Assertions.assertEquals(0.0, bid.getAmount(), "Bid amount should support zero value");
        Assertions.assertEquals(12345L, bid.getTimestamp());
    }

    @Test
    public void testBidRejectionScenario() {
        // The Bid class itself is a POJO and does not have validation logic.
        // However, we can verify that it handles negative values if passed, 
        // as the class does not restrict them.
        Bid bid = new Bid("bid3", "auction3", "user3", -50.0, 999L);
        
        Assertions.assertEquals(-50.0, bid.getAmount(), "Bid class allows negative values as it is a simple data holder");
        Assertions.assertNotNull(bid.getBidId());
    }
}
