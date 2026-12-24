import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.Optional;

public class InMemoryAuctionPlatformServiceTest {

    @Test
    public void testCreateAndGetAuctionSuccess() {
        InMemoryAuctionPlatformService service = new InMemoryAuctionPlatformService(() -> 1000L);
        String auctionId = service.create("seller1", "Vintage Watch");
        
        Optional<Auction> auction = service.getAuction(auctionId);
        
        Assertions.assertTrue(auction.isPresent());
        Assertions.assertEquals("Vintage Watch", auction.get().title);
        Assertions.assertEquals("seller1", auction.get().sellerId);
    }

    @Test
    public void testPlaceBidBelowMinimumThrowsException() {
        InMemoryAuctionPlatformService service = new InMemoryAuctionPlatformService(() -> 1000L);
        String auctionId = service.createAuction("seller1", "Item", 500, 1000, 100, 3600000, 0).auctionId;
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            service.placeBid(auctionId, "bidder1", 400, "key1");
        });
    }

    @Test
    public void testCreateAuctionWithInvalidTermsThrowsException() {
        InMemoryAuctionPlatformService service = new InMemoryAuctionPlatformService(() -> 1000L);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            // minIncrementCents must be > 0
            service.createAuction("seller1", "Bad Item", 100, 200, 0, 1000, 0);
        });
    }
}
