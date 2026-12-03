"""Tests for the hotel-reservation v3-optimized track: multi-room reservations, a booking lock and a resettable singleton."""
TRACK = "v3-optimized"
import os
import sys
import types
from datetime import date

import pytest

_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
_BARE = ["enums", "enums.types", "models", "models.models", "hotel"]


def _purge():
    for name in _BARE:
        sys.modules.pop(name, None)


@pytest.fixture
def track(request):
    """Import one track under its bare package names (its modules import each other that way) and clean up after."""
    folder = request.module.TRACK
    path = os.path.join(_ROOT, folder)
    _purge()
    sys.path.insert(0, path)
    try:
        import enums
        import models
        import hotel
        yield types.SimpleNamespace(enums=enums, models=models, hotel=hotel)
    finally:
        sys.path.remove(path)
        _purge()


CHECK_IN = date(2030, 1, 10)
CHECK_OUT = date(2030, 1, 13)  # three nights


def _guest(t, gid="G1"):
    return t.models.Guest(gid, "John", "john@email.com", "555-123")


def _double(t, number="201"):
    return t.models.Room(number, t.enums.RoomType.DOUBLE, 2)



def test_v3_multi_room_reservation_totals_every_room_for_every_night(track):
    hotel = track.hotel.Hotel("H")
    a, b = _double(track, "201"), track.models.Room("301", track.enums.RoomType.DELUXE, 3)
    res = hotel.make_reservation(_guest(track), [a, b], CHECK_IN, CHECK_OUT)
    assert res is not None
    assert res.rooms == [a, b]
    # 3 nights * (120 + 200)
    assert res.total_amount == 960.0
    assert "201, 301" in str(res)


def test_v3_one_unavailable_room_rejects_the_whole_booking(track):
    hotel = track.hotel.Hotel("H")
    a, b = _double(track, "201"), _double(track, "202")
    guest = _guest(track)
    assert hotel.make_reservation(guest, [b], CHECK_IN, CHECK_OUT) is not None
    assert hotel.make_reservation(guest, [a, b], CHECK_IN, CHECK_OUT) is None
    assert len(hotel.reservations) == 1
    # Room a was not blocked by the failed attempt.
    assert hotel.make_reservation(guest, [a], CHECK_IN, CHECK_OUT) is not None


def test_v3_check_in_and_check_out_change_every_room_of_the_reservation(track):
    hotel = track.hotel.Hotel("H")
    a, b = _double(track, "201"), _double(track, "202")
    res = hotel.make_reservation(_guest(track), [a, b], CHECK_IN, CHECK_OUT)
    status = track.enums.RoomStatus
    hotel.check_in(res.reservation_id)
    assert res.status == track.enums.ReservationStatus.CHECKED_IN
    assert a.status == status.OCCUPIED and b.status == status.OCCUPIED
    hotel.check_out(res.reservation_id)
    assert res.status == track.enums.ReservationStatus.CHECKED_OUT
    assert a.status == status.CLEANING and b.status == status.CLEANING
    hotel.check_out("RES-unknown")


def test_v3_overlap_is_checked_per_room_and_back_to_back_stays_are_allowed(track):
    hotel = track.hotel.Hotel("H")
    a, b = _double(track, "201"), _double(track, "202")
    guest = _guest(track)
    hotel.make_reservation(guest, [a, b], CHECK_IN, CHECK_OUT)
    assert hotel.make_reservation(guest, [b], date(2030, 1, 12), date(2030, 1, 14)) is None
    assert hotel.make_reservation(guest, [a], CHECK_OUT, date(2030, 1, 15)) is not None
    assert hotel.make_reservation(guest, [b], date(2030, 1, 8), CHECK_IN) is not None


def test_v3_empty_room_list_is_accepted_and_costs_nothing(track):
    hotel = track.hotel.Hotel("H")
    res = hotel.make_reservation(_guest(track), [], CHECK_IN, CHECK_OUT)
    # Pinned as current behavior: nothing rejects a reservation without rooms.
    assert res is not None
    assert res.total_amount == 0.0
    assert res.rooms == []


def test_v3_search_skips_rooms_that_are_not_available_or_booked(track):
    hotel = track.hotel.Hotel("H")
    a, b, c = _double(track, "201"), _double(track, "202"), track.models.Room("101", track.enums.RoomType.SINGLE, 1)
    c.status = track.enums.RoomStatus.MAINTENANCE
    for r in (a, b, c):
        hotel.add_room(r)
    hotel.make_reservation(_guest(track), [a], CHECK_IN, CHECK_OUT)
    found = hotel.search_available(CHECK_IN, CHECK_OUT)
    assert found == [b]
    assert hotel.search_available(CHECK_IN, CHECK_OUT, track.enums.RoomType.SINGLE) == []


def test_v3_singleton_keeps_the_first_name_until_it_is_reset(track):
    first = track.hotel.Hotel("First")
    assert track.hotel.Hotel("Second") is first
    assert first.name == "First"
    first.add_room(_double(track))
    first.reset_instance()
    fresh = track.hotel.Hotel("Second")
    assert fresh is not first
    assert fresh.name == "Second"
    assert fresh.rooms == {}


def test_v3_has_no_room_addons_and_a_reservation_has_no_single_room(track):
    assert not hasattr(track.models, "WiFiAddon")
    res = track.models.Reservation(_guest(track), [_double(track)], CHECK_IN, CHECK_OUT)
    assert not hasattr(res, "room")
    assert len(res.rooms) == 1


def test_v3_concurrent_bookings_of_one_room_give_exactly_one_reservation(track):
    import threading
    hotel = track.hotel.Hotel("H")
    room = _double(track)
    hotel.add_room(room)
    barrier = threading.Barrier(8)
    results = []
    lock = threading.Lock()

    def work(i):
        barrier.wait()
        res = hotel.make_reservation(_guest(track, "G%d" % i), [room], CHECK_IN, CHECK_OUT)
        with lock:
            results.append(res)

    threads = [threading.Thread(target=work, args=(i,)) for i in range(8)]
    for t in threads:
        t.start()
    for t in threads:
        t.join(timeout=5)
    assert len(results) == 8
    assert len([r for r in results if r is not None]) == 1
