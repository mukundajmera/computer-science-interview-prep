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


registry_v3 = load_module("registry_factory_v3", "python/v3-advanced/registry_factory.py")
Factory = registry_v3.PaymentProcessorFactory


@pytest.fixture
def restore_registry():
    saved = dict(Factory._registry)
    yield
    Factory._registry.clear()
    Factory._registry.update(saved)


def test_builtin_types_create_the_expected_processors():
    assert isinstance(Factory.create("credit_card"), registry_v3.CreditCardProcessor)
    assert Factory.create("paypal").provider_name == "PayPal"
    assert Factory.create("bitcoin").provider_name == "Crypto (BTC)"
    assert Factory.create("ethereum").provider_name == "Crypto (ETH)"


def test_lookup_is_case_insensitive_and_supports_reports_membership():
    assert Factory.create("PayPal").provider_name == "PayPal"
    assert Factory.supports("CREDIT_CARD") is True
    assert Factory.supports("venmo") is False


def test_unknown_type_raises_with_supported_list():
    with pytest.raises(ValueError, match="Unknown payment type: venmo") as info:
        Factory.create("venmo")
    assert "paypal" in str(info.value)


def test_runtime_registration_adds_a_type(restore_registry):
    Factory.register("apple_pay", registry_v3.ApplePayProcessor)
    assert Factory.supports("apple_pay")
    assert Factory.create("apple_pay").provider_name == "Apple Pay"


def test_decorator_registration_returns_the_class(restore_registry):
    @registry_v3.payment_processor("Stripe")
    class StripeProcessor(registry_v3.PaymentProcessor):
        def process_payment(self, amount):
            pass

        def refund(self, transaction_id, amount):
            return False

        @property
        def provider_name(self):
            return "Stripe"

    assert Factory.create("stripe").provider_name == "Stripe"
    assert issubclass(StripeProcessor, registry_v3.PaymentProcessor)


def test_registry_is_restored_after_fixture(restore_registry):
    Factory.register("temp_type", lambda: registry_v3.CreditCardProcessor())
    assert Factory.supports("temp_type")


def test_temp_type_did_not_leak():
    assert Factory.supports("temp_type") is False


def test_each_create_returns_a_new_instance():
    assert Factory.create("paypal") is not Factory.create("paypal")
