"""Price tracking v1: public boundary plus the in-memory core.

Watch rules, a per-product price history store, threshold evaluation on
every recorded price, and notification dedupe with re-arm hysteresis.
Behaves exactly like the Java v1.

Boundary mapping (public interface names kept): create(owner_id, payload)
creates a disabled watch (target 0) for product payload; mutate(id,
payload, key) sets the target price in cents, idempotent per key;
get_by_id(id) returns the rule summary.
"""
import threading
import uuid
from dataclasses import dataclass
from datetime import datetime
from typing import Callable, Dict, List, Optional, Protocol


class PriceTrackingPlatformService(Protocol):
    """Price Tracking Service - v1 service boundary."""

    def create(self, owner_id: str, payload: str) -> str: ...
    def get_by_id(self, object_id: str) -> Optional[str]: ...
    def mutate(self, object_id: str, mutation_payload: str, idempotency_key: str) -> None: ...


@dataclass
class WatchRule:
    """A user's alert rule: notify when the product's price drops to/below target."""
    rule_id: str
    user_id: str
    product_id: str
    target_price_cents: int   # 0 = disabled until a target is set
    notified: bool = False    # dedupe latch; re-arms when price recovers

    def summary(self) -> str:
        return (f"WatchRule{{{self.rule_id}, {self.product_id}, "
                f"target={self.target_price_cents}, notified={self.notified}}}")


@dataclass
class PricePoint:
    """One recorded price observation."""
    product_id: str
    price_cents: int
    recorded_at: datetime


@dataclass
class Notification:
    """A fired price alert for a watch rule."""
    notification_id: str
    rule_id: str
    user_id: str
    product_id: str
    price_cents: int        # the price that crossed the target
    target_price_cents: int
    server_ts: datetime


class InMemoryPriceTrackingService:
    """In-memory v1 core for price tracking.

    Semantics (same as the Java v1):
    - A rule fires when the latest price is at or below its target.
    - Dedupe: a rule notifies at most once per crossing; it re-arms only
      after the price recovers strictly above the target (no alert spam
      while the price sits below the threshold).
    - History is an append-only per-product log; every recorded price is
      evaluated against all rules watching that product.
    """

    def __init__(self, clock_ms: Optional[Callable[[], float]] = None) -> None:
        import time
        self._clock_ms = clock_ms or (lambda: time.time() * 1000.0)
        self._rules: Dict[str, WatchRule] = {}
        self._rules_by_product: Dict[str, List[WatchRule]] = {}
        self._history_by_product: Dict[str, List[PricePoint]] = {}
        self._notifications: List[Notification] = []
        self._applied_mutations: set = set()
        self._lock = threading.Lock()

    # --- real API -------------------------------------------------------------
    def add_watch(self, user_id: str, product_id: str, target_price_cents: int) -> WatchRule:
        if target_price_cents < 0:
            raise ValueError("target price must be >= 0")
        with self._lock:
            rule = WatchRule(rule_id=str(uuid.uuid4()), user_id=user_id,
                             product_id=product_id, target_price_cents=target_price_cents)
            self._rules[rule.rule_id] = rule
            self._rules_by_product.setdefault(product_id, []).append(rule)
            return rule

    def record_price(self, product_id: str, price_cents: int) -> List[Notification]:
        """Record a price observation, then evaluate every rule on the product.
        Returns the notifications fired by this observation."""
        if price_cents < 0:
            raise ValueError("price must be >= 0")
        with self._lock:
            now = self._clock_ms()
            self._history_by_product.setdefault(product_id, []).append(
                PricePoint(product_id, price_cents, datetime.fromtimestamp(now / 1000.0)))

            fired: List[Notification] = []
            for rule in self._rules_by_product.get(product_id, []):
                if rule.target_price_cents <= 0:
                    continue  # disabled rule
                if price_cents <= rule.target_price_cents:
                    if not rule.notified:
                        rule.notified = True
                        notification = Notification(
                            notification_id=str(uuid.uuid4()),
                            rule_id=rule.rule_id, user_id=rule.user_id,
                            product_id=product_id, price_cents=price_cents,
                            target_price_cents=rule.target_price_cents,
                            server_ts=datetime.fromtimestamp(now / 1000.0))
                        self._notifications.append(notification)
                        fired.append(notification)
                else:
                    rule.notified = False  # recovered above target: re-arm
            return fired

    def latest_price(self, product_id: str) -> Optional[PricePoint]:
        with self._lock:
            history = self._history_by_product.get(product_id)
            return history[-1] if history else None

    def price_history(self, product_id: str, limit: int) -> List[PricePoint]:
        """Price history for a product, oldest first, capped at limit."""
        with self._lock:
            history = self._history_by_product.get(product_id, [])
            return list(history[-limit:] if limit > 0 else [])

    def notifications(self) -> List[Notification]:
        """All notifications fired so far, oldest first."""
        with self._lock:
            return list(self._notifications)

    def get_rule(self, rule_id: str) -> Optional[WatchRule]:
        with self._lock:
            return self._rules.get(rule_id)

    # --- PriceTrackingPlatformService boundary --------------------------------
    def create(self, owner_id: str, payload: str) -> str:
        return self.add_watch(owner_id, payload, 0).rule_id  # disabled until a target is set

    def get_by_id(self, object_id: str) -> Optional[str]:
        with self._lock:
            rule = self._rules.get(object_id)
            return None if rule is None else rule.summary()

    def mutate(self, object_id: str, mutation_payload: str, idempotency_key: str) -> None:
        """Set a rule's target price (cents) once per idempotency key."""
        with self._lock:
            if idempotency_key in self._applied_mutations:
                return
            rule = self._rules.get(object_id)
            if rule is not None:
                rule.target_price_cents = int(mutation_payload.strip())
                rule.notified = False
            self._applied_mutations.add(idempotency_key)
