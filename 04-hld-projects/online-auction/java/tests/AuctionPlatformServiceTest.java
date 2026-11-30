import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Collections;

// Dummy implementation for v2
class InMemoryProjectionStore implements AuctionPlatformServiceProjectionStore {
    private final Map<String, String> projections = new HashMap<>();
    private final List<String> recentIds = new ArrayList<>();

    @Override
    public void upsertProjection(String id, String snapshot) {
        projections.put(id, snapshot);
        recentIds.remove(id);
        recentIds.add(id);
    }

    @Override
    public List<String> recent(int limit) {
        List<String> result = new ArrayList<>();
        int start = Math.max(0, recentIds.size() - limit);
        for (int i = recentIds.size() - 1; i >= start; i--) {
            result.add(projections.get(recentIds.get(i)));
        }
        return result;
    }
}

class InMemoryAuctionPlatformV2 implements AuctionPlatformServiceV2 {
    private final AuctionPlatformServiceProjectionStore projectionStore;
    private int nextId = 1;

    public InMemoryAuctionPlatformV2(AuctionPlatformServiceProjectionStore projectionStore) {
        this.projectionStore = projectionStore;
    }

    @Override
    public String create(String ownerId, String payload) {
        String id = String.valueOf(nextId++);
        projectionStore.upsertProjection(id, payload);
        return id;
    }

    @Override
    public void publishMutation(String id, String mutationPayload, String idempotencyKey) {
        projectionStore.upsertProjection(id, mutationPayload);
    }

    @Override
    public List<String> readRecent(int limit) {
        return projectionStore.recent(limit);
    }
}

// Dummy implementation for v3
class InMemoryDistributedIdempotencyStore implements DistributedIdempotencyStore {
    private final Map<String, Boolean> claimed = new HashMap<>();

    @Override
    public boolean claim(String key, long ttlMs) {
        if (claimed.containsKey(key)) {
            return false;
        }
        claimed.put(key, true);
        return true;
    }
}

class InMemoryDistributedAuctionPlatform implements DistributedAuctionPlatformService {
    private final DistributedIdempotencyStore idempotencyStore;
    private int nextId = 1;
    
    // id -> region
    private final Map<String, String> itemRegion = new HashMap<>();
    // region -> list of payloads
    private final Map<String, List<String>> regionData = new HashMap<>();

    public InMemoryDistributedAuctionPlatform(DistributedIdempotencyStore idempotencyStore) {
        this.idempotencyStore = idempotencyStore;
    }

    @Override
    public String create(String ownerId, String payload, String region) {
        String id = String.valueOf(nextId++);
        itemRegion.put(id, region);
        regionData.computeIfAbsent(region, k -> new ArrayList<>()).add(payload);
        return id;
    }

    @Override
    public void mutateWithReplayToken(String id, String mutationPayload, String idempotencyKey, String replayToken) {
        if (idempotencyStore.claim(idempotencyKey, 1000)) {
            String region = itemRegion.get(id);
            if (region != null) {
                regionData.get(region).add(mutationPayload);
            }
        }
    }

    @Override
    public List<String> readRegionView(String region, int limit) {
        List<String> list = regionData.getOrDefault(region, Collections.emptyList());
        List<String> result = new ArrayList<>();
        int start = Math.max(0, list.size() - limit);
        for (int i = list.size() - 1; i >= start; i--) {
            result.add(list.get(i));
        }
        return result;
    }
}

public class AuctionPlatformServiceTest {

    // v1-basic: real core (listings, min-increment bids, anti-sniping, settlement)
    static class FakeClock {
        long nowMs = 1_000_000L;
    }

    @Test
    public void testV1BoundaryCreateGetMutate() {
        InMemoryAuctionPlatformService service = new InMemoryAuctionPlatformService();
        String auctionId = service.create("seller-1", "Vintage watch");
        assertTrue(service.getById(auctionId).orElse("").contains("Vintage watch"));
        service.mutate(auctionId, "Rare vintage watch", "key-1");
        assertEquals("Rare vintage watch", service.getAuction(auctionId).get().title);
        service.mutate(auctionId, "hijacked", "key-1");  // replay: no-op
        assertEquals("Rare vintage watch", service.getAuction(auctionId).get().title);
        assertEquals(Optional.empty(), service.getById("no-such-id"));
    }

    @Test
    public void testV1FirstBidMustMeetStartPrice() {
        FakeClock clock = new FakeClock();
        InMemoryAuctionPlatformService service =
                new InMemoryAuctionPlatformService(() -> clock.nowMs);
        Auction auction = service.createAuction("seller-1", "t", 500, 0, 100, 3_600_000L, 0);
        assertThrows(IllegalStateException.class,
                () -> service.placeBid(auction.auctionId, "bob", 499, "k-low"));
        Bid bid = service.placeBid(auction.auctionId, "bob", 500, "k-ok");
        assertEquals(500, bid.amountCents);
        assertEquals(1, auction.bidHistory().size());
    }

    @Test
    public void testV1MinIncrementRule() {
        FakeClock clock = new FakeClock();
        InMemoryAuctionPlatformService service =
                new InMemoryAuctionPlatformService(() -> clock.nowMs);
        Auction auction = service.createAuction("seller-1", "t", 1000, 0, 100, 3_600_000L, 0);
        service.placeBid(auction.auctionId, "bob", 1000, "k-b1");
        assertThrows(IllegalStateException.class,
                () -> service.placeBid(auction.auctionId, "amy", 1050, "k-b2"));
        Bid bid = service.placeBid(auction.auctionId, "amy", 1100, "k-b2");
        assertEquals("amy", bid.bidderId);
        assertEquals(2, auction.bidHistory().size());
    }

