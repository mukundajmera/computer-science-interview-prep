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


te = load_module("text_editor_v2", "python/v2-variant/text_editor.py")


def test_document_reuses_character_style_across_many_glyphs():
    document = te.TextDocument()
    document.append("Fly", "Inter", 14, "black")
    document.append("weight", "Inter", 14, "black")
    document.append("!", "Inter", 18, "red")
    assert document.glyph_count == 10
    assert document.style_count == 2
    line = document.render_line(0).split(" ")
    assert line[0] == "F@(0,0)[Inter/14/black]"
    assert line[-1] == "!@(9,0)[Inter/18/red]"


def test_factory_returns_the_same_object_for_equal_intrinsic_state():
    factory = te.CharacterStyleFactory()
    a = factory.get_style("Inter", 12, "black")
    b = factory.get_style("Inter", 12, "black")
    c = factory.get_style("Inter", 13, "black")
    assert a is b
    assert a is not c
    assert factory.count == 2


def test_glyphs_of_one_style_share_the_same_style_object():
    document = te.TextDocument()
    document.append("ab", "Inter", 12, "black")
    glyphs = document._glyphs
    assert glyphs[0].style is glyphs[1].style
    assert (glyphs[0].x, glyphs[1].x) == (0, 1)


def test_new_line_resets_x_and_advances_y_for_render_line():
    document = te.TextDocument()
    document.append("ab", "Inter", 12, "black")
    document.new_line()
    document.append("c", "Inter", 12, "black")
    assert document.render_line(0) == "a@(0,0)[Inter/12/black] b@(1,0)[Inter/12/black]"
    assert document.render_line(1) == "c@(0,1)[Inter/12/black]"


def test_render_line_without_glyphs_is_empty():
    document = te.TextDocument()
    document.append("a", "Inter", 12, "black")
    assert document.render_line(5) == ""
    assert te.TextDocument().render_line(0) == ""


def test_appending_empty_text_adds_a_style_but_no_glyphs():
    document = te.TextDocument()
    document.append("", "Inter", 12, "black")
    assert document.glyph_count == 0
    assert document.style_count == 1


def test_style_is_immutable():
    style = te.CharacterStyleFactory().get_style("Inter", 12, "black")
    with pytest.raises(dataclasses.FrozenInstanceError):
        style.font_size = 99
