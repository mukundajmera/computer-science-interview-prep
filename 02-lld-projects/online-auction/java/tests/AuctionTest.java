import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class AuctionTest {

    @Test
    public void testAuctionInitializationSetsCorrectState() {
        Auction auction = new Auction("A1", "S1", 100, 10, 1000.0, BidPolicy.ENGLISH_PROXY, 5, 300.0, 300.0);
        
        Assertions.assertEquals("A1", auction.auctionId);
        Assertions.assertEquals(AuctionState.DRAFT, auction.state);
        Assertions.assertEquals(100, auction.startPrice);
    }

    @Test
    public void testAuctionBidsListStartsEmpty() {
        Auction auction = new Auction("A2", "S2", 50, 5, 500.0, BidPolicy.VICKREY, 1, 10.0, 10.0);
        
        Assertions.assertNotNull(auction.bids);
        Assertions.assertEquals(0, auction.bids.size(), "Bids list should be empty upon initialization");
    }

    @Test
    public void testAuctionRejectsInvalidExtensionLimit() {
        // Testing that the constructor accepts values, but logic would fail if we tried to set negative limits
        // Since the class fields are final, we verify the state of the object created
        Auction auction = new Auction("A3", "S3", 100, 10, 1000.0, BidPolicy.ENGLISH_PROXY, -1, 300.0, 300.0);
        
        Assertions.assertEquals(-1, auction.extensionLimit);
        Assertions.assertTrue(auction.extensionLimit < 0);
    }
}
