"""Quick Commerce Delivery - V1 Basic
Availability lookup, order placement, dark-store reservation and rider batching.
"""

from __future__ import annotations

import math
import threading
import uuid
from dataclasses import dataclass, field
from datetime import datetime
from typing import Dict, List, Optional, Protocol, Tuple


@dataclass
class AvailabilityItem:
    item_id: str
    center_id: str
    available_qty: int
    eta_minutes: int


@dataclass
class OrderLine:
    item_id: str
    qty: int


class NearbyCenterResolver(Protocol):
    def resolve(self, lat: float, lng: float, limit: int) -> List[str]:
        ...


class InventoryRepository(Protocol):
    def query(self, center_id: str, query: str, page: int, page_size: int) -> List[AvailabilityItem]:
        ...

    def reserve(self, center_id: str, lines: List[OrderLine]) -> bool:
        ...


class OrderRepository(Protocol):
    def create(self, user_id: str, center_id: str, lines: List[OrderLine], idempotency_key: str, created_at: datetime) -> str:
        ...

    def find_by_idempotency_key(self, idempotency_key: str) -> Optional[str]:
        ...


def distance_km(lat1: float, lng1: float, lat2: float, lng2: float) -> float:
    """Great-circle distance in kilometers (haversine)."""
    r = 6371.0
    d_lat = math.radians(lat2 - lat1)
    d_lng = math.radians(lng2 - lng1)
    a = (math.sin(d_lat / 2) ** 2
         + math.cos(math.radians(lat1)) * math.cos(math.radians(lat2))
         * math.sin(d_lng / 2) ** 2)
    return 2 * r * math.asin(math.sqrt(a))


def eta_minutes(distance: float) -> int:
    """ETA in minutes at an assumed 30 km/h rider speed, minimum 1."""
    return max(1, round(distance / 30.0 * 60.0))


class InMemoryCenterResolver:
    """Dark-store registry; resolve returns nearest centers first."""

    def __init__(self) -> None:
        self._centers: Dict[str, Tuple[float, float]] = {}
        self._lock = threading.Lock()

    def add_center(self, center_id: str, lat: float, lng: float) -> None:
        with self._lock:
            self._centers[center_id] = (lat, lng)

    def resolve(self, lat: float, lng: float, limit: int) -> List[str]:
        with self._lock:
            ranked = sorted(
                self._centers.items(),
                key=lambda kv: (distance_km(lat, lng, kv[1][0], kv[1][1]), kv[0]),
            )
            return [center_id for center_id, _ in ranked[:max(limit, 0)]]

    def location_of(self, center_id: str) -> Optional[Tuple[float, float]]:
        return self._centers.get(center_id)


class InMemoryInventoryRepository:
    """Per-center stock with atomic all-or-nothing reservation."""

    def __init__(self, centers: InMemoryCenterResolver) -> None:
        self._centers = centers
        self._stock: Dict[str, Dict[str, int]] = {}  # center -> item -> qty
        self._lock = threading.Lock()

    def set_stock(self, center_id: str, item_id: str, qty: int) -> None:
        with self._lock:
            self._stock.setdefault(center_id, {})[item_id] = qty

    def query(self, center_id: str, query: str, page: int, page_size: int) -> List[AvailabilityItem]:
        return self.query_from(center_id, query, page, page_size, None, None)

    def query_from(self, center_id: str, query: str, page: int, page_size: int,
                   shopper_lat: Optional[float], shopper_lng: Optional[float]) -> List[AvailabilityItem]:
        """Substring match on item id, sorted, paginated; eta reflects the shopper."""
        with self._lock:
            center_stock = self._stock.get(center_id, {})
            eta = 1
            if shopper_lat is not None and shopper_lng is not None:
                loc = self._centers.location_of(center_id)
                if loc is not None:
                    eta = eta_minutes(distance_km(shopper_lat, shopper_lng, loc[0], loc[1]))
            matching = sorted(item for item in center_stock if query in item)
            start = max(0, (max(page, 1) - 1) * max(page_size, 1))
            return [AvailabilityItem(item, center_id, center_stock[item], eta)
                    for item in matching[start:start + page_size]]

    def reserve(self, center_id: str, lines: List[OrderLine]) -> bool:
        """Decrement every line iff all are in stock at this center; otherwise no-op."""
        with self._lock:
            center_stock = self._stock.get(center_id)
            if center_stock is None:
                return False
            for line in lines:
                if line.qty <= 0 or center_stock.get(line.item_id, 0) < line.qty:
                    return False
            for line in lines:
                center_stock[line.item_id] -= line.qty
            return True

    def available(self, center_id: str, item_id: str) -> int:
        with self._lock:
            return self._stock.get(center_id, {}).get(item_id, 0)


@dataclass
class OrderRecord:
    order_id: str
    user_id: str
    center_id: str
    lines: List[OrderLine]
    created_at: datetime
    assigned: bool = False


