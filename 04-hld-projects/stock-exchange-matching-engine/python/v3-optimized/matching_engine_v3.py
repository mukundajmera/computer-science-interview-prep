"""v3-optimized matching engine. Matching behavior is identical to v1/v2
(byte parity: price-time priority, same validation, same log shape); the
v3 step-ups close the gaps the project's own docs call out:

1. Highly available sequencing (FOLLOW-UPS.md #3: "What happens if the
   Sequencer goes down?"). FailoverSequencer is a primary/standby pair:
   the standby is fenced until promotion, failover(high_water) fences the
   primary for good and the promoted standby resumes at high_water + 1,
   so the combined stream stays gapless and duplicate-free. failovers are
   counted. This models the Raft-leader-election answer the doc asks for,
   single-process and deterministic.
2. Integrity-checked hot standby (the FOLLOW-UPS.md interviewer probe:
   the standby must already be processing the same input sequence).
   StandbyMatchingEngine applies the primary's sequenced stream in
   arrival order instead of re-matching blindly: a sequence at or below
   the high-water mark is an idempotent duplicate (skipped, counted), a
   sequence above high_water + 1 is a gap (counted, not applied - state
   stays at the last consistent prefix), and rejected places / failed
   cancels still advance the high-water mark because the primary
   sequenced them. Resting orders keep their ORIGINAL sequence numbers
   (no re-sequencing), so the standby's book is price-time identical to
   the primary's, which is exactly what the probe's answer requires.
3. Snapshot + tail-replay reconciliation (FOLLOW-UPS.md #2's end-of-day
   story, without re-matching the whole day). snapshot() captures the
   APPLIED high-water mark (the highest sequence whose event is fully
   logged, book mutation included - NOT the raw sequencer value, which
   runs ahead of in-flight orders), the seen order ids, and every
   resting order in price-time order, all under one all-locks protocol;
   reconcile(snapshot, tail) rebuilds the books by re-inserting resting
   orders (book.restore_resting - no matching) and then applies only the
   tail stream through the same integrity-checked path.
   state_fingerprint() gives a deterministic equality token so
   reconciliation can VERIFY the standby against the primary, not just
   hope.

Threading matches v2: per-symbol locks around the books, a lock around
the log and id registry, internal locks in the publisher and sequencers.
"""
import threading
from collections import deque
from typing import Dict, List, Optional, Tuple

from order_book_v3 import MatchResult, Order, OrderBook, Trade


class Sequencer:
    def __init__(self, seed: int = 0):
        self._sequence = seed
        self._lock = threading.Lock()

    def next(self) -> int:
        with self._lock:
            self._sequence += 1
            return self._sequence

    # -- v3 additions (standby/snapshot support; next() parity unchanged) --

    def current(self) -> int:
        """The last handed-out sequence number (0 before the first)."""
        with self._lock:
            return self._sequence

    def advance_to(self, value: int) -> None:
        """Move the sequence forward (never backward) - used when a
        standby absorbs a stream or a snapshot restores state."""
        with self._lock:
            if value > self._sequence:
                self._sequence = value


class SequencerFencedError(RuntimeError):
    """Raised when a fenced sequencer side is asked for a number."""


class FailoverSequencer:
    """Primary/standby sequencer pair (FOLLOW-UPS.md #3).

    The primary hands out numbers from the seed. The standby starts
    fenced: standby_next() raises until failover() promotes it.
    failover(high_water) permanently fences the primary and resumes the
    standby at high_water + 1, so the combined stream (what the primary
    emitted up to the crash, then what the promoted standby emits) is
    gapless and duplicate-free relative to the applied high-water mark.
    """

    def __init__(self, seed: int = 0):
        self._lock = threading.Lock()
        self._primary = Sequencer(seed)
        self._standby = Sequencer(seed)
        self._primary_fenced = False
        self._standby_promoted = False
        self.failovers = 0

    def primary_next(self) -> int:
        with self._lock:
            if self._primary_fenced:
                raise SequencerFencedError("primary is fenced after failover")
            return self._primary.next()

    def standby_next(self) -> int:
        with self._lock:
            if not self._standby_promoted:
                raise SequencerFencedError("standby is fenced until promotion")
            return self._standby.next()

    def failover(self, high_water: int) -> None:
        """Fence the primary, promote the standby at high_water + 1."""
        with self._lock:
            if self._primary_fenced:
                raise SequencerFencedError("failover already happened")
            self._primary_fenced = True
            self._standby_promoted = True
            self._standby.advance_to(high_water)
            self.failovers += 1


