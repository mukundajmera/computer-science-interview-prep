"""Cancelling a booking frees only the seats that booking's user holds (v1, v2 and v3)."""
import importlib
import sys
import threading
import unittest
from contextlib import ExitStack
from datetime import datetime
from pathlib import Path
from unittest import mock

TEST_DIR = Path(__file__).resolve().parent
HELPER_DIR = TEST_DIR.parents[2] / "test_helpers"
if str(HELPER_DIR) not in sys.path:
    sys.path.insert(0, str(HELPER_DIR))

from imports import assert_module_from, isolated_module_path

MODULES = ["booking_entities", "seat_lock_coordinator"]


class Base(unittest.TestCase):
    VERSION = None

    def setUp(self):
        version_dir = TEST_DIR.parent / self.VERSION
        stack = ExitStack()
        stack.enter_context(isolated_module_path(version_dir, MODULES))
        self.addCleanup(stack.close)
        self.m = importlib.import_module("booking_entities")
        assert_module_from(self.m, version_dir)
        self.saved_timeout = self.m.ShowSeat.LOCK_TIMEOUT_SECONDS
        self.addCleanup(setattr, self.m.ShowSeat, "LOCK_TIMEOUT_SECONDS", self.saved_timeout)
        self.m.BookingSystem.reset_instance()
        self.addCleanup(self.m.BookingSystem.reset_instance)

    def movie(self, *extra):
        return self.m.Movie("M1", "Avengers", 180, "Action", *extra)

    def show(self, vip=1, premium=1, regular=1, per_row=3, **kw):
        screen = self.m.Screen.create_standard_screen("S1", "Screen 1", vip, premium, regular, per_row)
        return self.m.Show("SH1", self.movie(), screen, kw.pop("start", datetime(2026, 1, 1, 14, 0)), **kw)

    def system(self, show=None):
        system = self.m.BookingSystem()
        show = show or self.show()
        system.add_movie(show.movie)
        system.add_screen(show.screen)
        system.add_show(show)
        return system, show


class CancelOwnerTests:
    def held(self, user="u1", seats=("A1",)):
        system, show = self.system()
        booking = system.create_booking(user, "SH1", list(seats))
        self.assertIsNotNone(booking)
        return system, show, booking

    def seat(self, show, seat_id="A1"):
        return show.get_show_seat(seat_id)

    def test_cancel_does_not_free_a_seat_now_locked_by_another_user(self):
        system, show, booking = self.held()
        show.unlock_seats(["A1"])
        self.assertTrue(show.lock_seats(["A1"], "u2"))
        self.assertTrue(system.cancel_booking(booking.id, "u1"))
        self.assertEqual(self.m.BookingStatus.CANCELLED, booking.status)
        self.assertEqual(self.m.SeatStatus.LOCKED, self.seat(show).status)
        self.assertEqual("u2", self.seat(show).locked_by)

    def test_cancel_does_not_free_a_seat_now_booked_by_another_user(self):
        system, show, booking = self.held()
        show.unlock_seats(["A1"])
        show.lock_seats(["A1"], "u2")
        self.assertTrue(show.book_seats(["A1"], "u2"))
        self.assertTrue(system.cancel_booking(booking.id, "u1"))
        self.assertEqual(self.m.SeatStatus.BOOKED, self.seat(show).status)
        self.assertEqual("u2", self.seat(show).locked_by)

    def test_cancel_frees_only_the_seats_the_user_still_holds(self):
        system, show, booking = self.held(seats=("A1", "A2"))
        show.unlock_seats(["A1"])
        show.lock_seats(["A1"], "u2")
        booking.cancel()
        self.assertEqual("u2", self.seat(show, "A1").locked_by)
        self.assertTrue(self.seat(show, "A2").is_available())
        self.assertIsNone(self.seat(show, "A2").locked_by)

    def test_cancel_still_frees_the_users_own_locked_seat(self):
        # Regression guard: passes on old code too.
        system, show, booking = self.held()
        self.assertTrue(system.cancel_booking(booking.id, "u1"))
        self.assertTrue(self.seat(show).is_available())
        self.assertIsNone(self.seat(show).locked_by)

    def test_cancel_after_confirm_still_frees_the_users_own_booked_seat(self):
        # Regression guard: passes on old code too.
        system, show, booking = self.held()
        system.confirm_booking(booking.id, "CARD")
        self.assertEqual(self.m.SeatStatus.BOOKED, self.seat(show).status)
        booking.cancel()
        self.assertTrue(self.seat(show).is_available())

    def test_release_if_held_by_only_releases_a_hold_of_that_user(self):
        show = self.show()
        seat = self.seat(show)
        self.assertFalse(seat.release_if_held_by("u1"))
        self.assertTrue(seat.is_available())
        seat.lock("u1")
        self.assertFalse(seat.release_if_held_by("u2"))
        self.assertEqual(self.m.SeatStatus.LOCKED, seat.status)
        self.assertTrue(seat.release_if_held_by("u1"))
        self.assertTrue(seat.is_available())
        self.assertIsNone(seat.locked_by)
        seat.lock("u1")
        seat.book("u1")
        self.assertFalse(seat.release_if_held_by("u2"))
        self.assertEqual(self.m.SeatStatus.BOOKED, seat.status)
        self.assertTrue(seat.release_if_held_by("u1"))
        self.assertTrue(seat.is_available())


class V1Tests(CancelOwnerTests, Base):
    VERSION = "v1-basic"


class V2Tests(CancelOwnerTests, Base):
    VERSION = "v2-extended"


class V3Tests(CancelOwnerTests, Base):
    VERSION = "v3-optimized"

    def test_show_unlock_seats_with_a_user_frees_only_that_users_seats(self):
        show = self.show()
        show.lock_seats(["A1"], "u1")
        show.lock_seats(["A2"], "u2")
        show.unlock_seats(["A1", "A2", "ZZ"], "u1")
        self.assertTrue(self.seat(show, "A1").is_available())
        self.assertEqual("u2", self.seat(show, "A2").locked_by)

    def test_show_unlock_seats_without_a_user_still_frees_any_seat(self):
        # Regression guard: passes on old code too (booking rollback relies on it).
        show = self.show()
        show.lock_seats(["A1"], "u1")
        show.lock_seats(["A2"], "u2")
        show.unlock_seats(["A1", "A2"])
        self.assertTrue(self.seat(show, "A1").is_available())
        self.assertTrue(self.seat(show, "A2").is_available())


if __name__ == "__main__":
    unittest.main()
