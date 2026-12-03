import pytest
import threading
from v2_extended.models import Location, Driver, Restaurant, NearestDriverStrategy, DriverManager, FoodDeliveryPlatform, Order, OrderState

def test_nearest_driver():
    rest = Restaurant("R1", Location(0, 0))
    d1 = Driver("D1", Location(0, 10))
    d2 = Driver("D2", Location(0, 5))
    
    strategy = NearestDriverStrategy()
    nearest = strategy.dispatch(rest, [d1, d2])
    
    assert nearest is not None
    assert nearest.id == "D2"

def test_driver_manager():
    strategy = NearestDriverStrategy()
    manager = DriverManager(strategy)
    
    d1 = Driver("D1", Location(0, 5))
    manager.add_driver(d1)
    
    rest = Restaurant("R1", Location(0, 0))
    assigned = manager.assign_driver(rest)
    
    assert assigned is not None
    assert assigned.id == "D1"
    assert not assigned.available

@pytest.fixture
def platform_setup():
    strategy = NearestDriverStrategy()
    manager = DriverManager(strategy)
    shared_driver = Driver("D1", Location(0, 5))
    manager.add_driver(shared_driver)
    platform = FoodDeliveryPlatform(manager)
    rest = Restaurant("R1", Location(0, 0))
    return platform, manager, rest, shared_driver

def test_concurrent_driver_assignment(platform_setup):
    platform, manager, rest, shared_driver = platform_setup
    
    num_threads = 10
    barrier = threading.Barrier(num_threads)
    success_count = 0
    success_lock = threading.Lock()
    
    def process(order_id):
        nonlocal success_count
        order = Order(order_id, 10.0)
        barrier.wait()
        if platform.process_order(order, rest, True, True):
            with success_lock:
                success_count += 1
                
    threads = []
    for i in range(num_threads):
        t = threading.Thread(target=process, args=(f"O{i}",))
        threads.append(t)
        t.start()
        
    for t in threads:
        t.join(timeout=5)
        
    assert success_count == 1

def test_duplicate_order_requests(platform_setup):
    platform, manager, rest, shared_driver = platform_setup
    order = Order("O1", 10.0)
    
    first = platform.process_order(order, rest, True, True)
    second = platform.process_order(order, rest, True, True)
    
    assert first is True
    assert second is False
    assert order.final_total == 10.0

def test_late_acceptance_preserves_total(platform_setup):
    platform, manager, rest, shared_driver = platform_setup
    order = Order("O1", 10.0)
    
    success = platform.process_order(order, rest, False, True)
    
    assert success is False
    assert order.final_total == 10.0

def test_unavailable_stock_preserves_total(platform_setup):
    platform, manager, rest, shared_driver = platform_setup
    order = Order("O1", 10.0)
    
    success = platform.process_order(order, rest, True, False)
    
    assert success is False
    assert order.final_total == 10.0


# ---- added for IT-060a: dispatch, claiming and order states of the v2-extended track ----


def test_v2_location_distance_is_euclidean_and_zero_for_the_same_point():
    assert Location(0, 0).distance_to(Location(3, 4)) == 5.0
    assert Location(2, 2).distance_to(Location(2, 2)) == 0.0
    assert Location(3, 4).distance_to(Location(0, 0)) == 5.0


def test_v2_nearest_strategy_skips_busy_drivers_and_returns_none_when_nobody_is_free():
    rest = Restaurant("R1", Location(0, 0))
    near = Driver("NEAR", Location(0, 1))
    far = Driver("FAR", Location(0, 9))
    near.set_available(False)
    strategy = NearestDriverStrategy()
    assert strategy.dispatch(rest, [near, far]).id == "FAR"
    far.set_available(False)
    assert strategy.dispatch(rest, [near, far]) is None
    assert strategy.dispatch(rest, []) is None


def test_v2_nearest_strategy_picks_the_first_driver_on_a_distance_tie():
    rest = Restaurant("R1", Location(0, 0))
    a = Driver("A", Location(0, 5))
    b = Driver("B", Location(5, 0))
    assert NearestDriverStrategy().dispatch(rest, [a, b]).id == "A"
    assert NearestDriverStrategy().dispatch(rest, [b, a]).id == "B"


