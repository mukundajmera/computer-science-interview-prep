"""
Tests for the v1-basic track of parking-lot (Python).

The v2 and v3 cases that used to live here moved to test_parking_lot_v2.py
and test_parking_lot_v3.py.
"""
import unittest
import sys
import os

V1_PATH = os.path.join(os.path.dirname(__file__), '..', 'v1-basic')
PARKING_MODULES = ['parking_lot', 'parking_spot', 'ticket', 'vehicle', 'floor']


def load_v1():
    """Put v1-basic first on the path and reload its modules fresh."""
    while V1_PATH in sys.path:
        sys.path.remove(V1_PATH)
    sys.path.insert(0, V1_PATH)
    for mod_name in PARKING_MODULES:
        sys.modules.pop(mod_name, None)
    import importlib
    return importlib.import_module('parking_lot')


class TestV1BasicParkingLot(unittest.TestCase):
    """Tests for V1 Basic Parking Lot"""

    def setUp(self):
        module = load_v1()
        module.ParkingLot.reset_instance()

    def tearDown(self):
        load_v1().ParkingLot.reset_instance()

    def test_vehicle_factory_creates_correct_types(self):
        """Vehicle factory should create correct vehicle types"""
        from vehicle import VehicleFactory, VehicleType

        motorcycle = VehicleFactory.create_vehicle(VehicleType.MOTORCYCLE, "M-001")
        car = VehicleFactory.create_vehicle(VehicleType.CAR, "C-001")
        truck = VehicleFactory.create_vehicle(VehicleType.TRUCK, "T-001")

        self.assertEqual(motorcycle.vehicle_type, VehicleType.MOTORCYCLE)
        self.assertEqual(car.vehicle_type, VehicleType.CAR)
        self.assertEqual(truck.vehicle_type, VehicleType.TRUCK)

    def test_motorcycle_spot_fits_only_motorcycles(self):
        """Motorcycle spot should only fit motorcycles"""
        from parking_spot import ParkingSpot, SpotType
        from vehicle import Motorcycle, Car, Truck

        spot = ParkingSpot("F1-M001", SpotType.MOTORCYCLE_SPOT, 1)

        motorcycle = Motorcycle("M-001")
        car = Car("C-001")
        truck = Truck("T-001")

        self.assertTrue(spot.can_fit(motorcycle))
        self.assertFalse(spot.can_fit(car))
        self.assertFalse(spot.can_fit(truck))

    def test_compact_spot_fits_motorcycles_and_cars(self):
        """Compact spot should fit motorcycles and cars"""
        from parking_spot import ParkingSpot, SpotType
        from vehicle import Motorcycle, Car, Truck

        spot = ParkingSpot("F1-C001", SpotType.COMPACT_SPOT, 1)

        motorcycle = Motorcycle("M-001")
        car = Car("C-001")
        truck = Truck("T-001")

        self.assertTrue(spot.can_fit(motorcycle))
        self.assertTrue(spot.can_fit(car))
        self.assertFalse(spot.can_fit(truck))

    def test_large_spot_fits_all_vehicles(self):
        """Large spot should fit all vehicle types"""
        from parking_spot import ParkingSpot, SpotType
        from vehicle import Motorcycle, Car, Truck

        spot = ParkingSpot("F1-L001", SpotType.LARGE_SPOT, 1)

        motorcycle = Motorcycle("M-001")
        car = Car("C-001")
        truck = Truck("T-001")

        self.assertTrue(spot.can_fit(motorcycle))
        self.assertTrue(spot.can_fit(car))
        self.assertTrue(spot.can_fit(truck))

    def test_park_and_unpark(self):
        """Parking and unparking should work correctly"""
        from parking_spot import ParkingSpot, SpotType
        from vehicle import Car

        spot = ParkingSpot("F1-C001", SpotType.COMPACT_SPOT, 1)
        car = Car("C-001")

        self.assertTrue(spot.is_available)
        self.assertTrue(spot.park(car))
        self.assertFalse(spot.is_available)
        self.assertTrue(spot.is_occupied)

        unparked = spot.unpark()
        self.assertEqual(unparked.license_plate, car.license_plate)
        self.assertTrue(spot.is_available)

    def test_cannot_park_in_occupied_spot(self):
        """Should not be able to park in occupied spot"""
        from parking_spot import ParkingSpot, SpotType
        from vehicle import Car

        spot = ParkingSpot("F1-C001", SpotType.COMPACT_SPOT, 1)
        car1 = Car("C-001")
        car2 = Car("C-002")

        self.assertTrue(spot.park(car1))
        self.assertFalse(spot.park(car2))

    def test_parking_lot_singleton(self):
        """ParkingLot should be a singleton"""
        from parking_lot import ParkingLot

        lot1 = ParkingLot.get_instance()
        lot2 = ParkingLot.get_instance()

        self.assertIs(lot1, lot2)

    def test_parking_lot_parks_vehicle(self):
        """ParkingLot should park vehicle and return ticket"""
        from parking_lot import ParkingLot
        from vehicle import Car

        lot = ParkingLot.get_instance()
        lot.add_floor(5, 10, 3)

        car = Car("C-001")
        ticket = lot.park_vehicle(car)

        self.assertIsNotNone(ticket)
        self.assertEqual(ticket.vehicle.license_plate, car.license_plate)

    def test_prevents_double_parking(self):
        """ParkingLot should prevent double parking"""
        from parking_lot import ParkingLot
        from vehicle import Car

        lot = ParkingLot.get_instance()
        lot.add_floor(5, 10, 3)

        car = Car("C-001")
        ticket1 = lot.park_vehicle(car)
        ticket2 = lot.park_vehicle(car)

        self.assertIsNotNone(ticket1)
        self.assertIsNone(ticket2)

    def test_park_none_raises(self):
        # Pinned as current behavior: parking None raises ValueError.
        from parking_lot import ParkingLot

        lot = ParkingLot.get_instance()
        lot.add_floor(5, 10, 3)
        with self.assertRaises(ValueError):
            lot.park_vehicle(None)

    def test_unpark_calculates_fee(self):
        """Unparking should calculate fee"""
        from parking_lot import ParkingLot
        from vehicle import Car

        lot = ParkingLot.get_instance()
        lot.add_floor(5, 10, 3)

        car = Car("C-001")
        ticket = lot.park_vehicle(car)
        fee = lot.unpark_vehicle(ticket)

        self.assertGreaterEqual(fee, 0)
        self.assertIsNone(lot.find_vehicle("C-001"))

    def test_unpark_with_a_used_ticket_returns_minus_one(self):
        # Pinned as current behavior: an invalid or already used ticket
        # unparks to -1 (and a print), not an error.
        from parking_lot import ParkingLot
        from vehicle import Car

        lot = ParkingLot.get_instance()
        lot.add_floor(5, 10, 3)
        ticket = lot.park_vehicle(Car("C-001"))
        lot.unpark_vehicle(ticket)
        self.assertEqual(lot.unpark_vehicle(ticket), -1)

    def test_find_vehicle(self):
        """ParkingLot should find vehicle by license plate"""
        from parking_lot import ParkingLot
        from vehicle import Car

        lot = ParkingLot.get_instance()
        lot.add_floor(5, 10, 3)

        car = Car("C-001")
        lot.park_vehicle(car)

        spot = lot.find_vehicle("C-001")
        self.assertIsNotNone(spot)
        self.assertEqual(spot.vehicle.license_plate, "C-001")

    def test_available_spot_count(self):
        """ParkingLot should return correct available spot count"""
        from parking_lot import ParkingLot
        from vehicle import VehicleType, Car

        lot = ParkingLot.get_instance()
        lot.add_floor(5, 10, 3)  # 5 motorcycle, 10 compact, 3 large

        # Cars can use compact + large = 13
        self.assertEqual(lot.get_available_spots(VehicleType.CAR), 13)

        car = Car("C-001")
        lot.park_vehicle(car)

        self.assertEqual(lot.get_available_spots(VehicleType.CAR), 12)

    def test_ticket_minimum_duration(self):
        """Ticket duration should be at least 1 hour"""
        from parking_lot import ParkingLot
        from vehicle import Car

        lot = ParkingLot.get_instance()
        lot.add_floor(5, 10, 3)

        car = Car("C-001")
        ticket = lot.park_vehicle(car)

        self.assertGreaterEqual(ticket.get_duration_hours(), 1)

    def test_v1_has_no_reservations_or_payments(self):
        # Pinned as current behavior: reserve_spot, PaymentMethod and Payment
        # are v2; v3 does not have them either.
        module = load_v1()
        self.assertFalse(hasattr(module.ParkingLot, 'reserve_spot'))
        self.assertFalse(hasattr(module, 'PaymentMethod'))
        self.assertFalse(hasattr(module, 'Payment'))


