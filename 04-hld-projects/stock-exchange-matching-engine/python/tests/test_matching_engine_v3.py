import sys
import os
import pytest

# Dynamic path to load v3-optimized module
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')))

from matching_engine_v3 import (
    FailoverSequencer,
    MarketDataPublisherV3,
    MatchingEngineV3,
    SequencerFencedError,
    StandbyMatchingEngine,
)


# ---------- v1 parity: every v1 behavior still holds on the v3 track ----------

def test_exact_price_match():
    engine = MatchingEngineV3()
    result1 = engine.place_order("1", "AAPL", False, 150, 100)
    assert len(result1.trades) == 0
    assert result1.residual_order is not None
    assert result1.residual_order.quantity == 100
    assert result1.status == "resting"

    result2 = engine.place_order("2", "AAPL", True, 150, 100)
    assert len(result2.trades) == 1
    assert result2.trades[0].maker_order_id == "1"
    assert result2.trades[0].taker_order_id == "2"
    assert result2.trades[0].price == 150
    assert result2.trades[0].quantity == 100
    assert result2.residual_order is None
    assert result2.status == "filled"

    assert not engine.get_asks_depth("AAPL")
    assert not engine.get_bids_depth("AAPL")


def test_partial_fill_multiple_resting_orders():
    engine = MatchingEngineV3()
    engine.place_order("1", "MSFT", False, 300, 50)
    result = engine.place_order("2", "MSFT", True, 300, 75)

    assert len(result.trades) == 1
    assert result.trades[0].quantity == 50
    assert result.residual_order is not None
    assert result.residual_order.quantity == 25

    bids = engine.get_bids_depth("MSFT")
    assert len(bids) == 1
    assert bids.get(300) == 25


def test_price_time_priority_ordering():
    engine = MatchingEngineV3()
    engine.place_order("1", "GOOG", False, 2800, 10)
    engine.place_order("2", "GOOG", False, 2790, 15)
    engine.place_order("3", "GOOG", False, 2800, 20)

    result = engine.place_order("4", "GOOG", True, 2800, 30)

    assert len(result.trades) == 3
    assert result.trades[0].maker_order_id == "2"
    assert result.trades[0].quantity == 15
    assert result.trades[0].price == 2790
    assert result.trades[1].maker_order_id == "1"
    assert result.trades[1].quantity == 10
    assert result.trades[1].price == 2800
    assert result.trades[2].maker_order_id == "3"
    assert result.trades[2].quantity == 5
    assert result.trades[2].price == 2800
    assert result.residual_order is None


def test_order_cancellation():
    engine = MatchingEngineV3()
    engine.place_order("1", "TSLA", True, 800, 50)
    engine.place_order("2", "TSLA", True, 800, 30)

    depth_before = engine.get_bids_depth("TSLA")
    assert depth_before.get(800) == 80

    assert engine.cancel_order("TSLA", "1") is True

    depth_after = engine.get_bids_depth("TSLA")
    assert depth_after.get(800) == 30

    assert engine.cancel_order("TSLA", "1") is False


def test_deterministic_sequence_ordering():
    engine = MatchingEngineV3()
    r1 = engine.place_order("1", "AMZN", True, 3300, 10)
    r2 = engine.place_order("2", "AMZN", True, 3300, 10)

    assert r1.residual_order.sequence_number == 1
    assert r2.residual_order.sequence_number == 2


# ---------- v2 parity: order validation ----------

def test_rejects_non_positive_price():
    engine = MatchingEngineV3()
    result = engine.place_order("1", "AAPL", True, 0, 100)

    assert result.status == "rejected"
    assert result.reject_reason == "non-positive price"
    assert result.residual_order is None
    assert engine.get_bids_depth("AAPL") == {}
    # A rejected order never reaches the book, so it cannot be cancelled.
    assert engine.cancel_order("AAPL", "1") is False


