"""Brokerage platform v1: public types plus the in-memory core.

The in-memory service implements order intake with validation and
idempotency, a cash + position ledger, and a price-time-priority order
book per symbol. It behaves exactly like the Java v1.
"""
import uuid
from dataclasses import dataclass, field
from datetime import datetime
from enum import Enum
from typing import Dict, List, Optional, Protocol, Tuple


class OrderSide(str, Enum):
    BUY = "buy"
    SELL = "sell"


class OrderType(str, Enum):
    MARKET = "market"
    LIMIT = "limit"


class OrderState(str, Enum):
    PENDING_SUBMIT = "pending_submit"
    OPEN = "open"
    PARTIAL_FILLED = "partial_filled"
    FILLED = "filled"
    CANCELLED = "cancelled"
    REJECTED = "rejected"


@dataclass(frozen=True)
class SubmitOrderCommand:
    user_id: str
    symbol: str
    side: OrderSide
    order_type: OrderType
    quantity: int
    limit_price: Optional[float] = None


@dataclass
class Order:
    order_id: str
    user_id: str
    symbol: str
    state: OrderState
    updated_at: datetime
    side: Optional[OrderSide] = None
    order_type: Optional[OrderType] = None
    quantity: int = 0
    limit_price: Optional[float] = None
    filled_quantity: int = 0

    @property
    def remaining_quantity(self) -> int:
        return self.quantity - self.filled_quantity


@dataclass(frozen=True)
class Quote:
    symbol: str
    price: float
    timestamp: datetime


class BrokerageService(Protocol):
    def submit_order(self, command: SubmitOrderCommand, idempotency_key: str) -> Order: ...
    def cancel_order(self, order_id: str, user_id: str, idempotency_key: str) -> Order: ...
    def get_order(self, order_id: str, user_id: str) -> Optional[Order]: ...
    def get_quote(self, symbol: str) -> Optional[Quote]: ...


class _OrderBook:
    """Price-time-priority book for one symbol.

    Bids and asks map price level -> FIFO list of resting orders.
    """

    def __init__(self) -> None:
        self.bids: Dict[float, List[Order]] = {}
        self.asks: Dict[float, List[Order]] = {}

    def add(self, order: Order) -> None:
        side = self.bids if order.side == OrderSide.BUY else self.asks
        side.setdefault(order.limit_price, []).append(order)

    def remove(self, order: Order) -> None:
        side = self.bids if order.side == OrderSide.BUY else self.asks
        level = side.get(order.limit_price)
        if level and order in level:
            level.remove(order)
            if not level:
                del side[order.limit_price]

    def best_opposite(self, incoming_side: OrderSide) -> Optional[Tuple[float, List[Order]]]:
        opposite = self.asks if incoming_side == OrderSide.BUY else self.bids
        if not opposite:
            return None
        # Incoming buys lift the lowest ask; sells hit the highest bid.
        price = min(opposite) if incoming_side == OrderSide.BUY else max(opposite)
        return price, opposite[price]


class _PositionLedger:
    """Cash and share balances plus the entries that produced them."""

    def __init__(self) -> None:
        self._cash: Dict[str, float] = {}
        self._positions: Dict[Tuple[str, str], int] = {}
        self.entries: List[str] = []

    def cash(self, user_id: str) -> float:
        return self._cash.get(user_id, 0.0)

    def position(self, user_id: str, symbol: str) -> int:
        return self._positions.get((user_id, symbol), 0)

    def move_cash(self, user_id: str, delta: float, reason: str) -> None:
        self._cash[user_id] = self.cash(user_id) + delta
        self.entries.append(f"{user_id} cash {delta} ({reason})")

    def move_shares(self, user_id: str, symbol: str, delta: int, reason: str) -> None:
        key = (user_id, symbol)
        self._positions[key] = self.position(user_id, symbol) + delta
        self.entries.append(f"{user_id} {symbol} shares {delta} ({reason})")