class TestPricingStrategies(unittest.TestCase):
    """Tests for pricing strategies"""

    def setUp(self):
        module = load_v1()
        module.ParkingLot.reset_instance()

    def tearDown(self):
        load_v1().ParkingLot.reset_instance()

    def test_hourly_pricing_by_vehicle_type(self):
        """Hourly pricing should charge differently by vehicle type"""
        from parking_lot import ParkingLot, HourlyPricing
        from vehicle import Motorcycle, Car, Truck

        ParkingLot.reset_instance()
        lot = ParkingLot.get_instance()
        lot.add_floor(5, 10, 3)

        pricing = HourlyPricing()

        moto = Motorcycle("M-001")
        car = Car("C-001")
        truck = Truck("T-001")

        moto_ticket = lot.park_vehicle(moto)
        car_ticket = lot.park_vehicle(car)
        truck_ticket = lot.park_vehicle(truck)

        # For 1 hour
        moto_fee = pricing.calculate_fee(moto_ticket)
        car_fee = pricing.calculate_fee(car_ticket)
        truck_fee = pricing.calculate_fee(truck_ticket)

        self.assertEqual(moto_fee, 1.0)  # $1/hour
        self.assertEqual(car_fee, 2.0)   # $2/hour
        self.assertEqual(truck_fee, 4.0) # $4/hour

        ParkingLot.reset_instance()


