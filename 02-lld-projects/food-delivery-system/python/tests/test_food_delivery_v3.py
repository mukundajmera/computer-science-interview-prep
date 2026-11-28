import sys
import os
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '../v2-extended')))
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '../v3-optimized')))

from enums_v2 import OrderStatus
from models_v2 import Customer, Restaurant, MenuItem, OrderItem
from service_v2 import Order, OrderService
from strategies_v2 import StandardPricingStrategy
from service_v3 import (GridDriverIndex, DeliveryBatch, BoundedOrderQueue,
                        DispatchServiceV3)


def make_order(order_id="O1", restaurant=None, total=30.0):
    if restaurant is None:
        restaurant = Restaurant("Pizza Place")
    order = Order(order_id, Customer("U1", "Test"), restaurant,
                  StandardPricingStrategy())
    item = MenuItem("M1", "Pizza", total)
    order.add_item(OrderItem(item, 1))
    return order


def advance_to_ready(order):
    order.next_state()  # PLACED -> PREPARING
    order.next_state()  # PREPARING -> READY_FOR_PICKUP


class TestV2Parity(unittest.TestCase):
    """v3 builds on v2's order model; the core v1/v2 behaviors must
    still hold when orders flow through v3 objects."""

    def test_order_lifecycle_unchanged(self):
        order = make_order()
        self.assertEqual(order.get_state().get_status(), OrderStatus.PLACED)
        advance_to_ready(order)
        order.next_state()
        self.assertEqual(order.get_state().get_status(), OrderStatus.OUT_FOR_DELIVERY)
        order.next_state()
        self.assertEqual(order.get_state().get_status(), OrderStatus.DELIVERED)

    def test_cancellation_refund_math_unchanged(self):
        order = make_order(total=30.0)
        result = order.cancel()
        self.assertTrue(result.cancelled)
        # StandardPricingStrategy adds a $5 delivery fee: total is $35.
        self.assertAlmostEqual(result.refund, 35.0)

    def test_idempotent_placement_still_works(self):
        service = OrderService()
        first, created = service.place_order("key-1", lambda: make_order())
        second, created_again = service.place_order("key-1", lambda: make_order("O2"))
        self.assertTrue(created)
        self.assertFalse(created_again)
        self.assertIs(first, second)


class TestGridDriverIndex(unittest.TestCase):
    def test_nearest_returns_closest_available(self):
        index = GridDriverIndex(cell_size=1.0, search_rings=1)
        index.register("d-far", 1.5, 1.5)
        index.register("d-near", 0.4, 0.4)
        self.assertEqual(index.nearest(0.1, 0.1), "d-near")

    def test_unavailable_drivers_skipped(self):
        index = GridDriverIndex(cell_size=1.0, search_rings=1)
        index.register("d-near", 0.4, 0.4, available=False)
        index.register("d-far", 1.5, 1.5)
        self.assertEqual(index.nearest(0.1, 0.1), "d-far")

    def test_lookup_bounded_by_rings(self):
        # A driver 10 cells away is closer than nobody, but outside the
        # search rings the candidate set excludes them: the lookup is
        # bounded by rings, not fleet size.
        index = GridDriverIndex(cell_size=1.0, search_rings=1)
        index.register("d-outside", 10.2, 10.2)
        self.assertIsNone(index.nearest(0.1, 0.1))
        self.assertEqual(index.candidates(0.1, 0.1), [])

    def test_unregister_removes_driver(self):
        index = GridDriverIndex(cell_size=1.0, search_rings=1)
        index.register("d1", 0.4, 0.4)
        index.unregister("d1")
        self.assertIsNone(index.nearest(0.1, 0.1))

    def test_reregister_moves_cells(self):
        index = GridDriverIndex(cell_size=1.0, search_rings=1)
        index.register("d1", 0.4, 0.4)
        index.register("d1", 50.5, 50.5)  # moved far away
        self.assertIsNone(index.nearest(0.1, 0.1))


class TestBoundedOrderQueue(unittest.TestCase):
    def test_offer_rejects_past_capacity(self):
        queue = BoundedOrderQueue(2)
        self.assertTrue(queue.offer("a"))
        self.assertTrue(queue.offer("b"))
        self.assertFalse(queue.offer("c"))
        self.assertEqual(queue.rejected_count(), 1)
        self.assertEqual(len(queue), 2)

    def test_fifo_order(self):
        queue = BoundedOrderQueue(3)
        queue.offer("a")
        queue.offer("b")
        self.assertEqual(queue.poll(), "a")
        self.assertEqual(queue.poll(), "b")
        self.assertIsNone(queue.poll())

    def test_push_front_for_retry(self):
        queue = BoundedOrderQueue(3)
        queue.offer("a")
        queue.offer("b")
        item = queue.poll()
        queue.push_front(item)
        self.assertEqual(queue.poll(), "a")


