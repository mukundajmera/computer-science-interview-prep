"""
Tests for the v3-optimized track of parking-lot (Python).

v3 grew from v1: no reservations or payments. It adds threading locks around
the singleton creation and the ticket/vehicle dictionaries, plus the
parking_pricing_policy module with policy Protocols.
"""
import threading
import unittest
import sys
import os

V3_PATH = os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')
PARKING_MODULES = ['parking_lot', 'parking_spot', 'ticket', 'vehicle', 'floor',
                   'parking_pricing_policy']


def load_v3():
    while V3_PATH in sys.path:
        sys.path.remove(V3_PATH)
    sys.path.insert(0, V3_PATH)
    for mod_name in PARKING_MODULES:
        sys.modules.pop(mod_name, None)
    import importlib
    return importlib.import_module('parking_lot')


class TestV3ConcurrentParkingLot(unittest.TestCase):
    """Tests for V3 Concurrent Parking Lot"""

    def setUp(self):
        self.mod = load_v3()
        self.mod.ParkingLot.reset_instance()

    def tearDown(self):
        self.mod.ParkingLot.reset_instance()

    def make_lot(self):
        lot = self.mod.ParkingLot.get_instance()
        lot.add_floor(5, 10, 5)
        return lot

    def test_concurrent_parking(self):
        """Multiple threads should be able to park concurrently"""
        lot = self.mod.ParkingLot.get_instance()
        lot.add_floor(10, 30, 10)

        tickets = []
        lock = threading.Lock()

        def park_worker(thread_id):
            for i in range(5):
                car = self.mod.Car("T%d-V%03d" % (thread_id, i))
                ticket = lot.park_vehicle(car)
                if ticket:
                    with lock:
                        tickets.append(ticket)

        threads = []
        for t in range(8):
            thread = threading.Thread(target=park_worker, args=(t,))
            threads.append(thread)
            thread.start()

        for thread in threads:
            thread.join()

        # Should have parked all 40 vehicles
        self.assertEqual(len(tickets), 40)
        self.assertEqual(lot.active_vehicle_count, 40)

    def test_no_double_parking_concurrent(self):
        """No double parking even with concurrent attempts"""
        lot = self.mod.ParkingLot.get_instance()
        lot.add_floor(10, 30, 10)

        successful = [0]
        lock = threading.Lock()

        def try_park_same_car():
            car = self.mod.Car("SAME-001")
            ticket = lot.park_vehicle(car)
            if ticket:
                with lock:
                    successful[0] += 1

        threads = []
        for _ in range(10):
            thread = threading.Thread(target=try_park_same_car)
            threads.append(thread)
            thread.start()

        for thread in threads:
            thread.join()

        # Only one should succeed
        self.assertEqual(successful[0], 1)
        self.assertEqual(lot.active_vehicle_count, 1)

    def test_park_and_unpark_under_concurrency(self):
        # Park and unpark racing on disjoint cars: the count returns to zero.
        lot = self.mod.ParkingLot.get_instance()
        lot.add_floor(10, 30, 10)

        def worker(thread_id):
            for i in range(5):
                car = self.mod.Car("W%d-%d" % (thread_id, i))
                ticket = lot.park_vehicle(car)
                if ticket:
                    lot.unpark_vehicle(ticket)

        threads = [threading.Thread(target=worker, args=(t,)) for t in range(8)]
        for t in threads:
            t.start()
        for t in threads:
            t.join()

        self.assertEqual(lot.active_vehicle_count, 0)
        self.assertEqual(lot.get_available_spots(self.mod.VehicleType.CAR), 40)

    def test_concurrent_get_instance_returns_one_lot(self):
        # Pinned as current behavior: singleton creation is guarded by
        # _create_lock, so racing get_instance calls share one object.
        # The calls themselves race (released together by the barrier);
        # only the list append is serialized.
        self.mod.ParkingLot.reset_instance()
        lots = []
        append_lock = threading.Lock()
        barrier = threading.Barrier(10)

        def getter():
            barrier.wait()
            lot = self.mod.ParkingLot.get_instance()
            with append_lock:
                lots.append(lot)

        threads = [threading.Thread(target=getter) for _ in range(10)]
        for t in threads:
            t.start()
        for t in threads:
            t.join()

        self.assertEqual(len(lots), 10)
        first = lots[0]
        for other in lots:
            self.assertIs(first, other)

    def test_find_vehicle_returns_none_after_unpark(self):
        # Pinned as current behavior: unpark removes the plate from
        # _vehicle_to_spot, so find_vehicle finds nothing afterwards.
        lot = self.make_lot()
        ticket = lot.park_vehicle(self.mod.Car("C-001"))
        self.assertIsNotNone(lot.find_vehicle("C-001"))
        lot.unpark_vehicle(ticket)
        self.assertIsNone(lot.find_vehicle("C-001"))

    def test_park_none_raises(self):
        # Pinned as current behavior: parking None raises ValueError.
        lot = self.make_lot()
        with self.assertRaises(ValueError):
            lot.park_vehicle(None)

    def test_rejected_duplicate_park_keeps_available_count(self):
        # Pinned as current behavior: a duplicate park is rejected with the
        # spot rolled back, so the available count is unchanged.
        lot = self.make_lot()
        ticket = lot.park_vehicle(self.mod.Car("C-001"))
        self.assertIsNotNone(ticket)
        before = lot.get_available_spots(self.mod.VehicleType.CAR)
        self.assertIsNone(lot.park_vehicle(self.mod.Car("C-001")))
        self.assertEqual(lot.get_available_spots(self.mod.VehicleType.CAR), before)

    def test_v3_has_no_reservations_or_payments(self):
        # Pinned as current behavior: v3 grew from v1 and lacks the v2
        # reserve_spot, PaymentMethod and Payment.
        self.assertFalse(hasattr(self.mod.ParkingLot, 'reserve_spot'))
        self.assertFalse(hasattr(self.mod, 'PaymentMethod'))
        self.assertFalse(hasattr(self.mod, 'Payment'))

    def test_pricing_policy_protocols(self):
        # Pinned as current behavior: v3 ships a policy module with three
        # Protocol contracts.
        import importlib
        policy = importlib.import_module('parking_pricing_policy')
        self.assertTrue(hasattr(policy.ParkingPricingPolicy, 'calculate_fee'))
        self.assertTrue(hasattr(policy.TicketLifecycleHook, 'on_ticket_opened'))
        self.assertTrue(hasattr(policy.TicketLifecycleHook, 'on_ticket_closed'))
        self.assertTrue(hasattr(policy.VehicleFitPolicy, 'can_assign'))

    def test_unpark_with_a_used_ticket_returns_minus_one(self):
        # Same v1 rule against v3.
        lot = self.mod.ParkingLot.get_instance()
        lot.add_floor(5, 10, 3)
        ticket = lot.park_vehicle(self.mod.Car("C-001"))
        lot.unpark_vehicle(ticket)
        self.assertEqual(lot.unpark_vehicle(ticket), -1)

    def test_duplicate_park_does_not_touch_a_spot(self):
        # A duplicate plate used to take a free spot and roll it back; it must
        # be rejected before any floor is asked for a spot.
        lot = self.make_lot()
        self.assertIsNotNone(lot.park_vehicle(self.mod.Car("DUP-1")))
        calls = []
        floor = lot._floors[0]
        original = floor.park_vehicle

        def spy(vehicle):
            calls.append(vehicle.license_plate)
            return original(vehicle)

        floor.park_vehicle = spy
        self.assertIsNone(lot.park_vehicle(self.mod.Car("DUP-1")))
        self.assertEqual(calls, [])
        self.assertEqual(lot.active_vehicle_count, 1)

    def test_duplicate_attempt_does_not_steal_the_last_spot(self):
        # One spot. While a duplicate attempt is in flight, another car must
        # not be told the lot is full. The hook runs right after the floor
        # hands out a spot to the duplicate (old code), or never (fixed code).
        lot = self.mod.ParkingLot.get_instance()
        lot.add_floor(0, 0, 2)
        self.assertIsNotNone(lot.park_vehicle(self.mod.Car("DUP-2")))
        floor = lot._floors[0]
        original = floor.park_vehicle
        probes = []

        def hook(vehicle):
            spot = original(vehicle)
            if vehicle.license_plate == "DUP-2" and spot:
                probes.append(lot.park_vehicle(self.mod.Car("OTHER-1")))
            return spot

        floor.park_vehicle = hook
        self.assertIsNone(lot.park_vehicle(self.mod.Car("DUP-2")))
        self.assertNotIn(None, probes)
        floor.park_vehicle = original
        self.assertIsNotNone(lot.park_vehicle(self.mod.Car("OTHER-2")))

    def test_same_plate_attempt_while_one_is_in_flight_is_rejected(self):
        # While the first attempt for a plate is between claiming it and
        # finishing, a second attempt for the same plate must be rejected.
        lot = self.make_lot()
        floor = lot._floors[0]
        original = floor.park_vehicle
        nested = []

        def hook(vehicle):
            if not nested:
                nested.append(lot.park_vehicle(self.mod.Car("FLY-1")))
            return original(vehicle)

        floor.park_vehicle = hook
        ticket = lot.park_vehicle(self.mod.Car("FLY-1"))
        self.assertIsNotNone(ticket)
        self.assertEqual(nested, [None])
        self.assertEqual(lot.active_vehicle_count, 1)

    def test_plate_claim_is_released_after_a_full_lot_rejection(self):
        # Regression guard (passes on old code too): a car rejected because the
        # lot is full can park once a spot frees up.
        lot = self.mod.ParkingLot.get_instance()
        lot.add_floor(0, 0, 1)
        first = lot.park_vehicle(self.mod.Car("A-1"))
        self.assertIsNone(lot.park_vehicle(self.mod.Car("B-1")))
        lot.unpark_vehicle(first)
        self.assertIsNotNone(lot.park_vehicle(self.mod.Car("B-1")))

    def test_plate_can_park_again_after_unpark(self):
        # Regression guard (passes on old code too).
        lot = self.make_lot()
        t = lot.park_vehicle(self.mod.Car("R-1"))
        lot.unpark_vehicle(t)
        self.assertIsNotNone(lot.park_vehicle(self.mod.Car("R-1")))


if __name__ == "__main__":
    unittest.main()
