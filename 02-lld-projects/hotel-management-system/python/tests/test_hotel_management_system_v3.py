"""Tests for the hotel-management-system v3-optimized track.

The track has two modules: hotel.py (room index by type, update_status) and hotel_management_system.py
(a v2-like manager with float balances). Both are covered.
"""
import importlib.util
import os
import threading

import pytest

_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))


def _load(unique_name, relative_path):
    spec = importlib.util.spec_from_file_location(unique_name, os.path.join(_ROOT, relative_path))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module



@pytest.fixture(scope="module")
def m():
    return _load("hotel_management_system_v3_hotel", os.path.join("v3-optimized", "hotel.py"))


@pytest.fixture(scope="module")
def h():
    return _load("hotel_management_system_v3_main", os.path.join("v3-optimized", "hotel_management_system.py"))


def _inspected(m, room_id, room_type=None):
    room = m.Room(room_id, room_type or m.RoomType.STANDARD)
    room.update_status(m.HousekeepingStatus.INSPECTED)
    return room


# ---------------- hotel.py ----------------

def test_v3_room_uses_update_status_and_has_no_out_of_service_or_mark_helpers(m):
    room = m.Room("101", m.RoomType.STANDARD)
    assert room.status == m.HousekeepingStatus.CLEAN
    room.update_status(m.HousekeepingStatus.DIRTY)
    assert room.status == m.HousekeepingStatus.DIRTY
    assert not hasattr(room, "mark_inspected")
    assert [s.name for s in m.HousekeepingStatus] == ["CLEAN", "DIRTY", "INSPECTED"]


def test_v3_check_in_uses_the_index_of_inspected_rooms_by_type(m):
    manager = m.HotelManager()
    manager.add_room(_inspected(m, "S1", m.RoomType.STANDARD))
    manager.add_room(m.Room("D1", m.RoomType.DELUXE))
    assert manager.check_in("R1", "Ann", m.RoomType.DELUXE) is None
    stay = manager.check_in("R2", "Ann", m.RoomType.STANDARD)
    assert stay.room.room_id == "S1"
    assert stay.room.is_occupied is True
    assert manager.check_in("R3", "Bob", m.RoomType.STANDARD) is None


def test_v3_manager_status_update_adds_and_removes_a_room_from_the_index(m):
    manager = m.HotelManager()
    room = m.Room("1", m.RoomType.STANDARD)
    manager.add_room(room)
    assert manager.check_in("R1", "Ann", m.RoomType.STANDARD) is None
    manager.update_housekeeping_status("1", m.HousekeepingStatus.INSPECTED)
    assert "1" in manager.available_rooms[m.RoomType.STANDARD]
    manager.update_housekeeping_status("1", m.HousekeepingStatus.CLEAN)
    assert "1" not in manager.available_rooms[m.RoomType.STANDARD]
    assert manager.check_in("R2", "Ann", m.RoomType.STANDARD) is None
    manager.update_housekeeping_status("nope", m.HousekeepingStatus.INSPECTED)
    manager.update_housekeeping_status("1", m.HousekeepingStatus.INSPECTED)
    assert manager.check_in("R3", "Bob", m.RoomType.STANDARD).room.room_id == "1"
    assert "1" not in manager.available_rooms[m.RoomType.STANDARD]


def test_v3_room_set_inspected_after_add_room_is_missing_from_the_index(m):
    manager = m.HotelManager()
    room = m.Room("1", m.RoomType.STANDARD)
    manager.add_room(room)
    room.update_status(m.HousekeepingStatus.INSPECTED)
    # Pinned as current behavior (a real defect): the index is only updated through the manager,
    # so a status change made on the room itself does not make it bookable.
    assert manager.check_in("R1", "Ann", m.RoomType.STANDARD) is None


def test_v3_room_made_dirty_on_the_room_itself_can_still_be_checked_in_from_a_stale_index(m):
    manager = m.HotelManager()
    room = _inspected(m, "1")
    manager.add_room(room)
    room.update_status(m.HousekeepingStatus.DIRTY)
    stay = manager.check_in("R1", "Ann", m.RoomType.STANDARD)
    # Pinned as current behavior (a real defect): check_in trusts the index and never re-checks the status.
    assert stay is not None
    assert stay.room.status == m.HousekeepingStatus.DIRTY


def test_v3_check_out_keeps_the_room_out_of_the_index_until_it_is_inspected_again(m):
    manager = m.HotelManager()
    room = _inspected(m, "1")
    manager.add_room(room)
    manager.check_in("R1", "Ann", m.RoomType.STANDARD)
    manager.check_out("1")
    assert room.status == m.HousekeepingStatus.DIRTY
    assert room.is_occupied is False
    assert manager.check_in("R2", "Bob", m.RoomType.STANDARD) is None
    manager.update_housekeeping_status("1", m.HousekeepingStatus.INSPECTED)
    assert manager.check_in("R2", "Bob", m.RoomType.STANDARD).guest_name == "Bob"


