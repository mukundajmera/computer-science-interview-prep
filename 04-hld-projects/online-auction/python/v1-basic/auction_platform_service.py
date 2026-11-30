"""Online auction v1: public boundary plus the in-memory core.

Listings, bids with minimum-increment rules, anti-sniping close
extension, and settlement. Behaves exactly like the Java v1.

Boundary mapping (public interface names kept): create(owner_id, payload)
creates a listing titled payload with default terms; get_by_id(id) returns
a summary; mutate(id, payload, key) edits the title, idempotent per key.
"""
import threading
import uuid
from dataclasses import dataclass, field
from datetime import datetime
from enum import Enum
from typing import Callable, Dict, List, Optional, Protocol


class AuctionPlatformService(Protocol):
    """Online Auction System - v1 service boundary."""

    def create(self, owner_id: str, payload: str) -> str: ...
    def get_by_id(self, object_id: str) -> Optional[str]: ...
    def mutate(self, object_id: str, mutation_payload: str, idempotency_key: str) -> None: ...


class AuctionStatus(str, Enum):
    OPEN = "open"
    CLOSED = "closed"


@dataclass
class Bid:
    """An accepted bid."""
    bid_id: str
    auction_id: str
    bidder_id: str
    amount_cents: int
    server_ts: datetime


@dataclass
class Auction:
    """A listing: config, bids in acceptance order, and close state."""
    auction_id: str
    seller_id: str
    title: str
    start_price_cents: int
    reserve_cents: int
    min_increment_cents: int
    close_at_ms: float
    anti_sniping_window_ms: float  # 0 = no extension
    status: AuctionStatus = AuctionStatus.OPEN
    bids: List[Bid] = field(default_factory=list)

    @property
    def winning_bid(self) -> Optional[Bid]:
        return self.bids[-1] if self.bids else None

    def minimum_next_bid_cents(self) -> int:
        """Lowest amount a new bid must meet (start price, or winning + increment)."""
        winning = self.winning_bid
        if winning is None:
            return self.start_price_cents
        return winning.amount_cents + self.min_increment_cents

    def summary(self) -> str:
        winning = self.winning_bid
        winning_str = ("none" if winning is None
                       else f"{winning.amount_cents} by {winning.bidder_id}")
        closes = datetime.fromtimestamp(self.close_at_ms / 1000.0)
        return f"Auction{{{self.auction_id}, {self.title!r}, {self.status.value}, winning={winning_str}, closesAt={closes}}}"


@dataclass
class Settlement:
    """The outcome of closing an auction."""
    auction_id: str
    sold: bool                 # False when the reserve was not met
    winner_id: Optional[str]   # None when unsold
    amount_cents: int          # 0 when unsold