def test_v2_driver_manager_hands_out_drivers_nearest_first_then_none():
    manager = DriverManager(NearestDriverStrategy())
    manager.add_driver(Driver("D1", Location(0, 9)))
    manager.add_driver(Driver("D2", Location(0, 2)))
    rest = Restaurant("R1", Location(0, 0))
    assert manager.assign_driver(rest).id == "D2"
    assert manager.assign_driver(rest).id == "D1"
    assert manager.assign_driver(rest) is None


def test_v2_driver_claim_is_exclusive_until_released():
    driver = Driver("D1", Location(0, 0))
    assert driver.available is True
    assert driver.try_claim() is True
    assert driver.available is False
    assert driver.try_claim() is False
    driver.release()
    assert driver.available is True
    # Releasing a driver that is already free is harmless.
    driver.release()
    assert driver.available is True


def test_v2_successful_order_ends_in_courier_dispatch_and_holds_the_driver(platform_setup):
    platform, manager, rest, driver = platform_setup
    order = Order("O1", 10.0)
    assert platform.process_order(order, rest, True, True) is True
    assert order.state == OrderState.COURIER_DISPATCH
    assert driver.available is False


def test_v2_failed_orders_stop_in_the_state_where_they_failed(platform_setup):
    platform, manager, rest, driver = platform_setup
    no_stock = Order("O1", 10.0)
    assert platform.process_order(no_stock, rest, True, False) is False
    assert no_stock.state == OrderState.CREATED
    # Pinned as current behavior: a rejected order is left in RESERVATION; nothing rolls it back.
    rejected = Order("O2", 10.0)
    assert platform.process_order(rejected, rest, False, True) is False
    assert rejected.state == OrderState.RESERVATION
    assert driver.available is True


def test_v2_second_order_fails_while_the_only_driver_is_busy(platform_setup):
    platform, manager, rest, driver = platform_setup
    assert platform.process_order(Order("O1", 10.0), rest, True, True) is True
    second = Order("O2", 12.0)
    assert platform.process_order(second, rest, True, True) is False
    # Pinned as current behavior: the order stays ACCEPTED when no driver is free.
    assert second.state == OrderState.ACCEPTED
    assert second.final_total == 12.0


def test_v2_platform_without_a_driver_manager_cannot_dispatch():
    platform = FoodDeliveryPlatform()
    order = Order("O1", 10.0)
    assert platform.process_order(order, Restaurant("R1", Location(0, 0)), True, True) is False
    assert order.state == OrderState.ACCEPTED


def test_v2_driver_is_released_when_the_dispatch_transition_loses_a_race():
    class RacingStrategy(NearestDriverStrategy):
        def __init__(self, order):
            self.order = order

        def dispatch(self, restaurant, drivers):
            chosen = super().dispatch(restaurant, drivers)
            # Another request changes the order after acceptance but before dispatch.
            self.order.state = OrderState.PAYMENT
            return chosen

    order = Order("O1", 10.0)
    manager = DriverManager(RacingStrategy(order))
    driver = Driver("D1", Location(0, 1))
    manager.add_driver(driver)
    platform = FoodDeliveryPlatform(manager)
    assert platform.process_order(order, Restaurant("R1", Location(0, 0)), True, True) is False
    assert driver.available is True
    assert order.state == OrderState.PAYMENT


def test_v2_order_rejects_skipped_steps_and_stale_expected_states():
    order = Order("O1", 10.0)
    with pytest.raises(ValueError) as skipped:
        order.transition_state(OrderState.CREATED, OrderState.ACCEPTED)
    assert "Invalid state transition" in str(skipped.value)
    with pytest.raises(ValueError) as stale:
        order.transition_state(OrderState.RESERVATION, OrderState.ACCEPTED)
    assert "Concurrent modification" in str(stale.value)
    assert order.state == OrderState.CREATED
