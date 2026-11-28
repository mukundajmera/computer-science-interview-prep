package v3_optimized;

import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Hot standby (FOLLOW-UPS.md interviewer probe: the standby is already
 * processing the same input sequence): applies the primary's sequenced
 * event stream with integrity checks instead of re-matching blindly.
 *
 * Events are applied in ARRIVAL order against the high-water mark:
 *   sequence <= highWater: idempotent duplicate (skipped, counted) -
 *     retransmission must not double-apply.
 *   sequence == highWater + 1: applied.
 *   sequence >  highWater + 1: gap (counted, NOT applied) - the book
 *     stays at the last consistent prefix and the rest of the batch is
 *     left unapplied. Streams are ordered, so a gap means LOSS, not
 *     reordering; recovery is retransmission (or a fresh snapshot), and
 *     a later applyStream call with the missing events resumes cleanly.
 * Rejected places and failed cancels never touched the primary's book,
 * but the primary DID sequence them, so they advance the high-water
 * mark here. Resting orders keep their original sequence numbers, so
 * the standby's book is price-time identical to the primary's - which
 * is exactly what the probe's answer requires.
 */
public class StandbyMatchingEngine {
    private final MatchingEngine engine = new MatchingEngine();
    private long highWater = 0;
    private long duplicatesSkipped = 0;
    private long gapsDetected = 0;

    public MatchingEngine engine() {
        return engine;
    }

    public long getHighWater() {
        return highWater;
    }

    public long getDuplicatesSkipped() {
        return duplicatesSkipped;
    }

    public long getGapsDetected() {
        return gapsDetected;
    }

    /**
     * Install a snapshot as the standby's starting state: books are
     * rebuilt by re-inserting resting orders (no matching), seen ids
     * and the high-water mark come along.
     */
    public void loadSnapshot(EngineSnapshot snapshot) {
        for (Map.Entry<String, List<Order>> entry : snapshot.books.entrySet()) {
            String symbol = entry.getKey();
            ReentrantLock lock = engine.getLock(symbol);
            lock.lock();
            try {
                OrderBook book = engine.getOrderBook(symbol);
                for (Order snapshotOrder : entry.getValue()) {
                    // Copy again: the snapshot's orders must never alias
                    // two different live books.
                    book.restoreResting(new Order(snapshotOrder.orderId, symbol,
                            snapshotOrder.isBuy, snapshotOrder.price,
                            snapshotOrder.quantity, snapshotOrder.sequenceNumber));
                }
            } finally {
                lock.unlock();
            }
        }
        engine.seenOrderIds().addAll(snapshot.seenOrderIds);
        engine.resetAppliedHighWater(snapshot.highWater);
        this.highWater = snapshot.highWater;
        engine.sequencer().advanceTo(snapshot.highWater);
    }

    public void applyStream(List<EventLog.Event> events) {
        for (EventLog.Event event : events) {
            if (event.sequence <= highWater) {
                // Retransmission: already reflected in the book.
                duplicatesSkipped++;
                continue;
            }
            if (event.sequence != highWater + 1) {
                // Missing predecessors: refuse to skip ahead of the gap.
                // The rest of this batch is past the gap too; stop here.
                gapsDetected++;
                return;
            }
            if (!apply(event)) {
                // Idempotent duplicate: the snapshot's books legitimately
                // contain effects of events ABOVE its applied high-water
                // (another symbol completed first), so an accepted place
                // whose order id is already known is skipped, counted.
                duplicatesSkipped++;
            }
            engine.logEvent(event);  // same funnel: applied mark advances
            highWater = event.sequence;
            engine.sequencer().advanceTo(event.sequence);
        }
    }

    // Events must arrive in SEQUENCE order - a concurrent primary's
    // event log is in completion order, so sort by sequence before
    // replaying it. Returns false when skipped as an idempotent
    // duplicate (accepted place with an already-seen order id).
    private boolean apply(EventLog.Event event) {
        if ("place".equals(event.op) && event.accepted) {
            if (engine.seenOrderIds().contains(event.orderId)) {
                return false;
            }
            // Original sequence number preserved - no re-sequencing.
            Order order = new Order(event.orderId, event.symbol, event.isBuy,
                    event.price, event.quantity, event.sequence);
            ReentrantLock lock = engine.getLock(event.symbol);
            lock.lock();
            try {
                OrderBook book = engine.getOrderBook(event.symbol);
                book.processOrder(order);
                engine.seenOrderIds().add(event.orderId);
            } finally {
                lock.unlock();
            }
            return true;
        } else if ("cancel".equals(event.op) && event.accepted) {
            ReentrantLock lock = engine.getLock(event.symbol);
            lock.lock();
            try {
                OrderBook book = engine.peekOrderBook(event.symbol);
                if (book != null) {
                    book.cancelOrder(event.orderId);
                }
            } finally {
                lock.unlock();
            }
        }
        // Rejected places / failed cancels never touched the book; only
        // the high-water mark moves (handled by applyStream).
        return true;
    }
}