    @Test
    public void testV1IdempotentBidReplayDoesNotDoubleAppend() {
        FakeClock clock = new FakeClock();
        InMemoryAuctionPlatformService service =
                new InMemoryAuctionPlatformService(() -> clock.nowMs);
        Auction auction = service.createAuction("seller-1", "t", 0, 0, 100, 3_600_000L, 0);
        Bid first = service.placeBid(auction.auctionId, "bob", 1000, "k-same");
        Bid replay = service.placeBid(auction.auctionId, "bob", 1000, "k-same");
        assertEquals(first.bidId, replay.bidId);
        assertEquals(1, auction.bidHistory().size());
    }

    @Test
    public void testV1BidAfterCloseRejected() {
        FakeClock clock = new FakeClock();
        InMemoryAuctionPlatformService service =
                new InMemoryAuctionPlatformService(() -> clock.nowMs);
        Auction auction = service.createAuction("seller-1", "t", 0, 0, 100, 60_000L, 0);
        clock.nowMs += 60_001L;
        assertThrows(IllegalStateException.class,
                () -> service.placeBid(auction.auctionId, "bob", 1000, "k-late"));
    }

    @Test
    public void testV1AntiSnipingExtendsClose() {
        FakeClock clock = new FakeClock();
        InMemoryAuctionPlatformService service =
                new InMemoryAuctionPlatformService(() -> clock.nowMs);
        Auction auction = service.createAuction("seller-1", "t", 0, 0, 100, 60_000L, 10_000L);
        long originalClose = auction.closeAtMs;
        clock.nowMs += 55_000L;  // 5s before close: inside the window
        service.placeBid(auction.auctionId, "bob", 1000, "k-snipe");
        assertEquals(clock.nowMs + 10_000L, auction.closeAtMs);
        assertNotEquals(originalClose, auction.closeAtMs);
    }

    @Test
    public void testV1SettlementSellsWhenReserveMet() {
        FakeClock clock = new FakeClock();
        InMemoryAuctionPlatformService service =
                new InMemoryAuctionPlatformService(() -> clock.nowMs);
        Auction auction = service.createAuction("seller-1", "t", 0, 2000, 100, 3_600_000L, 0);
        service.placeBid(auction.auctionId, "bob", 1500, "k-b1");
        service.placeBid(auction.auctionId, "amy", 2500, "k-b2");
        Settlement settlement = service.closeAndSettle(auction.auctionId);
        assertTrue(settlement.sold);
        assertEquals("amy", settlement.winnerId);
        assertEquals(2500, settlement.amountCents);
    }

    @Test
    public void testV1SettlementUnsoldWhenReserveUnmet() {
        FakeClock clock = new FakeClock();
        InMemoryAuctionPlatformService service =
                new InMemoryAuctionPlatformService(() -> clock.nowMs);
        Auction auction = service.createAuction("seller-1", "t", 0, 2000, 100, 3_600_000L, 0);
        service.placeBid(auction.auctionId, "bob", 1500, "k-b1");
        Settlement settlement = service.closeAndSettle(auction.auctionId);
        assertFalse(settlement.sold);
        assertNull(settlement.winnerId);
        assertEquals(0, settlement.amountCents);
    }

    @Test
    public void testV2PublishAndReadRecent() {
        AuctionPlatformServiceProjectionStore projectionStore = new InMemoryProjectionStore();
        AuctionPlatformServiceV2 service = new InMemoryAuctionPlatformV2(projectionStore);
        
        String id1 = service.create("user1", "Item A");
        String id2 = service.create("user2", "Item B");
        
        List<String> recent = service.readRecent(2);
        assertEquals(2, recent.size());
        assertEquals("Item B", recent.get(0));
        assertEquals("Item A", recent.get(1));
        
        service.publishMutation(id1, "Item A - Bid 100", "idem-2");
        
        List<String> recentAfterMut = service.readRecent(2);
        assertEquals("Item A - Bid 100", recentAfterMut.get(0));
        assertEquals("Item B", recentAfterMut.get(1));
    }

    @Test
    public void testV3IdempotentMutationAndRegionView() {
        DistributedIdempotencyStore idemStore = new InMemoryDistributedIdempotencyStore();
        DistributedAuctionPlatformService service = new InMemoryDistributedAuctionPlatform(idemStore);
        
        String id1 = service.create("user1", "Item A", "US-EAST");
        String id2 = service.create("user2", "Item B", "EU-WEST");
        
        service.mutateWithReplayToken(id1, "Item A - Bid 100", "idem-3", "token-1");
        // Same idempotency key, should be ignored
        service.mutateWithReplayToken(id1, "Item A - Bid 150", "idem-3", "token-2");
        
        List<String> usEastView = service.readRegionView("US-EAST", 5);
        assertEquals(2, usEastView.size());
        assertEquals("Item A - Bid 100", usEastView.get(0));
        assertEquals("Item A", usEastView.get(1));
        
        List<String> euWestView = service.readRegionView("EU-WEST", 5);
        assertEquals(1, euWestView.size());
        assertEquals("Item B", euWestView.get(0));
    }
}