class MarketDataPublisherV3:
    """Bounded per-subscriber queues with drop-and-count protection for
    slow consumers (FOLLOW-UPS.md #1). Behavior is byte-parity v2; the
    class exists on the v3 track so the track is self-contained."""

    def __init__(self):
        self._queues: Dict[str, deque] = {}
        self._limits: Dict[str, int] = {}
        self._dropped: Dict[str, int] = {}
        self._lock = threading.Lock()

    def subscribe(self, name: str, max_queue: int = 1000) -> None:
        with self._lock:
            self._queues[name] = deque()
            self._limits[name] = max_queue
            self._dropped[name] = 0

    def publish_trade(self, trade: Trade) -> None:
        with self._lock:
            for name, queue in self._queues.items():
                if len(queue) >= self._limits[name]:
                    # Non-blocking: drop for this consumer only, keep count.
                    self._dropped[name] += 1
                else:
                    queue.append(trade)

    def poll(self, name: str) -> Optional[Trade]:
        with self._lock:
            queue = self._queues.get(name)
            if not queue:
                return None
            return queue.popleft()

    def dropped(self, name: str) -> int:
        with self._lock:
            return self._dropped.get(name, 0)

    def pending(self, name: str) -> int:
        with self._lock:
            queue = self._queues.get(name)
            return len(queue) if queue is not None else 0


# One resting order inside a snapshot:
# (order_id, is_buy, price, quantity, sequence_number)
SnapshotOrder = Tuple[str, bool, int, int, int]


class EngineSnapshot:
    """Consistent point-in-time book state for snapshot+tail recovery
    (FOLLOW-UPS.md #2): the high-water mark, the seen order ids, and
    every resting order per symbol in price-time order."""
    __slots__ = ['high_water', 'seen_order_ids', 'books']

    def __init__(self, high_water: int, seen_order_ids, books: Dict[str, Tuple[SnapshotOrder, ...]]):
        self.high_water = high_water
        self.seen_order_ids = frozenset(seen_order_ids)
        self.books = books


