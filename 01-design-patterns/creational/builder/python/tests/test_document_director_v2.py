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


doc_v2 = load_module("document_director_v2", "python/v2-variant/document_director.py")


def test_html_report_has_title_sections_and_footer():
    director = doc_v2.DocumentDirector(doc_v2.HtmlDocumentBuilder())
    out = director.construct_report("Audit", ["Cache ok", "Latency down"], "Signed")
    assert out.splitlines()[0] == "<article>"
    assert "<h1>Audit</h1>" in out
    assert "<h2>Finding 1</h2>" in out and "<p>Cache ok</p>" in out
    assert "<h2>Finding 2</h2>" in out
    assert "<footer>Signed</footer>" in out
    assert out.endswith("</article>")


def test_same_director_drives_a_swapped_builder():
    director = doc_v2.DocumentDirector(doc_v2.HtmlDocumentBuilder())
    director.change_builder(doc_v2.MarkdownDocumentBuilder())
    out = director.construct_summary("Brief", "All good.")
    assert out.startswith("# Brief")
    assert "## Executive Summary\nAll good." in out
    assert out.endswith("*Confidential*")
    assert "<article>" not in out


def test_construct_resets_builder_between_documents():
    builder = doc_v2.MarkdownDocumentBuilder()
    director = doc_v2.DocumentDirector(builder)
    director.construct_report("First", ["a"], "one")
    second = director.construct_report("Second", [], "two")
    assert "First" not in second
    assert "## Finding" not in second


def test_empty_title_and_footer_are_omitted():
    html = doc_v2.HtmlDocumentBuilder().set_title("").set_footer("").get_result()
    assert html == "<article>\n</article>"
    assert doc_v2.MarkdownDocumentBuilder().get_result() == ""


def test_none_builder_is_rejected_and_none_text_becomes_empty():
    with pytest.raises(ValueError):
        doc_v2.DocumentDirector(None)
    director = doc_v2.DocumentDirector(doc_v2.HtmlDocumentBuilder())
    with pytest.raises(ValueError):
        director.change_builder(None)
    html = doc_v2.HtmlDocumentBuilder().add_section(None, None).get_result()
    assert "<h2></h2>" in html and "<p></p>" in html
