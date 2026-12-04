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


af_v1 = load_module("af_v1", "python/v1-basic/abstract_factory.py")


def test_windows_factory_creates_windows_components():
    factory = af_v1.WindowsFactory()
    btn = factory.create_button()
    cb = factory.create_checkbox()
    tf = factory.create_text_field()

    assert isinstance(btn, af_v1.WindowsButton)
    assert isinstance(cb, af_v1.WindowsCheckbox)
    assert isinstance(tf, af_v1.WindowsTextField)

    assert cb.is_checked() is False
    cb.toggle()
    assert cb.is_checked() is True

    tf.set_value("win_test")
    assert tf.get_value() == "win_test"


def test_mac_factory_creates_mac_components():
    factory = af_v1.MacFactory()
    btn = factory.create_button()
    cb = factory.create_checkbox()
    tf = factory.create_text_field()

    assert isinstance(btn, af_v1.MacButton)
    assert isinstance(cb, af_v1.MacCheckbox)
    assert isinstance(tf, af_v1.MacTextField)

    assert cb.is_checked() is False
    cb.toggle()
    assert cb.is_checked() is True

    tf.set_value("mac_test")
    assert tf.get_value() == "mac_test"


def test_gui_factory_provider_resolves_and_validates():
    win_f = af_v1.GUIFactoryProvider.get_factory("windows")
    assert isinstance(win_f, af_v1.WindowsFactory)

    mac_f = af_v1.GUIFactoryProvider.get_factory("mac")
    assert isinstance(mac_f, af_v1.MacFactory)

    with pytest.raises(ValueError):
        af_v1.GUIFactoryProvider.get_factory("unsupported_os")