def test_rejects_non_positive_quantity():
    engine = MatchingEngineV3()
    result = engine.place_order("1", "AAPL", False, 150, -5)

    assert result.status == "rejected"
    assert result.reject_reason == "non-positive quantity"
    assert engine.get_asks_depth("AAPL") == {}


def test_rejects_duplicate_order_id():
    engine = MatchingEngineV3()
    first = engine.place_order("1", "AAPL", True, 150, 100)
    assert first.status == "resting"

    duplicate = engine.place_order("1", "AAPL", True, 155, 50)
    assert duplicate.status == "rejected"
    assert duplicate.reject_reason == "duplicate order id"

    # Book still holds exactly the first order.
    assert engine.get_bids_depth("AAPL") == {150: 100}


def test_rejections_are_logged_with_reason():
    engine = MatchingEngineV3()
    engine.place_order("1", "AAPL", True, 0, 100)

    assert len(engine.event_log) == 1
    event = engine.event_log[0]
    assert event["op"] == "place"
    assert event["accepted"] is False
    assert event["reason"] == "non-positive price"
    assert event["sequence"] == 1


# ---------- v2 parity: sequenced event log + replay ----------

def test_replay_reproduces_identical_book_state():
    engine = MatchingEngineV3()
    engine.place_order("1", "AAPL", False, 150, 100)
    engine.place_order("2", "AAPL", False, 151, 50)
    engine.place_order("3", "AAPL", True, 150, 40)   # matches 40 of order 1
    engine.place_order("4", "AAPL", True, 149, 200)  # rests
    engine.cancel_order("AAPL", "2")

    standby = MatchingEngineV3.replay(engine.event_log)

    assert standby.get_bids_depth("AAPL") == engine.get_bids_depth("AAPL")
    assert standby.get_asks_depth("AAPL") == engine.get_asks_depth("AAPL")
    assert standby.get_asks_depth("AAPL") == {150: 60}
    assert standby.get_bids_depth("AAPL") == {149: 200}


def test_replay_continues_sequencing_past_log_maximum():
    engine = MatchingEngineV3()
    engine.place_order("1", "AMZN", True, 3300, 10)
    engine.place_order("2", "AMZN", True, 3300, 10)
    max_logged = max(e["sequence"] for e in engine.event_log)

    standby = MatchingEngineV3.replay(engine.event_log)
    fresh = standby.place_order("3", "AMZN", True, 3300, 10)

    assert fresh.residual_order.sequence_number > max_logged
    # Same FIFO depth on both engines.
    assert standby.get_bids_depth("AMZN") == {3300: 30}


def test_replay_skips_rejected_and_failed_events():
    engine = MatchingEngineV3()
    engine.place_order("1", "TSLA", True, 0, 50)      # rejected
    engine.place_order("2", "TSLA", True, 800, 50)    # rests
    engine.cancel_order("TSLA", "nope")               # failed cancel
    engine.cancel_order("TSLA", "2")                  # successful cancel

    standby = MatchingEngineV3.replay(engine.event_log)

    assert standby.get_bids_depth("TSLA") == {}
    assert standby.get_bids_depth("TSLA") == engine.get_bids_depth("TSLA")


# ---------- v2 parity: slow-consumer-safe market data ----------

def test_slow_consumer_drops_are_counted_and_isolated():
    publisher = MarketDataPublisherV3()
    publisher.subscribe("fast", max_queue=10)
    publisher.subscribe("slow", max_queue=2)

    engine = MatchingEngineV3(publisher=publisher)
    # Three resting asks, then three buys -> 3 trades published.
    engine.place_order("s1", "AAPL", False, 150, 10)
    engine.place_order("s2", "AAPL", False, 151, 10)
    engine.place_order("s3", "AAPL", False, 152, 10)
    engine.place_order("b1", "AAPL", True, 152, 10)
    engine.place_order("b2", "AAPL", True, 152, 10)
    engine.place_order("b3", "AAPL", True, 152, 10)

    # Fast consumer drains everything: 3 trades.
    received = 0
    while publisher.poll("fast") is not None:
        received += 1
    assert received == 3

    # Slow consumer held only its first 2; the third was dropped for it only.
    assert publisher.pending("slow") == 2
    assert publisher.dropped("slow") == 1
    assert publisher.dropped("fast") == 0


