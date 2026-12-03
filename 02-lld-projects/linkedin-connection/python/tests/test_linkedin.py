"""Tests for the v1-basic track of the LinkedIn connection example (User, ConnectionRequest, NetworkService)."""
import contextlib
import importlib
import io
import sys
import unittest
from datetime import datetime, timedelta
from pathlib import Path


TEST_DIR = Path(__file__).resolve().parent
HELPER_DIR = TEST_DIR.parents[2] / "test_helpers"
if str(HELPER_DIR) not in sys.path:
    sys.path.insert(0, str(HELPER_DIR))

from imports import isolated_module_path

VERSION_DIR = TEST_DIR.parent / "v1-basic"
MODULES = ["user", "network_service", "recommendation"]


def quiet(func, *args, **kwargs):
    """Call func and return (result, printed text)."""
    buf = io.StringIO()
    with contextlib.redirect_stdout(buf):
        result = func(*args, **kwargs)
    return result, buf.getvalue()


class VersionCase(unittest.TestCase):
    """Loads the v1-basic modules for one test and drops them afterwards."""

    def setUp(self):
        stack = contextlib.ExitStack()
        stack.enter_context(isolated_module_path(VERSION_DIR, MODULES))
        self.addCleanup(stack.close)
        self.user_mod = importlib.import_module("user")
        self.ns_mod = importlib.import_module("network_service")
        self.User = self.user_mod.User
        self.Request = self.user_mod.ConnectionRequest
        self.Status = self.user_mod.RequestStatus
        self.NetworkService = self.ns_mod.NetworkService
        self.NetworkService.reset_instance()
        self.addCleanup(self.NetworkService.reset_instance)
        self.net = self.NetworkService.get_instance()

    def make(self, uid, company="", headline=""):
        user = self.User(uid, "Name " + uid, uid.lower() + "@x.org", headline, company)
        self.net.register_user(user)
        return user

    def connect(self, a, b):
        req, _ = quiet(self.net.send_connection_request, a, b)
        ok, _ = quiet(self.net.accept_request, req.request_id)
        assert ok
        return req


class TestUserCore(VersionCase):
    def test_empty_user_id_is_rejected(self):
        with self.assertRaises(ValueError):
            self.User("", "N", "e@x.org")
        with self.assertRaises(ValueError):
            self.User(None, "N", "e@x.org")

    def test_defaults_and_setters(self):
        user = self.User("U1", "Ann", "a@x.org")
        self.assertEqual((user.headline, user.company), ("", ""))
        user.name = "Anne"
        user.headline = "Dev"
        user.company = "Acme"
        self.assertEqual((user.name, user.headline, user.company), ("Anne", "Dev", "Acme"))
        self.assertEqual(user.email, "a@x.org")

    def test_equality_and_hash_use_the_id(self):
        a1 = self.User("U1", "Ann", "a@x.org")
        a2 = self.User("U1", "Other", "o@x.org")
        b = self.User("U2", "Ann", "a@x.org")
        self.assertEqual(a1, a2)
        self.assertEqual(hash(a1), hash(a2))
        self.assertNotEqual(hash(a1), hash(b))
        self.assertNotEqual(a1, b)
        self.assertNotEqual(a1, "U1")
        self.assertEqual(len({a1, a2, b}), 2)

    def test_str(self):
        self.assertEqual(str(self.User("U1", "Ann", "a@x.org")), "User(U1, Ann)")

    def test_add_connection_ignores_self_and_none(self):
        a = self.User("U1", "A", "a@x.org")
        a.add_connection(a)
        a.add_connection(None)
        self.assertEqual(a.get_connection_count(), 0)

    def test_add_connection_is_one_directional_and_not_duplicated(self):
        a = self.User("U1", "A", "a@x.org")
        b = self.User("U2", "B", "b@x.org")
        a.add_connection(b)
        a.add_connection(b)
        self.assertEqual(a.get_connection_count(), 1)
        self.assertTrue(a.is_connected_to(b))
        self.assertFalse(b.is_connected_to(a))

    def test_remove_connection_missing_is_a_no_op(self):
        a = self.User("U1", "A", "a@x.org")
        b = self.User("U2", "B", "b@x.org")
        a.remove_connection(b)
        a.add_connection(b)
        a.remove_connection(b)
        self.assertFalse(a.is_connected_to(b))

    def test_get_connections_returns_a_copy(self):
        a = self.User("U1", "A", "a@x.org")
        b = self.User("U2", "B", "b@x.org")
        a.add_connection(b)
        a.get_connections().clear()
        self.assertEqual(a.get_connection_count(), 1)

    def test_mutual_connections(self):
        a, b, c, d = [self.User(x, x, x + "@x.org") for x in "ABCD"]
        a.add_connection(c)
        a.add_connection(d)
        b.add_connection(c)
        self.assertEqual(a.get_mutual_connections(b), {c})
        self.assertEqual(a.get_mutual_connections(None), set())
        self.assertEqual(b.get_mutual_connections(d), set())


