import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v1-basic')))

from ride_service import (  # noqa: E402
    InMemoryDriverLocationIndex, InMemoryRideService, RequestRideCommand, RideState,
)

LAT, LNG = 12.9716, 77.5946  # Bengaluru pickup


def index_with_drivers():
    index = InMemoryDriverLocationIndex()
    index.add_driver("d-near", 12.972, 77.595)   # ~0.05 km from pickup
    index.add_driver("d-mid", 12.981, 77.600)    # ~1.2 km
    index.add_driver("d-far", 13.083, 80.271)    # ~290 km (Chennai)
    return index


class RideServiceTest(unittest.TestCase):
    """Tests the REAL v1 core in python/v1-basic (no local fakes)."""

    def test_find_nearby_nearest_first_within_radius(self):
        index = index_with_drivers()
        nearby = index.find_nearby(LAT, LNG, 5.0, 10)
        self.assertEqual(len(nearby), 2)  # d-far is outside 5 km
        self.assertEqual(nearby[0].driver_id, "d-near")
        self.assertEqual(nearby[1].driver_id, "d-mid")
        self.assertLessEqual(nearby[0].eta_minutes, nearby[1].eta_minutes)
        self.assertEqual(len(index.find_nearby(LAT, LNG, 5.0, 1)), 1)

    def test_request_matches_nearest_and_marks_driver_busy(self):
        index = index_with_drivers()
        svc = InMemoryRideService(index)
        ride = svc.request_ride(RequestRideCommand("rider1", LAT, LNG, 12.98, 77.60), "req-1")
        self.assertEqual(ride.state, RideState.MATCHED)
        self.assertEqual(ride.driver_id, "d-near")
        second = svc.request_ride(RequestRideCommand("rider2", LAT, LNG, 12.98, 77.60), "req-2")
        self.assertEqual(second.driver_id, "d-mid")  # d-near is busy

    def test_request_idempotent_per_key(self):
        svc = InMemoryRideService(index_with_drivers())
        first = svc.request_ride(RequestRideCommand("rider1", LAT, LNG, 12.98, 77.60), "req-1")
        replay = svc.request_ride(RequestRideCommand("rider1", LAT, LNG, 12.98, 77.60), "req-1")
        self.assertEqual(first.ride_id, replay.ride_id)

    def test_no_driver_leaves_match_pending(self):
        svc = InMemoryRideService(InMemoryDriverLocationIndex())
        ride = svc.request_ride(RequestRideCommand("rider1", LAT, LNG, 12.98, 77.60), "req-1")
        self.assertEqual(ride.state, RideState.MATCH_PENDING)
        self.assertIsNone(ride.driver_id)

    def test_full_trip_state_machine(self):
        index = index_with_drivers()
        svc = InMemoryRideService(index)
        ride = svc.request_ride(RequestRideCommand("rider1", LAT, LNG, 12.98, 77.60), "req-1")
        accepted = svc.accept_ride(ride.ride_id, ride.driver_id, "acc-1")
        self.assertEqual(accepted.state, RideState.DRIVER_EN_ROUTE)
        self.assertEqual(svc.accept_ride(ride.ride_id, ride.driver_id, "acc-1").ride_id,
                         accepted.ride_id)  # replay
        self.assertEqual(svc.update_ride_state(ride.ride_id, RideState.IN_PROGRESS).state,
                         RideState.IN_PROGRESS)
        self.assertEqual(svc.update_ride_state(ride.ride_id, RideState.COMPLETED).state,
                         RideState.COMPLETED)
        self.assertEqual(index.find_nearby(LAT, LNG, 5.0, 1)[0].driver_id, "d-near")  # freed

    def test_illegal_transitions_rejected(self):
        svc = InMemoryRideService(index_with_drivers())
        ride = svc.request_ride(RequestRideCommand("rider1", LAT, LNG, 12.98, 77.60), "req-1")
        with self.assertRaises(RuntimeError):
            svc.update_ride_state(ride.ride_id, RideState.IN_PROGRESS)
        with self.assertRaises(RuntimeError):
            svc.accept_ride(ride.ride_id, "someone-else", "acc-x")
        svc.accept_ride(ride.ride_id, ride.driver_id, "acc-1")
        svc.update_ride_state(ride.ride_id, RideState.IN_PROGRESS)
        svc.update_ride_state(ride.ride_id, RideState.COMPLETED)
        with self.assertRaises(RuntimeError):
            svc.update_ride_state(ride.ride_id, RideState.CANCELLED)

    def test_cancel_frees_driver(self):
        index = index_with_drivers()
        svc = InMemoryRideService(index)
        ride = svc.request_ride(RequestRideCommand("rider1", LAT, LNG, 12.98, 77.60), "req-1")
        svc.update_ride_state(ride.ride_id, RideState.CANCELLED)
        self.assertEqual(svc.get_ride(ride.ride_id).state, RideState.CANCELLED)
        nxt = svc.request_ride(RequestRideCommand("rider2", LAT, LNG, 12.98, 77.60), "req-2")
        self.assertEqual(nxt.driver_id, "d-near")  # freed driver matches again


if __name__ == "__main__":
    unittest.main()
