import importlib.util
from pathlib import Path

import pytest

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


pay = load_module("payment_adapter_v2", "python/v2-pythonic/payment_adapter.py")

CARD = {"number": "4111111111111111", "expiry": "12/25", "cvv": "123"}


class RecordingStripe(pay.StripeAPI):
    def __init__(self):
        self.charges = []
        self.refunds = []
        self.tokens = []

    def create_card_token(self, card_number, expiry, cvv):
        self.tokens.append((card_number, expiry, cvv))
        return super().create_card_token(card_number, expiry, cvv)

    def create_charge(self, amount_cents, currency, card_token):
        self.charges.append((amount_cents, currency, card_token))
        return super().create_charge(amount_cents, currency, card_token)

    def create_refund(self, charge_id, amount_cents):
        self.refunds.append((charge_id, amount_cents))
        return True


def test_stripe_adapter_converts_dollars_to_cents_and_tokenizes_card():
    api = RecordingStripe()
    adapter = pay.StripeAdapter(api)
    assert adapter.process_payment(12.5, "EUR", CARD) is True
    assert api.tokens == [("4111111111111111", "12/25", "123")]
    assert api.charges == [(1250, "EUR", "tok_1111")]


def test_stripe_adapter_tolerates_missing_card_fields():
    api = RecordingStripe()
    pay.StripeAdapter(api).process_payment(1.0, "USD", {})
    assert api.tokens == [("", "", "")]
    assert api.charges[0][0] == 100


def test_stripe_adapter_truncates_fractional_cents():
    # int(19.99 * 100) is 1998 because of binary floating point; pinned as current behavior.
    api = RecordingStripe()
    pay.StripeAdapter(api).process_payment(19.99, "USD", CARD)
    assert api.charges[0][0] == 1998


def test_stripe_adapter_refund_converts_to_cents():
    api = RecordingStripe()
    assert pay.StripeAdapter(api).refund("ch_1", 3.25) is True
    assert api.refunds == [("ch_1", 325)]


def test_paypal_adapter_reports_completed_payment():
    adapter = pay.PayPalAdapter(pay.PayPalSDK())
    assert adapter.process_payment(10.0, "USD", {}) is True
    assert adapter.refund("pp_1", 5.0) is True
    assert adapter.get_provider_name() == "PayPal"


def test_paypal_adapter_returns_false_when_payment_is_not_completed():
    class PendingSDK(pay.PayPalSDK):
        def execute_payment(self, payment, payer_id):
            return payment

    assert pay.PayPalAdapter(PendingSDK()).process_payment(10.0, "USD", {}) is False


def test_factory_builds_matching_adapter_types():
    assert isinstance(pay.create_payment_adapter(pay.StripeAPI(), "stripe"), pay.StripeAdapter)
    assert isinstance(pay.create_payment_adapter(pay.PayPalSDK(), "paypal"), pay.PayPalAdapter)


def test_factory_rejects_unknown_type_with_name_in_message():
    with pytest.raises(ValueError, match="Unknown adapter type: square"):
        pay.create_payment_adapter(None, "square")


def test_payment_service_checkout_goes_through_selected_adapter():
    api = RecordingStripe()
    service = pay.PaymentService()
    service.set_processor(pay.create_payment_adapter(api, "stripe"))
    assert service.checkout(2.0, CARD) is True
    assert api.charges[0][:2] == (200, "USD")


def test_payment_service_without_processor_fails():
    with pytest.raises(AttributeError):
        pay.PaymentService().checkout(1.0, CARD)