class TestConnectionRequestCore(VersionCase):
    def setUp(self):
        super().setUp()
        self.a = self.make("U1")
        self.b = self.make("U2")

    def test_new_request_is_pending_with_message(self):
        req = self.Request(self.a, self.b, "hi")
        self.assertTrue(req.is_pending())
        self.assertEqual(req.status, self.Status.PENDING)
        self.assertEqual(req.message, "hi")
        self.assertIs(req.sender, self.a)
        self.assertIs(req.receiver, self.b)
        self.assertTrue(req.request_id.startswith("REQ-"))

    def test_ids_increase(self):
        r1 = self.Request(self.a, self.b)
        r2 = self.Request(self.a, self.b)
        self.assertEqual(int(r2.request_id[4:]), int(r1.request_id[4:]) + 1)

    def test_self_and_none_are_rejected(self):
        with self.assertRaises(ValueError):
            self.Request(self.a, self.a)
        with self.assertRaises(ValueError):
            self.Request(None, self.b)
        with self.assertRaises(ValueError):
            self.Request(self.a, None)

    def test_accept_connects_both_sides(self):
        req = self.Request(self.a, self.b)
        self.assertTrue(req.accept())
        self.assertEqual(req.status, self.Status.ACCEPTED)
        self.assertTrue(self.a.is_connected_to(self.b))
        self.assertTrue(self.b.is_connected_to(self.a))

    def test_only_a_pending_request_can_change(self):
        for first, others in (("accept", ("accept", "reject", "withdraw")),
                              ("reject", ("accept", "reject", "withdraw")),
                              ("withdraw", ("accept", "reject", "withdraw"))):
            req = self.Request(self.a, self.b)
            self.assertTrue(getattr(req, first)())
            for name in others:
                self.assertFalse(getattr(req, name)(), first + " then " + name)
        # A rejected or withdrawn request never connects the users.
        c, d = self.make("U3"), self.make("U4")
        req = self.Request(c, d)
        req.reject()
        req.accept()
        self.assertFalse(c.is_connected_to(d))

    def test_status_after_reject_and_withdraw(self):
        r1 = self.Request(self.a, self.b)
        r1.reject()
        self.assertEqual(r1.status, self.Status.REJECTED)
        r2 = self.Request(self.a, self.b)
        r2.withdraw()
        self.assertEqual(r2.status, self.Status.WITHDRAWN)

    def test_expiry_after_thirty_days(self):
        req = self.Request(self.a, self.b)
        req._created_at = datetime.now() - timedelta(days=29, hours=23)
        self.assertFalse(req.is_expired())
        req._created_at = datetime.now() - timedelta(days=30, minutes=1)
        self.assertTrue(req.is_expired())

    def test_accepting_an_expired_request_marks_it_expired(self):
        req = self.Request(self.a, self.b)
        req._created_at = datetime.now() - timedelta(days=31)
        self.assertFalse(req.accept())
        self.assertEqual(req.status, self.Status.EXPIRED)
        self.assertFalse(self.a.is_connected_to(self.b))