# ---------- v3 item 1: FailoverSequencer (FOLLOW-UPS.md #3) ----------

def test_failover_combined_stream_is_gapless_and_dup_free():
    sequencer = FailoverSequencer()
    primary_emitted = [sequencer.primary_next() for _ in range(3)]

    # Crash: the applied high-water mark is the last primary number.
    sequencer.failover(high_water=primary_emitted[-1])
    standby_emitted = [sequencer.standby_next() for _ in range(3)]

    assert primary_emitted == [1, 2, 3]
    assert standby_emitted == [4, 5, 6]
    combined = primary_emitted + standby_emitted
    assert combined == list(range(1, 7)), "gapless and duplicate-free"
    assert sequencer.failovers == 1


def test_failover_fences_both_sides():
    sequencer = FailoverSequencer()

    # The standby cannot hand out numbers before promotion.
    with pytest.raises(SequencerFencedError):
        sequencer.standby_next()

    sequencer.primary_next()  # 1
    sequencer.failover(high_water=1)

    # The crashed primary stays fenced for good (a zombie primary must
    # never issue a duplicate sequence).
    with pytest.raises(SequencerFencedError):
        sequencer.primary_next()
    # A second failover is rejected.
    with pytest.raises(SequencerFencedError):
        sequencer.failover(high_water=1)

    assert sequencer.standby_next() == 2


# ---------- v3 item 2: integrity-checked hot standby ----------

def _traded_primary():
    """A primary with places, a match, a cancel and a rejection."""
    primary = MatchingEngineV3()
    primary.place_order("1", "AAPL", False, 150, 100)  # rests
    primary.place_order("2", "AAPL", False, 151, 50)   # rests
    primary.place_order("3", "AAPL", True, 150, 40)    # matches 40 of 1
    primary.place_order("bad", "AAPL", True, 0, 10)    # rejected
    primary.cancel_order("AAPL", "2")                  # success
    primary.cancel_order("AAPL", "nope")               # failed cancel
    return primary


def test_standby_apply_matches_primary_exactly():
    primary = _traded_primary()
    standby = StandbyMatchingEngine()
    standby.apply_stream(primary.event_log)

    assert standby.high_water == len(primary.event_log)
    assert standby.duplicates_skipped == 0
    assert standby.gaps_detected == 0
    assert standby.engine.state_fingerprint() == primary.state_fingerprint()
    # The mirrored log makes the standby a true hot standby.
    assert standby.engine.event_log == primary.event_log


def test_standby_preserves_original_sequence_numbers():
    primary = _traded_primary()
    standby = StandbyMatchingEngine()
    standby.apply_stream(primary.event_log)

    primary_orders = {o.order_id: o for o in
                      primary.order_books["AAPL"].resting_orders()}
    standby_orders = {o.order_id: o for o in
                      standby.engine.order_books["AAPL"].resting_orders()}
    assert set(standby_orders) == set(primary_orders)
    for order_id, order in standby_orders.items():
        assert order.sequence_number == primary_orders[order_id].sequence_number, \
            "no re-sequencing on the standby"


def test_standby_skips_duplicates_idempotently():
    primary = _traded_primary()
    standby = StandbyMatchingEngine()
    standby.apply_stream(primary.event_log)
    before = standby.engine.state_fingerprint()

    # Retransmit the whole stream plus one event twice more.
    standby.apply_stream(primary.event_log + primary.event_log[:2])

    assert standby.duplicates_skipped == len(primary.event_log) + 2
    assert standby.gaps_detected == 0
    assert standby.engine.state_fingerprint() == before