class InMemoryBrokerageService:
    """In-memory v1 core for the brokerage platform.

    Semantics (same as the Java v1):
    - Validation failures and risk rejections produce a REJECTED order that
      is recorded; replaying the same idempotency key returns the same
      order, so a retried submit never deducts buying power twice.
    - A BUY locks cash up front (quantity * limit price, or the last quote
      for a market order); a SELL locks the shares. Cancelling releases the
      lock on the unfilled remainder.
    - Matching is book-only, price-time priority. A fill executes at the
      resting order's price; the buyer is refunded the difference when the
      fill beats the reserved price.
    - A MARKET order is immediate-or-cancel: it fills against resting
      liquidity and any unfilled remainder is CANCELLED.
    - A LIMIT order that does not fully fill rests on the book as OPEN (or
      PARTIAL_FILLED after a partial fill).
    """

    def __init__(self) -> None:
        self._orders_by_id: Dict[str, Order] = {}
        self._order_id_by_key: Dict[str, str] = {}
        self._books: Dict[str, _OrderBook] = {}
        self._quotes: Dict[str, Quote] = {}
        self._ledger = _PositionLedger()

    # --- market data and account funding (v1 intake helpers) ---------------
    def update_quote(self, symbol: str, price: float) -> None:
        if price <= 0:
            raise ValueError("Quote price must be positive")
        self._quotes[symbol] = Quote(symbol=symbol, price=price, timestamp=datetime.now())

    def deposit_cash(self, user_id: str, amount: float) -> None:
        if amount <= 0:
            raise ValueError("Deposit must be positive")
        self._ledger.move_cash(user_id, amount, "deposit")

    def credit_shares(self, user_id: str, symbol: str, quantity: int) -> None:
        if quantity <= 0:
            raise ValueError("Share credit must be positive")
        self._ledger.move_shares(user_id, symbol, quantity, "credit")

    def get_cash(self, user_id: str) -> float:
        return self._ledger.cash(user_id)

    def get_position(self, user_id: str, symbol: str) -> int:
        return self._ledger.position(user_id, symbol)

    # --- BrokerageService ---------------------------------------------------
    def submit_order(self, command: SubmitOrderCommand, idempotency_key: str) -> Order:
        # Consistency boundary: replaying a key returns the original outcome.
        existing_order_id = self._order_id_by_key.get(idempotency_key)
        if existing_order_id is not None:
            return self._orders_by_id[existing_order_id]

        order = self._accept_order(command)
        self._orders_by_id[order.order_id] = order
        self._order_id_by_key[idempotency_key] = order.order_id

        if order.state != OrderState.REJECTED:
            self._match(order)
        order.updated_at = datetime.now()
        return order

    def _accept_order(self, command: SubmitOrderCommand) -> Order:
        order_id = str(uuid.uuid4())
        if self._validate(command) is not None:
            return Order(order_id=order_id, user_id=command.user_id,
                         symbol=command.symbol, state=OrderState.REJECTED,
                         updated_at=datetime.now(), side=command.side,
                         order_type=command.order_type, quantity=command.quantity,
                         limit_price=command.limit_price)

        # A market order needs a last quote to price its reservation.
        if (command.order_type == OrderType.MARKET
                and command.symbol not in self._quotes):
            return Order(order_id=order_id, user_id=command.user_id,
                         symbol=command.symbol, state=OrderState.REJECTED,
                         updated_at=datetime.now(), side=command.side,
                         order_type=command.order_type, quantity=command.quantity,
                         limit_price=command.limit_price)

        # Pre-trade risk: lock buying power (cash for buys, shares for sells).
        if command.side == OrderSide.BUY:
            reserve_price = (command.limit_price if command.order_type == OrderType.LIMIT
                             else self._quotes[command.symbol].price)
            required = command.quantity * reserve_price
            if self._ledger.cash(command.user_id) < required:
                return Order(order_id=order_id, user_id=command.user_id,
                             symbol=command.symbol, state=OrderState.REJECTED,
                             updated_at=datetime.now(), side=command.side,
                             order_type=command.order_type, quantity=command.quantity,
                             limit_price=command.limit_price)
            self._ledger.move_cash(command.user_id, -required, f"reserve {order_id}")
        else:
            if self._ledger.position(command.user_id, command.symbol) < command.quantity:
                return Order(order_id=order_id, user_id=command.user_id,
                             symbol=command.symbol, state=OrderState.REJECTED,
                             updated_at=datetime.now(), side=command.side,
                             order_type=command.order_type, quantity=command.quantity,
                             limit_price=command.limit_price)
            self._ledger.move_shares(command.user_id, command.symbol,
                                     -command.quantity, f"reserve {order_id}")

        return Order(order_id=order_id, user_id=command.user_id,
                     symbol=command.symbol, state=OrderState.PENDING_SUBMIT,
                     updated_at=datetime.now(), side=command.side,
                     order_type=command.order_type, quantity=command.quantity,
                     limit_price=command.limit_price)

    @staticmethod
    def _validate(command: SubmitOrderCommand) -> Optional[str]:
        if not command.user_id or not command.user_id.strip():
            return "user_id is required"
        if not command.symbol or not command.symbol.strip():
            return "symbol is required"
        if command.quantity <= 0:
            return "quantity must be positive"
        if command.order_type == OrderType.LIMIT and (
                command.limit_price is None or command.limit_price <= 0):
            return "limit orders require a positive limit price"
        return None

    def _match(self, incoming: Order) -> None:
        while incoming.remaining_quantity > 0:
            book = self._books.get(incoming.symbol)
            best = book.best_opposite(incoming.side) if book else None
            if best is None or not self._crosses(incoming, best[0]):
                break
            price, level = best
            resting = level[0]
            fill_quantity = min(incoming.remaining_quantity, resting.remaining_quantity)
            self._settle(incoming, resting, fill_quantity, price)

            if resting.remaining_quantity == 0:
                resting.state = OrderState.FILLED
                level.pop(0)
                if not level:
                    opposite = book.asks if incoming.side == OrderSide.BUY else book.bids
                    del opposite[price]
            else:
                resting.state = OrderState.PARTIAL_FILLED

        if incoming.remaining_quantity == 0:
            incoming.state = OrderState.FILLED
        elif incoming.order_type == OrderType.MARKET:
            # IOC: refund the unfilled remainder and cancel it.
            self._release_remainder(incoming)
            incoming.state = OrderState.CANCELLED
        else:
            incoming.state = (OrderState.PARTIAL_FILLED if incoming.filled_quantity > 0
                              else OrderState.OPEN)
            self._books.setdefault(incoming.symbol, _OrderBook()).add(incoming)

    @staticmethod
    def _crosses(incoming: Order, resting_price: float) -> bool:
        if incoming.order_type == OrderType.MARKET:
            return True
        if incoming.side == OrderSide.BUY:
            return incoming.limit_price >= resting_price
        return incoming.limit_price <= resting_price

    def _settle(self, incoming: Order, resting: Order,
                fill_quantity: int, price: float) -> None:
        buy_order = incoming if incoming.side == OrderSide.BUY else resting
        sell_order = resting if incoming.side == OrderSide.BUY else incoming

        proceeds = fill_quantity * price
        # Buyer: refund the reserved amount for these shares, pay the fill price.
        buy_reserve_price = (buy_order.limit_price
                             if buy_order.order_type == OrderType.LIMIT
                             else self._quotes[buy_order.symbol].price)
        self._ledger.move_cash(buy_order.user_id, fill_quantity * buy_reserve_price,
                               f"release {buy_order.order_id}")
        self._ledger.move_cash(buy_order.user_id, -proceeds, f"fill {buy_order.order_id}")
        self._ledger.move_shares(buy_order.user_id, buy_order.symbol, fill_quantity,
                                 f"fill {buy_order.order_id}")
        # Seller: shares were locked at submit, now deliver cash.
        self._ledger.move_cash(sell_order.user_id, proceeds, f"fill {sell_order.order_id}")

        incoming.filled_quantity += fill_quantity
        resting.filled_quantity += fill_quantity

    def _release_remainder(self, order: Order) -> None:
        remaining = order.remaining_quantity
        if remaining <= 0:
            return
        if order.side == OrderSide.BUY:
            reserve_price = (order.limit_price if order.order_type == OrderType.LIMIT
                             else self._quotes[order.symbol].price)
            self._ledger.move_cash(order.user_id, remaining * reserve_price,
                                   f"release {order.order_id}")
        else:
            self._ledger.move_shares(order.user_id, order.symbol, remaining,
                                     f"release {order.order_id}")

    def cancel_order(self, order_id: str, user_id: str, idempotency_key: str) -> Order:
        order = self._orders_by_id.get(order_id)
        if order is None or order.user_id != user_id:
            raise ValueError(f"Order not found: {order_id}")
        if order.state in (OrderState.OPEN, OrderState.PARTIAL_FILLED):
            self._books[order.symbol].remove(order)
            self._release_remainder(order)
            order.state = OrderState.CANCELLED
            order.updated_at = datetime.now()
        return order  # terminal states replay unchanged

    def get_order(self, order_id: str, user_id: str) -> Optional[Order]:
        order = self._orders_by_id.get(order_id)
        if order is None or order.user_id != user_id:
            return None
        return order

    def get_quote(self, symbol: str) -> Optional[Quote]:
        return self._quotes.get(symbol)
