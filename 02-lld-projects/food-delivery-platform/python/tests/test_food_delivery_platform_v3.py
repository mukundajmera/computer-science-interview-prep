import importlib.util
import os
import threading

import pytest
from v3_optimized.models import SurgePricingStrategy, Order, OrderState

_PLATFORM_PATH = os.path.join(os.path.dirname(__file__), "..", "v3-optimized", "food_delivery_platform.py")
_spec = importlib.util.spec_from_file_location("food_delivery_platform_v3", _PLATFORM_PATH)
fdp_v3 = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(fdp_v3)

def test_surge_pricing():
    strategy = SurgePricingStrategy()
    assert strategy.calculate_price(10.0, 3, 2) == 12.0
    assert strategy.calculate_price(10.0, 5, 2) == 15.0
    assert strategy.calculate_price(10.0, 5, 0) == 20.0

def test_order_state_transition():
    order = Order("O1", 10.0)
    
    order.transition_state(OrderState.CREATED, OrderState.ACCEPTED)
    assert order.state == OrderState.ACCEPTED
    
    with pytest.raises(ValueError):
        order.transition_state(OrderState.ACCEPTED, OrderState.DELIVERED)


# ---- added for IT-060a: pricing boundaries, order flow and the courier lock of the v3-optimized track ----
def test_v3_surge_pricing_boundaries_are_exclusive():
    strategy = SurgePricingStrategy()
    # ratio 1.0 is not above 1.0, ratio 2.0 is not above 2.0
    assert strategy.calculate_price(10.0, 2, 2) == 10.0
    assert strategy.calculate_price(10.0, 4, 2) == 12.0
    assert strategy.calculate_price(10.0, 5, 2) == 15.0
    assert strategy.calculate_price(10.0, 0, 3) == 10.0


def test_v3_surge_pricing_with_no_drivers_doubles_the_price_even_without_orders():
    strategy = SurgePricingStrategy()
    assert strategy.calculate_price(10.0, 0, 0) == 20.0
    assert strategy.calculate_price(0.0, 7, 0) == 0.0


def test_v3_order_walks_the_full_state_chain_in_order():
    order = Order("O1", 25.0)
    assert order.state == OrderState.CREATED
    for current, nxt in [(OrderState.CREATED, OrderState.ACCEPTED),
                         (OrderState.ACCEPTED, OrderState.PREPARING),
                         (OrderState.PREPARING, OrderState.OUT_FOR_DELIVERY),
                         (OrderState.OUT_FOR_DELIVERY, OrderState.DELIVERED)]:
        order.transition_state(current, nxt)
        assert order.state == nxt
    with pytest.raises(ValueError):
        order.transition_state(OrderState.DELIVERED, OrderState.CREATED)
    assert order.state == OrderState.DELIVERED


def test_v3_order_reports_which_check_failed():
    order = Order("O1", 25.0)
    with pytest.raises(ValueError) as skipped:
        order.transition_state(OrderState.CREATED, OrderState.DELIVERED)
    assert "Invalid state transition" in str(skipped.value)
    with pytest.raises(ValueError) as stale:
        order.transition_state(OrderState.ACCEPTED, OrderState.PREPARING)
    assert "Concurrent modification" in str(stale.value)
    assert order.state == OrderState.CREATED


def test_v3_order_totals_start_equal_and_are_not_changed_by_the_platform():
    order = Order("O1", 40.0)
    assert order.base_total == 40.0 and order.final_total == 40.0
    platform = fdp_v3.FoodDeliveryPlatform()
    assert platform.process_order(order, "D1", True, True) is True
    # Pinned as current behavior: the platform never applies SurgePricingStrategy, so final_total stays the base total.
    assert order.final_total == 40.0


def test_v3_platform_success_ends_out_for_delivery_and_busy_courier_blocks_the_next_order():
    platform = fdp_v3.FoodDeliveryPlatform()
    first = Order("O1", 10.0)
    second = Order("O2", 10.0)
    assert platform.process_order(first, "D1", True, True) is True
    assert first.state == OrderState.OUT_FOR_DELIVERY
    assert platform.process_order(second, "D1", True, True) is False
    # Pinned as current behavior: the blocked order stays in PREPARING.
    assert second.state == OrderState.PREPARING
    third = Order("O3", 10.0)
    assert platform.process_order(third, "D2", True, True) is True


def test_v3_platform_failures_stop_in_the_state_where_they_failed():
    platform = fdp_v3.FoodDeliveryPlatform()
    no_stock = Order("O1", 10.0)
    assert platform.process_order(no_stock, "D1", True, False) is False
    assert no_stock.state == OrderState.CREATED
    # Pinned as current behavior: a rejection after acceptance leaves the order in ACCEPTED.
    rejected = Order("O2", 10.0)
    assert platform.process_order(rejected, "D1", False, True) is False
    assert rejected.state == OrderState.ACCEPTED
    # The courier was never taken by the failed orders.
    assert platform.process_order(Order("O3", 10.0), "D1", True, True) is True


def test_v3_courier_can_be_reused_after_the_lock_is_released():
    platform = fdp_v3.FoodDeliveryPlatform()
    assert platform.process_order(Order("O1", 10.0), "D1", True, True) is True
    platform._release_driver_thread_safe("D1")
    assert platform.process_order(Order("O2", 10.0), "D1", True, True) is True
    # Releasing a courier that was never seen is a no-op.
    platform._release_driver_thread_safe("UNKNOWN")


def test_v3_competing_orders_for_one_courier_give_exactly_one_success():
    platform = fdp_v3.FoodDeliveryPlatform()
    barrier = threading.Barrier(10)
    results = []
    lock = threading.Lock()

    def work(i):
        order = Order("O%d" % i, 10.0)
        barrier.wait()
        ok = platform.process_order(order, "D1", True, True)
        with lock:
            results.append(ok)

    threads = [threading.Thread(target=work, args=(i,)) for i in range(10)]
    for t in threads:
        t.start()
    for t in threads:
        t.join(timeout=5)
    assert len(results) == 10
    assert results.count(True) == 1