def test_standby_gap_stops_at_last_consistent_prefix():
    primary = _traded_primary()
    events = primary.event_log
    standby = StandbyMatchingEngine()
    # Drop event at index 2 (sequence 3): the stream jumps 2 -> 4.
    standby.apply_stream(events[:2] + events[3:])

    assert standby.gaps_detected == 1
    assert standby.high_water == 2
    # Only the first two events (two resting asks) are reflected.
    assert standby.engine.get_asks_depth("AAPL") == {150: 100, 151: 50}
    assert standby.engine.get_bids_depth("AAPL") == {}


def test_standby_recovers_after_retransmission():
    primary = _traded_primary()
    events = primary.event_log
    standby = StandbyMatchingEngine()
    # Loss: event 3 never arrives; the standby stops at the prefix.
    standby.apply_stream(events[:2] + events[3:])
    assert standby.gaps_detected == 1
    assert standby.high_water == 2

    # Recovery: a retransmission from the high-water mark resumes the
    # stream and the standby converges to the primary.
    standby.apply_stream(events[2:])

    assert standby.gaps_detected == 1  # unchanged
    assert standby.duplicates_skipped == 0
    assert standby.high_water == len(events)
    assert standby.engine.state_fingerprint() == primary.state_fingerprint()


def test_standby_rejected_events_advance_high_water():
    primary = _traded_primary()
    standby = StandbyMatchingEngine()
    standby.apply_stream(primary.event_log)

    # The rejected place (seq 4) and failed cancel (seq 6) never touched
    # the book but DID advance the high-water mark.
    assert standby.high_water == 6
    assert standby.engine.get_asks_depth("AAPL") == {150: 60}
    assert standby.engine.get_bids_depth("AAPL") == {}


# ---------- v3 item 3: snapshot + tail-replay reconciliation ----------

def test_snapshot_restore_without_rematching():
    primary = _traded_primary()
    snapshot = primary.snapshot()

    standby = MatchingEngineV3.reconcile(snapshot, [])

    assert standby.high_water == snapshot.high_water
    assert standby.engine.state_fingerprint() == primary.state_fingerprint()
    # Seen ids survive: a duplicate id against restored state rejects.
    result = standby.engine.place_order("1", "AAPL", True, 150, 10)
    assert result.status == "rejected"
    assert result.reject_reason == "duplicate order id"


def test_restore_preserves_price_time_priority():
    # Two resting asks at the same price: FIFO order must survive the
    # snapshot round-trip, provable by who a taker matches first.
    primary = MatchingEngineV3()
    primary.place_order("first", "AAPL", False, 150, 10)
    primary.place_order("second", "AAPL", False, 150, 10)

    standby = MatchingEngineV3.reconcile(primary.snapshot(), [])
    result = standby.engine.place_order("taker", "AAPL", True, 150, 15)

    assert [t.maker_order_id for t in result.trades] == ["first", "second"]
    assert result.trades[1].quantity == 5


def test_reconcile_snapshot_plus_tail_matches_primary():
    primary = MatchingEngineV3()
    primary.place_order("1", "AAPL", False, 150, 100)
    primary.place_order("2", "AAPL", False, 151, 50)
    midpoint = primary.snapshot()

    # The primary keeps trading after the snapshot.
    primary.place_order("3", "AAPL", True, 150, 40)
    primary.cancel_order("AAPL", "2")
    tail = primary.event_log[midpoint.high_water:]

    standby = MatchingEngineV3.reconcile(midpoint, tail)

    assert standby.gaps_detected == 0
    assert standby.duplicates_skipped == 0
    assert standby.engine.state_fingerprint() == primary.state_fingerprint()


