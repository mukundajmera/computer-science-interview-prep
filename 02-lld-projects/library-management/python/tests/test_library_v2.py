"""Tests for the v2-extended track of the library management example.

v2 adds an observer pattern to library_demo.py: Book is a Subject, Member is an
Observer, Library.return_book notifies the book's observers and
Library.check_membership_renewals notifies every member. The package modules
(library.py, models/, enums/) are the same files in v1, v2 and v3, so they are
covered here too through the v2 folder.

Each version loads under a unique module name so a v2 run never sees v1 or v3.
"""
import contextlib
import importlib
import importlib.util
import io
import sys
import unittest
from datetime import date, timedelta
from pathlib import Path


TEST_DIR = Path(__file__).resolve().parent
HELPER_DIR = TEST_DIR.parents[2] / "test_helpers"
if str(HELPER_DIR) not in sys.path:
    sys.path.insert(0, str(HELPER_DIR))

from imports import isolated_module_path

VERSION_DIR = TEST_DIR.parent / "v2-extended"
PACKAGE_MODULES = ["library", "enums", "models", "models.models", "enums.types"]


def load_demo():
    name = "library_demo_v2_under_test"
    spec = importlib.util.spec_from_file_location(name, VERSION_DIR / "library_demo.py")
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    try:
        spec.loader.exec_module(module)
    finally:
        sys.modules.pop(name, None)
    return module


def fixed_today(day):
    """A date subclass whose today() is always `day`."""
    real_date = date

    class FakeDate(real_date):
        @classmethod
        def today(cls):
            return day

    return FakeDate


def quiet(func, *args, **kwargs):
    """Call func, return (result, printed text)."""
    buf = io.StringIO()
    with contextlib.redirect_stdout(buf):
        result = func(*args, **kwargs)
    return result, buf.getvalue()


class DemoCase(unittest.TestCase):
    def setUp(self):
        self.m = load_demo()
        self.m.Library.reset_instance()
        self.addCleanup(self.m.Library.reset_instance)
        self.lib = self.m.Library.get_instance()
        self.book = self.m.Book("ISBN-1", "Dune", "Herbert", self.m.BookCategory.FICTION, 1965)
        self.copy = self.book.add_copy()
        self.lib.add_book(self.book)
        self.ann = self.m.Member("M1", "Ann", "ann@x.org", self.m.MemberType.STUDENT)
        self.bob = self.m.Member("M2", "Bob", "bob@x.org", self.m.MemberType.TEACHER)
        self.lib.register_member(self.ann)
        self.lib.register_member(self.bob)


class TestV2LoadsItsOwnCode(DemoCase):
    def test_module_comes_from_v2_folder_and_has_observer_types(self):
        self.assertIn("v2-extended", self.m.__file__)
        self.assertTrue(hasattr(self.m, "Observer"))
        self.assertTrue(hasattr(self.m, "Subject"))
        self.assertTrue(issubclass(self.m.Book, self.m.Subject))
        self.assertTrue(issubclass(self.m.Member, self.m.Observer))

    def test_v2_has_no_locks_on_copy(self):
        # v3 adds a lock to BookCopy. v2 must not have one.
        self.assertFalse(hasattr(self.copy, "_lock"))


class TestSubjectAttachDetach(DemoCase):
    def test_new_book_has_no_observers(self):
        self.assertEqual(self.book._observers, [])

    def test_attach_adds_once(self):
        self.book.attach(self.ann)
        self.book.attach(self.ann)
        self.assertEqual(self.book._observers, [self.ann])

    def test_attach_keeps_order(self):
        self.book.attach(self.bob)
        self.book.attach(self.ann)
        self.assertEqual(self.book._observers, [self.bob, self.ann])

    def test_detach_removes(self):
        self.book.attach(self.ann)
        self.book.attach(self.bob)
        self.book.detach(self.ann)
        self.assertEqual(self.book._observers, [self.bob])

    def test_detach_unknown_is_a_no_op(self):
        self.book.attach(self.bob)
        self.book.detach(self.ann)
        self.assertEqual(self.book._observers, [self.bob])

    def test_observers_are_per_book(self):
        other = self.m.Book("ISBN-2", "Emma", "Austen", self.m.BookCategory.FICTION, 1815)
        self.book.attach(self.ann)
        self.assertEqual(other._observers, [])


class TestMemberUpdate(DemoCase):
    def test_book_available_message(self):
        _, out = quiet(self.ann.update, "BOOK_AVAILABLE", {"book_title": "Dune"})
        self.assertEqual(out, "Notification to Ann: Book 'Dune' is now available!\n")

    def test_renewal_message(self):
        _, out = quiet(self.ann.update, "MEMBERSHIP_RENEWAL", {"renewal_date": date(2027, 1, 2)})
        self.assertEqual(out, "Notification to Ann: Your membership is up for renewal on 2027-01-02.\n")

    def test_unknown_event_prints_nothing(self):
        _, out = quiet(self.ann.update, "SOMETHING_ELSE", {})
        self.assertEqual(out, "")

    def test_missing_data_key_prints_none(self):
        # Pinned as current behavior: data.get() gives None, so the text says 'None'.
        _, out = quiet(self.ann.update, "BOOK_AVAILABLE", {})
        self.assertEqual(out, "Notification to Ann: Book 'None' is now available!\n")