def test_v3_folio_float_balance_leaves_a_rounding_remainder_that_blocks_check_out(m):
    manager = m.HotelManager()
    manager.add_room(_inspected(m, "1"))
    stay = manager.check_in("R1", "Ann", m.RoomType.STANDARD)
    manager.post_charge("1", "Snack", 0.1)
    manager.post_charge("1", "Drink", 0.2)
    assert stay.folio.balance == 0.1 + 0.2
    manager.settle_folio("1", 0.3)
    # Pinned as current behavior (a real defect): v2 keeps cents, v3 keeps floats, so paying 0.30 for 0.10 + 0.20
    # leaves a tiny positive balance and check-out is refused.
    assert 0 < stay.folio.balance < 1e-9
    with pytest.raises(ValueError, match="Folio must be settled before check-out"):
        manager.check_out("1")


def test_v3_amounts_that_are_exact_in_binary_settle_and_check_out(m):
    manager = m.HotelManager()
    manager.add_room(_inspected(m, "1"))
    stay = manager.check_in("R1", "Ann", m.RoomType.STANDARD)
    manager.post_charge("1", "Room service", 50.0)
    manager.post_charge("1", "Spa", 100.5)
    assert stay.folio.balance == 150.5
    manager.settle_folio("1", 100.0)
    assert stay.folio.balance == 50.5
    with pytest.raises(ValueError, match="Overpayment not allowed"):
        manager.settle_folio("1", 51.0)
    manager.settle_folio("1", 50.5)
    key = stay.issue_key()
    manager.check_out("1")
    assert key.is_active is False
    assert "1" not in manager.active_stays


def test_v3_unknown_rooms_raise_and_stays_have_no_check_in_time(m):
    manager = m.HotelManager()
    manager.add_room(_inspected(m, "1"))
    stay = manager.check_in("R1", "Ann", m.RoomType.STANDARD)
    assert not hasattr(stay, "check_in_time")
    for call in (lambda: manager.post_charge("9", "x", 1.0),
                 lambda: manager.settle_folio("9", 1.0),
                 lambda: manager.check_out("9")):
        with pytest.raises(ValueError, match="Room is not occupied"):
            call()


def test_v3_competing_check_ins_hand_out_each_indexed_room_once(m):
    manager = m.HotelManager()
    for i in range(3):
        manager.add_room(_inspected(m, "R%d" % i))
    barrier = threading.Barrier(10)
    results = []
    lock = threading.Lock()

    def work(i):
        barrier.wait()
        stay = manager.check_in("X%d" % i, "G%d" % i, m.RoomType.STANDARD)
        with lock:
            results.append(stay)

    threads = [threading.Thread(target=work, args=(i,)) for i in range(10)]
    for t in threads:
        t.start()
    for t in threads:
        t.join(timeout=5)
    stays = [s for s in results if s is not None]
    assert len(results) == 10
    assert len(stays) == 3
    assert sorted(s.room.room_id for s in stays) == ["R0", "R1", "R2"]


# ---------------- hotel_management_system.py ----------------

def test_v3_main_module_keeps_the_v2_style_scan_but_drops_out_of_service(h):
    assert [s.name for s in h.HousekeepingStatus] == ["CLEAN", "DIRTY", "INSPECTED"]
    manager = h.HotelManager()
    room = h.Room("1", h.RoomType.DELUXE)
    manager.add_room(room)
    room.mark_inspected()
    # No room index here, so a status change made on the room itself is seen by check_in.
    stay = manager.check_in("R1", "Ann", h.RoomType.DELUXE)
    assert stay.room is room
    assert manager.check_in("R2", "Bob", h.RoomType.DELUXE) is None


def test_v3_main_module_has_the_same_float_remainder_and_refuses_check_out(h):
    manager = h.HotelManager()
    room = h.Room("1", h.RoomType.STANDARD)
    room.mark_inspected()
    manager.add_room(room)
    stay = manager.check_in("R1", "Ann", h.RoomType.STANDARD)
    manager.post_charge("1", "Snack", 0.1)
    manager.post_charge("1", "Drink", 0.2)
    manager.settle_folio("1", 0.3)
    assert 0 < stay.folio.balance < 1e-9
    with pytest.raises(ValueError, match="Folio must be settled before check-out"):
        manager.check_out("1")
    assert room.is_occupied is True


def test_v3_main_module_check_out_makes_the_room_dirty_and_deactivates_keys(h):
    manager = h.HotelManager()
    room = h.Room("1", h.RoomType.STANDARD)
    room.mark_inspected()
    manager.add_room(room)
    stay = manager.check_in("R1", "Ann", h.RoomType.STANDARD)
    k1, k2 = stay.issue_key(), stay.issue_key()
    assert k1.key_id != k2.key_id
    manager.post_charge("1", "Spa", 25.0)
    manager.settle_folio("1", 25.0)
    manager.check_out("1")
    assert room.status == h.HousekeepingStatus.DIRTY
    assert room.is_occupied is False
    assert [k.is_active for k in stay.keys] == [False, False]
    with pytest.raises(ValueError, match="Room is not occupied"):
        manager.check_out("1")
