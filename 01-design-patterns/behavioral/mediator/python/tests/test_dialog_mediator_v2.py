"""Tests for the v2-variant dialog mediator."""
from pathlib import Path
import importlib.util

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


dialog_v2 = load_module("dialog_v2", "python/v2-variant/dialog_mediator.py")


def fill(dlg):
    dlg.username_box.text = "john_doe"
    dlg.password_box.text = "secret123"
    dlg.terms_checkbox.checked = True


def test_submit_enabled_only_when_all_fields_valid():
    dlg = dialog_v2.AuthenticationDialogMediator()
    assert dlg.submit_button.enabled is False
    dlg.username_box.text = "john_doe"
    assert dlg.submit_button.enabled is False
    dlg.password_box.text = "secret123"
    assert dlg.submit_button.enabled is False
    dlg.terms_checkbox.checked = True
    assert dlg.submit_button.enabled is True


def test_click_submits_and_clearing_a_field_disables_button():
    dlg = dialog_v2.AuthenticationDialogMediator()
    fill(dlg)
    dlg.submit_button.click()
    assert dlg.submitted is True
    dlg.username_box.text = ""
    assert dlg.submit_button.enabled is False


def test_click_on_disabled_button_does_not_submit():
    dlg = dialog_v2.AuthenticationDialogMediator()
    dlg.submit_button.click()
    assert dlg.submitted is False


def test_whitespace_only_text_counts_as_empty():
    dlg = dialog_v2.AuthenticationDialogMediator()
    fill(dlg)
    dlg.password_box.text = "   "
    assert dlg.submit_button.enabled is False
    dlg.password_box.text = None
    assert dlg.password_box.text == ""
    assert dlg.submit_button.enabled is False
