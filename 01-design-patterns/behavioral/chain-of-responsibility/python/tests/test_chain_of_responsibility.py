import os
import sys
from pathlib import Path
import importlib.util
import pytest

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


chain_v1 = load_module("chain_v1", "python/v1-basic/chain_demo.py")


def test_handler_processes_request():
    faq = chain_v1.FAQHandler()
    t1 = chain_v1.SupportTicket("Forgot password", 1)
    t2 = chain_v1.SupportTicket("Server crash", 2)
    assert faq.can_handle(t1) is True
    assert faq.can_handle(t2) is False
    faq.handle(t1)


def test_chain_passes_to_next():
    faq = chain_v1.FAQHandler()
    l1 = chain_v1.Level1Support()
    l2 = chain_v1.Level2Support()
    mgr = chain_v1.ManagerSupport()
    faq.set_next(l1).set_next(l2).set_next(mgr)

    faq.handle(chain_v1.SupportTicket("Login issue", 2))
    faq.handle(chain_v1.SupportTicket("Performance drop", 3))
    faq.handle(chain_v1.SupportTicket("Outage incident", 5))


def test_no_handler_does_not_throw():
    faq = chain_v1.FAQHandler()
    unhandled = chain_v1.SupportTicket("Critical breach", 99)
    faq.handle(unhandled)
