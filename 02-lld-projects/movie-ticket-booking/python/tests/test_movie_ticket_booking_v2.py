"""Tests for the v2-extended track of the movie ticket booking example.

v2 adds pricing strategies and an asynchronous payment provider. Payment tests use a fake
provider that holds the callback, so no test sleeps or waits on a timer.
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

class V2Tests(Base):
    VERSION = "v2-extended"

    def fake_provider(self):
        m = self.m

        class Fake(m.PaymentProvider):
            def __init__(self):
                self.calls = []

            def process_payment(self, amount, payment_details, callback, booking_id):
                self.calls.append((amount, payment_details, callback, booking_id))

            def finish(self, status, message="m"):
                _, _, callback, booking_id = self.calls[-1]
                callback(booking_id, status, message)

        return Fake()

    # ---- pricing
    def test_standard_pricing_is_the_seat_base_price(self):
        show = self.show(1, 1, 1, 2)
        self.assertEqual([20.0, 15.0, 10.0],
                         [show.get_show_seat(s).price for s in ("A1", "B1", "C1")])
        self.assertIsInstance(show.pricing_strategy, self.m.StandardPricingStrategy)

    def test_time_based_pricing_discounts_mornings_and_charges_more_in_the_evening(self):
        strat = self.m.TimeBasedPricingStrategy()
        morning = self.show(pricing_strategy=strat, start=datetime(2026, 1, 1, 10, 0))
        evening = self.show(pricing_strategy=strat, start=datetime(2026, 1, 1, 19, 0))
        self.assertAlmostEqual(16.0, morning.get_show_seat("A1").price)
        self.assertAlmostEqual(24.0, evening.get_show_seat("A1").price)
        self.assertAlmostEqual(18.0, evening.get_show_seat("B1").price)

    def test_time_based_pricing_boundaries(self):
        strat = self.m.TimeBasedPricingStrategy()
        seat = self.m.Seat("A1", "A", 1, self.m.SeatType.VIP)

        def price(h, mi=0):
            show = mock.Mock(start_time=datetime(2026, 1, 1, h, mi))
            return strat.calculate_price(show, seat)

        self.assertAlmostEqual(16.0, price(11, 59))
        self.assertEqual(20.0, price(12, 0))
        self.assertEqual(20.0, price(17, 59))
        self.assertAlmostEqual(24.0, price(18, 0))
        self.assertAlmostEqual(16.0, price(0, 0))

    def test_booking_total_uses_the_strategy_price(self):
        show = self.show(pricing_strategy=self.m.TimeBasedPricingStrategy(), start=datetime(2026, 1, 1, 19, 0))
        system, _ = self.system(show)
        booking = system.create_booking("u1", "SH1", ["A1", "B1"])
        self.assertAlmostEqual(24.0 + 18.0, booking.total_amount)

    def test_custom_pricing_strategy_is_called_per_seat(self):
        m = self.m

        class Flat(m.PricingStrategy):
            def calculate_price(self, show, seat):
                return 7.0

        show = self.show(pricing_strategy=Flat())
        self.assertEqual({7.0}, {s.price for s in show.show_seats.values()})

    def test_pricing_strategy_is_abstract(self):
        with self.assertRaises(TypeError):
            self.m.PricingStrategy()

    # ---- payment
    def test_without_a_provider_confirm_books_immediately(self):
        system, show = self.system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        self.assertTrue(system.confirm_booking(booking.id, {"method": "CARD"}))
        self.assertEqual(self.m.BookingStatus.CONFIRMED, booking.status)
        self.assertEqual(self.m.SeatStatus.BOOKED, show.get_show_seat("A1").status)

    def test_without_a_provider_confirm_fails_if_the_lock_is_gone(self):
        system, show = self.system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        show.unlock_seats(["A1"])
        self.assertFalse(system.confirm_booking(booking.id, {}))
        self.assertEqual(self.m.BookingStatus.PENDING, booking.status)

    def test_confirm_unknown_booking_is_false(self):
        system, _ = self.system()
        system.set_payment_provider(self.fake_provider())
        self.assertFalse(system.confirm_booking("BK99", {}))

    def test_confirm_with_a_provider_returns_true_and_stays_pending(self):
        system, show = self.system()
        provider = self.fake_provider()
        system.set_payment_provider(provider)
        booking = system.create_booking("u1", "SH1", ["A1", "B1"])
        details = {"method": "CARD"}
        self.assertTrue(system.confirm_booking(booking.id, details))
        self.assertEqual(self.m.BookingStatus.PENDING, booking.status)
        amount, passed, _, bid = provider.calls[0]
        self.assertEqual((booking.total_amount, details, booking.id), (amount, passed, bid))
        self.assertEqual(self.m.SeatStatus.LOCKED, show.get_show_seat("A1").status)

    def test_successful_callback_confirms_and_books_the_seats(self):
        system, show = self.system()
        provider = self.fake_provider()
        system.set_payment_provider(provider)
        booking = system.create_booking("u1", "SH1", ["A1"])
        system.confirm_booking(booking.id, {})
        provider.finish(self.m.PaymentStatus.SUCCESS)
        self.assertEqual(self.m.BookingStatus.CONFIRMED, booking.status)
        self.assertEqual(self.m.SeatStatus.BOOKED, show.get_show_seat("A1").status)

    def test_failed_callback_cancels_and_frees_the_seats(self):
        system, show = self.system()
        provider = self.fake_provider()
        system.set_payment_provider(provider)
        booking = system.create_booking("u1", "SH1", ["A1"])
        system.confirm_booking(booking.id, {})
        provider.finish(self.m.PaymentStatus.FAILED)
        self.assertEqual(self.m.BookingStatus.CANCELLED, booking.status)
        self.assertTrue(show.get_show_seat("A1").is_available())

    def test_pending_status_callback_is_treated_as_a_failure(self):
        # Pinned as current behavior: any status other than SUCCESS cancels, including PENDING.
        system, _ = self.system()
        provider = self.fake_provider()
        system.set_payment_provider(provider)
        booking = system.create_booking("u1", "SH1", ["A1"])
        system.confirm_booking(booking.id, {})
        provider.finish(self.m.PaymentStatus.PENDING)
        self.assertEqual(self.m.BookingStatus.CANCELLED, booking.status)

    def test_success_after_the_lock_expired_cancels_the_booking(self):
        # Pinned as current behavior: the payment is taken but the booking is cancelled, with no refund step.
        system, show = self.system()
        provider = self.fake_provider()
        system.set_payment_provider(provider)
        booking = system.create_booking("u1", "SH1", ["A1"])
        system.confirm_booking(booking.id, {})
        show.unlock_seats(["A1"])
        show.lock_seats(["A1"], "someone-else")
        provider.finish(self.m.PaymentStatus.SUCCESS)
        self.assertEqual(self.m.BookingStatus.CANCELLED, booking.status)

    def test_failed_callback_after_seat_taken_by_another_user_frees_their_seat(self):
        # Pinned as current behavior: Booking.cancel unlocks the seat objects without checking the owner.
        system, show = self.system()
        provider = self.fake_provider()
        system.set_payment_provider(provider)
        booking = system.create_booking("u1", "SH1", ["A1"])
        system.confirm_booking(booking.id, {})
        show.unlock_seats(["A1"])
        show.lock_seats(["A1"], "someone-else")
        provider.finish(self.m.PaymentStatus.FAILED)
        self.assertTrue(show.get_show_seat("A1").is_available())

    def test_callback_for_unknown_booking_is_ignored(self):
        system, _ = self.system()
        system._payment_callback("BK99", self.m.PaymentStatus.SUCCESS, "m")
        self.assertEqual({}, system.bookings)

    def test_simulated_provider_reports_success_and_failure_from_its_thread(self):
        m = self.m
        threads = []
        real = threading.Thread

        class Rec(real):
            def start(self):
                threads.append(self)
                super().start()

        results = []
        with mock.patch.object(m.time, "sleep"), mock.patch.object(m.threading, "Thread", Rec):
            p = m.SimulatedPaymentProvider()
            p.process_payment(10.0, {"method": "CARD"}, lambda *a: results.append(a), "BK1")
            p.process_payment(10.0, {"method": "INVALID"}, lambda *a: results.append(a), "BK2")
        for t in threads:
            t.join(5)
        self.assertEqual(
            {("BK1", m.PaymentStatus.SUCCESS, "Payment processed successfully"),
             ("BK2", m.PaymentStatus.FAILED, "Invalid payment method")},
            set(results))

    def test_payment_flow_through_the_simulated_provider(self):
        m = self.m
        threads = []
        real = threading.Thread

        class Rec(real):
            def start(self):
                threads.append(self)
                super().start()

        system, show = self.system()
        system.set_payment_provider(m.SimulatedPaymentProvider())
        ok = system.create_booking("u1", "SH1", ["A1", "A2"])
        bad = system.create_booking("u1", "SH1", ["B1", "B2"])
        with mock.patch.object(m.time, "sleep"), mock.patch.object(m.threading, "Thread", Rec):
            self.assertTrue(system.confirm_booking(ok.id, {"method": "CREDIT_CARD", "valid": True}))
            self.assertTrue(system.confirm_booking(bad.id, {"method": "INVALID"}))
        for t in threads:
            t.join(5)
        self.assertEqual(m.BookingStatus.CONFIRMED, ok.status)
        self.assertEqual(m.BookingStatus.CANCELLED, bad.status)

    # ---- carried over from v1
    def test_v1_lock_all_or_nothing_still_holds(self):
        show = self.show(1, 1, 1, 5)
        self.assertTrue(show.lock_seats(["A1", "A2"], "u1"))
        self.assertFalse(show.lock_seats(["A3", "A2"], "u2"))
        self.assertTrue(show.get_show_seat("A3").is_available())

    def test_v2_has_no_create_new_instance_rating_or_stats(self):
        self.assertFalse(hasattr(self.m.BookingSystem, "create_new_instance"))
        self.assertFalse(hasattr(self.m.BookingSystem(), "get_system_stats"))
        self.assertFalse(hasattr(self.movie(), "rating"))

    def test_cancel_after_confirm_still_frees_a_booked_seat(self):
        # Pinned as current behavior (same as v1).
        system, show = self.system()
        booking = system.create_booking("u1", "SH1", ["A1"])
        system.confirm_booking(booking.id, {})
        self.assertTrue(system.cancel_booking(booking.id, "u1"))
        self.assertTrue(show.get_show_seat("A1").is_available())

    def test_search_listing_and_lookup_still_work(self):
        system, show = self.system()
        self.assertEqual(["M1"], [m.id for m in system.search_movies("aveng")])
        self.assertEqual(["M1"], [m.id for m in system.search_movies("ACTION")])
        early = self.m.Show("SH9", show.movie, show.screen, datetime(2026, 1, 1, 9, 0))
        system.add_show(early)
        self.assertEqual(["SH9", "SH1"], [s.id for s in system.get_shows_for_movie("M1")])
        self.assertIsNone(system.get_booking("BK99"))

    def test_create_booking_errors_conflicts_and_cancel_rules_still_hold(self):
        system, _ = self.system()
        with self.assertRaises(ValueError):
            system.create_booking("u1", "nope", ["A1"])
        with self.assertRaises(ValueError):
            system.create_booking("u1", "SH1", [])
        booking = system.create_booking("u1", "SH1", ["A1"])
        self.assertIsNone(system.create_booking("u2", "SH1", ["A1"]))
        self.assertFalse(system.cancel_booking(booking.id, "u2"))
        self.assertFalse(system.cancel_booking("BK99", "u1"))
        self.assertTrue(system.cancel_booking(booking.id, "u1"))

    def test_user_bookings_are_newest_first(self):
        system, _ = self.system()
        first = system.create_booking("u1", "SH1", ["A1"])
        second = system.create_booking("u1", "SH1", ["A2"])
        first.created_at = datetime(2026, 1, 1)
        second.created_at = datetime(2026, 1, 2)
        self.assertEqual([second.id, first.id], [b.id for b in system.get_user_bookings("u1")])

    def test_lock_still_held_at_exactly_ten_minutes(self):
        show = self.show()
        with mock.patch.object(self.m.time, "time", return_value=1000.0):
            show.lock_seats(["A1"], "u1")
        with mock.patch.object(self.m.time, "time", return_value=1600.0):
            self.assertFalse(show.get_show_seat("A1").is_available())

    def test_lock_expiry_still_ten_minutes(self):
        show = self.show()
        with mock.patch.object(self.m.time, "time", return_value=1000.0):
            show.lock_seats(["A1"], "u1")
        with mock.patch.object(self.m.time, "time", return_value=1601.0):
            self.assertTrue(show.get_show_seat("A1").is_available())


if __name__ == "__main__":
    unittest.main()
