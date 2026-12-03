"""Tests for the hotel-management-system v2-extended track (python/v2-extended/hotel.py)."""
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
    return _load("hotel_management_system_v2", os.path.join("v2-extended", "hotel.py"))


def _inspected(m, room_id, room_type=None):
    room = m.Room(room_id, room_type or m.RoomType.STANDARD)
    room.mark_inspected()
    return room


def test_v2_room_starts_clean_and_housekeeping_helpers_change_the_status(m):
    room = m.Room("101", m.RoomType.STANDARD)
    assert room.status == m.HousekeepingStatus.CLEAN
    assert room.is_occupied is False
    room.mark_dirty()
    assert room.status == m.HousekeepingStatus.DIRTY
    room.mark_inspected()
    assert room.status == m.HousekeepingStatus.INSPECTED
    room.mark_clean()
    assert room.status == m.HousekeepingStatus.CLEAN
    assert m.HousekeepingStatus.OUT_OF_SERVICE.value == "OUT_OF_SERVICE"


def test_v2_check_in_needs_an_inspected_unoccupied_room_of_the_requested_type(m):
    manager = m.HotelManager()
    for status_name, room_id in [("mark_clean", "1"), ("mark_dirty", "2")]:
        room = m.Room(room_id, m.RoomType.DELUXE)
        getattr(room, status_name)()
        manager.add_room(room)
    out = m.Room("3", m.RoomType.DELUXE)
    out.status = m.HousekeepingStatus.OUT_OF_SERVICE
    manager.add_room(out)
    manager.add_room(_inspected(m, "4", m.RoomType.SUITE))
    assert manager.check_in("R1", "Ann", m.RoomType.DELUXE) is None
    stay = manager.check_in("R2", "Ann", m.RoomType.SUITE)
    assert stay is not None
    assert stay.guest_name == "Ann"
    assert stay.room.room_id == "4"
    assert stay.room.is_occupied is True
    assert manager.check_in("R3", "Bob", m.RoomType.SUITE) is None


def test_v2_check_in_picks_the_room_of_the_requested_type_among_several(m):
    manager = m.HotelManager()
    manager.add_room(_inspected(m, "S1", m.RoomType.STANDARD))
    manager.add_room(_inspected(m, "D1", m.RoomType.DELUXE))
    assert manager.check_in("R1", "Ann", m.RoomType.DELUXE).room.room_id == "D1"
    assert manager.check_in("R2", "Bob", m.RoomType.STANDARD).room.room_id == "S1"


def test_v2_stay_records_check_in_time_and_check_out_time_only_after_check_out(m):
    manager = m.HotelManager()
    manager.add_room(_inspected(m, "1"))
    stay = manager.check_in("R1", "Ann", m.RoomType.STANDARD)
    assert stay.check_in_time is not None
    assert stay.check_out_time is None
    manager.check_out("1")
    assert stay.check_out_time is not None
    assert stay.check_out_time >= stay.check_in_time


def test_v2_folio_balance_is_kept_in_cents_so_small_amounts_add_up_exactly(m):
    manager = m.HotelManager()
    manager.add_room(_inspected(m, "1"))
    stay = manager.check_in("R1", "Ann", m.RoomType.STANDARD)
    manager.post_charge("1", "Snack", 0.1)
    manager.post_charge("1", "Drink", 0.2)
    assert stay.folio.balance == 0.3
    assert len(stay.folio.charges) == 2
    manager.settle_folio("1", 0.3)
    assert stay.folio.balance == 0.0
    manager.check_out("1")
    assert "1" not in manager.active_stays


def test_v2_partial_payments_reduce_the_balance_and_overpayment_is_rejected(m):
    manager = m.HotelManager()
    manager.add_room(_inspected(m, "1"))
    stay = manager.check_in("R1", "Ann", m.RoomType.STANDARD)
    manager.post_charge("1", "Spa", 100.0)
    manager.settle_folio("1", 40.0)
    assert stay.folio.balance == 60.0
    with pytest.raises(ValueError, match="Overpayment not allowed"):
        manager.settle_folio("1", 60.01)
    assert stay.folio.balance == 60.0


