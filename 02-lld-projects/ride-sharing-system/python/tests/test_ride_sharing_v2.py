"""
Tests for the v2-extended track of the ride sharing system.

v2 adds strategy-based matching (nearest driver, highest rated driver),
strategy-based pricing (standard and surge) and an explicit
offer/accept/reject flow for assigning a driver to a trip.
"""

import unittest
import sys
import threading
import math
from pathlib import Path


TEST_DIR = Path(__file__).resolve().parent
HELPER_DIR = TEST_DIR.parents[2] / "test_helpers"
if str(HELPER_DIR) not in sys.path:
    sys.path.insert(0, str(HELPER_DIR))

from imports import import_modules_from


RIDE_MODULES = ["ride_sharing_entities", "ride_sharing", "ride_sharing_demo"]


def version_path(version: str) -> Path:
    return TEST_DIR.parent / version


def ride_entities(version: str):
    return import_modules_from(
        version_path(version),
        ["ride_sharing_entities"],
        purge_modules=RIDE_MODULES,
    )["ride_sharing_entities"]


class TestV2Extended(unittest.TestCase):
    """Test V2 extended implementation."""

    def test_matching_strategies(self):
        """Test different matching strategies."""
        entities = ride_entities("v2-extended")
        NearestDriverStrategy = entities.NearestDriverStrategy
        HighestRatedDriverStrategy = entities.HighestRatedDriverStrategy
        Driver = entities.Driver
        Vehicle = entities.Vehicle
        VehicleType = entities.VehicleType
        Location = entities.Location

        drivers = [
            Driver("D1", "D1", "1", Vehicle("V1", VehicleType.CAR, "1")),
            Driver("D2", "D2", "2", Vehicle("V2", VehicleType.CAR, "2")),
            Driver("D3", "D3", "3", Vehicle("V3", VehicleType.CAR, "3")),
        ]

        drivers[0].set_available()
        drivers[0].update_location(Location(12.9, 77.6))
        drivers[0].rating = 4.5

        drivers[1].set_available()
        drivers[1].update_location(Location(12.91, 77.61)) # ~1.5km
        drivers[1].rating = 4.0

        drivers[2].set_available()
        drivers[2].update_location(Location(12.92, 77.62)) # ~3km
        drivers[2].rating = 5.0

        pickup = Location(12.9, 77.6) # Distances: D1=0, D2=~1.5, D3=~3

        # Nearest driver strategy
        nearest_strategy = NearestDriverStrategy()
        nearest = nearest_strategy.find_match(pickup, VehicleType.CAR, drivers)
        self.assertEqual("D1", nearest.name)

        # Priority strategy (rating / distance)
        best_strategy = HighestRatedDriverStrategy()
        best = best_strategy.find_match(pickup, VehicleType.CAR, drivers)
        # D1: 45 / 1 = 45
        # D2: 40 / 2.5 = 16
        # D3: 50 / 4 = 12.5
        self.assertEqual("D1", best.name)

    def test_v2_features(self):
        entities = ride_entities("v2-extended")
        SurgePricingStrategy = entities.SurgePricingStrategy
        VehicleType = entities.VehicleType
        Fare = entities.Fare

        surge = SurgePricingStrategy(1.5)
        fare = Fare(10, 20, VehicleType.CAR, surge)
        # standard = 5.0 + (10 * 1.0) + (20 * 0.15) = 18.0
        # Car multiplier = 2.0 -> 36.0
        # Surge multiplier = 1.5 -> 54.0
        self.assertAlmostEqual(54.0, fare.total)

        Trip = entities.Trip
        Rider = entities.Rider
        Location = entities.Location
        Driver = entities.Driver
        Vehicle = entities.Vehicle
        DriverAcceptanceStatus = entities.DriverAcceptanceStatus
        TripStatus = entities.TripStatus

        rider = Rider("R1", "Alice", "1")
        pickup = Location(0, 0)
        dropoff = Location(1, 1)
        trip = Trip("T1", rider, pickup, dropoff, VehicleType.CAR)

        driver = Driver("D1", "Bob", "2", Vehicle("V1", VehicleType.CAR, "1"))
        driver.set_available()

        trip.offer_to_driver(driver)
        self.assertEqual(DriverAcceptanceStatus.OFFERED, trip.driver_acceptance_status)

        trip.accept_by_driver()
        self.assertEqual(DriverAcceptanceStatus.ACCEPTED, trip.driver_acceptance_status)
        self.assertEqual(TripStatus.MATCHED, trip.status)

    def test_reject_flow_frees_the_driver(self):
        """A rejected offer clears the trip's driver and keeps him available."""
        entities = ride_entities("v2-extended")
        Trip = entities.Trip
        Rider = entities.Rider
        Driver = entities.Driver
        Vehicle = entities.Vehicle
        VehicleType = entities.VehicleType
        Location = entities.Location
        DriverAcceptanceStatus = entities.DriverAcceptanceStatus

        trip = Trip("T1", Rider("R1", "Alice", "1"), Location(0, 0), Location(1, 1), VehicleType.CAR)
        driver = Driver("D1", "Bob", "2", Vehicle("V1", VehicleType.CAR, "1"))
        driver.set_available()
        driver.update_location(Location(12.9, 77.6))

        trip.offer_to_driver(driver)
        trip.reject_by_driver()

        self.assertEqual(DriverAcceptanceStatus.REJECTED, trip.driver_acceptance_status)
        self.assertIsNone(trip.driver)
        self.assertTrue(driver.is_available())

    def test_accept_or_reject_without_an_offer_fails(self):
        """Failure case: accepting or rejecting before any offer raises."""
        entities = ride_entities("v2-extended")
        Trip = entities.Trip
        Rider = entities.Rider
        VehicleType = entities.VehicleType
        Location = entities.Location

        trip = Trip("T1", Rider("R1", "Alice", "1"), Location(0, 0), Location(1, 1), VehicleType.CAR)

        with self.assertRaises(ValueError):
            trip.accept_by_driver()
        with self.assertRaises(ValueError):
            trip.reject_by_driver()

    def test_match_returns_none_without_an_available_driver(self):
        """Edge case: no available driver of the requested type, no match."""
        entities = ride_entities("v2-extended")
        NearestDriverStrategy = entities.NearestDriverStrategy
        Driver = entities.Driver
        Vehicle = entities.Vehicle
        VehicleType = entities.VehicleType
        Location = entities.Location

        busy = Driver("D1", "Bob", "2", Vehicle("V1", VehicleType.CAR, "1"))
        busy.set_available()
        busy.update_location(Location(12.9, 77.6))
        busy.set_busy()

        wrong_type = Driver("D2", "Charlie", "3", Vehicle("V2", VehicleType.AUTO, "2"))
        wrong_type.set_available()
        wrong_type.update_location(Location(12.9, 77.6))

        pickup = Location(12.9, 77.6)
        strategy = NearestDriverStrategy()
        self.assertIsNone(strategy.find_match(pickup, VehicleType.CAR, [busy, wrong_type]))
        self.assertIsNone(strategy.find_match(pickup, VehicleType.CAR, []))


if __name__ == "__main__":
    unittest.main()