class InMemoryOrderRepository:
    """Idempotent order store, insertion-ordered for batching."""

    def __init__(self) -> None:
        self._by_idempotency_key: Dict[str, str] = {}
        self._by_id: Dict[str, OrderRecord] = {}
        self._lock = threading.Lock()

    def create(self, user_id: str, center_id: str, lines: List[OrderLine], idempotency_key: str, created_at: datetime) -> str:
        with self._lock:
            prior = self._by_idempotency_key.get(idempotency_key)
            if prior is not None:
                return prior
            order_id = str(uuid.uuid4())
            self._by_id[order_id] = OrderRecord(order_id, user_id, center_id, list(lines), created_at)
            self._by_idempotency_key[idempotency_key] = order_id
            return order_id

    def find_by_idempotency_key(self, idempotency_key: str) -> Optional[str]:
        with self._lock:
            return self._by_idempotency_key.get(idempotency_key)

    def get(self, order_id: str) -> Optional[OrderRecord]:
        with self._lock:
            return self._by_id.get(order_id)

    def unassigned_at(self, center_id: str) -> List[OrderRecord]:
        """Orders at a center not yet assigned to a batch, oldest first."""
        with self._lock:
            return [r for r in self._by_id.values()
                    if r.center_id == center_id and not r.assigned]


class AvailabilityService:
    """Real v1: location-aware availability lookup and idempotent order placement."""

    def __init__(self, resolver: Optional[NearbyCenterResolver] = None,
                 inventory_repository: Optional[InventoryRepository] = None,
                 order_repository: Optional[OrderRepository] = None) -> None:
        centers = resolver or InMemoryCenterResolver()
        self.resolver = centers
        self.inventory_repository = inventory_repository or InMemoryInventoryRepository(centers)  # type: ignore[arg-type]
        self.order_repository = order_repository or InMemoryOrderRepository()

    def lookup(self, lat: float, lng: float, query: str, page: int, page_size: int) -> List[AvailabilityItem]:
        centers = self.resolver.resolve(lat, lng, 10)
        results: List[AvailabilityItem] = []
        for center_id in centers:
            repo = self.inventory_repository
            if isinstance(repo, InMemoryInventoryRepository):
                center_items = repo.query_from(center_id, query, page, page_size, lat, lng)
            else:
                center_items = repo.query(center_id, query, page, page_size)
            for item in center_items:
                if len(results) < page_size:
                    results.append(item)
            if len(results) >= page_size:
                break
        return results

    def place_order(self, user_id: str, lat: float, lng: float, lines: List[OrderLine], idempotency_key: str) -> str:
        existing = self.order_repository.find_by_idempotency_key(idempotency_key)
        if existing is not None:
            return existing
        for center_id in self.resolver.resolve(lat, lng, 10):
            if self.inventory_repository.reserve(center_id, lines):
                return self.order_repository.create(user_id, center_id, lines, idempotency_key, datetime.now())
        raise RuntimeError("Insufficient inventory in nearby centers")


@dataclass
class Rider:
    rider_id: str
    center_id: str
    capacity: int  # max orders per batch
    busy: bool = False


@dataclass
class Batch:
    batch_id: str
    rider_id: str
    center_id: str
    order_ids: List[str] = field(default_factory=list)


class RiderAssignmentService:
    """Order batching and rider assignment for one dark store: free riders
    each take the oldest unassigned orders, up to their capacity, as one
    batch; completing a batch frees the rider. Same semantics as Java."""

    def __init__(self, orders: InMemoryOrderRepository) -> None:
        self._orders = orders
        self._riders: Dict[str, Rider] = {}
        self._batches: Dict[str, Batch] = {}
        self._lock = threading.Lock()

    def add_rider(self, rider_id: str, center_id: str, capacity: int) -> None:
        if capacity <= 0:
            raise ValueError("capacity must be > 0")
        with self._lock:
            self._riders[rider_id] = Rider(rider_id, center_id, capacity)

    def assign_batches(self, center_id: str) -> List[Batch]:
        """Greedily hand the oldest unassigned orders to free riders, one batch each."""
        with self._lock:
            pending = self._orders.unassigned_at(center_id)
            made: List[Batch] = []
            for rider in self._riders.values():
                if not pending:
                    break
                if rider.busy or rider.center_id != center_id:
                    continue
                order_ids: List[str] = []
                while len(order_ids) < rider.capacity and pending:
                    order = pending.pop(0)
                    order.assigned = True
                    order_ids.append(order.order_id)
                rider.busy = True
                batch = Batch(str(uuid.uuid4()), rider.rider_id, center_id, order_ids)
                self._batches[batch.batch_id] = batch
                made.append(batch)
            return made

    def complete_batch(self, batch_id: str) -> bool:
        """Mark a batch delivered: its rider becomes free for the next assignment."""
        with self._lock:
            batch = self._batches.pop(batch_id, None)
            if batch is None:
                return False
            rider = self._riders.get(batch.rider_id)
            if rider is not None:
                rider.busy = False
            return True

    def get_rider(self, rider_id: str) -> Optional[Rider]:
        with self._lock:
            return self._riders.get(rider_id)

    def get_batch(self, batch_id: str) -> Optional[Batch]:
        with self._lock:
            return self._batches.get(batch_id)
