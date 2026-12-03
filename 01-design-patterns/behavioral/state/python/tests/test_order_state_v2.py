"""State pattern v2 tests: order lifecycle."""
import importlib.util
from pathlib import Path
import unittest


PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, relative_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / relative_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module

order_state_v2 = load_module("order_state_v2", "python/v2-pythonic/order_state.py")


class TestOrderStateV2(unittest.TestCase):
    def test_paid_order_can_ship_and_deliver(self):
        order = order_state_v2.Order("order-1001")
        order.pay("card")
        order.ship("TRK-1")
        order.deliver()
        self.assertIsInstance(order.state, order_state_v2.DeliveredState)
        self.assertEqual("DELIVERED", order.status)
        self.assertEqual("TRK-1", order.tracking_number)
        self.assertEqual(["CREATED", "PAID", "SHIPPED", "DELIVERED"], order.history)

    def test_shipped_order_cannot_be_cancelled(self):
        order = order_state_v2.Order("order-1002")
        order.pay("wallet")
        order.ship("TRK-2")
        with self.assertRaisesRegex(ValueError, "Cannot cancel"):
            order.cancel("buyer changed mind")
        self.assertEqual("SHIPPED", order.status)

    def test_pending_and_paid_orders_can_be_cancelled(self):
        pending = order_state_v2.Order("a")
        pending.cancel("changed mind")
        self.assertEqual("CANCELLED", pending.status)
        self.assertEqual("changed mind", pending.cancel_reason)
        paid = order_state_v2.Order("b")
        paid.pay("card")
        paid.cancel("refund")
        self.assertEqual(["CREATED", "PAID", "CANCELLED"], paid.history)

    def test_illegal_transitions_are_rejected_and_leave_state_unchanged(self):
        order = order_state_v2.Order("c")
        with self.assertRaisesRegex(ValueError, "Cannot ship"):
            order.ship("TRK-X")
        with self.assertRaisesRegex(ValueError, "Cannot deliver"):
            order.deliver()
        order.pay("card")
        with self.assertRaisesRegex(ValueError, "Cannot pay"):
            order.pay("card")
        self.assertEqual("PAID", order.status)
        self.assertEqual(["CREATED", "PAID"], order.history)


if __name__ == "__main__":
    unittest.main()
