import sys
import os
import pytest
import unittest
from typing import Optional, List, Dict

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v1-basic'))
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-scaled'))
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-distributed'))

from auction_platform_service import InMemoryAuctionPlatformService
from auction_platform_service_v2 import AuctionPlatformServiceV2, ProjectionStore
from distributed_auction_platform_service import DistributedAuctionPlatformService, DistributedIdempotencyStore

class InMemoryProjectionStore:
    def __init__(self):
        self.projections: Dict[str, str] = {}
        self.recent_ids: List[str] = []

    def upsert_projection(self, object_id: str, snapshot: str) -> None:
        self.projections[object_id] = snapshot
        if object_id not in self.recent_ids:
            self.recent_ids.append(object_id)
        else:
            self.recent_ids.remove(object_id)
            self.recent_ids.append(object_id)

    def recent(self, limit: int) -> List[str]:
        recent = self.recent_ids[-limit:] if limit > 0 else []
        return [self.projections[r] for r in reversed(recent)]


class InMemoryAuctionPlatformV2:
    def __init__(self, projection_store: ProjectionStore):
        self.projection_store = projection_store
        self.next_id = 1
        self.events = []

    def create(self, owner_id: str, payload: str) -> str:
        item_id = str(self.next_id)
        self.next_id += 1
        self.projection_store.upsert_projection(item_id, payload)
        return item_id

    def publish_mutation(self, object_id: str, mutation_payload: str, idempotency_key: str) -> None:
        self.events.append((object_id, mutation_payload, idempotency_key))
        # Simple simulation: just update projection with mutation payload
        self.projection_store.upsert_projection(object_id, mutation_payload)

    def read_recent(self, limit: int) -> List[str]:
        return self.projection_store.recent(limit)


class InMemoryIdempotencyStore:
    def __init__(self):
        self.claimed: Dict[str, bool] = {}

    def claim(self, key: str, ttl_ms: int) -> bool:
        if key in self.claimed:
            return False
        self.claimed[key] = True
        return True


class InMemoryDistributedAuctionPlatform:
    def __init__(self, idempotency_store: DistributedIdempotencyStore):
        self.idempotency_store = idempotency_store
        self.items: Dict[str, Dict] = {}
        self.next_id = 1
        self.region_data: Dict[str, List[str]] = {}

    def create(self, owner_id: str, payload: str, region: str) -> str:
        item_id = str(self.next_id)
        self.next_id += 1
        self.items[item_id] = {"owner": owner_id, "payload": payload, "region": region}
        if region not in self.region_data:
            self.region_data[region] = []
        self.region_data[region].append(payload)
        return item_id

    def mutate_with_replay_token(self, object_id: str, mutation_payload: str, idempotency_key: str, replay_token: str) -> None:
        if self.idempotency_store.claim(idempotency_key, 1000):
            if object_id in self.items:
                region = self.items[object_id]["region"]
                self.items[object_id]["payload"] = mutation_payload
                self.region_data[region].append(mutation_payload)

    def read_region_view(self, region: str, limit: int) -> List[str]:
        if region in self.region_data:
            return list(reversed(self.region_data[region][-limit:]))
        return []


class FakeClock:
    def __init__(self, start_ms=1_000_000.0):
        self.now_ms = start_ms

    def __call__(self):
        return self.now_ms


def make_auction(clock, reserve=0, start=0, increment=100,
                 duration_ms=3_600_000.0, sniping_ms=0):
    service = InMemoryAuctionPlatformService(clock_ms=clock)
    auction = service.create_auction("seller-1", "Vintage watch", start, reserve,
                                     increment, duration_ms, sniping_ms)
    return service, auction