class TestNetworkServiceCore(VersionCase):
    def test_singleton_and_reset(self):
        self.assertIs(self.NetworkService.get_instance(), self.net)
        self.NetworkService.reset_instance()
        self.assertIsNot(self.NetworkService.get_instance(), self.net)

    def test_register_user_rejects_duplicates_and_none(self):
        a = self.make("U1")
        self.assertFalse(self.net.register_user(self.User("U1", "Dup", "d@x.org")))
        self.assertFalse(self.net.register_user(None))
        self.assertIs(self.net.get_user("U1"), a)
        self.assertIsNone(self.net.get_user("nope"))
        self.assertEqual(self.net.get_user_count(), 1)
        self.assertEqual(self.net.get_all_users(), [a])

    def test_send_request_happy_path_records_on_both_users(self):
        a, b = self.make("U1"), self.make("U2")
        req, out = quiet(self.net.send_connection_request, "U1", "U2", "hello")
        self.assertIn("Name U1 sent connection request to Name U2", out)
        self.assertEqual(a.get_sent_requests(), [req])
        self.assertEqual(b.get_received_requests(), [req])
        self.assertEqual(b.get_pending_received_requests(), [req])
        self.assertEqual(req.message, "hello")

    def test_send_request_refusals(self):
        self.make("U1")
        self.make("U2")
        req, out = quiet(self.net.send_connection_request, "U1", "ZZ")
        self.assertIsNone(req)
        self.assertIn("User not found", out)
        req, out = quiet(self.net.send_connection_request, "ZZ", "U1")
        self.assertIsNone(req)
        req, out = quiet(self.net.send_connection_request, "U1", "U1")
        self.assertIsNone(req)
        self.assertIn("yourself", out)
        first, _ = quiet(self.net.send_connection_request, "U1", "U2")
        self.assertIsNotNone(first)
        dup, out = quiet(self.net.send_connection_request, "U1", "U2")
        self.assertIsNone(dup)
        self.assertIn("Pending request already exists", out)

    def test_cannot_request_an_existing_connection(self):
        self.make("U1")
        self.make("U2")
        self.connect("U1", "U2")
        req, out = quiet(self.net.send_connection_request, "U2", "U1")
        self.assertIsNone(req)
        self.assertIn("Already connected", out)

    def test_accept_connects_and_clears_pending(self):
        self.make("U1")
        self.make("U2")
        req, _ = quiet(self.net.send_connection_request, "U1", "U2")
        ok, out = quiet(self.net.accept_request, req.request_id)
        self.assertTrue(ok)
        self.assertIn("Name U2 accepted Name U1's request", out)
        self.assertTrue(self.net.are_connected("U1", "U2"))
        self.assertTrue(self.net.are_connected("U2", "U1"))
        again, out = quiet(self.net.accept_request, req.request_id)
        self.assertFalse(again)
        self.assertIn("Request not found", out)

    def test_reject_clears_pending_and_does_not_connect(self):
        self.make("U1")
        self.make("U2")
        req, _ = quiet(self.net.send_connection_request, "U1", "U2")
        self.assertTrue(self.net.reject_request(req.request_id))
        self.assertFalse(self.net.are_connected("U1", "U2"))
        self.assertFalse(self.net.reject_request(req.request_id))
        self.assertFalse(self.net.reject_request("REQ-none"))
        # A rejected request no longer blocks a new one.
        again, _ = quiet(self.net.send_connection_request, "U1", "U2")
        self.assertIsNotNone(again)

    def test_rejected_request_stays_in_the_receivers_history_but_not_pending(self):
        a, b = self.make("U1"), self.make("U2")
        req, _ = quiet(self.net.send_connection_request, "U1", "U2")
        self.net.reject_request(req.request_id)
        self.assertEqual(b.get_received_requests(), [req])
        self.assertEqual(b.get_pending_received_requests(), [])

    def test_expired_request_cannot_be_accepted_and_stays_in_the_map(self):
        # Pinned as current behavior: accept_request only deletes the entry when
        # accept() succeeds, so an expired request is marked EXPIRED but is
        # left in the service's pending map.
        a, b = self.make("U1"), self.make("U2")
        req, _ = quiet(self.net.send_connection_request, "U1", "U2")
        req._created_at = datetime.now() - timedelta(days=31)
        self.assertEqual(b.get_pending_received_requests(), [])
        ok, _ = quiet(self.net.accept_request, req.request_id)
        self.assertFalse(ok)
        self.assertEqual(req.status, self.Status.EXPIRED)
        self.assertIn(req.request_id, self.net._pending_requests)
        self.assertFalse(self.net.are_connected("U1", "U2"))

    def test_withdrawn_request_cannot_be_accepted(self):
        self.make("U1")
        self.make("U2")
        req, _ = quiet(self.net.send_connection_request, "U1", "U2")
        req.withdraw()
        ok, _ = quiet(self.net.accept_request, req.request_id)
        self.assertFalse(ok)
        self.assertFalse(self.net.are_connected("U1", "U2"))
        # The sender is free to ask again because the old one is no longer pending.
        again, _ = quiet(self.net.send_connection_request, "U1", "U2")
        self.assertIsNotNone(again)

    def test_remove_connection_both_ways(self):
        self.make("U1")
        self.make("U2")
        self.connect("U1", "U2")
        self.assertTrue(self.net.remove_connection("U1", "U2"))
        self.assertFalse(self.net.are_connected("U1", "U2"))
        self.assertFalse(self.net.are_connected("U2", "U1"))
        self.assertFalse(self.net.remove_connection("U1", "ZZ"))

    def test_get_connections_and_mutuals(self):
        for uid in ("A", "B", "C", "D"):
            self.make(uid)
        self.connect("A", "C")
        self.connect("B", "C")
        self.connect("A", "D")
        self.assertEqual({u.user_id for u in self.net.get_connections("A")}, {"C", "D"})
        self.assertEqual(self.net.get_connections("ZZ"), set())
        self.assertEqual({u.user_id for u in self.net.get_mutual_connections("A", "B")}, {"C"})
        self.assertEqual(self.net.get_mutual_connections("A", "ZZ"), set())

    def test_are_connected_with_unknown_users(self):
        self.make("A")
        self.assertFalse(self.net.are_connected("A", "ZZ"))
        self.assertFalse(self.net.are_connected("ZZ", "A"))

    def test_total_connection_count_counts_each_pair_once(self):
        for uid in ("A", "B", "C"):
            self.make(uid)
        self.connect("A", "B")
        self.connect("B", "C")
        self.assertEqual(self.net.get_total_connection_count(), 2)

    def test_one_sided_connection_is_floored_away(self):
        # Pinned as current behavior: the total is sum of counts // 2, so a
        # connection stored on one side only counts as 0.
        a, b = self.make("A"), self.make("B")
        a.add_connection(b)
        self.assertEqual(self.net.get_total_connection_count(), 0)


class TestV1HasNoV2Features(VersionCase):
    def test_v1_has_no_skills_degree_or_endorsement(self):
        user = self.User("U1", "A", "a@x.org")
        self.assertFalse(hasattr(user, "add_skill"))
        self.assertFalse(hasattr(self.net, "get_connection_degree"))
        self.assertFalse(hasattr(self.net, "endorse_skill"))
        self.assertFalse((VERSION_DIR / "recommendation.py").exists())

    def test_v1_modules_come_from_the_v1_folder(self):
        self.assertIn("v1-basic", self.user_mod.__file__)
        self.assertIn("v1-basic", self.ns_mod.__file__)


if __name__ == "__main__":
    unittest.main()
