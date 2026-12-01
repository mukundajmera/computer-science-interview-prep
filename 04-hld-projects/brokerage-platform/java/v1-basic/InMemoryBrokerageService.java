package brokerage.v1;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

/**
 * In-memory v1 core: order intake with validation and idempotency, a
 * cash + position ledger, and a price-time-priority order book per symbol.
 *
 * Semantics (same as the Python v1):
 * - Validation failures and risk rejections produce a REJECTED order that is
 *   recorded; replaying the same idempotency key returns the same order, so a
 *   retried submit never deducts buying power twice.
 * - A BUY locks cash up front (quantity * limit price, or the last quote for
 *   a market order); a SELL locks the shares. Cancelling releases the lock on
 *   the unfilled remainder.
 * - Matching is book-only, price-time priority. A fill executes at the
 *   resting order's price; the buyer is refunded the difference when the fill
 *   beats the reserved price.
 * - A MARKET order is immediate-or-cancel: it fills against resting
 *   liquidity and any unfilled remainder is CANCELLED.
 * - A LIMIT order that does not fully fill rests on the book as OPEN (or
 *   PARTIAL_FILLED after a partial fill).
 */
public final class InMemoryBrokerageService implements BrokerageService {

    /** Price-time-priority book for one symbol. */
    private static final class OrderBook {
        final TreeMap<Double, Deque<Order>> asks = new TreeMap<>();
        final TreeMap<Double, Deque<Order>> bids =
                new TreeMap<>(Comparator.reverseOrder());

        void add(Order order) {
            TreeMap<Double, Deque<Order>> side = order.side == OrderSide.BUY ? bids : asks;
            side.computeIfAbsent(order.limitPrice, k -> new ArrayDeque<>()).addLast(order);
        }

        void remove(Order order) {
            TreeMap<Double, Deque<Order>> side = order.side == OrderSide.BUY ? bids : asks;
            Deque<Order> level = side.get(order.limitPrice);
            if (level != null) {
                level.remove(order);
                if (level.isEmpty()) {
                    side.remove(order.limitPrice);
                }
            }
        }

        Map.Entry<Double, Deque<Order>> bestOpposite(OrderSide incomingSide) {
            TreeMap<Double, Deque<Order>> opposite =
                    incomingSide == OrderSide.BUY ? asks : bids;
            return opposite.isEmpty() ? null : opposite.firstEntry();
        }
    }

    /** Cash and share balances plus the entries that produced them. */
    private static final class PositionLedger {
        final Map<String, Double> cash = new HashMap<>();
        final Map<String, Long> positions = new HashMap<>();  // "userId|symbol"
        final List<String> entries = new ArrayList<>();

        static String positionKey(String userId, String symbol) {
            return userId + "|" + symbol;
        }

        double cash(String userId) {
            return cash.getOrDefault(userId, 0.0);
        }

        long position(String userId, String symbol) {
            return positions.getOrDefault(positionKey(userId, symbol), 0L);
        }

        void moveCash(String userId, double delta, String reason) {
            cash.put(userId, cash(userId) + delta);
            entries.add(userId + " cash " + delta + " (" + reason + ")");
        }

        void moveShares(String userId, String symbol, long delta, String reason) {
            String key = positionKey(userId, symbol);
            positions.put(key, position(userId, symbol) + delta);
            entries.add(userId + " " + symbol + " shares " + delta + " (" + reason + ")");
        }
    }

    private final Map<String, Order> ordersById = new HashMap<>();
    private final Map<String, String> orderIdByIdempotencyKey = new HashMap<>();
    private final Map<String, OrderBook> booksBySymbol = new HashMap<>();
    private final Map<String, Quote> quotesBySymbol = new HashMap<>();
    private final PositionLedger ledger = new PositionLedger();

    // --- market data and account funding (v1 intake helpers) ---------------
    public void updateQuote(String symbol, double price) {
        if (price <= 0) {
            throw new IllegalArgumentException("Quote price must be positive");
        }
        quotesBySymbol.put(symbol, new Quote(symbol, price, Instant.now()));
    }

