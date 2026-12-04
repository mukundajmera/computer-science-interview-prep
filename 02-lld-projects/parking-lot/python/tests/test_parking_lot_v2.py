"""
Tests for the v2-extended track of parking-lot (Python).

v2 adds VIP reservations (reserve_spot, is_reservation tickets) and payments
(PaymentMethod, Payment, unpark_vehicle returning a Payment when a method is
given).
"""
import unittest
import sys
import os

V2_PATH = os.path.join(os.path.dirname(__file__), '..', 'v2-extended')
PARKING_MODULES = ['parking_lot', 'parking_spot', 'ticket', 'vehicle', 'floor']


def load_v2():
    while V2_PATH in sys.path:
        sys.path.remove(V2_PATH)
    sys.path.insert(0, V2_PATH)
    for mod_name in PARKING_MODULES:
        sys.modules.pop(mod_name, None)
    import importlib
    return importlib.import_module('parking_lot')


class TestV2ExtendedParkingLot(unittest.TestCase):
    """Tests for V2 Extended Parking Lot"""

    def setUp(self):
        self.mod = load_v2()
        self.mod.ParkingLot.reset_instance()

    def tearDown(self):
        self.mod.ParkingLot.reset_instance()

    def make_lot(self):
        lot = self.mod.ParkingLot.get_instance()
        lot.add_floor(5, 10, 5)
        return lot

    def test_reservation_works(self):
        """Should be able to reserve a spot"""
        lot = self.make_lot()

        spot = lot.reserve_spot("VIP-001", self.mod.VehicleType.CAR)
        self.assertIsNotNone(spot)
        self.assertTrue(spot.is_reserved)

    def test_reserved_spot_is_not_available_to_others(self):
        lot = self.make_lot()
        before = lot.get_available_spots(self.mod.VehicleType.CAR)
        lot.reserve_spot("VIP-001", self.mod.VehicleType.CAR)
        self.assertEqual(lot.get_available_spots(self.mod.VehicleType.CAR), before - 1)

    def test_reserve_when_full_returns_none(self):
        lot = self.mod.ParkingLot.get_instance()
        lot.add_floor(0, 1, 0)  # a single compact spot
        self.assertIsNotNone(lot.reserve_spot("VIP-001", self.mod.VehicleType.CAR))
        self.assertIsNone(lot.reserve_spot("VIP-002", self.mod.VehicleType.CAR))

    def test_reserve_twice_same_plate(self):
        # Pinned as current behavior: reserve_spot does not check for an
        # existing reservation on the plate. A second reserve hands out a
        # second spot and overwrites the mapping; the first spot stays
        # reserved (leaked) and the plate parks in the second spot.
        lot = self.make_lot()
        first = lot.reserve_spot("VIP-001", self.mod.VehicleType.CAR)
        second = lot.reserve_spot("VIP-001", self.mod.VehicleType.CAR)
        self.assertIsNotNone(first)
        self.assertIsNotNone(second)
        self.assertNotEqual(first.spot_id, second.spot_id)

        ticket = lot.park_vehicle(self.mod.Car("VIP-001"))
        self.assertEqual(ticket.spot.spot_id, second.spot_id)
        self.assertTrue(first.is_reserved)

    def test_reservation_cleared_on_park(self):
        # Pinned as current behavior: parking a reserved plate deletes the
        # reservation, so the plate can reserve again afterwards, and a
        # later re-park (after unpark) is a regular, non-reservation park.
        lot = self.make_lot()
        lot.reserve_spot("VIP-001", self.mod.VehicleType.CAR)
        ticket = lot.park_vehicle(self.mod.Car("VIP-001"))
        self.assertTrue(ticket.is_reservation)
        again = lot.reserve_spot("VIP-001", self.mod.VehicleType.CAR)
        self.assertIsNotNone(again)

        lot2 = self.make_lot()
        lot2.reserve_spot("VIP-002", self.mod.VehicleType.CAR)
        first_park = lot2.park_vehicle(self.mod.Car("VIP-002"))
        lot2.unpark_vehicle(first_park)
        second_park = lot2.park_vehicle(self.mod.Car("VIP-002"))
        self.assertFalse(second_park.is_reservation)

    def test_vip_parks_in_reserved_spot(self):
        """VIP should park in reserved spot"""
        lot = self.make_lot()

        reserved_spot = lot.reserve_spot("VIP-001", self.mod.VehicleType.CAR)

        vip_car = self.mod.Car("VIP-001")
        ticket = lot.park_vehicle(vip_car)

        self.assertIsNotNone(ticket)
        self.assertTrue(ticket.is_reservation)
        self.assertEqual(ticket.spot.spot_id, reserved_spot.spot_id)

    def test_regular_park_is_not_a_reservation(self):
        lot = self.make_lot()
        ticket = lot.park_vehicle(self.mod.Car("C-001"))
        self.assertIsNotNone(ticket)
        self.assertFalse(ticket.is_reservation)

    def test_payment_processing(self):
        """Payment should be processed correctly"""
        lot = self.make_lot()

        car = self.mod.Car("C-001")
        ticket = lot.park_vehicle(car)

        payment = lot.unpark_vehicle(ticket, self.mod.PaymentMethod.CREDIT_CARD)

        self.assertIsNotNone(payment)
        self.assertGreater(payment.amount, 0)
        self.assertEqual(payment.method, self.mod.PaymentMethod.CREDIT_CARD)
        self.assertEqual(payment.ticket_id, ticket.ticket_id)

    def test_unpark_without_a_method_returns_the_fee_float(self):
        # Pinned as current behavior: with no payment method, unpark returns
        # the fee as a float, exactly like v1.
        lot = self.make_lot()
        ticket = lot.park_vehicle(self.mod.Car("C-001"))
        fee = lot.unpark_vehicle(ticket)
        self.assertIsInstance(fee, float)
        self.assertGreaterEqual(fee, 0)

    def test_unpark_with_a_used_ticket_returns_minus_one(self):
        # Pinned as current behavior: an invalid or already used ticket
        # unparks to -1, even when a payment method is given.
        lot = self.make_lot()
        ticket = lot.park_vehicle(self.mod.Car("C-001"))
        lot.unpark_vehicle(ticket, self.mod.PaymentMethod.CASH)
        self.assertEqual(lot.unpark_vehicle(ticket, self.mod.PaymentMethod.CASH), -1)

    def test_payment_methods_are_exactly_three(self):
        # Pinned as current behavior: CASH, CREDIT_CARD, DEBIT_CARD.
        names = sorted(m.name for m in self.mod.PaymentMethod)
        self.assertEqual(names, ["CASH", "CREDIT_CARD", "DEBIT_CARD"])


if __name__ == "__main__":
    unittest.main()