class TestIntegration(unittest.TestCase):
    """Integration tests for full workflow"""

    def setUp(self):
        module = load_v1()
        module.ParkingLot.reset_instance()

    def tearDown(self):
        load_v1().ParkingLot.reset_instance()

    def test_full_workflow(self):
        """Test complete parking workflow"""
        from parking_lot import ParkingLot
        from vehicle import Motorcycle, Car, Truck, VehicleType

        ParkingLot.reset_instance()
        lot = ParkingLot.get_instance("Test Lot")
        lot.add_floor(2, 3, 1)

        # Park vehicles
        moto = Motorcycle("M-001")
        car1 = Car("C-001")
        car2 = Car("C-002")
        truck = Truck("T-001")

        moto_ticket = lot.park_vehicle(moto)
        car1_ticket = lot.park_vehicle(car1)
        car2_ticket = lot.park_vehicle(car2)
        truck_ticket = lot.park_vehicle(truck)

        self.assertIsNotNone(moto_ticket)
        self.assertIsNotNone(car1_ticket)
        self.assertIsNotNone(car2_ticket)
        self.assertIsNotNone(truck_ticket)

        self.assertEqual(lot.active_vehicle_count, 4)

        # Unpark one car
        fee = lot.unpark_vehicle(car1_ticket)
        self.assertGreaterEqual(fee, 0)
        self.assertEqual(lot.active_vehicle_count, 3)

        # Park another car in freed spot
        car3 = Car("C-003")
        car3_ticket = lot.park_vehicle(car3)
        self.assertIsNotNone(car3_ticket)

        # Cannot park same car twice
        duplicate = lot.park_vehicle(car2)
        self.assertIsNone(duplicate)

        ParkingLot.reset_instance()


if __name__ == "__main__":
    unittest.main()
