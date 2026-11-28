"""v3-optimized food delivery: batching, geo-indexed lookup, bounded queue.

Three doc-named improvements on top of the merged v2 (which owns order
state, cancellation and idempotent placement):

1. Batched deliveries (FOLLOW-UPS): DeliveryBatch groups orders from one
   restaurant heading to the same zone into a single courier run. The
   batch advances as a whole: every order must be READY_FOR_PICKUP
   before the batch goes OUT_FOR_DELIVERY.
2. Geo-indexed courier lookup (FOLLOW-UPS): GridDriverIndex buckets
   couriers by grid cell, so dispatch inspects only the cells near the
   pickup instead of scanning every courier. The candidate set is
   bounded by the search rings, not by the fleet size.
3. Bounded dispatch queue (back-pressure): BoundedOrderQueue caps
   pending orders. offer() returns False past capacity instead of
   letting the backlog grow without bound, so load shows up as a
   rejection the caller can react to.

Location updates stay behind simple coordinates (PITFALLS: live GPS
pipelines are an HLD concern), and placement/idempotency stay in v2's
OrderService.
"""
from collections import deque
from typing import Dict, List, Optional, Tuple

from enums_v2 import OrderStatus
from service_v2 import Order


class GridDriverIndex:
    """Courier positions bucketed into a uniform grid.

    register() stores a courier's cell; nearest() scans only the
    (2 * rings + 1)^2 cells around the query point. With cell_size and
    rings fixed, the candidate set is bounded no matter how large the
    fleet grows, which is the point of a geo index.
    """

    def __init__(self, cell_size: float = 1.0, search_rings: int = 1):
        if cell_size <= 0:
            raise ValueError("cell_size must be > 0")
        if search_rings < 0:
            raise ValueError("search_rings must be >= 0")
        self._cell_size = cell_size
        self._rings = search_rings
        self._cells: Dict[Tuple[int, int], List[str]] = {}
        self._entries: Dict[str, Tuple[float, float, bool]] = {}

    def _cell(self, x: float, y: float) -> Tuple[int, int]:
        return (int(x // self._cell_size), int(y // self._cell_size))

    def register(self, driver_id: str, x: float, y: float,
                 available: bool = True) -> None:
        self.unregister(driver_id)
        self._entries[driver_id] = (x, y, available)
        self._cells.setdefault(self._cell(x, y), []).append(driver_id)

    def unregister(self, driver_id: str) -> None:
        entry = self._entries.pop(driver_id, None)
        if entry is not None:
            cell = self._cell(entry[0], entry[1])
            bucket = self._cells.get(cell)
            if bucket is not None and driver_id in bucket:
                bucket.remove(driver_id)

    def set_available(self, driver_id: str, available: bool) -> None:
        x, y, _ = self._entries[driver_id]
        self._entries[driver_id] = (x, y, available)

    def candidates(self, x: float, y: float) -> List[str]:
        """Driver ids in the cells within search_rings of (x, y)."""
        cx, cy = self._cell(x, y)
        found: List[str] = []
        for dx in range(-self._rings, self._rings + 1):
            for dy in range(-self._rings, self._rings + 1):
                found.extend(self._cells.get((cx + dx, cy + dy), []))
        return found

    def nearest(self, x: float, y: float) -> Optional[str]:
        """Nearest available driver inside the bounded candidate set."""
        best_id: Optional[str] = None
        best_dist = float("inf")
        for driver_id in self.candidates(x, y):
            dx_, dy_, available = self._entries[driver_id]
            if not available:
                continue
            dist = (dx_ - x) ** 2 + (dy_ - y) ** 2
            if dist < best_dist:
                best_dist = dist
                best_id = driver_id
        return best_id

    def zone_of(self, x: float, y: float) -> str:
        """Coarse zone label for batching nearby customers."""
        cx, cy = self._cell(x, y)
        return "%d:%d" % (cx, cy)


class DeliveryBatch:
    """One courier's run: several orders from one restaurant to one zone.

    Batching rule from FOLLOW-UPS: same restaurant, nearby customers
    (same zone here), and the batch moves as a whole - every order must
    be READY_FOR_PICKUP before the batch leaves.
    """

    def __init__(self, batch_id: str, restaurant_name: str, zone: str,
                 max_orders: int = 3):
        if max_orders < 1:
            raise ValueError("max_orders must be >= 1")
        self.id = batch_id
        self.restaurant_name = restaurant_name
        self.zone = zone
        self.max_orders = max_orders
        self._orders: List[Order] = []
        self._sealed = False

    @property
    def orders(self) -> List[Order]:
        return list(self._orders)

    def has_room(self) -> bool:
        return len(self._orders) < self.max_orders

    def add(self, order: Order, zone: str) -> bool:
        """Adds an order only if it fits the batch's route.

        Any pre-pickup state is fine: pick_up_all() is the gate that
        verifies readiness, so orders can join while still PLACED or
        PREPARING.
        """
        if order.restaurant.get_name() != self.restaurant_name:
            return False
        if zone != self.zone:
            return False
        if self._sealed or not self.has_room():
            return False
        self._orders.append(order)
        return True

    def pick_up_all(self) -> None:
        """Verifies every order is ready, then moves the batch out.

        Raises without advancing anything if one order is not
        READY_FOR_PICKUP, so the batch never leaves half-loaded.
        """
        for order in self._orders:
            if order.get_state().get_status() != OrderStatus.READY_FOR_PICKUP:
                raise ValueError(
                    "Order %s is %s; the batch cannot leave yet." % (
                        order.id, order.get_state().get_status().name))
        for order in self._orders:
            order.next_state()
        self._sealed = True  # no late joins once the batch has left

    def deliver(self, order: Order) -> None:
        """Marks one order delivered; the rest of the batch continues."""
        if order not in self._orders:
            raise ValueError("Order %s is not in this batch." % order.id)
        if order.get_state().get_status() != OrderStatus.OUT_FOR_DELIVERY:
            raise ValueError("Order %s is not out for delivery." % order.id)
        order.next_state()

    def is_complete(self) -> bool:
        return bool(self._orders) and all(
            order.get_state().get_status() == OrderStatus.DELIVERED
            for order in self._orders)


class BoundedOrderQueue:
    """Pending dispatch orders with a hard capacity.

    Past capacity, offer() returns False (and counts the rejection)
    instead of enqueueing: the backlog is bounded and overload surfaces
    as an explicit answer the caller can retry or shed.
    """

    def __init__(self, capacity: int):
        if capacity < 1:
            raise ValueError("capacity must be >= 1")
        self._capacity = capacity
        self._queue = deque()
        self._rejected = 0

    def offer(self, item) -> bool:
        if len(self._queue) >= self._capacity:
            self._rejected += 1
            return False
        self._queue.append(item)
        return True

    def poll(self):
        if not self._queue:
            return None
        return self._queue.popleft()

    def push_front(self, item) -> bool:
        """Returns an item to the head (dispatch retry); still bounded."""
        if len(self._queue) >= self._capacity:
            self._rejected += 1
            return False
        self._queue.appendleft(item)
        return True

    def __len__(self) -> int:
        return len(self._queue)

    def rejected_count(self) -> int:
        return self._rejected


class DispatchServiceV3:
    """Wires the queue, the grid index and batching together.

    submit() enqueues (order, zone) behind the bounded queue.
    dispatch_next() pops one order, reuses an open batch for the same
    restaurant and zone when one has room, otherwise starts a new batch
    with the nearest available courier from the grid index.
    """

    def __init__(self, index: GridDriverIndex, queue_capacity: int = 100,
                 batch_max_orders: int = 3):
        self.index = index
        self.queue = BoundedOrderQueue(queue_capacity)
        self._batch_max = batch_max_orders
        self._open_batches: List[DeliveryBatch] = []
        self._batch_seq = 0
        self._batch_couriers: Dict[str, str] = {}

    def submit(self, order: Order, customer_x: float, customer_y: float) -> bool:
        zone = self.index.zone_of(customer_x, customer_y)
        return self.queue.offer((order, zone))

    def dispatch_next(self) -> Optional[DeliveryBatch]:
        """Dispatches the oldest queued order, or None when idle/starved.

        Returns None without dequeuing when no courier is available, so
        orders are only consumed once a courier exists for them.
        """
        item = self.queue.poll()
        if item is None:
            return None
        order, zone = item

        for batch in self._open_batches:
            if batch.add(order, zone):
                return batch

        # Location is abstracted to coordinates (PITFALLS: GPS pipelines
        # are out of LLD scope); the restaurant address geocode happens
        # outside this class. The demo keys the lookup off the zone.
        zx, zy = (float(part) for part in zone.split(":"))
        courier_id = self.index.nearest(zx, zy)
        if courier_id is None:
            # No courier in range: put the order back at the front so a
            # later dispatch can retry after a courier registers.
            self.queue.push_front((order, zone))
            return None

        self._batch_seq += 1
        batch = DeliveryBatch("B%d" % self._batch_seq,
                              order.restaurant.get_name(), zone,
                              self._batch_max)
        batch.add(order, zone)
        self.index.set_available(courier_id, False)
        self._batch_couriers[batch.id] = courier_id
        self._open_batches.append(batch)
        return batch

    def courier_of(self, batch: DeliveryBatch) -> Optional[str]:
        return self._batch_couriers.get(batch.id)

    def close_batch(self, batch: DeliveryBatch) -> None:
        """Frees the courier once the batch fully delivered."""
        if not batch.is_complete():
            raise ValueError("Batch %s is not complete." % batch.id)
        self._open_batches.remove(batch)
        courier_id = self._batch_couriers.pop(batch.id)
        self.index.set_available(courier_id, True)
