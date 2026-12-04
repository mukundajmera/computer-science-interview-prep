"""Tests for the v3-advanced service broker mediator."""
from pathlib import Path
import importlib.util

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


broker_v3 = load_module("broker_v3", "python/v3-advanced/service_broker_mediator.py")


def wire():
    brk = broker_v3.ServiceBroker()
    order = broker_v3.OrderService()
    inv = broker_v3.InventoryService()
    pay = broker_v3.PaymentService()
    notif = broker_v3.NotificationService()
    brk.subscribe("ORDER_CREATED", inv)
    brk.subscribe("INVENTORY_RESERVED", pay)
    brk.subscribe("PAYMENT_COMPLETED", notif)
    return brk, order, inv, pay, notif


def test_event_chain_flows_through_all_services():
    brk, order, inv, pay, notif = wire()
    order.create_order(brk, "ORD-101", 89.50)
    assert "ORD-101" in order.created_orders
    assert "ORD-101" in inv.reserved_orders
    assert "ORD-101" in pay.processed_payments
    assert notif.notifications == ["Receipt sent for order: ORD-101"]


def test_history_records_events_in_order():
    brk, order, _, _, _ = wire()
    order.create_order(brk, "ORD-7", 10.0)
    assert [e.type for e in brk.history] == [
        "ORDER_CREATED", "INVENTORY_RESERVED", "PAYMENT_COMPLETED"]
    assert brk.count_events_by_type("ORDER_CREATED") == 1
    assert brk.count_events_by_type("UNKNOWN") == 0


def test_event_without_subscriber_is_recorded_but_not_delivered():
    brk = broker_v3.ServiceBroker()
    notif = broker_v3.NotificationService()
    order = broker_v3.OrderService()
    brk.subscribe("PAYMENT_COMPLETED", notif)
    order.create_order(brk, "ORD-9", 5.0)
    assert brk.count_events_by_type("ORDER_CREATED") == 1
    assert notif.notifications == []


def test_history_is_a_copy():
    brk, order, _, _, _ = wire()
    order.create_order(brk, "ORD-1", 1.0)
    brk.history.clear()
    assert len(brk.history) == 3
