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


shapes = load_module("shape_renderer_v2", "python/v2-pythonic/shape_renderer.py")


def test_circle_renders_through_svg_then_raster_after_swap():
    circle = shapes.Circle(5, 10, 3, shapes.SvgRenderer())
    assert circle.draw() == '<circle cx="5" cy="10" r="3" />'
    circle.set_renderer(shapes.RasterRenderer())
    assert circle.draw() == "Raster circle at (5, 10) with radius 3"


def test_rectangle_renders_through_each_renderer():
    rect = shapes.Rectangle(1, 2, 30, 40, shapes.SvgRenderer())
    assert rect.draw() == '<rect x="1" y="2" width="30" height="40" />'
    rect.set_renderer(shapes.RasterRenderer())
    assert rect.draw() == "Raster rectangle at (1, 2) sized 30x40"


def test_recording_renderer_collects_commands_from_different_shapes():
    renderer = shapes.RecordingRenderer()
    commands = [
        shapes.Circle(0, 0, 2, renderer).draw(),
        shapes.Rectangle(1, 1, 4, 6, renderer).draw(),
    ]
    assert commands == ["circle:0:0:2", "rectangle:1:1:4:6"]
    assert renderer.commands == commands


def test_swapping_renderer_stops_recording_on_the_old_one():
    first = shapes.RecordingRenderer()
    second = shapes.RecordingRenderer()
    circle = shapes.Circle(1, 1, 1, first)
    circle.draw()
    circle.set_renderer(second)
    circle.draw()
    assert len(first.commands) == 1
    assert len(second.commands) == 1


def test_a_shape_without_a_renderer_cannot_draw():
    with pytest.raises(AttributeError):
        shapes.Circle(1, 1, 1, None).draw()


def test_abstract_bases_cannot_be_instantiated():
    with pytest.raises(TypeError):
        shapes.Shape(shapes.SvgRenderer())
    with pytest.raises(TypeError):
        shapes.Renderer()