class TestReturnNotifiesObservers(DemoCase):
    def test_attached_member_is_told_on_return(self):
        record, _ = quiet(self.lib.issue_book, "M1", self.copy.copy_id)
        self.book.attach(self.bob)
        fine, out = quiet(self.lib.return_book, record.record_id)
        self.assertEqual(fine, 0)
        self.assertIn("Notification to Bob: Book 'Dune' is now available!", out)
        self.assertNotIn("Notification to Ann", out)

    def test_no_observers_means_no_notification_line(self):
        record, _ = quiet(self.lib.issue_book, "M1", self.copy.copy_id)
        _, out = quiet(self.lib.return_book, record.record_id)
        self.assertNotIn("Notification to", out)

    def test_detached_member_is_not_told(self):
        record, _ = quiet(self.lib.issue_book, "M1", self.copy.copy_id)
        self.book.attach(self.bob)
        self.book.detach(self.bob)
        _, out = quiet(self.lib.return_book, record.record_id)
        self.assertNotIn("Notification to", out)

    def test_every_observer_gets_one_line(self):
        record, _ = quiet(self.lib.issue_book, "M1", self.copy.copy_id)
        self.book.attach(self.ann)
        self.book.attach(self.bob)
        _, out = quiet(self.lib.return_book, record.record_id)
        self.assertEqual(out.count("is now available!"), 2)
        self.assertLess(out.index("Notification to Ann"), out.index("Notification to Bob"))

    def test_failed_return_does_not_notify(self):
        self.book.attach(self.bob)
        fine, out = quiet(self.lib.return_book, "BR-NOPE")
        self.assertEqual(fine, -1)
        self.assertNotIn("Notification to", out)

    def test_second_return_does_not_notify_again(self):
        record, _ = quiet(self.lib.issue_book, "M1", self.copy.copy_id)
        self.book.attach(self.bob)
        quiet(self.lib.return_book, record.record_id)
        fine, out = quiet(self.lib.return_book, record.record_id)
        # The record is gone from the active map after the first return.
        self.assertEqual(fine, -1)
        self.assertNotIn("Notification to", out)

    def test_copy_is_available_again_after_return(self):
        record, _ = quiet(self.lib.issue_book, "M1", self.copy.copy_id)
        self.assertFalse(self.copy.is_available)
        quiet(self.lib.return_book, record.record_id)
        self.assertTrue(self.copy.is_available)
        self.assertEqual(self.lib.active_loan_count, 0)


class TestRenewals(DemoCase):
    def test_all_members_are_notified_with_registration_plus_365(self):
        _, out = quiet(self.lib.check_membership_renewals)
        expected = date.today() + timedelta(days=365)
        self.assertEqual(out.count("Your membership is up for renewal on"), 2)
        self.assertIn("Notification to Ann: Your membership is up for renewal on %s." % expected, out)
        self.assertIn("Notification to Bob: Your membership is up for renewal on %s." % expected, out)

    def test_uses_each_members_own_registration_date(self):
        self.ann._registration_date = date(2020, 1, 1)
        _, out = quiet(self.lib.check_membership_renewals)
        self.assertIn("Notification to Ann: Your membership is up for renewal on 2020-12-31.", out)
        self.assertNotIn("Notification to Bob: Your membership is up for renewal on 2020", out)

    def test_empty_library_prints_nothing(self):
        self.m.Library.reset_instance()
        empty = self.m.Library.get_instance()
        _, out = quiet(empty.check_membership_renewals)
        self.assertEqual(out, "")


class TestV1RulesStillHoldInV2(DemoCase):
    def test_student_limit_is_three_and_teacher_five(self):
        self.assertEqual(self.ann.borrow_limit, 3)
        self.assertEqual(self.bob.borrow_limit, 5)

    def test_fourth_loan_is_refused(self):
        for _ in range(3):
            self.book.add_copy()
        loans = []
        for c in self.book.copies[:3]:
            rec, _ = quiet(self.lib.issue_book, "M1", c.copy_id)
            loans.append(rec)
        self.assertTrue(all(loans))
        rec, out = quiet(self.lib.issue_book, "M1", self.book.copies[3].copy_id)
        self.assertIsNone(rec)
        self.assertIn("borrowing limit", out)

    def test_unknown_member_and_copy(self):
        rec, out = quiet(self.lib.issue_book, "NOPE", self.copy.copy_id)
        self.assertIsNone(rec)
        self.assertIn("Member not found", out)
        rec, out = quiet(self.lib.issue_book, "M1", "NOPE")
        self.assertIsNone(rec)
        self.assertIn("Book copy not found", out)

    def test_borrowed_copy_cannot_be_issued_twice(self):
        quiet(self.lib.issue_book, "M1", self.copy.copy_id)
        rec, out = quiet(self.lib.issue_book, "M2", self.copy.copy_id)
        self.assertIsNone(rec)
        self.assertIn("not available", out)

    def test_overdue_fine_is_a_dollar_a_day(self):
        record, _ = quiet(self.lib.issue_book, "M1", self.copy.copy_id)
        record._due_date = date.today() - timedelta(days=4)
        fine, _ = quiet(self.lib.return_book, record.record_id)
        self.assertEqual(fine, 4.0)

    def test_singleton_returns_same_object(self):
        self.assertIs(self.m.Library.get_instance(), self.lib)


