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


gfx = load_module("graphics_v2", "python/v2-variant/graphics.py")


def test_group_area_sums_nested_shapes():
    icon = gfx.GraphicGroup("icon")
    icon.add(gfx.Circle("avatar", 0, 0, 2))
    badge = gfx.GraphicGroup("badge")
    badge.add(gfx.Rectangle("label", 0, 0, 3, 4))
    icon.add(badge)
    # circle radius 2: 4 * pi = 12.57; rectangle 3 * 4 = 12; total 24.57
    assert icon.area() == pytest.approx(24.566, abs=0.001)


def test_move_propagates_to_nested_children():
    dashboard = gfx.GraphicGroup("dashboard")
    inner = gfx.GraphicGroup("inner")
    chart = gfx.Rectangle("chart", 1, 2, 10, 6)
    marker = gfx.Circle("marker", 3, 4, 1)
    inner.add(marker)
    dashboard.add(chart)
    dashboard.add(inner)
    dashboard.move(5, -2)
    assert chart.position == (6, 0)
    assert marker.position == (8, 2)


def test_empty_group_has_zero_area_and_moving_it_is_a_no_op():
    group = gfx.GraphicGroup("empty")
    assert group.area() == 0
    group.move(1, 1)


def test_remove_takes_a_child_out_of_area_and_move():
    group = gfx.GraphicGroup("g")
    rect = gfx.Rectangle("r", 0, 0, 2, 3)
    group.add(rect)
    group.remove(rect)
    group.move(4, 4)
    assert group.area() == 0
    assert rect.position == (0, 0)


def test_removing_a_missing_child_raises():
    group = gfx.GraphicGroup("g")
    with pytest.raises(ValueError):
        group.remove(gfx.Circle("c", 0, 0, 1))


def test_render_indents_children_and_shows_group_area():
    group = gfx.GraphicGroup("g")
    group.add(gfx.Rectangle("r", 1, 2, 2, 3))
    assert group.render().split("\n") == ["Group(g) area=6.00", "  Rectangle(r) at (1, 2)"]


def test_graphic_is_abstract():
    with pytest.raises(TypeError):
        gfx.Graphic()
