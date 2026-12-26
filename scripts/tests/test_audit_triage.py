"""Tests for deterministic audit-finding triage."""

import sys
import unittest
from pathlib import Path


SCRIPT_DIR = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(SCRIPT_DIR))

from audit.triage import triage_row  # noqa: E402


class AuditTriageTests(unittest.TestCase):
    def test_h1_finding_closes_only_when_every_page_passes(self):
        row = {"id": "P1-X-F01", "theme": "Several h1 headings on one article page", "section": "x", "report": "x/P1-X.md", "page": "`/a/`, `/b/`"}
        routes = {"/a": {"h1_count": 1}, "/b": {"h1_count": 1}}
        self.assertEqual(triage_row(row, routes, "abc", "")[0], "closed")
        routes["/b"]["h1_count"] = 2
        self.assertEqual(triage_row(row, routes, "abc", "")[0], "unknown")

    def test_unresolved_all_pages_and_judgment_theme_stay_unknown(self):
        row = {"id": "P1-X-F01", "theme": "Several h1 headings on one article page", "section": "x", "report": "x/P1-X.md", "page": "All 4 pages listed below"}
        self.assertEqual(triage_row(row, {}, "abc", "")[0], "unknown")
        row["theme"] = "Level hard-coded per section"
        self.assertEqual(triage_row(row, {"/a/": {"h1_count": 1}}, "abc", "")[0], "unknown")

    def test_thin_content_exclusions_are_owner_judgment(self):
        row = {"id": "P1-X-F01", "theme": "Thin, stub, placeholder content", "section": "interview", "report": "x/P1-X.md", "page": "`/interview/a/`"}
        self.assertEqual(triage_row(row, {"/interview/a/": {"says_coming_soon": False, "words_in_main": 200}}, "abc", "")[0], "unknown")


if __name__ == "__main__":
    unittest.main()
