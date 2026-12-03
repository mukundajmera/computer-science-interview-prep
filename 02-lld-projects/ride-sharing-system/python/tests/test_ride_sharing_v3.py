"""
Tests for the v3-optimized track of the ride sharing system.

v3 adds a lock-protected driver status with a compare-and-swap claim so two
trips cannot take the same driver, and a GridIndex that buckets drivers into
geographic cells for nearby-driver lookups.
"""

import unittest
import sys
import threading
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


class TestV3Optimized(unittest.TestCase):
    """Test V3 optimized implementation."""

    def test_concurrent_driver_assignment(self):
        entities = ride_entities("v3-optimized")
        Driver = entities.Driver
        Vehicle = entities.Vehicle
        VehicleType = entities.VehicleType
        DriverStatus = entities.DriverStatus
        Location = entities.Location
        Trip = entities.Trip
        Rider = entities.Rider

        driver = Driver("D1", "Bob", "2", Vehicle("V1", VehicleType.CAR, "1"))
        driver.set_available()

        rider1 = Rider("R1", "Alice", "1")
        rider2 = Rider("R2", "Charlie", "2")
        pickup = Location(0, 0)
        dropoff = Location(1, 1)

        trip1 = Trip("T1", rider1, pickup, dropoff, VehicleType.CAR)
        trip2 = Trip("T2", rider2, pickup, dropoff, VehicleType.CAR)

        trip1.offer_to_driver(driver)
        trip2.offer_to_driver(driver)

        results = []
        lock = threading.Lock()

        def accept_trip(trip):
            try:
                trip.accept_by_driver()
                with lock:
                    results.append(True)
            except Exception:
                with lock:
                    results.append(False)

        t1 = threading.Thread(target=accept_trip, args=(trip1,))
        t2 = threading.Thread(target=accept_trip, args=(trip2,))

        t1.start()
        t2.start()
        t1.join()
        t2.join()

        # Only one trip should have been accepted
        self.assertEqual(1, sum(1 for r in results if r))
        self.assertEqual(DriverStatus.BUSY, driver.status)

    def test_second_claim_on_a_busy_driver_fails(self):
        """Failure case: the CAS claim rejects a second trip deterministically."""
        entities = ride_entities("v3-optimized")
        Driver = entities.Driver
        Vehicle = entities.Vehicle
        VehicleType = entities.VehicleType
        DriverStatus = entities.DriverStatus
        DriverAcceptanceStatus = entities.DriverAcceptanceStatus
        Location = entities.Location
        Trip = entities.Trip
        Rider = entities.Rider

        driver = Driver("D1", "Bob", "2", Vehicle("V1", VehicleType.CAR, "1"))
        driver.set_available()

        trip1 = Trip("T1", Rider("R1", "Alice", "1"), Location(0, 0), Location(1, 1), VehicleType.CAR)
        trip2 = Trip("T2", Rider("R2", "Charlie", "2"), Location(0, 0), Location(1, 1), VehicleType.CAR)

        trip1.offer_to_driver(driver)
        trip1.accept_by_driver()
        self.assertEqual(DriverStatus.BUSY, driver.status)

        trip2.offer_to_driver(driver)
        with self.assertRaises(Exception) as ctx:
            trip2.accept_by_driver()
        self.assertEqual("Driver is no longer available", str(ctx.exception))
        self.assertEqual(DriverAcceptanceStatus.REJECTED, trip2.driver_acceptance_status)
        self.assertIsNone(trip2.driver)

    def test_v3_grid_index_actual(self):
        entities = ride_entities("v3-optimized")
        GridIndex = entities.GridIndex
        Driver = entities.Driver
        Vehicle = entities.Vehicle
        VehicleType = entities.VehicleType
        Location = entities.Location

        index = GridIndex(grid_size=0.01)

        # Cell 0:0 for both
        d1 = Driver("D1", "Bob", "1", Vehicle("V1", VehicleType.CAR, "1"))
        d1.update_location(Location(0.005, 0.005))

        d2 = Driver("D2", "Charlie", "2", Vehicle("V2", VehicleType.CAR, "2"))
        d2.update_location(Location(0.008, 0.008))

        # Cell 10:10
        d3 = Driver("D3", "Dave", "3", Vehicle("V3", VehicleType.CAR, "3"))
        d3.update_location(Location(0.105, 0.105))

        index.update_driver(d1)
        index.update_driver(d2)
        index.update_driver(d3)

        nearby = index.get_nearby_drivers(Location(0.001, 0.001), radius_cells=1)
        self.assertEqual(2, len(nearby))
        self.assertIn(d1, nearby)
        self.assertIn(d2, nearby)

        far = index.get_nearby_drivers(Location(0.101, 0.101), radius_cells=1)
        self.assertEqual(1, len(far))
        self.assertIn(d3, far)

    def test_grid_index_moves_a_driver_between_cells(self):
        """Edge case: a driver who moves is evicted from the old cell."""
        entities = ride_entities("v3-optimized")
        GridIndex = entities.GridIndex
        Driver = entities.Driver
        Vehicle = entities.Vehicle
        VehicleType = entities.VehicleType
        Location = entities.Location

        index = GridIndex(grid_size=0.01)
        driver = Driver("D1", "Bob", "1", Vehicle("V1", VehicleType.CAR, "1"))
        driver.update_location(Location(0.005, 0.005))
        index.update_driver(driver)

        here = Location(0.001, 0.001)
        self.assertIn(driver, index.get_nearby_drivers(here, radius_cells=1))

        driver.update_location(Location(0.105, 0.105))
        index.update_driver(driver)

        self.assertNotIn(driver, index.get_nearby_drivers(here, radius_cells=1))
        there = Location(0.101, 0.101)
        self.assertIn(driver, index.get_nearby_drivers(there, radius_cells=1))


if __name__ == "__main__":
    unittest.main()
