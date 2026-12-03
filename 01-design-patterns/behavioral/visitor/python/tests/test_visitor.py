from pathlib import Path
import importlib.util
import math
import pytest

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


vis_v1 = load_module("vis_v1", "python/v1-basic/visitor_demo.py")


def test_area_calculator_visits_all_shapes():
    circle = vis_v1.Circle(5.0)
    rect = vis_v1.Rectangle(4.0, 6.0)
    tri = vis_v1.Triangle(3.0, 4.0)

    calc = vis_v1.AreaCalculator()
    circle.accept(calc)
    rect.accept(calc)
    tri.accept(calc)

    expected = (math.pi * 25.0) + (24.0) + (0.5 * 3.0 * 4.0)
    assert calc.total_area == pytest.approx(expected, 0.01)


def test_drawing_visitor_executes():
    circle = vis_v1.Circle(3.0)
    rect = vis_v1.Rectangle(2.0, 5.0)
    tri = vis_v1.Triangle(4.0, 2.0)

    drawer = vis_v1.DrawingVisitor()
    circle.accept(drawer)
    rect.accept(drawer)
    tri.accept(drawer)


def test_polymorphic_shape_accept():
    shapes = [vis_v1.Circle(2.0), vis_v1.Rectangle(3.0, 4.0), vis_v1.Triangle(2.0, 3.0)]
    calc = vis_v1.AreaCalculator()
    for s in shapes:
        s.accept(calc)

    expected = (math.pi * 4.0) + (12.0) + (3.0)
    assert calc.total_area == pytest.approx(expected, 0.01)
