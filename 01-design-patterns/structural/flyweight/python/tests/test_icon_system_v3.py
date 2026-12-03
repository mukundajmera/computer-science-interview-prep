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


icons = load_module("icon_system_v3", "python/v3-advanced/icon_system.py")


def test_toolbar_reuses_icon_assets_with_extrinsic_button_state():
    toolbar = icons.Toolbar()
    toolbar.add_button("save", 0, 0, 24, "blue", True)
    toolbar.add_button("save", 32, 0, 32, "gray", False)
    toolbar.add_button("search", 64, 0, 24, "blue", True)
    assert toolbar.button_count == 3
    assert toolbar.asset_count == 2
    assert toolbar.render() == [
        "save at (0,0), size=24, tint=blue, enabled=true",
        "save at (32,0), size=32, tint=gray, enabled=false",
        "search at (64,0), size=24, tint=blue, enabled=true",
    ]


def test_factory_loads_each_asset_once_and_returns_the_same_object():
    factory = icons.IconAssetFactory()
    assert factory.get_asset("save") is factory.get_asset("save")
    assert factory.count == 1


def test_known_icons_get_their_registered_path():
    factory = icons.IconAssetFactory()
    assert factory.get_asset("save").vector_path == "M4,4 L20,4 L20,20 L4,20 Z"


def test_unknown_icon_gets_a_placeholder_path_and_is_shared():
    factory = icons.IconAssetFactory()
    asset = factory.get_asset("mystery")
    assert asset.vector_path == "M0,0 L1,1 /* mystery */"
    assert factory.get_asset("mystery") is asset


def test_buttons_with_the_same_icon_share_one_asset_object():
    toolbar = icons.Toolbar()
    toolbar.add_button("save", 0, 0, 24, "blue", True)
    toolbar.add_button("save", 40, 0, 24, "blue", True)
    first, second = toolbar._buttons
    assert first.asset is second.asset
    assert first is not second


def test_empty_toolbar_renders_nothing():
    toolbar = icons.Toolbar()
    assert toolbar.render() == []
    assert toolbar.button_count == 0 and toolbar.asset_count == 0


def test_each_toolbar_has_its_own_asset_pool():
    a, b = icons.Toolbar(), icons.Toolbar()
    a.add_button("save", 0, 0, 24, "blue", True)
    assert b.asset_count == 0


def test_button_and_asset_are_immutable():
    toolbar = icons.Toolbar()
    toolbar.add_button("save", 0, 0, 24, "blue", True)
    button = toolbar._buttons[0]
    with pytest.raises(dataclasses.FrozenInstanceError):
        button.size = 1
    with pytest.raises(dataclasses.FrozenInstanceError):
        button.asset.name = "x"