def test_v2_unsettled_check_out_is_refused_and_leaves_everything_as_it_was(m):
    manager = m.HotelManager()
    manager.add_room(_inspected(m, "1"))
    stay = manager.check_in("R1", "Ann", m.RoomType.STANDARD)
    key = stay.issue_key()
    manager.post_charge("1", "Laundry", 20.0)
    with pytest.raises(ValueError, match="Folio must be settled before check-out"):
        manager.check_out("1")
    assert stay.room.is_occupied is True
    assert stay.room.status == m.HousekeepingStatus.INSPECTED
    assert key.is_active is True
    assert stay.check_out_time is None
    manager.settle_folio("1", 20.0)
    manager.check_out("1")
    assert key.is_active is False


def test_v2_every_issued_key_is_distinct_and_deactivated_at_check_out(m):
    manager = m.HotelManager()
    manager.add_room(_inspected(m, "7"))
    stay = manager.check_in("R1", "Ann", m.RoomType.STANDARD)
    k1, k2 = stay.issue_key(), stay.issue_key()
    assert k1.key_id != k2.key_id
    assert k1.room_id == "7" and k2.room_id == "7"
    assert len(stay.keys) == 2
    manager.check_out("7")
    assert [k.is_active for k in stay.keys] == [False, False]


def test_v2_check_out_leaves_the_room_dirty_and_it_needs_inspection_before_the_next_guest(m):
    manager = m.HotelManager()
    room = _inspected(m, "1")
    manager.add_room(room)
    manager.check_in("R1", "Ann", m.RoomType.STANDARD)
    manager.check_out("1")
    assert room.is_occupied is False
    assert room.status == m.HousekeepingStatus.DIRTY
    assert manager.check_in("R2", "Bob", m.RoomType.STANDARD) is None
    manager.update_housekeeping_status("1", m.HousekeepingStatus.INSPECTED)
    assert manager.check_in("R2", "Bob", m.RoomType.STANDARD).guest_name == "Bob"


def test_v2_unknown_or_unoccupied_rooms_raise_instead_of_being_ignored(m):
    manager = m.HotelManager()
    manager.add_room(_inspected(m, "1"))
    for call in (lambda: manager.post_charge("9", "x", 1.0),
                 lambda: manager.settle_folio("9", 1.0),
                 lambda: manager.check_out("9"),
                 lambda: manager.check_out("1")):
        with pytest.raises(ValueError, match="Room is not occupied"):
            call()


def test_v2_housekeeping_update_for_an_unknown_room_is_ignored(m):
    manager = m.HotelManager()
    room = m.Room("1", m.RoomType.STANDARD)
    manager.add_room(room)
    manager.update_housekeeping_status("nope", m.HousekeepingStatus.INSPECTED)
    assert room.status == m.HousekeepingStatus.CLEAN
    manager.update_housekeeping_status("1", m.HousekeepingStatus.OUT_OF_SERVICE)
    assert room.status == m.HousekeepingStatus.OUT_OF_SERVICE


def test_v2_checking_out_with_no_charges_works(m):
    manager = m.HotelManager()
    manager.add_room(_inspected(m, "1"))
    stay = manager.check_in("R1", "Ann", m.RoomType.STANDARD)
    manager.check_out("1")
    assert stay.folio.balance == 0.0


def test_v2_competing_check_ins_for_one_room_give_exactly_one_stay(m):
    manager = m.HotelManager()
    manager.add_room(_inspected(m, "1"))
    barrier = threading.Barrier(10)
    results = []
    lock = threading.Lock()

    def work(i):
        barrier.wait()
        stay = manager.check_in("R%d" % i, "G%d" % i, m.RoomType.STANDARD)
        with lock:
            results.append(stay)

    threads = [threading.Thread(target=work, args=(i,)) for i in range(10)]
    for t in threads:
        t.start()
    for t in threads:
        t.join(timeout=5)
    assert len(results) == 10
    assert len([s for s in results if s is not None]) == 1
