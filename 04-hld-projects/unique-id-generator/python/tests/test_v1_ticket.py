import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v1-basic')))

from v1_ticket import TicketServer  # noqa: E402


class TestTicket(unittest.TestCase):
    def test_first_id_is_one(self):
        self.assertEqual(TicketServer().next_id(), 1)

    def test_ids_increment_by_one(self):
        server = TicketServer()
        self.assertEqual(server.next_id(), 1)
        self.assertEqual(server.next_id(), 2)
        self.assertEqual(server.next_id(), 3)

    def test_monotonic_across_many(self):
        server = TicketServer()
        prev = 0
        for _ in range(100):
            current = server.next_id()
            self.assertGreater(current, prev)
            prev = current


if __name__ == "__main__":
    unittest.main()