class TestDeliveryBatch(unittest.TestCase):
    def test_rejects_different_restaurant(self):
        batch = DeliveryBatch("B1", "Pizza Place", "0:0")
        other = make_order("O2", restaurant=Restaurant("Burger Barn"))
        self.assertFalse(batch.add(other, "0:0"))

    def test_rejects_different_zone(self):
        batch = DeliveryBatch("B1", "Pizza Place", "0:0")
        self.assertFalse(batch.add(make_order(), "9:9"))

    def test_capacity_bound(self):
        batch = DeliveryBatch("B1", "Pizza Place", "0:0", max_orders=1)
        self.assertTrue(batch.add(make_order("O1"), "0:0"))
        self.assertFalse(batch.add(make_order("O2"), "0:0"))

    def test_pick_up_all_requires_every_order_ready(self):
        batch = DeliveryBatch("B1", "Pizza Place", "0:0")
        ready = make_order("O1")
        advance_to_ready(ready)
        not_ready = make_order("O2")  # still PLACED
        batch.add(ready, "0:0")
        batch.add(not_ready, "0:0")
        with self.assertRaises(ValueError):
            batch.pick_up_all()
        # Nothing advanced: the ready order must not leave without the batch.
        self.assertEqual(ready.get_state().get_status(), OrderStatus.READY_FOR_PICKUP)

    def test_sealed_batch_rejects_late_joins(self):
        batch = DeliveryBatch("B1", "Pizza Place", "0:0")
        order = make_order("O1")
        advance_to_ready(order)
        batch.add(order, "0:0")
        batch.pick_up_all()
        self.assertFalse(batch.add(make_order("O2"), "0:0"))

    def test_batch_advances_as_a_whole_and_completes(self):
        batch = DeliveryBatch("B1", "Pizza Place", "0:0")
        first = make_order("O1")
        second = make_order("O2")
        advance_to_ready(first)
        advance_to_ready(second)
        batch.add(first, "0:0")
        batch.add(second, "0:0")
        batch.pick_up_all()
        self.assertEqual(first.get_state().get_status(), OrderStatus.OUT_FOR_DELIVERY)
        self.assertEqual(second.get_state().get_status(), OrderStatus.OUT_FOR_DELIVERY)
        self.assertFalse(batch.is_complete())
        batch.deliver(first)
        self.assertFalse(batch.is_complete())
        batch.deliver(second)
        self.assertTrue(batch.is_complete())


class TestDispatchServiceV3(unittest.TestCase):
    def setUp(self):
        self.index = GridDriverIndex(cell_size=1.0, search_rings=1)
        self.service = DispatchServiceV3(self.index, queue_capacity=2,
                                         batch_max_orders=3)

    def test_submit_bounded_by_queue(self):
        self.assertTrue(self.service.submit(make_order("O1"), 0.2, 0.2))
        self.assertTrue(self.service.submit(make_order("O2"), 0.2, 0.2))
        self.assertFalse(self.service.submit(make_order("O3"), 0.2, 0.2))
        self.assertEqual(self.service.queue.rejected_count(), 1)

    def test_dispatch_assigns_nearest_courier_and_marks_busy(self):
        self.index.register("d1", 0.4, 0.4)
        self.index.register("d2", 0.6, 0.6)
        self.service.submit(make_order("O1"), 0.2, 0.2)
        batch = self.service.dispatch_next()
        self.assertIsNotNone(batch)
        self.assertEqual(self.service.courier_of(batch), "d1")
        # d1 is now unavailable for the next lookup.
        self.assertEqual(self.index.nearest(0.1, 0.1), "d2")

    def test_dispatch_reuses_open_batch_for_same_route(self):
        self.index.register("d1", 0.4, 0.4)
        self.service.submit(make_order("O1"), 0.2, 0.2)
        self.service.submit(make_order("O2"), 0.3, 0.3)  # same zone 0:0
        first = self.service.dispatch_next()
        second = self.service.dispatch_next()
        self.assertIs(first, second)
        self.assertEqual(len(second.orders), 2)

    def test_dispatch_returns_none_when_no_courier(self):
        self.service.submit(make_order("O1"), 0.2, 0.2)
        self.assertIsNone(self.service.dispatch_next())
        # The order went back to the queue, not lost.
        self.assertEqual(len(self.service.queue), 1)
        self.index.register("d1", 0.4, 0.4)
        self.assertIsNotNone(self.service.dispatch_next())

    def test_close_batch_frees_courier(self):
        self.index.register("d1", 0.4, 0.4)
        self.service.submit(make_order("O1"), 0.2, 0.2)
        batch = self.service.dispatch_next()
        order = batch.orders[0]
        advance_to_ready(order)
        batch.pick_up_all()
        batch.deliver(order)
        self.service.close_batch(batch)
        self.assertEqual(self.index.nearest(0.1, 0.1), "d1")

    def test_close_batch_rejects_incomplete(self):
        self.index.register("d1", 0.4, 0.4)
        self.service.submit(make_order("O1"), 0.2, 0.2)
        batch = self.service.dispatch_next()
        with self.assertRaises(ValueError):
            self.service.close_batch(batch)


if __name__ == "__main__":
    unittest.main()
