"""Tests for the v3-optimized track of the movie ticket booking example.

v3 adds locks around seats, shows and the system, an all-or-nothing book_seats, a blank
payment check, cancel protection for confirmed bookings, stats, and an unused seat lock
coordinator. It does not carry the v2 pricing strategies or payment providers.
Thread tests use barriers and joins, and the clock is patched.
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

class V3Tests(Base):
    VERSION = "v3-optimized"

    def new_system(self, expiration=60, show=None):
        system = self.m.BookingSystem.create_new_instance(booking_expiration=expiration)
        show = show or self.show()
        system.add_movie(show.movie)
        system.add_screen(show.screen)
        system.add_show(show)
        return system, show

    def run_threads(self, count, target):
        barrier = threading.Barrier(count)
        errors = []

        def wrapped(i):
            try:
                barrier.wait(5)
                target(i)
            except Exception as exc:  # reported after join
                errors.append(exc)

        threads = [threading.Thread(target=wrapped, args=(i,)) for i in range(count)]
        for t in threads:
            t.start()
        for t in threads:
            t.join(10)
            self.assertFalse(t.is_alive(), "thread did not finish")
        self.assertEqual([], errors)

    # ---- entities
    def test_movie_has_an_optional_rating(self):
        self.assertIsNone(self.movie().rating)
        self.assertEqual("PG-13", self.movie("PG-13").rating)

    def test_show_seat_lock_book_and_unlock(self):
        ss = self.m.ShowSeat(self.m.Seat("A1", "A", 1, self.m.SeatType.VIP), 20.0)
        self.assertTrue(ss.lock("u1"))
        self.assertFalse(ss.lock("u2"))
        self.assertFalse(ss.book("u2"))
        self.assertTrue(ss.book("u1"))
        self.assertEqual(self.m.SeatStatus.BOOKED, ss.status)
        ss.unlock()
        self.assertEqual(self.m.SeatStatus.AVAILABLE, ss.status)
        self.assertIsNone(ss.locked_by)

    def test_lock_expiry_follows_the_class_timeout(self):
        self.m.ShowSeat.LOCK_TIMEOUT_SECONDS = 30
        ss = self.m.ShowSeat(self.m.Seat("A1", "A", 1, self.m.SeatType.VIP), 20.0)
        with mock.patch.object(self.m.time, "time", return_value=1000.0):
            ss.lock("u1")
        with mock.patch.object(self.m.time, "time", return_value=1030.0):
            self.assertFalse(ss.is_available())
        with mock.patch.object(self.m.time, "time", return_value=1031.0):
            self.assertTrue(ss.is_available())

    def test_show_prices_are_the_base_prices(self):
        show = self.show()
        self.assertEqual([20.0, 15.0, 10.0], [show.get_show_seat(s).price for s in ("A1", "B1", "C1")])
        self.assertFalse(hasattr(show, "pricing_strategy"))

    def test_v3_does_not_carry_the_v2_pricing_and_payment_classes(self):
        # Pinned as current behavior: v3 grew from v1, so these v2 names do not exist.
        for name in ("PricingStrategy", "TimeBasedPricingStrategy", "PaymentProvider", "SimulatedPaymentProvider"):
            self.assertFalse(hasattr(self.m, name), name)
        self.assertFalse(hasattr(self.m.BookingSystem, "set_payment_provider"))

    def test_lock_seats_all_or_nothing(self):
        show = self.show(1, 1, 1, 5)
        self.assertTrue(show.lock_seats(["A1", "A2"], "u1"))
        self.assertFalse(show.lock_seats(["A3", "A2"], "u2"))
        self.assertTrue(show.get_show_seat("A3").is_available())
        self.assertFalse(show.lock_seats(["A3", "Z9"], "u2"))
        self.assertTrue(show.get_show_seat("A3").is_available())

    def test_book_seats_is_all_or_nothing(self):
        show = self.show()
        show.lock_seats(["A1"], "u1")
        show.lock_seats(["A2"], "u2")
        self.assertFalse(show.book_seats(["A1", "A2"], "u1"))
        self.assertEqual(self.m.SeatStatus.LOCKED, show.get_show_seat("A1").status)

    def test_book_seats_unknown_seat_is_false(self):
        show = self.show()
        show.lock_seats(["A1"], "u1")
        self.assertFalse(show.book_seats(["A1", "Z9"], "u1"))
        self.assertEqual(self.m.SeatStatus.LOCKED, show.get_show_seat("A1").status)

    def test_book_seats_succeeds_for_the_lock_owner(self):
        show = self.show()
        show.lock_seats(["A1", "A2"], "u1")
        self.assertTrue(show.book_seats(["A1", "A2"], "u1"))
        self.assertEqual({self.m.SeatStatus.BOOKED}, {show.get_show_seat(s).status for s in ("A1", "A2")})

    def test_booking_cancel_unlocks_through_the_show(self):
        show = self.show()
        show.lock_seats(["A1"], "u1")
        booking = self.m.Booking("BK1", show, "u1", [show.get_show_seat("A1")])
        booking.cancel()
        self.assertEqual(self.m.BookingStatus.CANCELLED, booking.status)
        self.assertTrue(show.get_show_seat("A1").is_available())

    # ---- system
    def test_create_new_instance_resets_the_singleton_and_sets_the_timeout(self):
        a = self.m.BookingSystem.create_new_instance(booking_expiration=45)
        a.add_movie(self.movie())
        self.assertEqual(45, self.m.ShowSeat.LOCK_TIMEOUT_SECONDS)
        b = self.m.BookingSystem.create_new_instance()
        self.assertIsNot(a, b)
        self.assertEqual({}, b.movies)
        self.assertEqual(600, self.m.ShowSeat.LOCK_TIMEOUT_SECONDS)
        self.assertIs(b, self.m.BookingSystem())

    def test_create_booking_locks_seats_and_totals_prices(self):
        system, show = self.new_system(show=self.show(1, 2, 0, 8))
        booking = system.create_booking("u1", "SH1", ["B1", "B2", "B3"])
        self.assertEqual("BK1", booking.id)
        self.assertAlmostEqual(45.0, booking.total_amount, places=2)
        self.assertEqual(self.m.SeatStatus.LOCKED, show.get_show_seat("B1").status)

    def test_create_booking_errors_and_conflicts(self):
        system, _ = self.new_system()
        with self.assertRaises(ValueError):
            system.create_booking("u1", "nope", ["A1"])
        with self.assertRaises(ValueError):
            system.create_booking("u1", "SH1", [])
        system.create_booking("u1", "SH1", ["A1"])
        self.assertIsNone(system.create_booking("u2", "SH1", ["A1"]))

    def test_confirm_booking_books_seats(self):
        system, show = self.new_system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        self.assertTrue(system.confirm_booking(booking.id, "CARD"))
        self.assertEqual(self.m.BookingStatus.CONFIRMED, booking.status)
        self.assertEqual(self.m.SeatStatus.BOOKED, show.get_show_seat("A1").status)

    def test_confirm_rejects_a_blank_or_missing_payment_method(self):
        system, show = self.new_system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        for bad in (None, "", "   "):
            self.assertFalse(system.confirm_booking(booking.id, bad))
        self.assertEqual(self.m.BookingStatus.PENDING, booking.status)
        self.assertEqual(self.m.SeatStatus.LOCKED, show.get_show_seat("A1").status)

    def test_confirm_unknown_booking_is_false(self):
        system, _ = self.new_system()
        self.assertFalse(system.confirm_booking("BK99", "CARD"))

    def test_confirm_twice_fails_the_second_time(self):
        system, _ = self.new_system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        self.assertTrue(system.confirm_booking(booking.id, "CARD"))
        self.assertFalse(system.confirm_booking(booking.id, "CARD"))

    def test_confirm_fails_after_the_lock_expired(self):
        system, show = self.new_system(expiration=30)
        with mock.patch.object(self.m.time, "time", return_value=1000.0):
            booking = system.create_booking("u1", "SH1", ["A1"])
        with mock.patch.object(self.m.time, "time", return_value=1100.0):
            show.lock_seats(["A1"], "u2")
            self.assertFalse(system.confirm_booking(booking.id, "CARD"))
        self.assertEqual(self.m.BookingStatus.PENDING, booking.status)

    def test_cancel_pending_booking_by_owner(self):
        system, show = self.new_system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        self.assertTrue(system.cancel_booking(booking.id, "u1"))
        self.assertEqual(self.m.BookingStatus.CANCELLED, booking.status)
        self.assertTrue(show.get_show_seat("A1").is_available())

    def test_cancel_by_wrong_user_or_unknown_booking_is_false(self):
        system, _ = self.new_system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        self.assertFalse(system.cancel_booking(booking.id, "u2"))
        self.assertFalse(system.cancel_booking("BK99", "u1"))
        self.assertEqual(self.m.BookingStatus.PENDING, booking.status)

    def test_confirmed_booking_cannot_be_cancelled(self):
        system, show = self.new_system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        system.confirm_booking(booking.id, "CARD")
        self.assertFalse(system.cancel_booking(booking.id, "u1"))
        self.assertEqual(self.m.BookingStatus.CONFIRMED, booking.status)
        self.assertEqual(self.m.SeatStatus.BOOKED, show.get_show_seat("A1").status)

    def test_cancelled_booking_can_be_cancelled_again(self):
        # Pinned as current behavior: only CONFIRMED is refused, so a second cancel returns True.
        system, _ = self.new_system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        system.cancel_booking(booking.id, "u1")
        self.assertTrue(system.cancel_booking(booking.id, "u1"))

    def test_search_and_show_listing(self):
        system, show = self.new_system()
        self.assertEqual(["M1"], [m.id for m in system.search_movies("aveng")])
        self.assertEqual(["M1"], [m.id for m in system.search_movies("ACTION")])
        early = self.m.Show("SH9", show.movie, show.screen, datetime(2026, 1, 1, 9, 0))
        system.add_show(early)
        self.assertEqual(["SH9", "SH1"], [s.id for s in system.get_shows_for_movie("M1")])
        self.assertIsNone(system.get_show("x"))

    def test_system_stats_count_everything(self):
        system, _ = self.new_system()
        self.assertEqual({"total_movies": 1, "total_screens": 1, "total_shows": 1, "total_bookings": 0},
                         system.get_system_stats())
        system.create_booking("u1", "SH1", ["A1"])
        self.assertEqual(1, system.get_system_stats()["total_bookings"])

    def test_shutdown_clears_bookings_but_not_seat_locks(self):
        # Pinned as current behavior: shutdown only empties the booking map.
        system, show = self.new_system()
        system.create_booking("u1", "SH1", ["A1"])
        system.shutdown()
        self.assertEqual({}, system.bookings)
        self.assertEqual(self.m.SeatStatus.LOCKED, show.get_show_seat("A1").status)

    def test_get_user_bookings_newest_first(self):
        system, _ = self.new_system()
        first = system.create_booking("u1", "SH1", ["A1"])
        second = system.create_booking("u1", "SH1", ["A2"])
        first.created_at = datetime(2026, 1, 1)
        second.created_at = datetime(2026, 1, 2)
        self.assertEqual([second.id, first.id], [b.id for b in system.get_user_bookings("u1")])

    # ---- concurrency
    def test_only_one_thread_locks_the_same_seats(self):
        show = self.show(1, 0, 0, 5)
        results = []
        guard = threading.Lock()

        def attempt(i):
            ok = show.lock_seats(["A1", "A2"], "user%d" % i)
            with guard:
                results.append(ok)

        self.run_threads(10, attempt)
        self.assertEqual(1, sum(results))
        self.assertEqual(10, len(results))

    def test_only_one_thread_creates_a_booking_for_the_same_seats(self):
        system, _ = self.new_system()
        made = []
        guard = threading.Lock()

        def attempt(i):
            b = system.create_booking("user%d" % i, "SH1", ["A1", "A2"])
            if b:
                with guard:
                    made.append(b)

        self.run_threads(5, attempt)
        self.assertEqual(1, len(made))
        self.assertEqual(1, len(system.bookings))

    def test_booking_ids_are_unique_under_concurrent_creation(self):
        system, _ = self.new_system(show=self.show(2, 2, 2, 5))
        ids = []
        guard = threading.Lock()
        seats = [s.id for s in system.get_show("SH1").screen.seats][:20]

        def attempt(i):
            b = system.create_booking("user%d" % i, "SH1", [seats[i]])
            with guard:
                ids.append(b.id)

        self.run_threads(20, attempt)
        self.assertEqual(20, len(set(ids)))

    def test_only_one_concurrent_confirm_succeeds(self):
        system, show = self.new_system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        results = []
        guard = threading.Lock()

        def attempt(i):
            ok = system.confirm_booking(booking.id, "CARD")
            with guard:
                results.append(ok)

        self.run_threads(5, attempt)
        self.assertEqual(1, sum(results))
        self.assertEqual(self.m.BookingStatus.CONFIRMED, booking.status)

    def test_singleton_creation_returns_one_instance_across_threads(self):
        seen = []
        guard = threading.Lock()

        def attempt(i):
            s = self.m.BookingSystem()
            with guard:
                seen.append(s)

        self.run_threads(8, attempt)
        self.assertEqual(1, len({id(s) for s in seen}))

    # ---- locks are held around shared state
    def assert_blocks_while_held(self, lock, action):
        done = threading.Event()
        lock.acquire()
        released = False
        try:
            t = threading.Thread(target=lambda: (action(), done.set()))
            t.start()
            self.assertFalse(done.wait(0.2), "call ran while the lock was held")
        finally:
            lock.release()
            released = True
        self.assertTrue(done.wait(5), "call did not finish after the lock was released")
        t.join(5)

    def test_show_lock_seats_waits_for_the_show_lock(self):
        show = self.show()
        self.assert_blocks_while_held(show._lock, lambda: show.lock_seats(["A1"], "u1"))

    def test_show_book_seats_waits_for_the_show_lock(self):
        show = self.show()
        show.lock_seats(["A1"], "u1")
        self.assert_blocks_while_held(show._lock, lambda: show.book_seats(["A1"], "u1"))

    def test_create_booking_waits_for_the_system_lock(self):
        system, _ = self.new_system()
        self.assert_blocks_while_held(system._lock, lambda: system.create_booking("u1", "SH1", ["A1"]))

    def test_confirm_booking_waits_for_the_system_lock(self):
        system, _ = self.new_system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        self.assert_blocks_while_held(system._lock, lambda: system.confirm_booking(booking.id, "CARD"))

    def test_cancel_booking_waits_for_the_system_lock(self):
        system, _ = self.new_system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        self.assert_blocks_while_held(system._lock, lambda: system.cancel_booking(booking.id, "u1"))

    def test_singleton_creation_waits_for_the_instance_lock(self):
        self.m.BookingSystem.reset_instance()
        self.assert_blocks_while_held(self.m.BookingSystem._instance_lock, lambda: self.m.BookingSystem())

    def test_seat_lock_waits_for_the_seat_lock(self):
        ss = self.m.ShowSeat(self.m.Seat("A1", "A", 1, self.m.SeatType.VIP), 20.0)
        self.assert_blocks_while_held(ss._lock, lambda: ss.lock("u1"))

    # ---- seat lock coordinator
    def coordinator(self):
        mod = importlib.import_module("seat_lock_coordinator")
        assert_module_from(mod, TEST_DIR.parent / self.VERSION)
        return mod, mod.SeatLockCoordinator()

    def test_coordinator_is_not_used_by_the_booking_system(self):
        # Pinned as current behavior: nothing in booking_entities refers to the coordinator.
        self.assertFalse(hasattr(self.m, "SeatLockCoordinator"))
        self.assertNotIn("seat_lock_coordinator", vars(self.m))

    def test_coordinator_acquire_returns_an_active_token(self):
        mod, c = self.coordinator()
        ids = ["A1", "A2"]
        token = c.acquire("SH1", ids, "u1", 5000)
        ids.append("A3")
        self.assertEqual(["A1", "A2"], token.seat_ids)
        self.assertEqual(("SH1", "u1"), (token.show_id, token.user_id))
        self.assertTrue(c.is_active(token.token_id))
        self.assertEqual(1, c.active_lock_count())

    def test_coordinator_rejects_missing_arguments(self):
        mod, c = self.coordinator()
        self.assertIsNone(c.acquire("", ["A1"], "u1", 5000))
        self.assertIsNone(c.acquire("SH1", [], "u1", 5000))
        self.assertIsNone(c.acquire("SH1", ["A1"], "", 5000))
        self.assertEqual(0, c.active_lock_count())

    def test_coordinator_ttl_has_a_one_second_floor(self):
        mod, c = self.coordinator()
        with mock.patch.object(mod, "time", return_value=100.0):
            token = c.acquire("SH1", ["A1"], "u1", 5)
        self.assertEqual(101000, token.expires_at_ms)
        with mock.patch.object(mod, "time", return_value=100.9):
            self.assertTrue(c.is_active(token.token_id))
        with mock.patch.object(mod, "time", return_value=101.0):
            self.assertFalse(c.is_active(token.token_id))

    def test_coordinator_release_removes_the_token_once(self):
        mod, c = self.coordinator()
        token = c.acquire("SH1", ["A1"], "u1", 5000)
        self.assertTrue(c.release(token.token_id))
        self.assertFalse(c.release(token.token_id))
        self.assertFalse(c.is_active(token.token_id))
        self.assertFalse(c.is_active("unknown"))

    def test_coordinator_cleanup_removes_only_expired_tokens(self):
        mod, c = self.coordinator()
        with mock.patch.object(mod, "time", return_value=100.0):
            short = c.acquire("SH1", ["A1"], "u1", 1000)
            long_ = c.acquire("SH1", ["A2"], "u2", 60000)
        with mock.patch.object(mod, "time", return_value=102.0):
            self.assertEqual(1, c.cleanup_expired())
            self.assertEqual(1, c.active_lock_count())
            self.assertFalse(c.is_active(short.token_id))
            self.assertTrue(c.is_active(long_.token_id))

    def test_coordinator_cleanup_removes_a_token_at_its_exact_expiry(self):
        mod, c = self.coordinator()
        with mock.patch.object(mod, "time", return_value=100.0):
            c.acquire("SH1", ["A1"], "u1", 1000)
        with mock.patch.object(mod, "time", return_value=101.0):
            self.assertEqual(1, c.cleanup_expired())

    def test_coordinator_does_not_stop_two_users_holding_the_same_seat(self):
        # Pinned as current behavior: acquire never checks for an existing token on the same seats.
        mod, c = self.coordinator()
        a = c.acquire("SH1", ["A1"], "u1", 5000)
        b = c.acquire("SH1", ["A1"], "u2", 5000)
        self.assertNotEqual(a.token_id, b.token_id)
        self.assertEqual(2, c.active_lock_count())

    def test_coordinator_token_is_frozen(self):
        mod, c = self.coordinator()
        token = c.acquire("SH1", ["A1"], "u1", 5000)
        with self.assertRaises(Exception):
            token.user_id = "u2"


if __name__ == "__main__":
    unittest.main()