class AuctionV1Test(unittest.TestCase):
    """Real v1 core: listings, min-increment bids, anti-sniping, settlement."""

    def test_boundary_create_get_mutate(self):
        service = InMemoryAuctionPlatformService()
        auction_id = service.create("seller-1", "Vintage watch")
        self.assertIn("Vintage watch", service.get_by_id(auction_id) or "")
        service.mutate(auction_id, "Rare vintage watch", "key-1")
        auction = service.get_auction(auction_id)
        self.assertEqual("Rare vintage watch", auction.title)
        service.mutate(auction_id, "hijacked", "key-1")  # replay: no-op
        self.assertEqual("Rare vintage watch", auction.title)
        self.assertIsNone(service.get_by_id("no-such-id"))

    def test_first_bid_must_meet_start_price(self):
        clock = FakeClock()
        service, auction = make_auction(clock, start=500)
        with self.assertRaises(ValueError):
            service.place_bid(auction.auction_id, "bob", 499, "k-low")
        bid = service.place_bid(auction.auction_id, "bob", 500, "k-ok")
        self.assertEqual(500, bid.amount_cents)
        self.assertEqual(1, len(auction.bids))

    def test_min_increment_rule(self):
        clock = FakeClock()
        service, auction = make_auction(clock, start=1000, increment=100)
        service.place_bid(auction.auction_id, "bob", 1000, "k-b1")
        with self.assertRaises(ValueError):
            service.place_bid(auction.auction_id, "amy", 1050, "k-b2")
        bid = service.place_bid(auction.auction_id, "amy", 1100, "k-b2")
        self.assertEqual("amy", bid.bidder_id)
        self.assertEqual(2, len(auction.bids))

    def test_idempotent_bid_replay_does_not_double_append(self):
        clock = FakeClock()
        service, auction = make_auction(clock)
        first = service.place_bid(auction.auction_id, "bob", 1000, "k-same")
        replay = service.place_bid(auction.auction_id, "bob", 1000, "k-same")
        self.assertEqual(first.bid_id, replay.bid_id)
        self.assertEqual(1, len(auction.bids))

    def test_bid_after_close_rejected(self):
        clock = FakeClock()
        service, auction = make_auction(clock, duration_ms=60_000.0)
        clock.now_ms += 60_001.0
        with self.assertRaises(ValueError):
            service.place_bid(auction.auction_id, "bob", 1000, "k-late")

    def test_anti_sniping_extends_close(self):
        clock = FakeClock()
        service, auction = make_auction(clock, duration_ms=60_000.0, sniping_ms=10_000.0)
        original_close = auction.close_at_ms
        clock.now_ms += 55_000.0  # 5s before close: inside the window
        service.place_bid(auction.auction_id, "bob", 1000, "k-snipe")
        self.assertEqual(clock.now_ms + 10_000.0, auction.close_at_ms)
        self.assertNotEqual(original_close, auction.close_at_ms)

    def test_settlement_sells_when_reserve_met(self):
        clock = FakeClock()
        service, auction = make_auction(clock, reserve=2000)
        service.place_bid(auction.auction_id, "bob", 1500, "k-b1")
        service.place_bid(auction.auction_id, "amy", 2500, "k-b2")
        settlement = service.close_and_settle(auction.auction_id)
        self.assertTrue(settlement.sold)
        self.assertEqual("amy", settlement.winner_id)
        self.assertEqual(2500, settlement.amount_cents)

    def test_settlement_unsold_when_reserve_unmet(self):
        clock = FakeClock()
        service, auction = make_auction(clock, reserve=2000)
        service.place_bid(auction.auction_id, "bob", 1500, "k-b1")
        settlement = service.close_and_settle(auction.auction_id)
        self.assertFalse(settlement.sold)
        self.assertIsNone(settlement.winner_id)
        self.assertEqual(0, settlement.amount_cents)


def test_v2_publish_and_read_recent():
    projection_store: ProjectionStore = InMemoryProjectionStore()
    service: AuctionPlatformServiceV2 = InMemoryAuctionPlatformV2(projection_store)
    
    id1 = service.create("user1", "Item A")
    id2 = service.create("user2", "Item B")
    
    recent = service.read_recent(2)
    assert len(recent) == 2
    assert recent[0] == "Item B"
    assert recent[1] == "Item A"
    
    service.publish_mutation(id1, "Item A - Bid 100", "idem-2")
    
    recent_after_mut = service.read_recent(2)
    assert recent_after_mut[0] == "Item A - Bid 100"
    assert recent_after_mut[1] == "Item B"


def test_v3_idempotent_mutation_and_region_view():
    idem_store: DistributedIdempotencyStore = InMemoryIdempotencyStore()
    service: DistributedAuctionPlatformService = InMemoryDistributedAuctionPlatform(idem_store)
    
    id1 = service.create("user1", "Item A", "US-EAST")
    id2 = service.create("user2", "Item B", "EU-WEST")
    
    service.mutate_with_replay_token(id1, "Item A - Bid 100", "idem-3", "token-1")
    service.mutate_with_replay_token(id1, "Item A - Bid 150", "idem-3", "token-2")  # Same key, should be ignored
    
    us_east_view = service.read_region_view("US-EAST", 5)
    # The view has original "Item A" and then "Item A - Bid 100".
    # Since we reverse the recent ones, index 0 is latest.
    assert len(us_east_view) == 2
    assert us_east_view[0] == "Item A - Bid 100"
    assert us_east_view[1] == "Item A"
    
    eu_west_view = service.read_region_view("EU-WEST", 5)
    assert len(eu_west_view) == 1
    assert eu_west_view[0] == "Item B"

