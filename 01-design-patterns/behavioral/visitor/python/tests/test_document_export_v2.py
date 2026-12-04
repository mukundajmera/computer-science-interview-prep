import importlib.util
from pathlib import Path

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


doc_v2 = load_module("document_export_visitor_v2", "python/v2-variant/document_export_visitor.py")


def build_document():
    return [
        doc_v2.Heading("Overview", 2),
        doc_v2.Paragraph("Welcome to the platform."),
        doc_v2.CodeBlock("echo hello", "bash"),
        doc_v2.Hyperlink("Home", "https://home.io"),
    ]


def export(visitor):
    for element in build_document():
        element.accept(visitor)
    return visitor.get_exported_output()


def test_markdown_export_of_every_element_type():
    out = export(doc_v2.MarkdownExportVisitor())
    assert out.splitlines()[0] == "## Overview"
    assert "Welcome to the platform." in out
    assert "```bash\necho hello\n```" in out
    assert "[Home](https://home.io)" in out


def test_html_export_of_every_element_type():
    out = export(doc_v2.HtmlExportVisitor())
    assert out.splitlines() == [
        "<h2>Overview</h2>",
        "<p>Welcome to the platform.</p>",
        '<pre><code class="language-bash">echo hello</code></pre>',
        '<a href="https://home.io">Home</a>',
    ]


def test_same_elements_produce_different_formats_per_visitor():
    assert export(doc_v2.MarkdownExportVisitor()) != export(doc_v2.HtmlExportVisitor())


def test_heading_level_is_clamped_to_1_through_6():
    md = doc_v2.MarkdownExportVisitor()
    doc_v2.Heading("Low", 0).accept(md)
    doc_v2.Heading("High", 9).accept(md)
    lines = md.get_exported_output().splitlines()
    assert lines[0] == "# Low"
    assert "###### High" in lines


def test_code_block_without_language_and_empty_export():
    html = doc_v2.HtmlExportVisitor()
    doc_v2.CodeBlock("x = 1").accept(html)
    assert html.get_exported_output() == "<pre><code>x = 1</code></pre>"
    assert doc_v2.MarkdownExportVisitor().get_exported_output() == ""