class MatchingEngineV3:
    def __init__(self, publisher: Optional[MarketDataPublisherV3] = None,
                 sequencer_seed: int = 0):
        self.order_books: Dict[str, OrderBook] = {}
        self.symbol_locks: Dict[str, threading.RLock] = {}
        self._books_lock = threading.RLock()  # reentrant: snapshot()/state_fingerprint() hold it while taking per-symbol locks
        self.sequencer = Sequencer(sequencer_seed)
        self.publisher = publisher
        self.event_log: List[dict] = []
        self._log_lock = threading.Lock()
        self._seen_order_ids = set()
        # Round-2 review fix: snapshot consistency. The sequencer hands a
        # number out BEFORE the order reaches the book, so the raw
        # sequencer value is NOT a safe high-water mark. _applied_high_water
        # is the highest sequence N such that every event <= N is fully
        # logged (book mutation included): it advances inside _log(), the
        # single funnel every outcome passes through at completion time.
        self._applied_high_water = 0
        self._completed_sequences = set()

    def _get_lock(self, symbol: str) -> threading.RLock:
        with self._books_lock:
            if symbol not in self.symbol_locks:
                self.symbol_locks[symbol] = threading.RLock()
            return self.symbol_locks[symbol]

    def _get_order_book(self, symbol: str) -> OrderBook:
        with self._books_lock:
            if symbol not in self.order_books:
                self.order_books[symbol] = OrderBook()
            return self.order_books[symbol]

    def _log(self, event: dict) -> None:
        with self._log_lock:
            self.event_log.append(event)
            self._completed_sequences.add(event["sequence"])
            while self._applied_high_water + 1 in self._completed_sequences:
                self._applied_high_water += 1
                self._completed_sequences.discard(self._applied_high_water)

    def _validate(self, order_id: str, price: int, quantity: int) -> Optional[str]:
        if order_id is None or not str(order_id).strip():
            return "missing order id"
        if price <= 0:
            return "non-positive price"
        if quantity <= 0:
            return "non-positive quantity"
        with self._log_lock:
            if order_id in self._seen_order_ids:
                return "duplicate order id"
        return None

    def place_order(self, order_id: str, symbol: str, is_buy: bool, price: int, quantity: int) -> MatchResult:
        # The sequencer stamps every inbound message, accepted or not, so
        # the log and any standby see one gapless stream.
        sequence = self.sequencer.next()

        reason = self._validate(order_id, price, quantity)
        if reason is not None:
            result = MatchResult()
            result.status = "rejected"
            result.reject_reason = reason
            self._log({"sequence": sequence, "op": "place", "order_id": order_id,
                       "symbol": symbol, "is_buy": is_buy, "price": price,
                       "quantity": quantity, "accepted": False, "reason": reason})
            return result

        order = Order(order_id, symbol, is_buy, price, quantity, sequence)
        lock = self._get_lock(symbol)
        with lock:
            book = self._get_order_book(symbol)
            result = book.process_order(order)
            with self._log_lock:
                self._seen_order_ids.add(order_id)
            self._log({"sequence": sequence, "op": "place", "order_id": order_id,
                       "symbol": symbol, "is_buy": is_buy, "price": price,
                       "quantity": quantity, "accepted": True,
                       "trades": len(result.trades)})

        if self.publisher is not None:
            for trade in result.trades:
                self.publisher.publish_trade(trade)
        return result

    def cancel_order(self, symbol: str, order_id: str) -> bool:
        sequence = self.sequencer.next()
        lock = self._get_lock(symbol)
        with lock:
            book = self.order_books.get(symbol)
            success = book.cancel_order(order_id) if book is not None else False
        self._log({"sequence": sequence, "op": "cancel", "order_id": order_id,
                   "symbol": symbol, "accepted": success,
                   "reason": None if success else "unknown order"})
        return success

    def get_bids_depth(self, symbol: str) -> Dict[int, int]:
        lock = self._get_lock(symbol)
        with lock:
            book = self.order_books.get(symbol)
            if book is not None:
                return book.get_bids_depth()
            return {}

    def get_asks_depth(self, symbol: str) -> Dict[int, int]:
        lock = self._get_lock(symbol)
        with lock:
            book = self.order_books.get(symbol)
            if book is not None:
                return book.get_asks_depth()
            return {}

    @classmethod
    def replay(cls, event_log: List[dict]) -> 'MatchingEngineV3':
        """Rebuild an engine from a sequenced log (FOLLOW-UPS.md #2).
        v2 parity: accepted events applied in sequence order; the new
        engine's sequencer continues past the log's maximum."""
        events = sorted(event_log, key=lambda e: e["sequence"])
        seed = max((e["sequence"] for e in events), default=0)
        engine = cls(sequencer_seed=seed)
        for event in events:
            if event["op"] == "place" and event["accepted"]:
                engine.place_order(event["order_id"], event["symbol"], event["is_buy"],
                                   event["price"], event["quantity"])
            elif event["op"] == "cancel" and event["accepted"]:
                engine.cancel_order(event["symbol"], event["order_id"])
        return engine

    # -- v3 item 3: snapshot + tail-replay reconciliation ------------------

    def snapshot(self) -> EngineSnapshot:
        """Consistent point-in-time state: the APPLIED high-water mark,
        seen order ids, and every resting order per symbol in price-time
        order. Symbols with no resting orders are omitted (an empty book
        carries no state).

        Consistency protocol (round-2 review fixes, both directions of
        the lock graph respected): the symbol list is read under
        _books_lock and RELEASED before any symbol lock is taken (writers
        take symbol -> _books_lock, never the reverse); then, holding all
        symbol locks in sorted order, _books_lock is retaken (same order
        writers use) so no new symbol can be born while the high-water
        mark and books are read, and the mark is read under _log_lock
        (symbol < _books_lock < _log_lock is acyclic). Accepted places
        log inside their symbol lock, so a place is either fully
        reflected (book + high-water) or fully absent; an in-flight order
        whose sequence was handed out but not yet applied is NOT covered
        by the mark - its event belongs to the tail and reconcile applies
        it there. A cancel that finished its book mutation but not its
        log can be re-applied from the tail; re-cancelling a missing
        order is a harmless no-op, so the restored state stays exact.
        """
        while True:
            with self._books_lock:
                symbols = sorted(self.order_books)
            locks = [self._get_lock(symbol) for symbol in symbols]
            for lock in locks:
                lock.acquire()
            try:
                with self._books_lock:
                    if sorted(self.order_books) != symbols:
                        continue  # a symbol was born mid-acquisition; retry
                    with self._log_lock:
                        high_water = self._applied_high_water
                        seen = frozenset(self._seen_order_ids)
                    books: Dict[str, Tuple[SnapshotOrder, ...]] = {}
                    for symbol in symbols:
                        book = self.order_books[symbol]
                        orders = tuple(
                            (o.order_id, o.is_buy, o.price, o.quantity, o.sequence_number)
                            for o in book.resting_orders())
                        if orders:
                            books[symbol] = orders
                    return EngineSnapshot(high_water, seen, books)
            finally:
                for lock in reversed(locks):
                    lock.release()

    def state_fingerprint(self) -> tuple:
        """Deterministic equality token for the full book state: per
        symbol (sorted), every resting order as
        (order_id, is_buy, price, quantity, sequence_number) in
        price-time order. Empty books carry no state and are omitted, so
        a symbol never seen and a symbol fully drained compare equal."""
        # Same protocol as snapshot(): _books_lock is never held while a
        # symbol lock is ACQUIRED, only while already holding them all
        # (the writer order), so no lock-ordering inversion.
        while True:
            with self._books_lock:
                symbols = sorted(self.order_books)
            locks = [self._get_lock(symbol) for symbol in symbols]
            for lock in locks:
                lock.acquire()
            try:
                with self._books_lock:
                    if sorted(self.order_books) != symbols:
                        continue
                    parts = []
                    for symbol in symbols:
                        book = self.order_books[symbol]
                        orders = tuple(
                            (o.order_id, o.is_buy, o.price, o.quantity, o.sequence_number)
                            for o in book.resting_orders())
                        if orders:
                            parts.append((symbol, orders))
                    return tuple(parts)
            finally:
                for lock in reversed(locks):
                    lock.release()

    @classmethod
    def reconcile(cls, snapshot: EngineSnapshot,
                  tail_events: List[dict]) -> 'StandbyMatchingEngine':
        """Snapshot + tail-replay recovery (FOLLOW-UPS.md #2): rebuild the
        books from the snapshot WITHOUT re-matching, then apply only the
        tail stream through the integrity-checked standby path. Returns
        the standby: .engine holds the rebuilt books, and the standby's
        duplicate/gap counters cover the tail. state_fingerprint() on the
        result verifies reconciliation against the primary."""
        standby = StandbyMatchingEngine()
        standby.load_snapshot(snapshot)
        standby.apply_stream(tail_events)
        return standby


