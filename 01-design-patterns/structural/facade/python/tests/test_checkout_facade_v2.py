import dataclasses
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


co = load_module("checkout_facade_v2", "python/v2-variant/checkout_facade.py")


def make_facade(stock):
    inventory = co.InventoryService(stock)
    facade = co.CheckoutFacade(inventory, co.PaymentService(), co.ShippingService(), co.NotificationService())
    return facade, inventory


def order(facade, **overrides):
    args = dict(item_id="book", quantity=1, unit_price=20.0, card_token="tok_123",
                address="10 Main St", email="reader@example.com")
    args.update(overrides)
    return facade.place_order(**args)


def test_place_order_returns_confirmation_and_reserves_stock():
    facade, inventory = make_facade({"book": 2})
    confirmation = order(facade)
    assert confirmation.order_id == "order-book-1"
    assert confirmation.shipment_id == "ship-book-1"
    assert inventory.available("book") == 1


def test_total_is_price_times_quantity_plus_flat_shipping_fee():
    facade, _ = make_facade({"book": 5})
    confirmation = order(facade, quantity=3, unit_price=10.0)
    # 3 * 10.00 + 5.00 shipping = 35.00, which the payment service charges as 3500 cents
    assert confirmation.total == 35.0
    assert confirmation.payment_id == "pay-3500"


def test_out_of_stock_item_is_rejected_and_stock_is_unchanged():
    facade, inventory = make_facade({"book": 0})
    with pytest.raises(ValueError, match="Insufficient stock for book"):
        order(facade)
    assert inventory.available("book") == 0


def test_unknown_item_counts_as_zero_stock():
    facade, inventory = make_facade({})
    with pytest.raises(ValueError, match="Insufficient stock"):
        order(facade, item_id="ghost")
    assert inventory.available("ghost") == 0


def test_non_positive_quantity_is_rejected_before_touching_stock():
    facade, inventory = make_facade({"book": 2})
    with pytest.raises(ValueError, match="quantity must be positive"):
        order(facade, quantity=0)
    assert inventory.available("book") == 2


def test_missing_address_fails_after_stock_was_reserved():
    # Pinned as current behavior: the facade reserves stock first and has no rollback,
    # so a later failure leaves the reservation in place.
    facade, inventory = make_facade({"book": 2})
    with pytest.raises(ValueError, match="address is required"):
        order(facade, address="")
    assert inventory.available("book") == 1


def test_missing_card_token_is_rejected():
    facade, _ = make_facade({"book": 2})
    with pytest.raises(ValueError, match="card_token is required"):
        order(facade, card_token="")


def test_invalid_email_is_rejected_after_payment_step():
    facade, _ = make_facade({"book": 2})
    with pytest.raises(ValueError, match="valid email is required"):
        order(facade, email="not-an-email")


def test_confirmation_is_immutable():
    facade, _ = make_facade({"book": 2})
    confirmation = order(facade)
    with pytest.raises(dataclasses.FrozenInstanceError):
        confirmation.total = 0.0
