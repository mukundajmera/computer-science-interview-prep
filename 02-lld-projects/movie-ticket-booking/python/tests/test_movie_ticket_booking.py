"""Tests for the v1-basic track of the movie ticket booking example.

v2 and v3 have their own marker files (test_movie_ticket_booking_v2.py and _v3.py).
"""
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

class V1Tests(Base):
    VERSION = "v1-basic"

    # ---- entities
    def test_movie_creation(self):
        movie = self.movie()
        self.assertEqual(("M1", "Avengers", 180, "Action"),
                         (movie.id, movie.title, movie.duration_minutes, movie.genre))
        self.assertFalse(hasattr(movie, "rating"))

    def test_standard_screen_layout_by_row_type(self):
        screen = self.m.Screen.create_standard_screen("S1", "Screen 1", 1, 2, 3, 5)
        self.assertEqual(30, screen.capacity)
        T = self.m.SeatType
        self.assertEqual(T.VIP, screen.seats[0].type)
        self.assertEqual(T.PREMIUM, screen.seats[5].type)
        self.assertEqual(T.PREMIUM, screen.seats[14].type)
        self.assertEqual(T.REGULAR, screen.seats[15].type)
        self.assertEqual(["A1", "A2", "A3", "A4", "A5", "B1"], [s.id for s in screen.seats[:6]])
        self.assertEqual("F5", screen.seats[-1].id)

    def test_screen_with_no_rows_is_empty(self):
        screen = self.m.Screen.create_standard_screen("S1", "Empty", 0, 0, 0, 5)
        self.assertEqual(0, screen.capacity)

    def test_seat_type_base_prices(self):
        T = self.m.SeatType
        self.assertEqual((10.0, 15.0, 20.0), (T.REGULAR.value, T.PREMIUM.value, T.VIP.value))

    def test_show_seat_lock_then_book(self):
        seat = self.m.Seat("A1", "A", 1, self.m.SeatType.VIP)
        ss = self.m.ShowSeat(seat, 20.0)
        self.assertTrue(ss.is_available())
        self.assertTrue(ss.lock("user1"))
        self.assertEqual(self.m.SeatStatus.LOCKED, ss.status)
        self.assertFalse(ss.is_available())
        self.assertFalse(ss.lock("user2"))
        self.assertTrue(ss.book("user1"))
        self.assertEqual(self.m.SeatStatus.BOOKED, ss.status)

    def test_wrong_user_cannot_book_a_locked_seat(self):
        ss = self.m.ShowSeat(self.m.Seat("A1", "A", 1, self.m.SeatType.VIP), 20.0)
        ss.lock("user1")
        self.assertFalse(ss.book("user2"))
        self.assertEqual(self.m.SeatStatus.LOCKED, ss.status)

    def test_cannot_book_an_unlocked_seat(self):
        ss = self.m.ShowSeat(self.m.Seat("A1", "A", 1, self.m.SeatType.VIP), 20.0)
        self.assertFalse(ss.book("user1"))
        self.assertEqual(self.m.SeatStatus.AVAILABLE, ss.status)

    def test_booked_seat_cannot_be_locked_again(self):
        ss = self.m.ShowSeat(self.m.Seat("A1", "A", 1, self.m.SeatType.VIP), 20.0)
        ss.lock("u1")
        ss.book("u1")
        self.assertFalse(ss.lock("u2"))

    def test_lock_expires_after_ten_minutes(self):
        ss = self.m.ShowSeat(self.m.Seat("A1", "A", 1, self.m.SeatType.VIP), 20.0)
        with mock.patch.object(self.m.time, "time", return_value=1000.0):
            self.assertTrue(ss.lock("u1"))
        with mock.patch.object(self.m.time, "time", return_value=1600.0):
            self.assertFalse(ss.is_available())
        with mock.patch.object(self.m.time, "time", return_value=1600.5):
            self.assertTrue(ss.is_available())
            self.assertIsNone(ss.locked_by)
        self.assertEqual(600, self.m.ShowSeat.LOCK_TIMEOUT_SECONDS)

    def test_expired_lock_can_be_taken_by_another_user(self):
        ss = self.m.ShowSeat(self.m.Seat("A1", "A", 1, self.m.SeatType.VIP), 20.0)
        with mock.patch.object(self.m.time, "time", return_value=1000.0):
            ss.lock("u1")
        with mock.patch.object(self.m.time, "time", return_value=2000.0):
            self.assertTrue(ss.lock("u2"))
        self.assertEqual("u2", ss.locked_by)

    def test_booking_does_not_check_lock_expiry(self):
        # Pinned as current behavior: book() trusts the LOCKED status, so a stale lock still books.
        ss = self.m.ShowSeat(self.m.Seat("A1", "A", 1, self.m.SeatType.VIP), 20.0)
        with mock.patch.object(self.m.time, "time", return_value=1000.0):
            ss.lock("u1")
        with mock.patch.object(self.m.time, "time", return_value=5000.0):
            self.assertTrue(ss.book("u1"))

    def test_show_seat_string_marks(self):
        ss = self.m.ShowSeat(self.m.Seat("A1", "A", 1, self.m.SeatType.VIP), 20.0)
        self.assertEqual("A1[ ]", str(ss))
        ss.lock("u")
        self.assertEqual("A1[L]", str(ss))
        ss.book("u")
        self.assertEqual("A1[X]", str(ss))

    # ---- show
    def test_show_creates_a_show_seat_per_screen_seat_at_base_price(self):
        show = self.show(1, 1, 1, 5)
        self.assertEqual(15, len(show.get_available_seats()))
        self.assertEqual(20.0, show.get_show_seat("A1").price)
        self.assertEqual(15.0, show.get_show_seat("B1").price)
        self.assertEqual(10.0, show.get_show_seat("C1").price)
        self.assertIsNone(show.get_show_seat("Z9"))

    def test_show_has_no_pricing_strategy(self):
        self.assertFalse(hasattr(self.show(), "pricing_strategy"))
        with self.assertRaises(TypeError):
            self.m.Show("SH2", self.movie(), self.show().screen, datetime.now(), object())

    def test_lock_seats_locks_all_or_nothing(self):
        show = self.show(1, 1, 1, 5)
        self.assertTrue(show.lock_seats(["A1", "A2", "A3"], "user1"))
        for sid in ("A1", "A2", "A3"):
            self.assertEqual(self.m.SeatStatus.LOCKED, show.get_show_seat(sid).status)
        self.assertFalse(show.lock_seats(["A4", "A2"], "user2"))
        self.assertEqual(self.m.SeatStatus.AVAILABLE, show.get_show_seat("A4").status)

    def test_lock_seats_with_an_unknown_seat_locks_nothing(self):
        show = self.show()
        self.assertFalse(show.lock_seats(["A1", "Z9"], "u1"))
        self.assertTrue(show.get_show_seat("A1").is_available())

    def test_unlock_seats_ignores_unknown_ids(self):
        show = self.show()
        show.lock_seats(["A1"], "u1")
        show.unlock_seats(["A1", "Z9"])
        self.assertTrue(show.get_show_seat("A1").is_available())

    def test_book_seats_can_book_some_and_then_fail(self):
        # Pinned as current behavior: v1 books seat by seat, so a failure part way leaves earlier seats BOOKED.
        show = self.show()
        show.lock_seats(["A1"], "u1")
        show.lock_seats(["A2"], "u2")
        self.assertFalse(show.book_seats(["A1", "A2"], "u1"))
        self.assertEqual(self.m.SeatStatus.BOOKED, show.get_show_seat("A1").status)
        self.assertEqual(self.m.SeatStatus.LOCKED, show.get_show_seat("A2").status)

    def test_display_seats_prints_one_line_per_row(self):
        show = self.show(1, 1, 0, 2)
        with mock.patch("builtins.print") as printed:
            show.display_seats()
        lines = [c.args[0] for c in printed.call_args_list]
        self.assertIn("A: A1[ ] A2[ ] (VIP)", lines)
        self.assertIn("B: B1[ ] B2[ ] (PREMIUM)", lines)

    # ---- booking
    def test_booking_total_is_the_sum_of_seat_prices(self):
        show = self.show(1, 1, 0, 3)
        show.lock_seats(["A1", "B1"], "user1")
        booking = self.m.Booking("BK1", show, "user1", [show.get_show_seat("A1"), show.get_show_seat("B1")])
        self.assertAlmostEqual(35.0, booking.total_amount, places=2)
        self.assertEqual(["A1", "B1"], booking.seat_ids)
        self.assertEqual(self.m.BookingStatus.PENDING, booking.status)

    def test_booking_cancel_unlocks_its_seats(self):
        show = self.show()
        show.lock_seats(["A1"], "u1")
        booking = self.m.Booking("BK1", show, "u1", [show.get_show_seat("A1")])
        booking.cancel()
        self.assertEqual(self.m.BookingStatus.CANCELLED, booking.status)
        self.assertTrue(show.get_show_seat("A1").is_available())

    def test_booking_string_lists_movie_seats_and_total(self):
        show = self.show()
        show.lock_seats(["A1"], "u1")
        text = str(self.m.Booking("BK1", show, "u1", [show.get_show_seat("A1")]))
        self.assertIn("Booking #BK1", text)
        self.assertIn("Movie: Avengers", text)
        self.assertIn("Total: $20.00", text)
        self.assertIn("Status: pending", text)

    # ---- system
    def test_booking_system_is_a_singleton_until_reset(self):
        a = self.m.BookingSystem()
        self.assertIs(a, self.m.BookingSystem())
        a.add_movie(self.movie())
        self.m.BookingSystem.reset_instance()
        b = self.m.BookingSystem()
        self.assertIsNot(a, b)
        self.assertEqual({}, b.movies)

    def test_v1_has_no_create_new_instance_or_payment_provider(self):
        self.assertFalse(hasattr(self.m.BookingSystem, "create_new_instance"))
        self.assertFalse(hasattr(self.m.BookingSystem(), "set_payment_provider"))
        self.assertFalse(hasattr(self.m.BookingSystem(), "get_system_stats"))

    def test_search_movies_matches_title_or_genre_case_insensitively(self):
        system, _ = self.system()
        self.assertEqual(["M1"], [m.id for m in system.search_movies("aveng")])
        self.assertEqual(["M1"], [m.id for m in system.search_movies("ACTION")])
        self.assertEqual([], system.search_movies("drama"))

    def test_get_shows_for_movie_is_sorted_by_start_time(self):
        system, show = self.system()
        early = self.m.Show("SH9", show.movie, show.screen, datetime(2026, 1, 1, 9, 0))
        system.add_show(early)
        self.assertEqual(["SH9", "SH1"], [s.id for s in system.get_shows_for_movie("M1")])
        self.assertEqual([], system.get_shows_for_movie("nope"))

    def test_create_booking_locks_seats_and_numbers_bookings(self):
        system, show = self.system(self.show(1, 2, 0, 8))
        b1 = system.create_booking("user1", "SH1", ["B1", "B2", "B3"])
        self.assertEqual("BK1", b1.id)
        self.assertAlmostEqual(45.0, b1.total_amount, places=2)
        self.assertEqual(self.m.SeatStatus.LOCKED, show.get_show_seat("B1").status)
        self.assertEqual("BK2", system.create_booking("user1", "SH1", ["A1"]).id)

    def test_create_booking_returns_none_when_a_seat_is_taken(self):
        system, _ = self.system()
        system.create_booking("u1", "SH1", ["A1"])
        self.assertIsNone(system.create_booking("u2", "SH1", ["A1", "A2"]))
        self.assertEqual(1, len(system.bookings))

    def test_create_booking_rejects_unknown_show_and_empty_seats(self):
        system, _ = self.system()
        with self.assertRaises(ValueError):
            system.create_booking("u1", "nope", ["A1"])
        with self.assertRaises(ValueError):
            system.create_booking("u1", "SH1", [])

    def test_confirm_booking_books_seats_and_ignores_the_payment_argument(self):
        system, show = self.system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        self.assertTrue(system.confirm_booking(booking.id, ""))
        self.assertEqual(self.m.BookingStatus.CONFIRMED, booking.status)
        self.assertEqual(self.m.SeatStatus.BOOKED, show.get_show_seat("A1").status)

    def test_confirm_unknown_booking_is_false(self):
        system, _ = self.system()
        self.assertFalse(system.confirm_booking("BK99", "CARD"))

    def test_confirm_fails_after_the_lock_was_released(self):
        system, show = self.system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        show.unlock_seats(["A1"])
        self.assertFalse(system.confirm_booking(booking.id, "CARD"))
        self.assertEqual(self.m.BookingStatus.PENDING, booking.status)

    def test_cancel_by_owner_frees_the_seats(self):
        system, show = self.system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        self.assertTrue(system.cancel_booking(booking.id, "u1"))
        self.assertEqual(self.m.BookingStatus.CANCELLED, booking.status)
        self.assertTrue(show.get_show_seat("A1").is_available())

    def test_cancel_by_another_user_or_unknown_booking_is_false(self):
        system, _ = self.system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        self.assertFalse(system.cancel_booking(booking.id, "u2"))
        self.assertFalse(system.cancel_booking("BK99", "u1"))
        self.assertEqual(self.m.BookingStatus.PENDING, booking.status)

    def test_cancel_after_confirm_frees_a_booked_seat(self):
        # Pinned as current behavior: v1 lets the owner cancel a confirmed booking and the BOOKED seat becomes AVAILABLE.
        system, show = self.system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        system.confirm_booking(booking.id, "CARD")
        self.assertTrue(system.cancel_booking(booking.id, "u1"))
        self.assertEqual(self.m.SeatStatus.AVAILABLE, show.get_show_seat("A1").status)

    def test_get_user_bookings_newest_first(self):
        system, _ = self.system()
        first = system.create_booking("u1", "SH1", ["A1"])
        second = system.create_booking("u1", "SH1", ["A2"])
        system.create_booking("u2", "SH1", ["A3"])
        first.created_at = datetime(2026, 1, 1)
        second.created_at = datetime(2026, 1, 2)
        self.assertEqual([second.id, first.id], [b.id for b in system.get_user_bookings("u1")])
        self.assertEqual([], system.get_user_bookings("nobody"))

    def test_get_booking_lookup(self):
        system, _ = self.system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        self.assertIs(booking, system.get_booking(booking.id))
        self.assertIsNone(system.get_booking("BK99"))
        self.assertIsNone(system.get_movie("x"))
        self.assertIsNone(system.get_screen("x"))
        self.assertIsNone(system.get_show("x"))


if __name__ == "__main__":
    unittest.main()
