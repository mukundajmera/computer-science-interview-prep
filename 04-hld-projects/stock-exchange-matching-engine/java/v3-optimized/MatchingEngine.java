package v3_optimized;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * v3-optimized matching engine. Matching behavior is identical to v1/v2
 * (byte parity: price-time priority, same validation, same log shape);
 * the v3 step-ups close the gaps the project's own docs call out:
 *
 * 1. Highly available sequencing (FOLLOW-UPS.md #3): see
 *    FailoverSequencer - primary/standby pair, fencing both directions,
 *    gapless/duplicate-free combined stream, failovers counted.
 * 2. Integrity-checked hot standby (the FOLLOW-UPS.md interviewer
 *    probe): see StandbyMatchingEngine - arrival-order apply with
 *    high-water-mark duplicate/gap detection, rejected/failed events
 *    still advance the mark, original sequence numbers preserved.
 * 3. Snapshot + tail-replay reconciliation (FOLLOW-UPS.md #2 without
 *    re-matching the whole day): snapshot() captures the APPLIED
 *    high-water mark (highest fully logged sequence, not the raw
 *    sequencer value, which runs ahead of in-flight orders), seen ids
 *    and every resting order in price-time order;
 *    reconcile(snapshot, tail) rebuilds books via
 *    OrderBook.restoreResting (no matching) and applies only the tail
 *    through the standby path; stateFingerprint() is a deterministic
 *    equality token so reconciliation VERIFIES the result.
 *
 * Threading matches v2: ConcurrentHashMap books/locks, per-symbol
 * ReentrantLocks, AtomicLong sequencer, EventLog's CopyOnWriteArrayList.
 */
public class MatchingEngine {
    private final ConcurrentHashMap<String, OrderBook> orderBooks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ReentrantLock> symbolLocks = new ConcurrentHashMap<>();
    private final Sequencer sequencer;
    private final EventLog eventLog = new EventLog();
    private final Set<String> seenOrderIds = ConcurrentHashMap.newKeySet();
    private MarketDataPublisher publisher;
    // Round-2 review fix: snapshot consistency. The sequencer hands a
    // number out BEFORE the order reaches the book, so the raw sequencer
    // value is NOT a safe high-water mark. appliedHighWater is the
    // highest sequence N such that every event <= N is fully logged
    // (book mutation included): it advances inside logEvent(), the
    // single funnel every outcome passes through at completion time.
    private final Object appliedLock = new Object();
    private long appliedHighWater = 0;
    private final Set<Long> completedSequences = new HashSet<>();

    public MatchingEngine() {
        this(0);
    }

    private MatchingEngine(long sequencerSeed) {
        this.sequencer = new Sequencer(sequencerSeed);
    }

    public void setMarketDataPublisher(MarketDataPublisher publisher) {
        this.publisher = publisher;
    }

    public EventLog getEventLog() {
        return eventLog;
    }

    // Package-private hooks for StandbyMatchingEngine (same package);
    // not part of the engine's public API.
    ReentrantLock getLock(String symbol) {
        return symbolLocks.computeIfAbsent(symbol, k -> new ReentrantLock());
    }

    OrderBook getOrderBook(String symbol) {
        return orderBooks.computeIfAbsent(symbol, k -> new OrderBook());
    }

    OrderBook peekOrderBook(String symbol) {
        return orderBooks.get(symbol);
    }

    Set<String> seenOrderIds() {
        return seenOrderIds;
    }

    Sequencer sequencer() {
        return sequencer;
    }

    /**
     * The single completion funnel: appends the event and advances the
     * applied high-water mark. Package-private so StandbyMatchingEngine
     * mirrors through the same funnel.
     */
    void logEvent(EventLog.Event event) {
        synchronized (appliedLock) {
            eventLog.append(event);
            completedSequences.add(event.sequence);
            while (completedSequences.remove(appliedHighWater + 1)) {
                appliedHighWater++;
            }
        }
    }

    /** Snapshot hook: the applied high-water mark (see logEvent). */
    long appliedHighWater() {
        synchronized (appliedLock) {
            return appliedHighWater;
        }
    }

    /** Snapshot restore hook: reseed the applied mark (standby load). */
    void resetAppliedHighWater(long value) {
        synchronized (appliedLock) {
            appliedHighWater = value;
            completedSequences.clear();
        }
    }

    // Protected (not private) so tests can subclass a mid-place probe;
    // the engine's public contract does not expose it.
    protected String validate(String orderId, long price, long quantity) {
        if (orderId == null || orderId.trim().isEmpty()) {
            return "missing order id";
        }
        if (price <= 0) {
            return "non-positive price";
        }
        if (quantity <= 0) {
            return "non-positive quantity";
        }
        if (seenOrderIds.contains(orderId)) {
            return "duplicate order id";
        }
        return null;
    }

    public OrderBook.MatchResult placeOrder(String orderId, String symbol, boolean isBuy, long price, long quantity) {
        // The sequencer stamps every inbound message, accepted or not, so
        // the log and any standby see one gapless stream.
        long sequence = sequencer.next();

        String reason = validate(orderId, price, quantity);
        if (reason != null) {
            OrderBook.MatchResult rejected = new OrderBook.MatchResult();
            rejected.status = "rejected";
            rejected.rejectReason = reason;
            logEvent(EventLog.Event.place(sequence, orderId, symbol, isBuy, price, quantity, false, reason));
            return rejected;
        }

        Order order = new Order(orderId, symbol, isBuy, price, quantity, sequence);
        OrderBook.MatchResult result;
        ReentrantLock lock = getLock(symbol);
        lock.lock();
        try {
            OrderBook book = getOrderBook(symbol);
            result = book.processOrder(order);
            seenOrderIds.add(orderId);
            logEvent(EventLog.Event.place(sequence, orderId, symbol, isBuy, price, quantity, true, null));
        } finally {
            lock.unlock();
        }

        if (publisher != null) {
            for (OrderBook.Trade trade : result.trades) {
                publisher.publishTrade(trade);
            }
        }
        return result;
    }

    public boolean cancelOrder(String symbol, String orderId) {
        long sequence = sequencer.next();
        boolean success;
        ReentrantLock lock = getLock(symbol);
        lock.lock();
        try {
            OrderBook book = orderBooks.get(symbol);
            success = book != null && book.cancelOrder(orderId);
        } finally {
            lock.unlock();
        }
        logEvent(EventLog.Event.cancel(sequence, symbol, orderId, success,
                success ? null : "unknown order"));
        return success;
    }

    public Map<Long, Long> getBidsDepth(String symbol) {
        ReentrantLock lock = getLock(symbol);
        lock.lock();
        try {
            OrderBook book = orderBooks.get(symbol);
            if (book != null) {
                return book.getBidsDepth();
            }
            return Collections.emptyMap();
        } finally {
            lock.unlock();
        }
    }

    public Map<Long, Long> getAsksDepth(String symbol) {
        ReentrantLock lock = getLock(symbol);
        lock.lock();
        try {
            OrderBook book = orderBooks.get(symbol);
            if (book != null) {
                return book.getAsksDepth();
            }
            return Collections.emptyMap();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Rebuild an engine from a sequenced log (FOLLOW-UPS.md #2). v2
     * parity: accepted events applied in sequence order; the new
     * engine's sequencer continues past the log's maximum.
     */
    public static MatchingEngine replay(List<EventLog.Event> events) {
        List<EventLog.Event> ordered = new ArrayList<>(events);
        ordered.sort(Comparator.comparingLong(e -> e.sequence));
        long seed = 0;
        for (EventLog.Event event : ordered) {
            seed = Math.max(seed, event.sequence);
        }
        MatchingEngine engine = new MatchingEngine(seed);
        for (EventLog.Event event : ordered) {
            if ("place".equals(event.op) && event.accepted) {
                engine.placeOrder(event.orderId, event.symbol, event.isBuy, event.price, event.quantity);
            } else if ("cancel".equals(event.op) && event.accepted) {
                engine.cancelOrder(event.symbol, event.orderId);
            }
        }
        return engine;
    }

    // -- v3 item 3: snapshot + tail-replay reconciliation -----------------

    /**
     * Consistent point-in-time state: high-water mark, seen order ids,
     * and every resting order per symbol (sorted) in price-time order.
     * Symbols with no resting orders are omitted (an empty book carries
     * no state). Resting orders are copied without queue links.
     */
    public EngineSnapshot snapshot() {
        // Consistency protocol (round-2 review fixes): per-symbol locks
        // only, in sorted order - there is no global books lock to invert
        // against (the v2 hot path takes symbol lock -> map, never the
        // reverse). While all locks are held, the applied high-water mark
        // is read, then the symbol set is re-checked: a symbol born
        // mid-snapshot whose event made it into the mark forces a retry,
        // so the mark never covers state the books do not contain.
        // Accepted places log inside their symbol lock, so a place is
        // either fully reflected (book + high-water) or fully absent; an
        // in-flight order whose sequence was handed out but not yet
        // applied is NOT covered by the mark - its event belongs to the
        // tail and reconcile applies it there. A cancel that finished its
        // book mutation but not its log can be re-applied from the tail;
        // re-cancelling a missing order is a harmless no-op, so the
        // restored state stays exact.
        while (true) {
            List<String> symbols = new ArrayList<>(orderBooks.keySet());
            Collections.sort(symbols);
            List<ReentrantLock> locks = new ArrayList<>();
            for (String symbol : symbols) {
                ReentrantLock lock = getLock(symbol);
                lock.lock();
                locks.add(lock);
            }
            try {
                long highWater = appliedHighWater();
                List<String> current = new ArrayList<>(orderBooks.keySet());
                Collections.sort(current);
                if (!current.equals(symbols)) {
                    continue;  // a symbol was born mid-acquisition; retry
                }
                Map<String, List<Order>> books = new LinkedHashMap<>();
                for (String symbol : symbols) {
                    OrderBook book = orderBooks.get(symbol);
                    List<Order> resting = new ArrayList<>();
                    for (Order o : book.restingOrders()) {
                        resting.add(new Order(o.orderId, o.symbol, o.isBuy, o.price,
                                o.quantity, o.sequenceNumber));
                    }
                    if (!resting.isEmpty()) {
                        books.put(symbol, resting);
                    }
                }
                return new EngineSnapshot(highWater, new HashSet<>(seenOrderIds), books);
            } finally {
                for (int i = locks.size() - 1; i >= 0; i--) {
                    locks.get(i).unlock();
                }
            }
        }
    }

    /**
     * Deterministic equality token for the full book state: one
     * canonical row per resting order, symbols sorted, price-time order
     * within a book. Empty books carry no state and are omitted, so a
     * symbol never seen and a symbol fully drained compare equal.
     */
    public List<String> stateFingerprint() {
        // Same protocol as snapshot(): per-symbol locks in sorted order,
        // retry while new symbols are born mid-acquisition.
        while (true) {
            List<String> symbols = new ArrayList<>(orderBooks.keySet());
            Collections.sort(symbols);
            List<ReentrantLock> locks = new ArrayList<>();
            for (String symbol : symbols) {
                ReentrantLock lock = getLock(symbol);
                lock.lock();
                locks.add(lock);
            }
            try {
                List<String> current = new ArrayList<>(orderBooks.keySet());
                Collections.sort(current);
                if (!current.equals(symbols)) {
                    continue;
                }
                List<String> rows = new ArrayList<>();
                for (String symbol : symbols) {
                    OrderBook book = orderBooks.get(symbol);
                    for (Order o : book.restingOrders()) {
                        rows.add(symbol + "|" + o.orderId + "|" + (o.isBuy ? "buy" : "sell")
                                + "|" + o.price + "|" + o.quantity + "|" + o.sequenceNumber);
                    }
                }
                return rows;
            } finally {
                for (int i = locks.size() - 1; i >= 0; i--) {
                    locks.get(i).unlock();
                }
            }
        }
    }

    /**
     * Snapshot + tail-replay recovery (FOLLOW-UPS.md #2): rebuild the
     * books from the snapshot WITHOUT re-matching, then apply only the
     * tail stream through the integrity-checked standby path. Returns
     * the standby: engine() holds the rebuilt books, and its
     * duplicate/gap counters cover the tail. stateFingerprint() on the
     * result verifies reconciliation against the primary.
     */
    public static StandbyMatchingEngine reconcile(EngineSnapshot snapshot,
                                                  List<EventLog.Event> tailEvents) {
        StandbyMatchingEngine standby = new StandbyMatchingEngine();
        standby.loadSnapshot(snapshot);
        standby.applyStream(tailEvents);
        return standby;
    }
}
