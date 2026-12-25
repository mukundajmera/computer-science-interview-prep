import os
import sys
import unittest

_V1_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), "../v1-basic"))
if _V1_DIR not in sys.path:
    sys.path.insert(0, _V1_DIR)

from money import Money
from payment_method import PaymentMethod
from payment_request import PaymentRequest
from payment_service import PaymentService
from payment_status import PaymentStatus


class TestV1(unittest.TestCase):
    def test_money_add_and_validation(self) -> None:
        m1 = Money(1050, "usd")
        m2 = Money(450, "USD")
        total = m1.add(m2)
        self.assertEqual(total.amount_cents, 1500)
        self.assertEqual(total.currency, "USD")
        with self.assertRaises(ValueError):
            Money(-1, "USD")
        with self.assertRaises(ValueError):
            m1.add(Money(100, "EUR"))

    def test_successful_payment(self) -> None:
        service = PaymentService()
        req = PaymentRequest(
            request_id="req_1",
            money=Money(2500, "USD"),
            payment_method=PaymentMethod("pm_1", "CARD", "tok_visa"),
            idempotency_key="idem_1",
        )
        record = service.process_payment(req)
        self.assertEqual(record.status, PaymentStatus.SUCCEEDED)
        self.assertTrue(record.gateway_ref.startswith("gw_ref_"))
        self.assertEqual(service.store.count(), 1)

    def test_failed_payment_on_zero_or_bad_token(self) -> None:
        service = PaymentService()
        bad_req = PaymentRequest(
            request_id="req_2",
            money=Money(1000, "USD"),
            payment_method=PaymentMethod("pm_2", "CARD", "tok_fail"),
            idempotency_key="idem_2",
        )
        record = service.process_payment(bad_req)
        self.assertEqual(record.status, PaymentStatus.FAILED)
        self.assertEqual(record.gateway_ref, "")


if __name__ == "__main__":
    unittest.main()
