"""
Hotel Reservation System Tests
"""
import unittest
import sys
import importlib.util
from datetime import date, timedelta
from typing import Any

def load_version(version: str):
    """Helper to dynamically load versioned modules by manipulating sys.path"""
    base_path = f"02-lld-projects/hotel-reservation/python/{version}"
    if base_path not in sys.path:
        sys.path.insert(0, base_path)
    
    # Reload modules if they exist
    modules = ['enums', 'enums.types', 'models', 'models.models', 'hotel']
    for m in modules:
        if m in sys.modules:
            del sys.modules[m]

    import enums
    import models
    import hotel
    return enums, models, hotel

class TestHotelReservationV1(unittest.TestCase):
    def setUp(self):
        self.enums, self.models, self.hotel = load_version("v1-basic")
        
        self.guest = self.models.Guest("G001", "John", "john@email.com", "555-123")
        self.room = self.models.Room("201", self.enums.RoomType.DOUBLE, 2)
        self.check_in = date.today() + timedelta(days=5)
        self.check_out = date.today() + timedelta(days=8)
    
    def test_room_creation(self):
        self.assertEqual("201", self.room.room_number)
        self.assertEqual(120.0, self.room.base_price)
    
    def test_reservation_total(self):
        res = self.models.Reservation(self.guest, self.room, self.check_in, self.check_out)
        self.assertEqual(360.0, res.total_amount)  # 3 nights * $120
    
    def test_reservation_flow(self):
        res = self.models.Reservation(self.guest, self.room, self.check_in, self.check_out)
        self.assertEqual(self.enums.ReservationStatus.PENDING, res.status)
        
        res.confirm()
        self.assertEqual(self.enums.ReservationStatus.CONFIRMED, res.status)
        
        res.check_in()
        self.assertEqual(self.enums.ReservationStatus.CHECKED_IN, res.status)
        
        res.check_out()
        self.assertEqual(self.enums.ReservationStatus.CHECKED_OUT, res.status)

# v2 and v3 are covered by test_hotel_reservation_v2.py and test_hotel_reservation_v3.py

if __name__ == "__main__":
    unittest.main(verbosity=2)