class TestV2PackageModules(unittest.TestCase):
    """library.py, models/ and enums/ as shipped in the v2 folder."""

    def setUp(self):
        stack = contextlib.ExitStack()
        stack.enter_context(isolated_module_path(VERSION_DIR, PACKAGE_MODULES))
        self.addCleanup(stack.close)
        self.enums = importlib.import_module("enums")
        self.models = importlib.import_module("models")
        self.library = importlib.import_module("library")
        self.addCleanup(self._reset)
        self._reset()
        # Pin the clock to March 1st so due dates do not depend on the run date.
        models_mod = sys.modules["models.models"]
        original = models_mod.date
        models_mod.date = fixed_today(date(2026, 3, 1))
        self.addCleanup(setattr, models_mod, "date", original)

    def _reset(self):
        self.library.Library._instance = None
        self.library.Library._loan_counter = 0

    def _lib_with(self, member_type=None):
        lib = self.library.Library("City")
        lib.add_book(self.models.Book("i1", "Dune", "Herbert"))
        lib.add_book(self.models.Book("i2", "Emma", "Austen"))
        lib.register_member(self.models.Member("m1", "Ann", member_type or self.enums.MemberType.PUBLIC))
        return lib

    def test_member_type_limits_and_days(self):
        MT = self.enums.MemberType
        self.assertEqual((MT.STUDENT.borrow_limit, MT.STUDENT.loan_days), (5, 14))
        self.assertEqual((MT.FACULTY.borrow_limit, MT.FACULTY.loan_days), (10, 30))
        self.assertEqual((MT.PUBLIC.borrow_limit, MT.PUBLIC.loan_days), (3, 7))

    def test_singleton_keeps_first_name(self):
        a = self.library.Library("First")
        b = self.library.Library("Second")
        self.assertIs(a, b)
        self.assertEqual(b.name, "First")

    def test_borrow_and_return_roundtrip(self):
        lib = self._lib_with()
        loan = lib.borrow_book("m1", "i1")
        self.assertEqual(loan.loan_id, "LOAN-1")
        self.assertEqual(lib.books["i1"].status, self.enums.BookStatus.BORROWED)
        self.assertEqual(loan.due_date, loan.borrow_date + timedelta(days=7))
        self.assertEqual(lib.return_book("LOAN-1"), 0)
        self.assertEqual(lib.books["i1"].status, self.enums.BookStatus.AVAILABLE)

    def test_borrow_refusals(self):
        lib = self._lib_with()
        self.assertIsNone(lib.borrow_book("nobody", "i1"))
        self.assertIsNone(lib.borrow_book("m1", "nobook"))
        self.assertIsNotNone(lib.borrow_book("m1", "i1"))
        self.assertIsNone(lib.borrow_book("m1", "i1"))

    def test_limit_of_three_for_public_members(self):
        lib = self._lib_with()
        for n in range(3, 6):
            lib.add_book(self.models.Book("x%d" % n, "T%d" % n, "A"))
        self.assertIsNotNone(lib.borrow_book("m1", "i1"))
        self.assertIsNotNone(lib.borrow_book("m1", "i2"))
        self.assertIsNotNone(lib.borrow_book("m1", "x3"))
        self.assertIsNone(lib.borrow_book("m1", "x4"))

    def test_return_unknown_and_double_return(self):
        lib = self._lib_with()
        self.assertEqual(lib.return_book("LOAN-99"), 0)
        loan = lib.borrow_book("m1", "i1")
        lib.return_book(loan.loan_id)
        self.assertEqual(lib.return_book(loan.loan_id), 0)

    def test_due_date_crashes_near_month_end(self):
        # Pinned as current behavior: library.py builds the due date with
        # date.replace(day=day + loan_days). Past day 31 that raises ValueError,
        # so a PUBLIC member (7 days) cannot borrow after December 24.
        models_mod = sys.modules["models.models"]
        models_mod.date = fixed_today(date(2026, 12, 28))
        lib = self._lib_with()
        with self.assertRaises(ValueError):
            quiet(lib.borrow_book, "m1", "i1")

    def test_late_return_fine_is_fifty_cents_a_day(self):
        loan = self.models.Loan("L1", self.models.Book("i", "t", "a"),
                                self.models.Member("m", "n", self.enums.MemberType.PUBLIC))
        loan.due_date = date(2026, 2, 26)  # clock is pinned to 2026-03-01
        self.assertEqual(loan.calculate_fine(), 1.5)
        loan.due_date = date(2026, 3, 4)
        self.assertEqual(loan.calculate_fine(), 0)


if __name__ == "__main__":
    unittest.main()
