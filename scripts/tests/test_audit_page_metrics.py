"""Tests for static-export page metrics."""

import sys
import unittest
from pathlib import Path


SCRIPT_DIR = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(SCRIPT_DIR))

from audit.page_metrics import parse_html  # noqa: E402


class PageMetricsTests(unittest.TestCase):
    def test_collects_page_signals_and_ignores_flight_script_noise(self):
        source = """<!doctype html><html><head><title>Sample page</title></head><body>
        <main><h1>One</h1><h1>Two</h1><p>Readable words $x+y$.</p>
        <span class="badge">Beginner</span><a rel="prev" href="/before">Before</a>
        <a rel="next" href="/after">After</a><a href="https://github.com/example/repo">Source</a>
        <span class="katex">x</span><p>Coming Soon</p><p># Raw heading</p>
        <pre><code>$$ not math $$\n# not heading $a$</code></pre></main>
        <script>self.__next_f.push([1,"<h1>noise</h1> $z$ <a href='https://github.com/noise'>"])</script>
        </body></html>"""

        result = parse_html(source)

        self.assertEqual(result["title"], "Sample page")
        self.assertEqual(result["h1_count"], 2)
        self.assertEqual(result["has_prev"], True)
        self.assertEqual(result["has_next"], True)
        self.assertEqual(result["level_badges"], 1)
        self.assertTrue(result["says_coming_soon"])
        self.assertEqual(result["raw_math"], 1)
        self.assertTrue(result["katex_present"])
        self.assertEqual(result["raw_markdown_headings"], 1)
        self.assertEqual(result["github_link_count"], 1)
        self.assertEqual(result["words_in_main"], 23)

    def test_math_in_inline_code_and_code_fence_is_excluded(self):
        source = """<main><p>Outside $a+b$ <code>$c+d$</code></p>
        <pre><code>$$e+f$$\n$g+h$</code></pre></main>"""
        self.assertEqual(parse_html(source)["raw_math"], 1)


if __name__ == "__main__":
    unittest.main()
