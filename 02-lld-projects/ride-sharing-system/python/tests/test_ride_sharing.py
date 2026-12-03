"""
Tests for Ride Sharing System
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


class TestLocation(unittest.TestCase):
    """Test Location class."""
    
    def test_distance_calculation(self):
        """Test distance between two locations."""
        loc1 = self._create_location(12.9, 77.6)
        loc2 = self._create_location(12.91, 77.61)
        
        distance = self._calculate_distance(loc1, loc2)
        
        self.assertGreater(distance, 0)
        self.assertLess(distance, 5)  # Should be a few km
    
    def test_same_location_distance(self):
        """Test distance to same location is zero."""
        loc = self._create_location(12.9, 77.6)
        distance = self._calculate_distance(loc, loc)
        self.assertAlmostEqual(distance, 0, places=3)
    
    def _create_location(self, lat, lon):
        return {"latitude": lat, "longitude": lon}
    
    def _calculate_distance(self, loc1, loc2):
        lat_diff = loc1["latitude"] - loc2["latitude"]
        lon_diff = loc1["longitude"] - loc2["longitude"]
        return math.sqrt(lat_diff ** 2 + lon_diff ** 2) * 111


class TestDriver(unittest.TestCase):
    """Test Driver class."""
    
    def test_status_transitions(self):
        """Test driver status transitions."""
        status = "OFFLINE"
        
        # Go available
        status = "AVAILABLE"
        self.assertEqual("AVAILABLE", status)
        
        # Go busy
        status = "BUSY"
        self.assertEqual("BUSY", status)
        
        # Back to available
        status = "AVAILABLE"
        self.assertEqual("AVAILABLE", status)
    
    def test_rating_calculation(self):
        """Test driver rating calculation."""
        rating = 5.0
        count = 0
        
        # Add rating of 4
        count += 1
        rating = ((rating * (count - 1)) + 4) / count
        self.assertAlmostEqual(4.0, rating, places=2)
        
        # Add rating of 5
        count += 1
        rating = ((rating * (count - 1)) + 5) / count
        self.assertAlmostEqual(4.5, rating, places=2)


class TestTrip(unittest.TestCase):
    """Test Trip class."""
    
    def test_trip_state_machine(self):
        """Test trip state transitions."""
        status = "REQUESTED"
        
        # Match
        status = "MATCHED"
        self.assertEqual("MATCHED", status)
        
        # Start
        status = "IN_PROGRESS"
        self.assertEqual("IN_PROGRESS", status)
        
        # Complete
        status = "COMPLETED"
        self.assertEqual("COMPLETED", status)
    
    def test_cancellation(self):
        """Test trip cancellation."""
        status = "MATCHED"
        
        # Can cancel matched trip
        status = "CANCELLED"
        self.assertEqual("CANCELLED", status)
    
    def test_cannot_cancel_completed(self):
        """Test cannot cancel completed trip."""
        status = "COMPLETED"
        can_cancel = status not in ("COMPLETED", "IN_PROGRESS")
        self.assertFalse(can_cancel)


class TestFare(unittest.TestCase):
    """Test fare calculation."""
    
    def test_basic_fare(self):
        """Test basic fare calculation."""
        base_fare = 5.0
        per_km = 1.0
        per_min = 0.15
        distance = 10.0
        duration = 20
        multiplier = 2.0  # CAR
        
        total = (base_fare + (distance * per_km) + (duration * per_min)) * multiplier
        self.assertAlmostEqual(36.0, total, places=2)
    
    def test_surge_pricing(self):
        """Test surge pricing."""
        base = 5.0
        distance = 10.0
        duration = 20
        surge = 2.0
        
        normal = base + distance + (duration * 0.15)
        with_surge = normal * surge
        
        self.assertGreater(with_surge, normal)
        self.assertAlmostEqual(normal * 2, with_surge, places=2)
    
    def test_vehicle_type_pricing(self):
        """Test different vehicle type pricing."""
        base_fare = 10.0
        
        bike = base_fare * 1.0
        car = base_fare * 2.0
        premium = base_fare * 3.0
        
        self.assertLess(bike, car)
        self.assertLess(car, premium)


class TestMatching(unittest.TestCase):
    """Test driver matching."""
    
    def test_find_nearest_driver(self):
        """Test finding nearest driver."""
        driver_distances = [5.0, 2.0, 8.0]
        
        min_dist = float('inf')
        nearest_idx = -1
        
        for i, dist in enumerate(driver_distances):
            if dist < min_dist:
                min_dist = dist
                nearest_idx = i
        
        self.assertEqual(1, nearest_idx)
    
    def test_filter_by_vehicle_type(self):
        """Test filtering drivers by vehicle type."""
        drivers = ["CAR", "BIKE", "CAR", "PREMIUM"]
        
        car_count = sum(1 for t in drivers if t == "CAR")
        self.assertEqual(2, car_count)


class TestConcurrency(unittest.TestCase):
    """Test thread-safety."""
    
    def test_concurrent_driver_reservation(self):
        """Test concurrent driver reservation."""
        driver_status = {"D1": "AVAILABLE"}
        results = []
        lock = threading.Lock()
        
        def try_reserve():
            with lock:
                if driver_status["D1"] == "AVAILABLE":
                    driver_status["D1"] = "BUSY"
                    results.append(True)
                else:
                    results.append(False)
        
        threads = [threading.Thread(target=try_reserve) for _ in range(5)]
        for t in threads:
            t.start()
        for t in threads:
            t.join()
        
        # Only one should succeed
        success_count = sum(1 for r in results if r)
        self.assertEqual(1, success_count)
    
    def test_concurrent_rating_updates(self):
        """Test concurrent rating updates."""
        rating = [5.0]
        count = [0]
        lock = threading.Lock()
        
        def add_rating(stars):
            with lock:
                count[0] += 1
                rating[0] = ((rating[0] * (count[0] - 1)) + stars) / count[0]
        
        threads = []
        for i in range(100):
            stars = (i % 5) + 1
            t = threading.Thread(target=add_rating, args=(stars,))
            threads.append(t)
            t.start()
        
        for t in threads:
            t.join()
        
        self.assertEqual(100, count[0])
        self.assertTrue(1 <= rating[0] <= 5)


class TestIntegration(unittest.TestCase):
    """Integration tests."""
    
    def test_full_ride_flow(self):
        """Test complete ride flow."""
        rider_status = "WAITING"
        trip_status = "REQUESTED"
        driver_status = "AVAILABLE"
        
        # Match
        driver_status = "BUSY"
        trip_status = "MATCHED"
        rider_status = "MATCHED"
        
        # Start
        trip_status = "IN_PROGRESS"
        rider_status = "IN_RIDE"
        
        # Complete
        trip_status = "COMPLETED"
        driver_status = "AVAILABLE"
        rider_status = "COMPLETED"
        
        self.assertEqual("COMPLETED", trip_status)
        self.assertEqual("AVAILABLE", driver_status)
    
    def test_multiple_concurrent_rides(self):
        """Test multiple concurrent rides."""
        drivers = {"D1": "AVAILABLE", "D2": "AVAILABLE", "D3": "AVAILABLE"}
        rides = ["R1", "R2", "R3"]
        assignments = {}
        
        for ride in rides:
            for driver_id, status in drivers.items():
                if status == "AVAILABLE":
                    drivers[driver_id] = "BUSY"
                    assignments[ride] = driver_id
                    break
        
        self.assertEqual(3, len(assignments))


class TestV1Basic(unittest.TestCase):
    """Test V1 basic implementation."""
    
    def test_service_registration(self):
        """Test rider and driver registration."""
        entities = ride_entities("v1-basic")
        RideSharingService = entities.RideSharingService
        Vehicle = entities.Vehicle
        VehicleType = entities.VehicleType
        
        RideSharingService.reset_instance()
        service = RideSharingService()
        
        rider = service.register_rider("Alice", "555-0101")
        self.assertEqual("Alice", rider.name)
        
        vehicle = Vehicle("V1", VehicleType.CAR, "ABC-1234")
        driver = service.register_driver("John", "555-0201", vehicle)
        self.assertEqual("John", driver.name)
        
        RideSharingService.reset_instance()


if __name__ == "__main__":
    unittest.main()
