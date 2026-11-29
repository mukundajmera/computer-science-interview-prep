"""Tests for the real v1 in-memory brokerage core (AT-98).

Exercises InMemoryBrokerageService: validation, idempotent submit,
buying-power reservation, price-time-priority matching, IOC market
orders, cancel/refund, and the cash + position ledger.
"""
import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', '..', 'v1-basic'))

from brokerage_service import (
    InMemoryBrokerageService,
    OrderSide,
    OrderState,
    OrderType,
    SubmitOrderCommand,
)


def limit(user, side, qty, price, symbol="AAPL"):
    return SubmitOrderCommand(user_id=user, symbol=symbol, side=side,
                              order_type=OrderType.LIMIT, quantity=qty,
                              limit_price=price)


def market(user, side, qty, symbol="AAPL"):
    return SubmitOrderCommand(user_id=user, symbol=symbol, side=side,
                              order_type=OrderType.MARKET, quantity=qty)


class BrokerageServiceTest(unittest.TestCase):
    def make_service(self):
        service = InMemoryBrokerageService()
        service.update_quote("AAPL", 150.0)
        return service

    def test_validation_rejects_bad_orders(self):
        service = self.make_service()
        order = service.submit_order(limit("u1", OrderSide.BUY, 0, 150.0), "k-zero-qty")
        self.assertEqual(OrderState.REJECTED, order.state)

        order = service.submit_order(
            SubmitOrderCommand(user_id="u1", symbol="AAPL", side=OrderSide.BUY,
                               order_type=OrderType.LIMIT, quantity=1,
                               limit_price=None),
            "k-no-price")
        self.assertEqual(OrderState.REJECTED, order.state)

    def test_market_order_without_quote_is_rejected(self):
        service = InMemoryBrokerageService()  # no quote for MSFT
        service.deposit_cash("u1", 10000.0)
        order = service.submit_order(market("u1", OrderSide.BUY, 1, symbol="MSFT"), "k-nq")
        self.assertEqual(OrderState.REJECTED, order.state)

    def test_insufficient_buying_power_rejected_once_on_replay(self):
        service = self.make_service()
        service.deposit_cash("u1", 100.0)  # not enough for 10 x 150
        first = service.submit_order(market("u1", OrderSide.BUY, 10), "k-risk")
        replay = service.submit_order(market("u1", OrderSide.BUY, 10), "k-risk")
        self.assertEqual(OrderState.REJECTED, first.state)
        self.assertEqual(first.order_id, replay.order_id)
        self.assertEqual(100.0, service.get_cash("u1"))  # never deducted

    def test_idempotent_submit_returns_same_order_and_locks_once(self):
        service = self.make_service()
        service.deposit_cash("u1", 10000.0)
        first = service.submit_order(limit("u1", OrderSide.BUY, 10, 140.0), "k-idem")
        replay = service.submit_order(limit("u1", OrderSide.BUY, 10, 140.0), "k-idem")
        self.assertEqual(first.order_id, replay.order_id)
        self.assertEqual(10000.0 - 10 * 140.0, service.get_cash("u1"))  # locked once
        self.assertEqual(OrderState.OPEN, first.state)  # resting, nothing to cross

    def test_price_time_priority_matching(self):
        service = self.make_service()
        for seller in ("s1", "s2", "s3"):
            service.credit_shares(seller, "AAPL", 10)
        # Rest three asks: s1@100 (first in time), s2@100 (second), s3@99 (best price).
        a1 = service.submit_order(limit("s1", OrderSide.SELL, 5, 100.0), "k-a1")
        a2 = service.submit_order(limit("s2", OrderSide.SELL, 5, 100.0), "k-a2")
        a3 = service.submit_order(limit("s3", OrderSide.SELL, 5, 99.0), "k-a3")
        self.assertEqual((OrderState.OPEN,) * 3, (a1.state, a2.state, a3.state))

        service.deposit_cash("b1", 10000.0)
        buy = service.submit_order(limit("b1", OrderSide.BUY, 7, 100.0), "k-buy")

        # Best price first (99), then time priority at 100 (s1 before s2).
        self.assertEqual(OrderState.FILLED, buy.state)
        self.assertEqual(7, buy.filled_quantity)
        self.assertEqual(OrderState.FILLED, a3.state)
        self.assertEqual(OrderState.PARTIAL_FILLED, a1.state)
        self.assertEqual(2, a1.filled_quantity)
        self.assertEqual(OrderState.OPEN, a2.state)
        self.assertEqual(0, a2.filled_quantity)

        # Ledger: buyer paid 5*99 + 2*100 = 695 (refunded the 5 reserved at 100).
        self.assertEqual(7, service.get_position("b1", "AAPL"))
        self.assertEqual(10000.0 - (5 * 99.0 + 2 * 100.0), service.get_cash("b1"))
        self.assertEqual(5 * 99.0, service.get_cash("s3"))
        self.assertEqual(2 * 100.0, service.get_cash("s1"))
        # Sellers' shares: s1 locked 5, delivered 2 -> 5 remain locked.
        self.assertEqual(5, service.get_position("s1", "AAPL"))  # 10 - 5 locked
        self.assertEqual(5, service.get_position("s3", "AAPL"))  # 10 - 5 delivered

    def test_market_order_is_immediate_or_cancel(self):
        service = self.make_service()
        service.credit_shares("s1", "AAPL", 4)
        ask = service.submit_order(limit("s1", OrderSide.SELL, 4, 149.0), "k-ask")

        service.deposit_cash("b1", 10 * 150.0)
        buy = service.submit_order(market("b1", OrderSide.BUY, 10), "k-mkt")

        self.assertEqual(OrderState.FILLED, ask.state)
        self.assertEqual(OrderState.CANCELLED, buy.state)  # 4 filled, 6 cancelled
        self.assertEqual(4, buy.filled_quantity)
        # Reserved 10*150, released 10*150, paid 4*149.
        self.assertEqual(10 * 150.0 - 4 * 149.0, service.get_cash("b1"))
        self.assertEqual(4, service.get_position("b1", "AAPL"))

    def test_cancel_releases_reservation_and_replays(self):
        service = self.make_service()
        service.deposit_cash("u1", 10000.0)
        order = service.submit_order(limit("u1", OrderSide.BUY, 10, 140.0), "k-c")
        self.assertEqual(OrderState.OPEN, order.state)

        cancelled = service.cancel_order(order.order_id, "u1", "k-cx")
        self.assertEqual(OrderState.CANCELLED, cancelled.state)
        self.assertEqual(10000.0, service.get_cash("u1"))  # fully refunded
        replay = service.cancel_order(order.order_id, "u1", "k-cx2")
        self.assertEqual(OrderState.CANCELLED, replay.state)  # terminal replays unchanged
        self.assertEqual(10000.0, service.get_cash("u1"))

    def test_sell_without_position_rejected(self):
        service = self.make_service()
        order = service.submit_order(limit("u1", OrderSide.SELL, 5, 150.0), "k-short")
        self.assertEqual(OrderState.REJECTED, order.state)
        self.assertEqual(0, service.get_position("u1", "AAPL"))

    def test_get_order_scoped_to_user_and_quote_lookup(self):
        service = self.make_service()
        service.deposit_cash("u1", 1000.0)
        order = service.submit_order(limit("u1", OrderSide.BUY, 1, 140.0), "k-g")
        self.assertEqual(order.order_id,
                         service.get_order(order.order_id, "u1").order_id)
        self.assertIsNone(service.get_order(order.order_id, "u2"))
        self.assertEqual(150.0, service.get_quote("AAPL").price)
        self.assertIsNone(service.get_quote("MSFT"))
        with self.assertRaises(ValueError):
            service.cancel_order("no-such-order", "u1", "k-x")


if __name__ == "__main__":
    unittest.main()