    public void depositCash(String userId, double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Deposit must be positive");
        }
        ledger.moveCash(userId, amount, "deposit");
    }

    public void creditShares(String userId, String symbol, long quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Share credit must be positive");
        }
        ledger.moveShares(userId, symbol, quantity, "credit");
    }

    public double getCash(String userId) {
        return ledger.cash(userId);
    }

    public long getPosition(String userId, String symbol) {
        return ledger.position(userId, symbol);
    }

    // --- BrokerageService ---------------------------------------------------
    @Override
    public Order submitOrder(SubmitOrderCommand command, String idempotencyKey) {
        // Consistency boundary: replaying a key returns the original outcome.
        String existingOrderId = orderIdByIdempotencyKey.get(idempotencyKey);
        if (existingOrderId != null) {
            return ordersById.get(existingOrderId);
        }

        Order order = acceptOrder(command, idempotencyKey);
        ordersById.put(order.orderId, order);
        orderIdByIdempotencyKey.put(idempotencyKey, order.orderId);

        if (order.state != OrderState.REJECTED) {
            match(order);
        }
        order.updatedAt = Instant.now();
        return order;
    }

    private Order acceptOrder(SubmitOrderCommand command, String idempotencyKey) {
        String orderId = UUID.randomUUID().toString();
        String rejection = validate(command);
        if (rejection != null) {
            return new Order(orderId, command.userId, command.symbol, command.side,
                    command.type, command.quantity, command.limitPrice,
                    OrderState.REJECTED, 0, Instant.now());
        }

        // A market order needs a last quote to price its reservation.
        if (command.type == OrderType.MARKET && !quotesBySymbol.containsKey(command.symbol)) {
            return new Order(orderId, command.userId, command.symbol, command.side,
                    command.type, command.quantity, command.limitPrice,
                    OrderState.REJECTED, 0, Instant.now());
        }

        // Pre-trade risk: lock buying power (cash for buys, shares for sells).
        if (command.side == OrderSide.BUY) {
            double reservePrice = command.type == OrderType.LIMIT
                    ? command.limitPrice
                    : quotesBySymbol.get(command.symbol).price;
            double required = command.quantity * reservePrice;
            if (ledger.cash(command.userId) < required) {
                return new Order(orderId, command.userId, command.symbol, command.side,
                        command.type, command.quantity, command.limitPrice,
                        OrderState.REJECTED, 0, Instant.now());
            }
            ledger.moveCash(command.userId, -required, "reserve " + orderId);
        } else {
            if (ledger.position(command.userId, command.symbol) < command.quantity) {
                return new Order(orderId, command.userId, command.symbol, command.side,
                        command.type, command.quantity, command.limitPrice,
                        OrderState.REJECTED, 0, Instant.now());
            }
            ledger.moveShares(command.userId, command.symbol, -command.quantity,
                    "reserve " + orderId);
        }

        return new Order(orderId, command.userId, command.symbol, command.side,
                command.type, command.quantity, command.limitPrice,
                OrderState.PENDING_SUBMIT, 0, Instant.now());
    }

    private static String validate(SubmitOrderCommand command) {
        if (command.userId == null || command.userId.isBlank()) {
            return "userId is required";
        }
        if (command.symbol == null || command.symbol.isBlank()) {
            return "symbol is required";
        }
        if (command.quantity <= 0) {
            return "quantity must be positive";
        }
        if (command.type == OrderType.LIMIT
                && (command.limitPrice == null || command.limitPrice <= 0)) {
            return "limit orders require a positive limit price";
        }
        return null;
    }

    /** Price-time-priority matching against the symbol's book. */
    private void match(Order incoming) {
        while (incoming.remainingQuantity() > 0) {
            Map.Entry<Double, Deque<Order>> bestLevel = booksBySymbol
                    .getOrDefault(incoming.symbol, new OrderBook())
                    .bestOpposite(incoming.side);
            if (bestLevel == null || !crosses(incoming, bestLevel.getKey())) {
                break;
            }
            Deque<Order> level = bestLevel.getValue();
            Order resting = level.peekFirst();
            long fillQuantity = Math.min(incoming.remainingQuantity(),
                    resting.remainingQuantity());
            settle(incoming, resting, fillQuantity, bestLevel.getKey());

            if (resting.remainingQuantity() == 0) {
                resting.state = OrderState.FILLED;
                level.pollFirst();
                if (level.isEmpty()) {
                    TreeMap<Double, Deque<Order>> opposite =
                            incoming.side == OrderSide.BUY
                                    ? booksBySymbol.get(incoming.symbol).asks
                                    : booksBySymbol.get(incoming.symbol).bids;
                    opposite.remove(bestLevel.getKey());
                }
            } else {
                resting.state = OrderState.PARTIAL_FILLED;
            }
        }

        if (incoming.remainingQuantity() == 0) {
            incoming.state = OrderState.FILLED;
        } else if (incoming.type == OrderType.MARKET) {
            // IOC: refund the unfilled remainder and cancel it.
            releaseRemainder(incoming);
            incoming.state = OrderState.CANCELLED;
        } else {
            incoming.state = incoming.filledQuantity > 0
                    ? OrderState.PARTIAL_FILLED : OrderState.OPEN;
            booksBySymbol.computeIfAbsent(incoming.symbol, k -> new OrderBook())
                    .add(incoming);
        }
    }

    private static boolean crosses(Order incoming, double restingPrice) {
        if (incoming.type == OrderType.MARKET) {
            return true;
        }
        return incoming.side == OrderSide.BUY
                ? incoming.limitPrice >= restingPrice
                : incoming.limitPrice <= restingPrice;
    }

    /** Move cash and shares for one fill at the resting order's price. */
    private void settle(Order incoming, Order resting, long fillQuantity, double price) {
        Order buyOrder = incoming.side == OrderSide.BUY ? incoming : resting;
        Order sellOrder = incoming.side == OrderSide.BUY ? resting : incoming;

        double proceeds = fillQuantity * price;
        // Buyer: refund the reserved amount for these shares, pay the fill price.
        double buyReservePrice = buyOrder.type == OrderType.LIMIT
                ? buyOrder.limitPrice
                : quotesBySymbol.get(buyOrder.symbol).price;
        ledger.moveCash(buyOrder.userId, fillQuantity * buyReservePrice,
                "release " + buyOrder.orderId);
        ledger.moveCash(buyOrder.userId, -proceeds, "fill " + buyOrder.orderId);
        ledger.moveShares(buyOrder.userId, buyOrder.symbol, fillQuantity,
                "fill " + buyOrder.orderId);
        // Seller: shares were locked at submit, now deliver cash.
        ledger.moveCash(sellOrder.userId, proceeds, "fill " + sellOrder.orderId);

        incoming.filledQuantity += fillQuantity;
        resting.filledQuantity += fillQuantity;
    }

    /** Refund the lock on whatever part of the order never filled. */
    private void releaseRemainder(Order order) {
        long remaining = order.remainingQuantity();
        if (remaining <= 0) {
            return;
        }
        if (order.side == OrderSide.BUY) {
            double reservePrice = order.type == OrderType.LIMIT
                    ? order.limitPrice
                    : quotesBySymbol.get(order.symbol).price;
            ledger.moveCash(order.userId, remaining * reservePrice,
                    "release " + order.orderId);
        } else {
            ledger.moveShares(order.userId, order.symbol, remaining,
                    "release " + order.orderId);
        }
    }

    @Override
    public Order cancelOrder(String orderId, String userId, String idempotencyKey) {
        Order order = ordersById.get(orderId);
        if (order == null || !order.userId.equals(userId)) {
            throw new IllegalArgumentException("Order not found: " + orderId);
        }
        if (order.state == OrderState.OPEN || order.state == OrderState.PARTIAL_FILLED) {
            booksBySymbol.get(order.symbol).remove(order);
            releaseRemainder(order);
            order.state = OrderState.CANCELLED;
            order.updatedAt = Instant.now();
        }
        return order;  // terminal states replay unchanged
    }

    @Override
    public Optional<Order> getOrder(String orderId, String userId) {
        Order order = ordersById.get(orderId);
        if (order == null || !order.userId.equals(userId)) {
            return Optional.empty();
        }
        return Optional.of(order);
    }

    @Override
    public Quote getQuote(String symbol) {
        return quotesBySymbol.get(symbol);
    }
}
