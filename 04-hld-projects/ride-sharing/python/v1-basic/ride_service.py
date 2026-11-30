from dataclasses import dataclass
from enum import Enum
from typing import List, Optional, Protocol


class RideState(str, Enum):
    REQUESTED = "requested"
    MATCH_PENDING = "match_pending"
    MATCHED = "matched"
    DRIVER_EN_ROUTE = "driver_en_route"
    IN_PROGRESS = "in_progress"
    COMPLETED = "completed"
    CANCELLED = "cancelled"


@dataclass(frozen=True)
class RequestRideCommand:
    rider_id: str
    pickup_lat: float
    pickup_lng: float
    dropoff_lat: float
    dropoff_lng: float


@dataclass(frozen=True)
class Ride:
    ride_id: str
    rider_id: str
    driver_id: Optional[str]
    state: RideState


@dataclass(frozen=True)
class DriverCandidate:
    driver_id: str
    eta_minutes: float


class LocationIndex(Protocol):
    def find_nearby(self, lat: float, lng: float, radius_km: float, limit: int) -> List[DriverCandidate]: ...


class RideService(Protocol):
    def request_ride(self, command: RequestRideCommand, idempotency_key: str) -> Ride: ...
    def accept_ride(self, ride_id: str, driver_id: str, idempotency_key: str) -> Ride: ...
    def update_ride_state(self, ride_id: str, next_state: RideState) -> Ride: ...
    def get_ride(self, ride_id: str) -> Optional[Ride]: ...


import math
import threading
import uuid
from dataclasses import dataclass
from typing import Dict


MATCH_RADIUS_KM = 5.0


def _distance_km(lat1: float, lng1: float, lat2: float, lng2: float) -> float:
    r = 6371.0
    d_lat = math.radians(lat2 - lat1)
    d_lng = math.radians(lng2 - lng1)
    a = (math.sin(d_lat / 2) ** 2
         + math.cos(math.radians(lat1)) * math.cos(math.radians(lat2))
         * math.sin(d_lng / 2) ** 2)
    return 2 * r * math.asin(math.sqrt(a))


def _eta_minutes(distance: float) -> float:
    """ETA in minutes at an assumed 30 km/h, minimum 1."""
    return max(1, round(distance / 30.0 * 60.0))


class InMemoryDriverLocationIndex:
    """Simple distance-scan location index over registered drivers."""

    def __init__(self) -> None:
        self._drivers: Dict[str, dict] = {}  # driver_id -> {lat, lng, available}
        self._lock = threading.Lock()

    def add_driver(self, driver_id: str, lat: float, lng: float) -> None:
        with self._lock:
            self._drivers[driver_id] = {"lat": lat, "lng": lng, "available": True}

    def update_location(self, driver_id: str, lat: float, lng: float) -> None:
        with self._lock:
            d = self._drivers.get(driver_id)
            if d is not None:
                d["lat"], d["lng"] = lat, lng

    def set_available(self, driver_id: str, available: bool) -> None:
        with self._lock:
            d = self._drivers.get(driver_id)
            if d is not None:
                d["available"] = available

    def find_nearby(self, lat: float, lng: float, radius_km: float, limit: int) -> List[DriverCandidate]:
        """Available drivers within radius_km, nearest first, capped at limit."""
        with self._lock:
            candidates = [
                DriverCandidate(driver_id, _eta_minutes(_distance_km(lat, lng, d["lat"], d["lng"])))
                for driver_id, d in self._drivers.items()
                if d["available"] and _distance_km(lat, lng, d["lat"], d["lng"]) <= radius_km
            ]
            candidates.sort(key=lambda c: (c.eta_minutes, c.driver_id))
            return candidates[:max(limit, 0)]


class InMemoryRideService:
    """In-memory v1 core for ride sharing: rider requests, nearest-driver
    matching with a simple distance scan, and the trip state machine.
    Same semantics as the Java v1.

    - request_ride is idempotent per idempotency key; it matches the nearest
      available driver within the search radius (MATCHED) or leaves the
      ride MATCH_PENDING when nobody is close enough.
    - accept_ride confirms the matched driver and starts DRIVER_EN_ROUTE.
    - update_ride_state enforces legal transitions; completing or cancelling
      a ride frees its driver.
    """

    def __init__(self, location_index: InMemoryDriverLocationIndex) -> None:
        self._location_index = location_index
        self._rides: Dict[str, Ride] = {}
        self._request_by_idempotency_key: Dict[str, str] = {}
        self._accept_by_idempotency_key: Dict[str, str] = {}
        self._lock = threading.Lock()

    def request_ride(self, command: RequestRideCommand, idempotency_key: str) -> Ride:
        with self._lock:
            prior = self._request_by_idempotency_key.get(idempotency_key)
            if prior is not None:
                return self._rides[prior]
            nearby = self._location_index.find_nearby(
                command.pickup_lat, command.pickup_lng, MATCH_RADIUS_KM, 1)
            if nearby:
                driver = nearby[0]
                ride = Ride(str(uuid.uuid4()), command.rider_id, driver.driver_id, RideState.MATCHED)
                self._location_index.set_available(driver.driver_id, False)
            else:
                ride = Ride(str(uuid.uuid4()), command.rider_id, None, RideState.MATCH_PENDING)
            self._rides[ride.ride_id] = ride
            self._request_by_idempotency_key[idempotency_key] = ride.ride_id
            return ride

    def accept_ride(self, ride_id: str, driver_id: str, idempotency_key: str) -> Ride:
        with self._lock:
            prior = self._accept_by_idempotency_key.get(idempotency_key)
            if prior is not None:
                return self._rides[prior]
            ride = self._rides.get(ride_id)
            if ride is None:
                raise ValueError(f"unknown ride: {ride_id}")
            if ride.state != RideState.MATCHED or driver_id != ride.driver_id:
                raise RuntimeError(f"ride {ride_id} is not MATCHED to driver {driver_id}")
            updated = Ride(ride.ride_id, ride.rider_id, ride.driver_id, RideState.DRIVER_EN_ROUTE)
            self._rides[ride_id] = updated
            self._accept_by_idempotency_key[idempotency_key] = ride_id
            return updated

    def update_ride_state(self, ride_id: str, next_state: RideState) -> Ride:
        """Legal transitions: DRIVER_EN_ROUTE -> IN_PROGRESS -> COMPLETED;
        anything active -> CANCELLED."""
        with self._lock:
            ride = self._rides.get(ride_id)
            if ride is None:
                raise ValueError(f"unknown ride: {ride_id}")
            if next_state == RideState.IN_PROGRESS:
                legal = ride.state == RideState.DRIVER_EN_ROUTE
            elif next_state == RideState.COMPLETED:
                legal = ride.state == RideState.IN_PROGRESS
            elif next_state == RideState.CANCELLED:
                legal = ride.state not in (RideState.COMPLETED, RideState.CANCELLED)
            else:
                legal = False
            if not legal:
                raise RuntimeError(f"illegal transition {ride.state} -> {next_state}")
            updated = Ride(ride.ride_id, ride.rider_id, ride.driver_id, next_state)
            self._rides[ride_id] = updated
            if next_state in (RideState.COMPLETED, RideState.CANCELLED) and ride.driver_id:
                self._location_index.set_available(ride.driver_id, True)  # driver is free again
            return updated

    def get_ride(self, ride_id: str) -> Optional[Ride]:
        with self._lock:
            return self._rides.get(ride_id)
