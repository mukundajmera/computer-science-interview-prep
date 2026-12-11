from __future__ import annotations

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
SCRIPT = REPO_ROOT / "scripts" / "check_doc_section_refs.py"


def write(root: Path, relative: str, text: str) -> None:
    path = root / relative
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


TARGET = "# Target\n\n## What v2 Adds\n\nbody\n\n## 🎯 Design Patterns Summary\n\nbody\n\n## 4. Scale & Performance Tradeoffs\n\nbody\n\n<a id=\"creational-patterns\"></a>\n\n### Creational Patterns (5)\n\nbody\n"


class DocSectionRefsTest(unittest.TestCase):
    def run_script(self, root: Path, *extra: str) -> subprocess.CompletedProcess:
        return subprocess.run(
            [sys.executable, "-B", str(SCRIPT), "--root", str(root)] + list(extra),
            text=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            check=False,
        )

    def test_a_named_section_that_exists_passes(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            write(root, "unit/TARGET.md", TARGET)
            write(root, "unit/FOLLOW-UPS.md", 'See the "What v2 Adds" section.\n')
            result = self.run_script(root)
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertIn("0 findings", result.stdout)

    def test_a_renamed_section_is_reported(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            write(root, "unit/TARGET.md", TARGET)
            write(root, "unit/FOLLOW-UPS.md", 'See the "Roadmap: What v2 Adds" section.\n')
            result = self.run_script(root)
            self.assertEqual(result.returncode, 1)
            self.assertIn("names the section", result.stdout)
            self.assertIn("Roadmap: What v2 Adds", result.stdout)

    def test_an_anchor_to_a_missing_heading_is_reported(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            write(root, "unit/TARGET.md", TARGET)
            write(root, "unit/OTHER.md", "[target](./TARGET.md#what-v3-adds)\n")
            result = self.run_script(root)
            self.assertEqual(result.returncode, 1)
            self.assertIn("#what-v3-adds", result.stdout)

    def test_an_anchor_to_an_emoji_heading_passes(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            write(root, "unit/TARGET.md", TARGET)
            write(root, "unit/OTHER.md", "[target](./TARGET.md#-design-patterns-summary)\n")
            result = self.run_script(root)
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_an_explicit_html_anchor_is_a_valid_target(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            write(root, "unit/TARGET.md", TARGET)
            write(root, "unit/OTHER.md", "[target](./TARGET.md#creational-patterns)\n")
            result = self.run_script(root)
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_a_numbered_heading_matches_an_unnumbered_reference(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            write(root, "unit/TARGET.md", TARGET)
            write(root, "unit/OTHER.md", 'See the "Scale & Performance Tradeoffs" section.\n')
            result = self.run_script(root)
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_a_linked_file_decides_the_title_even_if_a_twin_has_it(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            write(root, "unit/TARGET.md", TARGET)
            write(root, "twin/TWIN.md", "# Twin\n\n## Roadmap: What v2 Adds\n\nbody\n")
            write(
                root,
                "unit/FOLLOW-UPS.md",
                'The unit\'s [CODE-WALKTHROUGH](./TARGET.md) section "Roadmap: What v2 Adds" lists these.\n',
            )
            result = self.run_script(root)
            self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
            self.assertIn("is not a heading in unit/TARGET.md", result.stdout)

    def test_an_allowlisted_path_is_counted_and_a_stale_entry_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            write(root, "unit/TARGET.md", TARGET)
            write(root, "unit/BROKEN.md", 'See the "Gone Section" section.\n')
            write(root, "resources/doc-section-refs-allowlist.txt", "unit/BROKEN.md | historical\n")
            result = self.run_script(root)
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertIn("1 allowlisted", result.stdout)

            write(root, "resources/doc-section-refs-allowlist.txt", "unit/NOWHERE.md | stale\n")
            result = self.run_script(root)
            self.assertEqual(result.returncode, 1)
            self.assertIn("STALE-ALLOWLIST", result.stdout)


if __name__ == "__main__":
    unittest.main()
