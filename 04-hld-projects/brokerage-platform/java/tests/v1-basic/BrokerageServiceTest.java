package brokerage.v1;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the real v1 in-memory brokerage core (AT-98): validation,
 * idempotent submit, buying-power reservation, price-time-priority
 * matching, IOC market orders, cancel/refund, and the cash + position
 * ledger. Mirrors the Python v1 tests.
 */
class BrokerageServiceTest {

    private InMemoryBrokerageService makeService() {
        InMemoryBrokerageService service = new InMemoryBrokerageService();
        service.updateQuote("AAPL", 150.0);
        return service;
    }

    private static SubmitOrderCommand limit(String user, OrderSide side, long qty, double price) {
        return new SubmitOrderCommand(user, "AAPL", side, OrderType.LIMIT, qty, price);
    }

    private static SubmitOrderCommand market(String user, OrderSide side, long qty, String symbol) {
        return new SubmitOrderCommand(user, symbol, side, OrderType.MARKET, qty, null);
    }

    @Test
    void validationRejectsBadOrders() {
        InMemoryBrokerageService service = makeService();
        Order order = service.submitOrder(limit("u1", OrderSide.BUY, 0, 150.0), "k-zero-qty");
        assertEquals(OrderState.REJECTED, order.state);

        Order noPrice = service.submitOrder(
                new SubmitOrderCommand("u1", "AAPL", OrderSide.BUY, OrderType.LIMIT, 1, null),
                "k-no-price");
        assertEquals(OrderState.REJECTED, noPrice.state);
    }

    @Test
    void marketOrderWithoutQuoteIsRejected() {
        InMemoryBrokerageService service = new InMemoryBrokerageService();  // no MSFT quote
        service.depositCash("u1", 10000.0);
        Order order = service.submitOrder(market("u1", OrderSide.BUY, 1, "MSFT"), "k-nq");
        assertEquals(OrderState.REJECTED, order.state);
    }

    @Test
    void insufficientBuyingPowerRejectedOnceOnReplay() {
        InMemoryBrokerageService service = makeService();
        service.depositCash("u1", 100.0);  // not enough for 10 x 150
        Order first = service.submitOrder(market("u1", OrderSide.BUY, 10, "AAPL"), "k-risk");
        Order replay = service.submitOrder(market("u1", OrderSide.BUY, 10, "AAPL"), "k-risk");
        assertEquals(OrderState.REJECTED, first.state);
        assertEquals(first.orderId, replay.orderId);
        assertEquals(100.0, service.getCash("u1"), 0.001);  // never deducted
    }

    @Test
    void idempotentSubmitReturnsSameOrderAndLocksOnce() {
        InMemoryBrokerageService service = makeService();
        service.depositCash("u1", 10000.0);
        Order first = service.submitOrder(limit("u1", OrderSide.BUY, 10, 140.0), "k-idem");
        Order replay = service.submitOrder(limit("u1", OrderSide.BUY, 10, 140.0), "k-idem");
        assertEquals(first.orderId, replay.orderId);
        assertEquals(10000.0 - 10 * 140.0, service.getCash("u1"), 0.001);  // locked once
        assertEquals(OrderState.OPEN, first.state);  // resting, nothing to cross
    }

