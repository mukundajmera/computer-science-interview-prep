package tests;

import org.junit.jupiter.api.Test;
import v3_optimized.EngineSnapshot;
import v3_optimized.EventLog;
import v3_optimized.FailoverSequencer;
import v3_optimized.MarketDataPublisher;
import v3_optimized.MatchingEngine;
import v3_optimized.Order;
import v3_optimized.OrderBook;
import v3_optimized.StandbyMatchingEngine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class MatchingEngineV3Test {

    // ---------- v1 parity: every v1 behavior still holds on the v3 track ----------

    @Test
    public void testFullMatchBuyAndSellAtSamePrice() {
        MatchingEngine engine = new MatchingEngine();
        OrderBook.MatchResult result1 = engine.placeOrder("1", "AAPL", false, 150, 100);
        assertTrue(result1.trades.isEmpty());
        assertNotNull(result1.residualOrder);
        assertEquals(100, result1.residualOrder.quantity);
        assertEquals("resting", result1.status);

        OrderBook.MatchResult result2 = engine.placeOrder("2", "AAPL", true, 150, 100);
        assertEquals(1, result2.trades.size());
        assertEquals("1", result2.trades.get(0).makerOrderId);
        assertEquals("2", result2.trades.get(0).takerOrderId);
        assertEquals(150, result2.trades.get(0).price);
        assertEquals(100, result2.trades.get(0).quantity);
        assertNull(result2.residualOrder);
        assertEquals("filled", result2.status);

        assertTrue(engine.getAsksDepth("AAPL").isEmpty());
        assertTrue(engine.getBidsDepth("AAPL").isEmpty());
    }

    @Test
    public void testPartialFillAndResidualQueued() {
        MatchingEngine engine = new MatchingEngine();
        engine.placeOrder("1", "MSFT", false, 300, 50);
        OrderBook.MatchResult result = engine.placeOrder("2", "MSFT", true, 300, 75);

        assertEquals(1, result.trades.size());
        assertEquals(50, result.trades.get(0).quantity);
        assertNotNull(result.residualOrder);
        assertEquals(25, result.residualOrder.quantity);

        Map<Long, Long> bids = engine.getBidsDepth("MSFT");
        assertEquals(1, bids.size());
        assertEquals(25, bids.get(300L));
    }

    @Test
    public void testPriceTimePriorityFifoExecution() {
        MatchingEngine engine = new MatchingEngine();
        engine.placeOrder("1", "GOOG", false, 2800, 10);
        engine.placeOrder("2", "GOOG", false, 2790, 15);
        engine.placeOrder("3", "GOOG", false, 2800, 20);

        OrderBook.MatchResult result = engine.placeOrder("4", "GOOG", true, 2800, 30);

        assertEquals(3, result.trades.size());
        assertEquals("2", result.trades.get(0).makerOrderId);
        assertEquals(15, result.trades.get(0).quantity);
        assertEquals(2790, result.trades.get(0).price);
        assertEquals("1", result.trades.get(1).makerOrderId);
        assertEquals(10, result.trades.get(1).quantity);
        assertEquals(2800, result.trades.get(1).price);
        assertEquals("3", result.trades.get(2).makerOrderId);
        assertEquals(5, result.trades.get(2).quantity);
        assertEquals(2800, result.trades.get(2).price);
        assertNull(result.residualOrder);
    }

    @Test
    public void testCancelOrderRemovesFromBook() {
        MatchingEngine engine = new MatchingEngine();
        engine.placeOrder("1", "TSLA", true, 800, 50);
        engine.placeOrder("2", "TSLA", true, 800, 30);

        Map<Long, Long> depthBefore = engine.getBidsDepth("TSLA");
        assertEquals(80, depthBefore.get(800L));

        assertTrue(engine.cancelOrder("TSLA", "1"));

        Map<Long, Long> depthAfter = engine.getBidsDepth("TSLA");
        assertEquals(30, depthAfter.get(800L));

        assertFalse(engine.cancelOrder("TSLA", "1"));
    }

    @Test
    public void testDeterministicSequencerReplay() {
        MatchingEngine engine = new MatchingEngine();
        OrderBook.MatchResult r1 = engine.placeOrder("1", "AMZN", true, 3300, 10);
        OrderBook.MatchResult r2 = engine.placeOrder("2", "AMZN", true, 3300, 10);

        assertEquals(1, r1.residualOrder.sequenceNumber);
        assertEquals(2, r2.residualOrder.sequenceNumber);
    }

    // ---------- v2 parity: order validation ----------

    @Test
    public void testRejectsNonPositivePrice() {
        MatchingEngine engine = new MatchingEngine();
        OrderBook.MatchResult result = engine.placeOrder("1", "AAPL", true, 0, 100);

        assertEquals("rejected", result.status);
        assertEquals("non-positive price", result.rejectReason);
        assertNull(result.residualOrder);
        assertTrue(engine.getBidsDepth("AAPL").isEmpty());
        // A rejected order never reaches the book, so it cannot be cancelled.
        assertFalse(engine.cancelOrder("AAPL", "1"));
    }

    @Test
    public void testRejectsNonPositiveQuantity() {
        MatchingEngine engine = new MatchingEngine();
        OrderBook.MatchResult result = engine.placeOrder("1", "AAPL", false, 150, -5);

        assertEquals("rejected", result.status);
        assertEquals("non-positive quantity", result.rejectReason);
        assertTrue(engine.getAsksDepth("AAPL").isEmpty());
    }

    @Test
    public void testRejectsDuplicateOrderId() {
        MatchingEngine engine = new MatchingEngine();
        OrderBook.MatchResult first = engine.placeOrder("1", "AAPL", true, 150, 100);
        assertEquals("resting", first.status);

        OrderBook.MatchResult duplicate = engine.placeOrder("1", "AAPL", true, 155, 50);
        assertEquals("rejected", duplicate.status);
        assertEquals("duplicate order id", duplicate.rejectReason);

        // Book still holds exactly the first order.
        assertEquals(100, engine.getBidsDepth("AAPL").get(150L));
        assertEquals(1, engine.getBidsDepth("AAPL").size());
    }

    @Test
    public void testRejectionsAreLoggedWithReason() {
        MatchingEngine engine = new MatchingEngine();
        engine.placeOrder("1", "AAPL", true, 0, 100);

        List<EventLog.Event> events = engine.getEventLog().events();
        assertEquals(1, events.size());
        EventLog.Event event = events.get(0);
        assertEquals("place", event.op);
        assertFalse(event.accepted);
        assertEquals("non-positive price", event.reason);
        assertEquals(1, event.sequence);
    }

    // ---------- v2 parity: sequenced event log + replay ----------

    @Test
    public void testReplayReproducesIdenticalBookState() {
        MatchingEngine engine = new MatchingEngine();
        engine.placeOrder("1", "AAPL", false, 150, 100);
        engine.placeOrder("2", "AAPL", false, 151, 50);
        engine.placeOrder("3", "AAPL", true, 150, 40);   // matches 40 of order 1
        engine.placeOrder("4", "AAPL", true, 149, 200);  // rests
        engine.cancelOrder("AAPL", "2");

        MatchingEngine standby = MatchingEngine.replay(engine.getEventLog().events());

        assertEquals(engine.getBidsDepth("AAPL"), standby.getBidsDepth("AAPL"));
        assertEquals(engine.getAsksDepth("AAPL"), standby.getAsksDepth("AAPL"));
        assertEquals(60, standby.getAsksDepth("AAPL").get(150L));
        assertEquals(1, standby.getAsksDepth("AAPL").size());
        assertEquals(200, standby.getBidsDepth("AAPL").get(149L));
        assertEquals(1, standby.getBidsDepth("AAPL").size());
    }

    @Test
    public void testReplayContinuesSequencingPastLogMaximum() {
        MatchingEngine engine = new MatchingEngine();
        engine.placeOrder("1", "AMZN", true, 3300, 10);
        engine.placeOrder("2", "AMZN", true, 3300, 10);
        long maxLogged = engine.getEventLog().events().stream()
                .mapToLong(e -> e.sequence).max().orElse(0);

        MatchingEngine standby = MatchingEngine.replay(engine.getEventLog().events());
        OrderBook.MatchResult fresh = standby.placeOrder("3", "AMZN", true, 3300, 10);

        assertTrue(fresh.residualOrder.sequenceNumber > maxLogged);
        // Same FIFO depth on both engines.
        assertEquals(30, standby.getBidsDepth("AMZN").get(3300L));
        assertEquals(1, standby.getBidsDepth("AMZN").size());
    }

    @Test
    public void testReplaySkipsRejectedAndFailedEvents() {
        MatchingEngine engine = new MatchingEngine();
        engine.placeOrder("1", "TSLA", true, 0, 50);      // rejected
        engine.placeOrder("2", "TSLA", true, 800, 50);    // rests
        engine.cancelOrder("TSLA", "nope");               // failed cancel
        engine.cancelOrder("TSLA", "2");                  // successful cancel

        MatchingEngine standby = MatchingEngine.replay(engine.getEventLog().events());

        assertTrue(standby.getBidsDepth("TSLA").isEmpty());
        assertEquals(engine.getBidsDepth("TSLA"), standby.getBidsDepth("TSLA"));
    }

    // ---------- v2 parity: slow-consumer-safe market data ----------

    @Test
    public void testSlowConsumerDropsAreCountedAndIsolated() {
        MarketDataPublisher publisher = new MarketDataPublisher();
        publisher.subscribe("fast", 10);
        publisher.subscribe("slow", 2);

        MatchingEngine engine = new MatchingEngine();
        engine.setMarketDataPublisher(publisher);
        // Three resting asks, then three buys -> 3 trades published.
        engine.placeOrder("s1", "AAPL", false, 150, 10);
        engine.placeOrder("s2", "AAPL", false, 151, 10);
        engine.placeOrder("s3", "AAPL", false, 152, 10);
        engine.placeOrder("b1", "AAPL", true, 152, 10);
        engine.placeOrder("b2", "AAPL", true, 152, 10);
        engine.placeOrder("b3", "AAPL", true, 152, 10);

        // Fast consumer drains everything: 3 trades.
        int received = 0;
        while (publisher.poll("fast") != null) {
            received++;
        }
        assertEquals(3, received);

        // Slow consumer held only its first 2; the third was dropped for it only.
        assertEquals(2, publisher.pending("slow"));
        assertEquals(1, publisher.dropped("slow"));
        assertEquals(0, publisher.dropped("fast"));
    }

    // ---------- v3 item 1: FailoverSequencer (FOLLOW-UPS.md #3) ----------

    @Test
    public void testFailoverCombinedStreamIsGaplessAndDupFree() {
        FailoverSequencer sequencer = new FailoverSequencer(0);
        List<Long> primaryEmitted = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            primaryEmitted.add(sequencer.primaryNext());
        }

        // Crash: the applied high-water mark is the last primary number.
        sequencer.failover(primaryEmitted.get(primaryEmitted.size() - 1));
        List<Long> standbyEmitted = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            standbyEmitted.add(sequencer.standbyNext());
        }

        assertEquals(Arrays.asList(1L, 2L, 3L), primaryEmitted);
        assertEquals(Arrays.asList(4L, 5L, 6L), standbyEmitted);
        List<Long> combined = new ArrayList<>(primaryEmitted);
        combined.addAll(standbyEmitted);
        assertEquals(Arrays.asList(1L, 2L, 3L, 4L, 5L, 6L), combined,
                "gapless and duplicate-free");
        assertEquals(1, sequencer.getFailovers());
    }

    @Test
    public void testFailoverFencesBothSides() {
        FailoverSequencer sequencer = new FailoverSequencer(0);

        // The standby cannot hand out numbers before promotion.
        assertThrows(FailoverSequencer.SequencerFencedException.class,
                sequencer::standbyNext);

        sequencer.primaryNext();  // 1
        sequencer.failover(1);

        // The crashed primary stays fenced for good (a zombie primary
        // must never issue a duplicate sequence).
        assertThrows(FailoverSequencer.SequencerFencedException.class,
                sequencer::primaryNext);
        // A second failover is rejected.
        assertThrows(FailoverSequencer.SequencerFencedException.class,
                () -> sequencer.failover(1));

        assertEquals(2, sequencer.standbyNext());
    }

    // ---------- v3 item 2: integrity-checked hot standby ----------

    /** A primary with places, a match, a cancel and a rejection. */
    private static MatchingEngine tradedPrimary() {
        MatchingEngine primary = new MatchingEngine();
        primary.placeOrder("1", "AAPL", false, 150, 100);  // rests
        primary.placeOrder("2", "AAPL", false, 151, 50);   // rests
        primary.placeOrder("3", "AAPL", true, 150, 40);    // matches 40 of 1
        primary.placeOrder("bad", "AAPL", true, 0, 10);    // rejected
        primary.cancelOrder("AAPL", "2");                  // success
        primary.cancelOrder("AAPL", "nope");               // failed cancel
        return primary;
    }

    @Test
    public void testStandbyApplyMatchesPrimaryExactly() {
        MatchingEngine primary = tradedPrimary();
        StandbyMatchingEngine standby = new StandbyMatchingEngine();
        standby.applyStream(primary.getEventLog().events());

        assertEquals(primary.getEventLog().events().size(), standby.getHighWater());
        assertEquals(0, standby.getDuplicatesSkipped());
        assertEquals(0, standby.getGapsDetected());
        assertEquals(primary.stateFingerprint(), standby.engine().stateFingerprint());
        // The mirrored log makes the standby a true hot standby.
        assertEquals(primary.getEventLog().events().size(),
                standby.engine().getEventLog().events().size());
    }

    @Test
    public void testStandbyPreservesOriginalSequenceNumbers() {
        MatchingEngine primary = tradedPrimary();
        StandbyMatchingEngine standby = new StandbyMatchingEngine();
        standby.applyStream(primary.getEventLog().events());

        java.util.Map<String, Long> primarySeqs = new java.util.HashMap<>();
        for (Order o : restingOrders(primary, "AAPL")) {
            primarySeqs.put(o.orderId, o.sequenceNumber);
        }
        List<Order> standbyOrders = restingOrders(standby.engine(), "AAPL");
        assertEquals(primarySeqs.keySet(),
                standbyOrders.stream().map(o -> o.orderId)
                        .collect(java.util.stream.Collectors.toSet()));
        for (Order o : standbyOrders) {
            assertEquals(primarySeqs.get(o.orderId).longValue(), o.sequenceNumber,
                    "no re-sequencing on the standby");
        }
    }

    /** Resting orders of one symbol via the public snapshot. */
    private static List<Order> restingOrders(MatchingEngine engine, String symbol) {
        List<Order> orders = engine.snapshot().books.get(symbol);
        return orders != null ? orders : new ArrayList<>();
    }

    @Test
    public void testStandbySkipsDuplicatesIdempotently() {
        MatchingEngine primary = tradedPrimary();
        StandbyMatchingEngine standby = new StandbyMatchingEngine();
        List<EventLog.Event> events = primary.getEventLog().events();
        standby.applyStream(events);
        List<String> before = standby.engine().stateFingerprint();

        // Retransmit the whole stream plus one event twice more.
        List<EventLog.Event> retransmission = new ArrayList<>(events);
        retransmission.add(events.get(0));
        retransmission.add(events.get(1));
        standby.applyStream(retransmission);

        assertEquals(events.size() + 2, standby.getDuplicatesSkipped());
        assertEquals(0, standby.getGapsDetected());
        assertEquals(before, standby.engine().stateFingerprint());
    }

    @Test
    public void testStandbyGapStopsAtLastConsistentPrefix() {
        MatchingEngine primary = tradedPrimary();
        List<EventLog.Event> events = primary.getEventLog().events();
        StandbyMatchingEngine standby = new StandbyMatchingEngine();
        // Drop event at index 2 (sequence 3): the stream jumps 2 -> 4.
        List<EventLog.Event> broken = new ArrayList<>(events.subList(0, 2));
        broken.addAll(events.subList(3, events.size()));
        standby.applyStream(broken);

        assertEquals(1, standby.getGapsDetected());
        assertEquals(2, standby.getHighWater());
        // Only the first two events (two resting asks) are reflected.
        assertEquals(100, standby.engine().getAsksDepth("AAPL").get(150L));
        assertEquals(50, standby.engine().getAsksDepth("AAPL").get(151L));
        assertEquals(2, standby.engine().getAsksDepth("AAPL").size());
        assertTrue(standby.engine().getBidsDepth("AAPL").isEmpty());
    }

    @Test
    public void testStandbyRecoversAfterRetransmission() {
        MatchingEngine primary = tradedPrimary();
        List<EventLog.Event> events = primary.getEventLog().events();
        StandbyMatchingEngine standby = new StandbyMatchingEngine();
        // Loss: event 3 never arrives; the standby stops at the prefix.
        List<EventLog.Event> broken = new ArrayList<>(events.subList(0, 2));
        broken.addAll(events.subList(3, events.size()));
        standby.applyStream(broken);
        assertEquals(1, standby.getGapsDetected());
        assertEquals(2, standby.getHighWater());

        // Recovery: a retransmission from the high-water mark resumes
        // the stream and the standby converges to the primary.
        standby.applyStream(events.subList(2, events.size()));

        assertEquals(1, standby.getGapsDetected());  // unchanged
        assertEquals(0, standby.getDuplicatesSkipped());
        assertEquals(events.size(), standby.getHighWater());
        assertEquals(primary.stateFingerprint(), standby.engine().stateFingerprint());
    }

    @Test
    public void testStandbyRejectedEventsAdvanceHighWater() {
        MatchingEngine primary = tradedPrimary();
        StandbyMatchingEngine standby = new StandbyMatchingEngine();
        standby.applyStream(primary.getEventLog().events());

        // The rejected place (seq 4) and failed cancel (seq 6) never
        // touched the book but DID advance the high-water mark.
        assertEquals(6, standby.getHighWater());
        assertEquals(60, standby.engine().getAsksDepth("AAPL").get(150L));
        assertEquals(1, standby.engine().getAsksDepth("AAPL").size());
        assertTrue(standby.engine().getBidsDepth("AAPL").isEmpty());
    }

    // ---------- v3 item 3: snapshot + tail-replay reconciliation ----------

    @Test
    public void testSnapshotRestoreWithoutRematching() {
        MatchingEngine primary = tradedPrimary();
        EngineSnapshot snapshot = primary.snapshot();

        StandbyMatchingEngine standby = MatchingEngine.reconcile(snapshot,
                new ArrayList<>());

        assertEquals(snapshot.highWater, standby.getHighWater());
        assertEquals(primary.stateFingerprint(), standby.engine().stateFingerprint());
        // Seen ids survive: a duplicate id against restored state rejects.
        OrderBook.MatchResult result = standby.engine().placeOrder("1", "AAPL", true, 150, 10);
        assertEquals("rejected", result.status);
        assertEquals("duplicate order id", result.rejectReason);
    }

    @Test
    public void testRestorePreservesPriceTimePriority() {
        // Two resting asks at the same price: FIFO order must survive
        // the snapshot round-trip, provable by who a taker matches first.
        MatchingEngine primary = new MatchingEngine();
        primary.placeOrder("first", "AAPL", false, 150, 10);
        primary.placeOrder("second", "AAPL", false, 150, 10);

        StandbyMatchingEngine standby = MatchingEngine.reconcile(primary.snapshot(),
                new ArrayList<>());
        OrderBook.MatchResult result = standby.engine().placeOrder("taker", "AAPL", true, 150, 15);

        assertEquals(2, result.trades.size());
        assertEquals("first", result.trades.get(0).makerOrderId);
        assertEquals("second", result.trades.get(1).makerOrderId);
        assertEquals(5, result.trades.get(1).quantity);
    }

    @Test
    public void testReconcileSnapshotPlusTailMatchesPrimary() {
        MatchingEngine primary = new MatchingEngine();
        primary.placeOrder("1", "AAPL", false, 150, 100);
        primary.placeOrder("2", "AAPL", false, 151, 50);
        EngineSnapshot midpoint = primary.snapshot();

        // The primary keeps trading after the snapshot.
        primary.placeOrder("3", "AAPL", true, 150, 40);
        primary.cancelOrder("AAPL", "2");
        List<EventLog.Event> tail = primary.getEventLog().events()
                .subList((int) midpoint.highWater, primary.getEventLog().events().size());

        StandbyMatchingEngine standby = MatchingEngine.reconcile(midpoint, tail);

        assertEquals(0, standby.getGapsDetected());
        assertEquals(0, standby.getDuplicatesSkipped());
        assertEquals(primary.stateFingerprint(), standby.engine().stateFingerprint());
    }

    @Test
    public void testReconcileTailGapIsCountedNotHidden() {
        MatchingEngine primary = tradedPrimary();
        List<EventLog.Event> events = primary.getEventLog().events();
        // Build the midpoint state through a standby (replay()
        // re-sequences by design; a standby preserves sequence numbers
        // and highWater).
        StandbyMatchingEngine mid = new StandbyMatchingEngine();
        mid.applyStream(events.subList(0, 2));
        EngineSnapshot snapshot = mid.engine().snapshot();
        assertEquals(2, snapshot.highWater);

        // Tail missing one event: reconcile must surface the gap.
        List<EventLog.Event> tail = new ArrayList<>(events.subList(2, events.size()));
        tail.remove(1);  // drop sequence 4
        StandbyMatchingEngine standby = MatchingEngine.reconcile(snapshot, tail);

        assertEquals(1, standby.getGapsDetected());
        assertNotEquals(primary.stateFingerprint(), standby.engine().stateFingerprint());
    }

    // ---------- round-2 regression tests (reviewer findings) ----------

    /** Reviewer B probe: a snapshot taken mid-place must not cover the
     * in-flight order - reconcile from the full log recovers it. */
    @Test
    public void testSnapshotDuringInflightPlaceExcludesIt() {
        final EngineSnapshot[] captured = new EngineSnapshot[1];
        MatchingEngine engine = new MatchingEngine() {
            @Override
            protected String validate(String orderId, long price, long quantity) {
                if (orderId.equals("b1")) {
                    captured[0] = snapshot();  // seq handed out, not yet applied
                }
                return super.validate(orderId, price, quantity);
            }
        };
        engine.placeOrder("s1", "AAPL", false, 100, 5);
        engine.placeOrder("b1", "AAPL", true, 99, 7);

        EngineSnapshot snap = captured[0];
        assertEquals(1, snap.highWater);
        assertEquals(1, snap.books.size());
        assertEquals("s1", snap.books.get("AAPL").get(0).orderId);

        StandbyMatchingEngine standby =
                MatchingEngine.reconcile(snap, engine.getEventLog().events());
        assertEquals(1, standby.getDuplicatesSkipped());
        assertEquals(0, standby.getGapsDetected());
        assertEquals(engine.stateFingerprint(), standby.engine().stateFingerprint());
    }

    /** The applied high-water mark covers exactly the logged prefix:
     * reconcile with the full log skips every event as a duplicate and
     * reproduces the primary state. */
    @Test
    public void testSnapshotHighWaterCoversExactlyLoggedPrefix() {
        MatchingEngine primary = tradedPrimary();
        List<EventLog.Event> events = primary.getEventLog().events();
        EngineSnapshot snapshot = primary.snapshot();
        assertEquals(events.size(), snapshot.highWater);

        StandbyMatchingEngine standby = MatchingEngine.reconcile(snapshot, events);
        assertEquals(events.size(), standby.getDuplicatesSkipped());
        assertEquals(0, standby.getGapsDetected());
        assertEquals(primary.stateFingerprint(), standby.engine().stateFingerprint());
    }

    /** Reviewer A class guard (Java side): concurrent writers and
     * snapshotters must complete without deadlock. */
    @Test
    public void testConcurrentWritesAndSnapshotsComplete() throws Exception {
        final MatchingEngine engine = new MatchingEngine();
        final String[] symbols = {"A", "B", "C"};
        Thread writer = new Thread(() -> {
            for (int i = 0; i < 2000; i++) {
                String sym = symbols[i % 3];
                engine.placeOrder("w" + i, sym, i % 2 == 0, 100 + (i % 5), 1);
                if (i % 3 == 0) {
                    engine.cancelOrder(sym, "w" + i);
                }
            }
        });
        Thread snapshotter = new Thread(() -> {
            for (int i = 0; i < 2000; i++) {
                engine.snapshot();
                engine.stateFingerprint();
            }
        });
        writer.start();
        snapshotter.start();
        writer.join(20000);
        snapshotter.join(20000);
        assertFalse(writer.isAlive(), "writer deadlocked");
        assertFalse(snapshotter.isAlive(), "snapshotter deadlocked");
    }

    /** Reviewer B round-2 probe: a snapshot's books may hold effects of
     * events ABOVE its applied high-water (another symbol finished
     * first); the standby skips re-applying them via the seen-order-id
     * check, and the reconcile tail must be sequence-ordered. */
    @Test
    public void testSnapshotCrossSymbolInflightReconcilesWithoutDuplicates() {
        final EngineSnapshot[] captured = new EngineSnapshot[1];
        final MatchingEngine[] self = new MatchingEngine[1];
        MatchingEngine engine = new MatchingEngine() {
            @Override
            protected String validate(String orderId, long price, long quantity) {
                if (orderId.equals("A") && captured[0] == null) {
                    self[0].placeOrder("B", "Y", true, 50, 3);  // completes, seq 2
                    captured[0] = self[0].snapshot();
                }
                return super.validate(orderId, price, quantity);
            }
        };
        self[0] = engine;
        engine.placeOrder("A", "X", true, 100, 1);  // seq 1, snapshot mid-place

        EngineSnapshot snap = captured[0];
        assertEquals(0, snap.highWater);
        assertEquals(1, snap.books.size());
        assertEquals("B", snap.books.get("Y").get(0).orderId);

        // The concurrent event log is completion-ordered ([B(2), A(1)]);
        // reconcile takes the tail in sequence order.
        List<EventLog.Event> bySequence = new ArrayList<>(engine.getEventLog().events());
        bySequence.sort(Comparator.comparingLong(e -> e.sequence));
        StandbyMatchingEngine standby = MatchingEngine.reconcile(snap, bySequence);
        assertEquals(1, standby.getDuplicatesSkipped());
        assertEquals(0, standby.getGapsDetected());
        assertEquals(engine.stateFingerprint(), standby.engine().stateFingerprint());

        // Feeding the raw completion-ordered log surfaces a gap, not corruption.
        StandbyMatchingEngine raw = MatchingEngine.reconcile(snap, engine.getEventLog().events());
        assertEquals(1, raw.getGapsDetected());
    }
}
