"""Tests for the hotel-reservation v2-extended track: room add-ons (decorators) on top of the v1 booking flow."""
TRACK = "v2-extended"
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



def test_v2_room_gets_its_price_and_plain_description_from_the_room_type(track):
    room = _double(track)
    assert room.base_price == 120.0
    assert room.description == "Room 201"
    assert track.models.Room("101", track.enums.RoomType.SINGLE, 1).base_price == 80.0


def test_v2_addons_add_their_price_and_text_without_touching_the_room(track):
    room = _double(track)
    wifi = track.models.WiFiAddon(room)
    both = track.models.BreakfastAddon(wifi)
    assert wifi.base_price == 130.0
    assert both.base_price == 150.0
    assert both.description == "Room 201 with WiFi with Breakfast"
    assert room.base_price == 120.0
    assert room.description == "Room 201"
    assert both.room_number == "201" and both.floor == 2
    assert both.room_type == track.enums.RoomType.DOUBLE


def test_v2_addon_status_changes_pass_through_to_the_wrapped_room(track):
    room = _double(track)
    wifi = track.models.WiFiAddon(room)
    assert wifi.status == track.enums.RoomStatus.AVAILABLE
    wifi.status = track.enums.RoomStatus.MAINTENANCE
    assert room.status == track.enums.RoomStatus.MAINTENANCE


def test_v2_reservation_total_uses_the_addon_price_per_night(track):
    room = _double(track)
    plain = track.models.Reservation(_guest(track), room, CHECK_IN, CHECK_OUT)
    assert plain.total_amount == 360.0
    both = track.models.BreakfastAddon(track.models.WiFiAddon(room))
    res = track.models.Reservation(_guest(track), both, CHECK_IN, CHECK_OUT)
    assert res.total_amount == 450.0
    # An empty stay (same day in and out) costs nothing.
    assert track.models.Reservation(_guest(track), room, CHECK_IN, CHECK_IN).total_amount == 0.0


def test_v2_reservation_status_walks_pending_confirmed_checked_in_checked_out(track):
    res = track.models.Reservation(_guest(track), _double(track), CHECK_IN, CHECK_OUT)
    status = track.enums.ReservationStatus
    assert res.status == status.PENDING
    res.confirm()
    assert res.status == status.CONFIRMED
    res.check_in()
    assert res.status == status.CHECKED_IN
    res.check_out()
    assert res.status == status.CHECKED_OUT


def test_v2_hotel_blocks_overlapping_dates_but_allows_back_to_back_stays(track):
    hotel = track.hotel.Hotel("H")
    room = _double(track)
    hotel.add_room(room)
    guest = _guest(track)
    first = hotel.make_reservation(guest, room, CHECK_IN, CHECK_OUT)
    assert first is not None
    assert hotel.make_reservation(guest, room, date(2030, 1, 12), date(2030, 1, 15)) is None
    assert hotel.make_reservation(guest, room, date(2030, 1, 8), date(2030, 1, 11)) is None
    # Check-out day of one stay is the check-in day of the next.
    assert hotel.make_reservation(guest, room, CHECK_OUT, date(2030, 1, 15)) is not None
    assert hotel.make_reservation(guest, room, date(2030, 1, 8), CHECK_IN) is not None
    assert len(hotel.reservations) == 3


def test_v2_check_in_and_check_out_move_the_room_to_occupied_then_cleaning(track):
    hotel = track.hotel.Hotel("H")
    room = _double(track)
    hotel.add_room(room)
    res = hotel.make_reservation(_guest(track), room, CHECK_IN, CHECK_OUT)
    status = track.enums.RoomStatus
    hotel.check_in(res.reservation_id)
    assert room.status == status.OCCUPIED
    assert hotel.search_available(CHECK_OUT, date(2030, 1, 20)) == []
    hotel.check_out(res.reservation_id)
    assert room.status == status.CLEANING
    # Unknown reservation ids are ignored.
    hotel.check_in("RES-unknown")
    assert room.status == status.CLEANING


def test_v2_search_filters_by_type_dates_and_room_status(track):
    hotel = track.hotel.Hotel("H")
    single = track.models.Room("101", track.enums.RoomType.SINGLE, 1)
    double = _double(track)
    broken = _double(track, "202")
    broken.status = track.enums.RoomStatus.MAINTENANCE
    for r in (single, double, broken):
        hotel.add_room(r)
    assert hotel.search_available(CHECK_IN, CHECK_OUT, track.enums.RoomType.DOUBLE) == [double]
    assert {r.room_number for r in hotel.search_available(CHECK_IN, CHECK_OUT)} == {"101", "201"}
    hotel.make_reservation(_guest(track), double, CHECK_IN, CHECK_OUT)
    assert hotel.search_available(CHECK_IN, CHECK_OUT, track.enums.RoomType.DOUBLE) == []


def test_v2_hotel_is_a_singleton_that_keeps_the_first_name(track):
    first = track.hotel.Hotel("First")
    second = track.hotel.Hotel("Second")
    assert first is second
    assert second.name == "First"


def test_v2_addon_room_can_be_double_booked_against_the_plain_room(track):
    hotel = track.hotel.Hotel("H")
    room = _double(track)
    hotel.add_room(room)
    guest = _guest(track)
    assert hotel.make_reservation(guest, room, CHECK_IN, CHECK_OUT) is not None
    wrapped = track.models.WiFiAddon(room)
    # Pinned as current behavior (a real defect): the overlap check compares room objects, and an add-on
    # wrapper is a different object from the room it wraps, so the same room is booked twice.
    assert hotel.make_reservation(guest, wrapped, CHECK_IN, CHECK_OUT) is not None
    assert len(hotel.reservations) == 2
    # The same wrapper object is detected, because it is compared to itself.
    assert hotel.make_reservation(guest, wrapped, CHECK_IN, CHECK_OUT) is None


def test_v2_check_in_through_an_addon_room_marks_the_wrapped_room_occupied(track):
    hotel = track.hotel.Hotel("H")
    room = _double(track)
    wrapped = track.models.BreakfastAddon(room)
    res = hotel.make_reservation(_guest(track), wrapped, CHECK_IN, CHECK_OUT)
    hotel.check_in(res.reservation_id)
    assert room.status == track.enums.RoomStatus.OCCUPIED
    assert res.total_amount == 420.0