class InMemoryAuctionPlatformService:
    """In-memory v1 core for online auctions.

    Semantics (same as the Java v1):
    - The first bid must meet the start price; every later bid must be at
      least the winning bid plus the minimum increment. Bids are strictly
      ordered per auction.
    - A bid accepted inside the final anti-sniping window extends the close
      time to (bid time + window), matching DESIGN.md deep dive B.
    - Bids after the close are rejected; idempotency keys replay the
      original accepted bid without double-appending.
    - Settlement at close: the winning bid sells at its amount when it
      meets the reserve, otherwise the auction is unsold.
    """

    _DEFAULT_MIN_INCREMENT_CENTS = 100
    _DEFAULT_DURATION_MS = 3_600_000.0

    def __init__(self, clock_ms: Optional[Callable[[], float]] = None) -> None:
        import time
        self._clock_ms = clock_ms or (lambda: time.time() * 1000.0)
        self._auctions: Dict[str, Auction] = {}
        self._accepted_bid_by_key: Dict[str, Bid] = {}
        self._applied_mutations: set = set()
        self._lock = threading.Lock()

    # --- real API -------------------------------------------------------------
    def create_auction(self, seller_id: str, title: str, start_price_cents: int,
                       reserve_cents: int, min_increment_cents: int,
                       duration_ms: float, anti_sniping_window_ms: float) -> Auction:
        if (start_price_cents < 0 or reserve_cents < 0 or min_increment_cents <= 0
                or duration_ms <= 0 or anti_sniping_window_ms < 0):
            raise ValueError("invalid auction terms")
        with self._lock:
            auction = Auction(
                auction_id=str(uuid.uuid4()),
                seller_id=seller_id,
                title=title,
                start_price_cents=start_price_cents,
                reserve_cents=reserve_cents,
                min_increment_cents=min_increment_cents,
                close_at_ms=self._clock_ms() + duration_ms,
                anti_sniping_window_ms=anti_sniping_window_ms,
            )
            self._auctions[auction.auction_id] = auction
            return auction

    def place_bid(self, auction_id: str, bidder_id: str, amount_cents: int,
                  idempotency_key: str) -> Bid:
        """Place a bid. Returns the accepted Bid.

        Raises KeyError for an unknown auction, ValueError when the auction
        is closed or the amount is below the minimum.
        """
        with self._lock:
            accepted = self._accepted_bid_by_key.get(idempotency_key)
            if accepted is not None:
                return accepted  # replay: return the stored accepted result
            auction = self._auctions.get(auction_id)
            if auction is None:
                raise KeyError(f"unknown auction: {auction_id}")
            if (auction.status == AuctionStatus.CLOSED
                    or self._clock_ms() >= auction.close_at_ms):
                raise ValueError("auction is closed")
            minimum = auction.minimum_next_bid_cents()
            if amount_cents < minimum:
                raise ValueError(f"bid {amount_cents} below minimum {minimum}")

            now = self._clock_ms()
            bid = Bid(bid_id=str(uuid.uuid4()), auction_id=auction_id,
                      bidder_id=bidder_id, amount_cents=amount_cents,
                      server_ts=datetime.fromtimestamp(now / 1000.0))
            auction.bids.append(bid)

            # Anti-sniping: a bid inside the final window extends the close.
            remaining = auction.close_at_ms - now
            if 0 < auction.anti_sniping_window_ms and remaining <= auction.anti_sniping_window_ms:
                auction.close_at_ms = now + auction.anti_sniping_window_ms

            self._accepted_bid_by_key[idempotency_key] = bid
            return bid

    def close_and_settle(self, auction_id: str) -> Settlement:
        """Close the auction and settle: highest bid sells if it met the reserve."""
        with self._lock:
            auction = self._auctions.get(auction_id)
            if auction is None:
                raise KeyError(f"unknown auction: {auction_id}")
            auction.status = AuctionStatus.CLOSED
            winning = auction.winning_bid
            if winning is None or winning.amount_cents < auction.reserve_cents:
                return Settlement(auction_id, False, None, 0)
            return Settlement(auction_id, True, winning.bidder_id, winning.amount_cents)

    def get_auction(self, auction_id: str) -> Optional[Auction]:
        return self._auctions.get(auction_id)

    # --- AuctionPlatformService boundary --------------------------------------
    def create(self, owner_id: str, payload: str) -> str:
        return self.create_auction(owner_id, payload, 0, 0,
                                   self._DEFAULT_MIN_INCREMENT_CENTS,
                                   self._DEFAULT_DURATION_MS, 0).auction_id

    def get_by_id(self, object_id: str) -> Optional[str]:
        auction = self._auctions.get(object_id)
        return None if auction is None else auction.summary()

    def mutate(self, object_id: str, mutation_payload: str, idempotency_key: str) -> None:
        """Edit a listing title once per idempotency key; replays are no-ops."""
        with self._lock:
            if idempotency_key in self._applied_mutations:
                return
            auction = self._auctions.get(object_id)
            if auction is not None:
                auction.title = mutation_payload
            self._applied_mutations.add(idempotency_key)