class StandbyMatchingEngine:
    """Hot standby (FOLLOW-UPS.md interviewer probe): applies the
    primary's sequenced event stream with integrity checks instead of
    re-matching blindly.

    Events are applied in ARRIVAL order against the high-water mark:
    - sequence <= high_water: idempotent duplicate (skipped, counted) -
      retransmission must not double-apply.
    - accepted place with an already-seen order id: idempotent duplicate
      (skipped, counted) - a snapshot's books may contain effects of
      events ABOVE its applied high-water when another symbol completed
      first (round-2 review fix), so sequence alone is not enough.
    - sequence == high_water + 1: applied.
    - sequence >  high_water + 1: gap (counted, NOT applied) - the book
      stays at the last consistent prefix and the rest of the batch is
      left unapplied. Streams are ordered, so a gap means LOSS, not
      reordering; recovery is retransmission (or a fresh snapshot), and
      a later apply_stream call with the missing events resumes cleanly.
    Rejected places and failed cancels never touched the primary's book,
    but the primary DID sequence them, so they advance the high-water
    mark here. Resting orders keep their original sequence numbers, so
    the standby's book is price-time identical to the primary's.
    """

    def __init__(self):
        self.engine = MatchingEngineV3()
        self.high_water = 0
        self.duplicates_skipped = 0
        self.gaps_detected = 0

    def load_snapshot(self, snapshot: EngineSnapshot) -> None:
        """Install a snapshot as the standby's starting state: books are
        rebuilt by re-inserting resting orders (no matching), seen ids
        and the high-water mark come along."""
        for symbol, orders in snapshot.books.items():
            book = self.engine._get_order_book(symbol)
            for order_id, is_buy, price, quantity, sequence_number in orders:
                book.restore_resting(
                    Order(order_id, symbol, is_buy, price, quantity, sequence_number))
        with self.engine._log_lock:
            self.engine._seen_order_ids = set(snapshot.seen_order_ids)
            self.engine._applied_high_water = snapshot.high_water
            self.engine._completed_sequences.clear()
        self.high_water = snapshot.high_water
        self.engine.sequencer.advance_to(snapshot.high_water)

    def apply_stream(self, events: List[dict]) -> None:
        for event in events:
            sequence = event["sequence"]
            if sequence <= self.high_water:
                # Retransmission: already reflected in the book.
                self.duplicates_skipped += 1
                continue
            if sequence != self.high_water + 1:
                # Missing predecessors: refuse to skip ahead of the gap.
                # The rest of this batch is past the gap too; stop here.
                self.gaps_detected += 1
                return
            if not self._apply(event):
                # Idempotent duplicate: the snapshot's books legitimately
                # contain effects of events ABOVE its applied high-water
                # (another symbol completed first), so an accepted place
                # whose order id is already known is skipped, counted.
                self.duplicates_skipped += 1
            self.engine._log(dict(event))
            self.high_water = sequence
            self.engine.sequencer.advance_to(sequence)

    def _apply(self, event: dict) -> bool:
        """Apply one in-sequence event; False when skipped as an
        idempotent duplicate (accepted place with an already-seen order
        id). NOTE: events must arrive in SEQUENCE order - a concurrent
        primary's event log is in completion order, so sort by sequence
        before replaying it."""
        if event["op"] == "place" and event["accepted"]:
            if event["order_id"] in self.engine._seen_order_ids:
                return False
            # Original sequence number preserved - no re-sequencing.
            order = Order(event["order_id"], event["symbol"], event["is_buy"],
                          event["price"], event["quantity"], event["sequence"])
            lock = self.engine._get_lock(event["symbol"])
            with lock:
                book = self.engine._get_order_book(event["symbol"])
                book.process_order(order)
                with self.engine._log_lock:
                    self.engine._seen_order_ids.add(event["order_id"])
            return True
        elif event["op"] == "cancel" and event["accepted"]:
            lock = self.engine._get_lock(event["symbol"])
            with lock:
                book = self.engine.order_books.get(event["symbol"])
                if book is not None:
                    book.cancel_order(event["order_id"])
        # Rejected places / failed cancels never touched the book; only
        # the high-water mark moves (handled by apply_stream).
        return True
