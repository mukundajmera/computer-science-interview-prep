"""Tests for the v3-optimized track of the library management example.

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
import threading
import unittest
from datetime import date, timedelta
from pathlib import Path


TEST_DIR = Path(__file__).resolve().parent
HELPER_DIR = TEST_DIR.parents[2] / "test_helpers"
if str(HELPER_DIR) not in sys.path:
    sys.path.insert(0, str(HELPER_DIR))

from imports import isolated_module_path

VERSION_DIR = TEST_DIR.parent / "v3-optimized"
PACKAGE_MODULES = ["library", "enums", "models", "models.models", "enums.types"]


def load_demo():
    name = "library_demo_v3_under_test"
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

    def add_book(self, isbn, copies, title="Dune"):
        book = self.m.Book(isbn, title, "Herbert", self.m.BookCategory.FICTION, 1965)
        for _ in range(copies):
            book.add_copy()
        self.lib.add_book(book)
        return book

    def add_member(self, mid, kind=None):
        member = self.m.Member(mid, "Name " + mid, mid + "@x.org", kind or self.m.MemberType.STUDENT)
        self.lib.register_member(member)
        return member


def run_threads(targets):
    threads = [threading.Thread(target=t) for t in targets]
    for t in threads:
        t.start()
    for t in threads:
        t.join(10)
    for t in threads:
        assert not t.is_alive(), "thread did not finish"


class TestV3LoadsItsOwnCode(DemoCase):
    def test_module_comes_from_v3_folder_with_locks(self):
        self.assertIn("v3-optimized", self.m.__file__)
        copy = self.m.Book("I", "T", "A", self.m.BookCategory.FICTION, 2000).add_copy()
        self.assertTrue(hasattr(copy, "_lock"))
        self.assertTrue(hasattr(self.lib, "_lock_obj"))
        self.assertTrue(callable(self.m.synchronized))

    def test_synchronized_keeps_method_names(self):
        self.assertEqual(self.m.Library.issue_book.__name__, "issue_book")
        self.assertEqual(self.m.Library.return_book.__name__, "return_book")

    def test_observers_from_v2_still_work(self):
        book = self.add_book("I1", 1)
        ann = self.add_member("M1")
        bob = self.add_member("M2")
        book.attach(bob)
        record, _ = quiet(self.lib.issue_book, "M1", book.copies[0].copy_id)
        _, out = quiet(self.lib.return_book, record.record_id)
        self.assertIn("Notification to Name M2: Book 'Dune' is now available!", out)
        self.assertNotIn("Notification to Name M1", out)


class TestV3FinesAndLimits(DemoCase):
    def test_overdue_fine_is_a_dollar_a_day(self):
        book = self.add_book("I1", 1)
        self.add_member("M1")
        record, _ = quiet(self.lib.issue_book, "M1", book.copies[0].copy_id)
        record._due_date = date.today() - timedelta(days=4)
        self.assertEqual(record.days_overdue, 4)
        fine, _ = quiet(self.lib.return_book, record.record_id)
        self.assertEqual(fine, 4.0)

    def test_on_time_return_is_free(self):
        book = self.add_book("I1", 1)
        self.add_member("M1")
        record, _ = quiet(self.lib.issue_book, "M1", book.copies[0].copy_id)
        self.assertEqual(record.days_overdue, 0)
        fine, _ = quiet(self.lib.return_book, record.record_id)
        self.assertEqual(fine, 0)

    def test_fourth_student_loan_is_refused_and_unknown_ids_fail(self):
        book = self.add_book("I1", 4)
        self.add_member("M1")
        for c in book.copies[:3]:
            self.assertIsNotNone(quiet(self.lib.issue_book, "M1", c.copy_id)[0])
        self.assertIsNone(quiet(self.lib.issue_book, "M1", book.copies[3].copy_id)[0])
        self.assertIsNone(quiet(self.lib.issue_book, "NOPE", book.copies[3].copy_id)[0])
        self.assertEqual(quiet(self.lib.return_book, "BR-NOPE")[0], -1)


class TestBookCopyLock(DemoCase):
    def test_borrow_and_return_still_flip_status(self):
        copy = self.add_book("I1", 1).copies[0]
        self.assertTrue(copy.borrow())
        self.assertFalse(copy.is_available)
        self.assertFalse(copy.borrow())
        copy.return_book()
        self.assertTrue(copy.is_available)

    def test_two_threads_cannot_both_borrow_one_copy(self):
        # The status check is replaced by a gate that waits for a second thread.
        # With the lock the second thread is blocked outside, the wait times
        # out and only one borrow wins. Without the lock both pass the check.
        copy = self.add_book("I1", 1).copies[0]
        barrier = threading.Barrier(2)

        class Gate(object):
            def __ne__(self, other):
                try:
                    barrier.wait(0.3)
                except threading.BrokenBarrierError:
                    pass
                return False

        copy._status = Gate()
        results = []
        run_threads([lambda: results.append(copy.borrow()) for _ in range(2)])
        self.assertEqual(sorted(results), [False, True])
        self.assertEqual(copy.status, self.m.CopyStatus.BORROWED)

    def test_many_threads_one_winner(self):
        copy = self.add_book("I1", 1).copies[0]
        start = threading.Barrier(24)
        results = []
        guard = threading.Lock()

        def worker():
            start.wait(5)
            won = copy.borrow()
            with guard:
                results.append(won)

        run_threads([worker] * 24)
        self.assertEqual(results.count(True), 1)
        self.assertEqual(results.count(False), 23)


class TestSingletonThreads(DemoCase):
    def test_all_threads_get_the_same_instance(self):
        self.m.Library.reset_instance()
        start = threading.Barrier(16)
        seen = []
        guard = threading.Lock()

        def worker():
            start.wait(5)
            inst = self.m.Library.get_instance()
            with guard:
                seen.append(inst)

        run_threads([worker] * 16)
        self.assertEqual(len(seen), 16)
        self.assertEqual(len(set(id(x) for x in seen)), 1)

    def test_reset_gives_a_fresh_empty_library(self):
        self.add_book("I1", 1)
        self.m.Library.reset_instance()
        fresh = self.m.Library.get_instance("Other")
        self.assertIsNot(fresh, self.lib)
        self.assertEqual(fresh.book_count, 0)
        self.assertEqual(fresh.name, "Other")

    def test_first_name_wins(self):
        self.m.Library.reset_instance()
        first = self.m.Library.get_instance("First")
        second = self.m.Library.get_instance("Second")
        self.assertIs(first, second)
        self.assertEqual(second.name, "First")


class TestSynchronizedLibrary(DemoCase):
    def test_concurrent_borrowing_of_distinct_copies(self):
        book = self.add_book("ISBN-1", 30)
        for i in range(10):
            self.add_member("M%03d" % i)
        records = []
        guard = threading.Lock()
        start = threading.Barrier(10)

        def worker(n):
            start.wait(5)
            for i in range(3):
                rec, _ = quiet(self.lib.issue_book, "M%03d" % n, "ISBN-1-%03d" % (n * 3 + i + 1))
                if rec:
                    with guard:
                        records.append(rec)

        run_threads([lambda n=n: worker(n) for n in range(10)])
        self.assertEqual(len(records), 30)
        self.assertEqual(self.lib.active_loan_count, 30)
        self.assertEqual(len(book.get_available_copies()), 0)
        self.assertEqual(len(set(r.record_id for r in records)), 30)

    def test_borrowing_limit_holds_under_threads(self):
        # One student (limit 3) tries eight copies at once. Exactly three win.
        book = self.add_book("I1", 8)
        member = self.add_member("M1")
        start = threading.Barrier(8)
        results = []
        guard = threading.Lock()

        def worker(copy_id):
            start.wait(5)
            rec, _ = quiet(self.lib.issue_book, "M1", copy_id)
            with guard:
                results.append(rec)

        run_threads([lambda c=c: worker(c.copy_id) for c in book.copies])
        self.assertEqual(len([r for r in results if r]), 3)
        self.assertEqual(member.active_borrowed_count, 3)
        self.assertEqual(self.lib.active_loan_count, 3)

    def test_same_copy_goes_to_one_member_only(self):
        book = self.add_book("I1", 1)
        for i in range(12):
            self.add_member("M%d" % i, self.m.MemberType.TEACHER)
        start = threading.Barrier(12)
        results = []
        guard = threading.Lock()

        def worker(mid):
            start.wait(5)
            rec, _ = quiet(self.lib.issue_book, mid, book.copies[0].copy_id)
            with guard:
                results.append(rec)

        run_threads([lambda i=i: worker("M%d" % i) for i in range(12)])
        self.assertEqual(len([r for r in results if r]), 1)
        self.assertEqual(self.lib.active_loan_count, 1)

    def test_issue_waits_while_another_thread_holds_the_library_lock(self):
        book = self.add_book("I1", 1)
        self.add_member("M1")
        done = threading.Event()
        out = []

        def worker():
            rec, _ = quiet(self.lib.issue_book, "M1", book.copies[0].copy_id)
            out.append(rec)
            done.set()

        self.lib._lock_obj.acquire()
        try:
            t = threading.Thread(target=worker)
            t.start()
            self.assertFalse(done.wait(0.3), "issue_book ran without taking the library lock")
        finally:
            self.lib._lock_obj.release()
        self.assertTrue(done.wait(5))
        t.join(5)
        self.assertIsNotNone(out[0])

    def test_return_waits_while_another_thread_holds_the_library_lock(self):
        book = self.add_book("I1", 1)
        self.add_member("M1")
        record, _ = quiet(self.lib.issue_book, "M1", book.copies[0].copy_id)
        done = threading.Event()

        def worker():
            quiet(self.lib.return_book, record.record_id)
            done.set()

        self.lib._lock_obj.acquire()
        try:
            t = threading.Thread(target=worker)
            t.start()
            self.assertFalse(done.wait(0.3), "return_book ran without taking the library lock")
        finally:
            self.lib._lock_obj.release()
        self.assertTrue(done.wait(5))
        t.join(5)
        self.assertTrue(book.copies[0].is_available)

    def test_lock_is_reentrant_for_the_same_thread(self):
        book = self.add_book("I1", 1)
        self.add_member("M1")
        with self.lib._lock_obj:
            rec, _ = quiet(self.lib.issue_book, "M1", book.copies[0].copy_id)
        self.assertIsNotNone(rec)

    def test_add_and_remove_take_the_lock(self):
        done = threading.Event()

        def worker():
            self.add_book("I9", 0)
            done.set()

        self.lib._lock_obj.acquire()
        try:
            t = threading.Thread(target=worker)
            t.start()
            self.assertFalse(done.wait(0.3), "add_book ran without taking the library lock")
        finally:
            self.lib._lock_obj.release()
        self.assertTrue(done.wait(5))
        t.join(5)
        self.assertTrue(self.lib.remove_book("I9"))
        self.assertFalse(self.lib.remove_book("I9"))

    def _blocked_while_locked(self, action):
        done = threading.Event()

        def worker():
            action()
            done.set()

        self.lib._lock_obj.acquire()
        try:
            t = threading.Thread(target=worker)
            t.start()
            blocked = not done.wait(0.3)
        finally:
            self.lib._lock_obj.release()
        self.assertTrue(done.wait(5))
        t.join(5)
        return blocked

    def test_remove_book_takes_the_lock(self):
        self.add_book("I8", 0)
        self.assertTrue(self._blocked_while_locked(lambda: self.lib.remove_book("I8")))
        self.assertEqual(self.lib.book_count, 0)

    def test_register_and_remove_member_take_the_lock(self):
        member = self.m.Member("MX", "X", "x@x.org", self.m.MemberType.STUDENT)
        self.assertTrue(self._blocked_while_locked(lambda: self.lib.register_member(member)))
        self.assertEqual(self.lib.member_count, 1)
        self.assertTrue(self._blocked_while_locked(lambda: self.lib.remove_member("MX")))
        self.assertEqual(self.lib.member_count, 0)


class TestV3SearchIsNotLocked(DemoCase):
    def test_search_runs_while_the_library_lock_is_held(self):
        # Pinned as current behavior: search_by_title is not decorated with
        # synchronized, so it does not wait for the library lock.
        self.add_book("I1", 0, title="Clean Code")
        found = []
        done = threading.Event()

        def worker():
            found.extend(self.lib.search_by_title("clean"))
            done.set()

        self.lib._lock_obj.acquire()
        try:
            t = threading.Thread(target=worker)
            t.start()
            self.assertTrue(done.wait(5))
        finally:
            self.lib._lock_obj.release()
        t.join(5)
        self.assertEqual(len(found), 1)


class TestV3PackageModules(unittest.TestCase):
    """library.py, models/ and enums/ in the v3 folder (same code as v1 and v2)."""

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

    def test_borrow_return_and_counter(self):
        lib = self.library.Library("City")
        lib.add_book(self.models.Book("i1", "Dune", "Herbert"))
        lib.register_member(self.models.Member("m1", "Ann", self.enums.MemberType.FACULTY))
        first = lib.borrow_book("m1", "i1")
        self.assertEqual(first.loan_id, "LOAN-1")
        self.assertEqual(first.due_date, first.borrow_date + timedelta(days=30))
        self.assertEqual(lib.return_book("LOAN-1"), 0)
        second = lib.borrow_book("m1", "i1")
        self.assertEqual(second.loan_id, "LOAN-2")

    def test_refusals(self):
        lib = self.library.Library("City")
        lib.add_book(self.models.Book("i1", "Dune", "Herbert"))
        lib.register_member(self.models.Member("m1", "Ann", self.enums.MemberType.PUBLIC))
        self.assertIsNone(lib.borrow_book("zz", "i1"))
        self.assertIsNone(lib.borrow_book("m1", "zz"))
        self.assertIsNotNone(lib.borrow_book("m1", "i1"))
        self.assertIsNone(lib.borrow_book("m1", "i1"))
        self.assertEqual(lib.return_book("LOAN-404"), 0)

    def test_due_date_arithmetic_fails_when_day_plus_loan_days_passes_31(self):
        # Pinned as current behavior: library.py uses date.replace(day=day + loan_days).
        # On March 1st a 30-day FACULTY loan lands on the 31st. On March 2nd it raises.
        lib = self.library.Library("City")
        lib.add_book(self.models.Book("i1", "Dune", "Herbert"))
        lib.register_member(self.models.Member("m1", "Ann", self.enums.MemberType.FACULTY))
        loan = lib.borrow_book("m1", "i1")
        self.assertEqual(loan.due_date, date(2026, 3, 31))
        lib.return_book(loan.loan_id)
        sys.modules["models.models"].date = fixed_today(date(2026, 3, 2))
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