    @Test
    void priceTimePriorityMatching() {
        InMemoryBrokerageService service = makeService();
        for (String seller : new String[]{"s1", "s2", "s3"}) {
            service.creditShares(seller, "AAPL", 10);
        }
        // Rest three asks: s1@100 (first in time), s2@100 (second), s3@99 (best price).
        Order a1 = service.submitOrder(limit("s1", OrderSide.SELL, 5, 100.0), "k-a1");
        Order a2 = service.submitOrder(limit("s2", OrderSide.SELL, 5, 100.0), "k-a2");
        Order a3 = service.submitOrder(limit("s3", OrderSide.SELL, 5, 99.0), "k-a3");
        assertEquals(OrderState.OPEN, a1.state);
        assertEquals(OrderState.OPEN, a2.state);
        assertEquals(OrderState.OPEN, a3.state);

        service.depositCash("b1", 10000.0);
        Order buy = service.submitOrder(limit("b1", OrderSide.BUY, 7, 100.0), "k-buy");

        // Best price first (99), then time priority at 100 (s1 before s2).
        assertEquals(OrderState.FILLED, buy.state);
        assertEquals(7, buy.filledQuantity);
        assertEquals(OrderState.FILLED, a3.state);
        assertEquals(OrderState.PARTIAL_FILLED, a1.state);
        assertEquals(2, a1.filledQuantity);
        assertEquals(OrderState.OPEN, a2.state);
        assertEquals(0, a2.filledQuantity);

        // Ledger: buyer paid 5*99 + 2*100 = 695 (refunded the 5 reserved at 100).
        assertEquals(7, service.getPosition("b1", "AAPL"));
        assertEquals(10000.0 - (5 * 99.0 + 2 * 100.0), service.getCash("b1"), 0.001);
        assertEquals(5 * 99.0, service.getCash("s3"), 0.001);
        assertEquals(2 * 100.0, service.getCash("s1"), 0.001);
        // Sellers' shares: s1 locked 5, delivered 2 -> 5 remain locked.
        assertEquals(5, service.getPosition("s1", "AAPL"));  // 10 - 5 locked
        assertEquals(5, service.getPosition("s3", "AAPL"));  // 10 - 5 delivered
    }

    @Test
    void marketOrderIsImmediateOrCancel() {
        InMemoryBrokerageService service = makeService();
        service.creditShares("s1", "AAPL", 4);
        Order ask = service.submitOrder(limit("s1", OrderSide.SELL, 4, 149.0), "k-ask");

        service.depositCash("b1", 10 * 150.0);
        Order buy = service.submitOrder(market("b1", OrderSide.BUY, 10, "AAPL"), "k-mkt");

        assertEquals(OrderState.FILLED, ask.state);
        assertEquals(OrderState.CANCELLED, buy.state);  // 4 filled, 6 cancelled
        assertEquals(4, buy.filledQuantity);
        // Reserved 10*150, released 10*150, paid 4*149.
        assertEquals(10 * 150.0 - 4 * 149.0, service.getCash("b1"), 0.001);
        assertEquals(4, service.getPosition("b1", "AAPL"));
    }

    @Test
    void cancelReleasesReservationAndReplays() {
        InMemoryBrokerageService service = makeService();
        service.depositCash("u1", 10000.0);
        Order order = service.submitOrder(limit("u1", OrderSide.BUY, 10, 140.0), "k-c");
        assertEquals(OrderState.OPEN, order.state);

        Order cancelled = service.cancelOrder(order.orderId, "u1", "k-cx");
        assertEquals(OrderState.CANCELLED, cancelled.state);
        assertEquals(10000.0, service.getCash("u1"), 0.001);  // fully refunded
        Order replay = service.cancelOrder(order.orderId, "u1", "k-cx2");
        assertEquals(OrderState.CANCELLED, replay.state);  // terminal replays unchanged
        assertEquals(10000.0, service.getCash("u1"), 0.001);
    }

    @Test
    void sellWithoutPositionRejected() {
        InMemoryBrokerageService service = makeService();
        Order order = service.submitOrder(limit("u1", OrderSide.SELL, 5, 150.0), "k-short");
        assertEquals(OrderState.REJECTED, order.state);
        assertEquals(0, service.getPosition("u1", "AAPL"));
    }

    @Test
    void getOrderScopedToUserAndQuoteLookup() {
        InMemoryBrokerageService service = makeService();
        service.depositCash("u1", 1000.0);
        Order order = service.submitOrder(limit("u1", OrderSide.BUY, 1, 140.0), "k-g");
        assertTrue(service.getOrder(order.orderId, "u1").isPresent());
        assertFalse(service.getOrder(order.orderId, "u2").isPresent());
        assertEquals(150.0, service.getQuote("AAPL").price, 0.001);
        assertNull(service.getQuote("MSFT"));
        assertThrows(IllegalArgumentException.class,
                () -> service.cancelOrder("no-such-order", "u1", "k-x"));
    }
}