def test_snapshot_during_inflight_place_excludes_it():
    """Round-2 review regression: the snapshot's high-water mark must be
    the highest FULLY APPLIED sequence, not the raw sequencer value. A
    snapshot taken while an order holds a sequence number but has not
    reached the book must not cover that order - otherwise reconcile
    idempotent-skips its event and loses the order for good."""
    engine = MatchingEngineV3()
    engine.place_order("s1", "X", False, 100, 5)  # sequence 1, resting

    captured = {}
    original_validate = engine._validate

    def probing_validate(order_id, price, quantity):
        # Mid-place of sequence 2: handed out, not yet applied.
        captured["snapshot"] = engine.snapshot()
        return original_validate(order_id, price, quantity)

    engine._validate = probing_validate
    engine.place_order("b1", "X", True, 99, 7)  # sequence 2
    del engine._validate

    snapshot = captured["snapshot"]
    assert snapshot.high_water == 1, "in-flight order not covered by the mark"
    assert [o[0] for o in snapshot.books["X"]] == ["s1"]

    # Reconcile against the FULL log recovers the in-flight order.
    standby = MatchingEngineV3.reconcile(snapshot, engine.event_log)
    assert standby.engine.state_fingerprint() == engine.state_fingerprint()
    restored = standby.engine.order_books["X"].resting_orders()
    assert {o.order_id for o in restored} == {"s1", "b1"}


def test_snapshot_high_water_covers_exactly_logged_prefix():
    """Without in-flight orders, the applied high-water mark equals the
    number of logged events, and a snapshot taken mid-stream reconciles
    with the tail to the primary's exact state (B's probe shape)."""
    primary = _traded_primary()
    # Snapshot after 3 logged events via a mid-place probe on a 7th op:
    # simpler - drive the same engine and snapshot between calls.
    snapshot = primary.snapshot()
    assert snapshot.high_water == len(primary.event_log) == 6

    standby = MatchingEngineV3.reconcile(snapshot, primary.event_log)
    # Every event is at or below the mark: all idempotent skips, and the
    # restored books still match exactly (no double application).
    assert standby.duplicates_skipped == 6
    assert standby.gaps_detected == 0
    assert standby.engine.state_fingerprint() == primary.state_fingerprint()


def test_reconcile_tail_gap_is_counted_not_hidden():
    primary = _traded_primary()
    # Build the midpoint state through a standby (replay() re-sequences
    # by design; a standby preserves sequence numbers and high_water).
    mid = StandbyMatchingEngine()
    mid.apply_stream(primary.event_log[:2])
    snapshot = mid.engine.snapshot()
    assert snapshot.high_water == 2

    # Tail missing one event: reconcile must surface the gap.
    tail = primary.event_log[2:]
    standby = MatchingEngineV3.reconcile(snapshot, tail[:1] + tail[2:])

    assert standby.gaps_detected == 1
    assert standby.engine.state_fingerprint() != primary.state_fingerprint()


def test_snapshot_cross_symbol_inflight_reconciles_without_duplicates():
    """Reviewer B round-2 probe: a snapshot's books may hold effects of
    events ABOVE its applied high-water (another symbol finished first);
    the standby skips re-applying them via the seen-order-id check, and
    the reconcile tail must be sequence-ordered."""
    engine = MatchingEngineV3()
    captured = {}
    original_validate = engine._validate

    def probe(order_id, price, quantity):
        if order_id == "A" and "snap" not in captured:
            engine.place_order("B", "Y", True, 50, 3)  # completes fully, seq 2
            captured["snap"] = engine.snapshot()
        return original_validate(order_id, price, quantity)

    engine._validate = probe
    engine.place_order("A", "X", True, 100, 1)  # seq 1, snapshot mid-place

    snap = captured["snap"]
    assert snap.high_water == 0
    assert tuple(snap.books.keys()) == ("Y",)
    assert snap.books["Y"][0][0] == "B"

    # The concurrent event log is completion-ordered ([B(2), A(1)]);
    # reconcile takes the tail in sequence order.
    by_sequence = sorted(engine.event_log, key=lambda e: e["sequence"])
    standby = MatchingEngineV3.reconcile(snap, by_sequence)
    assert standby.duplicates_skipped == 1
    assert standby.gaps_detected == 0
    assert standby.engine.state_fingerprint() == engine.state_fingerprint()

    # Feeding the raw completion-ordered log surfaces a gap, not corruption.
    raw = MatchingEngineV3.reconcile(snap, list(engine.event_log))
    assert raw.gaps_detected == 1
