import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
SCRIPT = REPO_ROOT / "scripts" / "check_markdown_links.py"


class MarkdownLinkCheckerTest(unittest.TestCase):
    def test_reports_missing_files_and_missing_anchors(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            docs = root / "docs"
            docs.mkdir()
            (docs / "guide.md").write_text(
                "\n".join(
                    [
                        "# Guide",
                        "",
                        "[Valid file](./target.md)",
                        "[Valid anchor](./target.md#deep-dive)",
                        "[Missing file](./missing.md)",
                        "[Missing anchor](./target.md#not-present)",
                    ]
                ),
                encoding="utf-8",
            )
            (docs / "target.md").write_text(
                "\n".join(["# Target", "", "## Deep Dive", ""]),
                encoding="utf-8",
            )

            result = subprocess.run(
                [sys.executable, str(SCRIPT), str(docs / "guide.md")],
                cwd=root,
                text=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                check=False,
            )

        self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
        self.assertIn("missing-file", result.stdout)
        self.assertIn("missing-anchor", result.stdout)
        self.assertIn("guide.md:5", result.stdout)
        self.assertIn("guide.md:6", result.stdout)
        self.assertIn("missing.md", result.stdout)
        self.assertIn("#not-present", result.stdout)
        self.assertNotIn("target.md#deep-dive", result.stdout)

    def test_accepts_valid_files_directories_and_github_style_anchors(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            docs = root / "docs"
            nested = docs / "nested"
            nested.mkdir(parents=True)
            (docs / "guide.md").write_text(
                "\n".join(
                    [
                        "# 🚀 Quick Start",
                        "",
                        "[Self anchor](#-quick-start)",
                        "[Nested directory](./nested/)",
                        "[Nested README anchor](./nested/#api-design)",
                        "[External skipped](https://example.com/missing#anchor)",
                    ]
                ),
                encoding="utf-8",
            )
            (nested / "README.md").write_text("# API Design\n", encoding="utf-8")

            result = subprocess.run(
                [sys.executable, str(SCRIPT), str(docs / "guide.md")],
                cwd=root,
                text=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                check=False,
            )

        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("checked 1 markdown file", result.stdout)

    def test_allowlist_suppresses_intentional_findings(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            docs = root / "docs"
            docs.mkdir()
            source = docs / "guide.md"
            source.write_text("[Known gap](./future.md)\n", encoding="utf-8")
            allowlist = root / "allowlist.txt"
            allowlist.write_text("docs/guide.md|./future.md\n", encoding="utf-8")

            result = subprocess.run(
                [
                    sys.executable,
                    str(SCRIPT),
                    "--allowlist",
                    str(allowlist),
                    str(source),
                ],
                cwd=root,
                text=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                check=False,
            )

        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_reference_style_links_validate_definitions_and_usages(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            docs = root / "docs"
            docs.mkdir()
            source = docs / "guide.md"
            source.write_text(
                "\n".join(
                    [
                        "# Guide",
                        "",
                        "[Valid reference][target-ref]",
                        "[Collapsed reference][]",
                        "[Missing reference][missing-ref]",
                        "[Bad target][bad-ref]",
                        "`Piece[8][8]`",
                        "`[a-zA-Z_][a-zA-Z0-9_]*`",
                        "",
                        "[target-ref]: ./target.md#deep-dive",
                        "[Collapsed reference]: ./target.md",
                        "[bad-ref]: ./missing.md",
                    ]
                ),
                encoding="utf-8",
            )
            (docs / "target.md").write_text(
                "\n".join(["# Target", "", "## Deep Dive", ""]),
                encoding="utf-8",
            )

            result = subprocess.run(
                [sys.executable, str(SCRIPT), str(source)],
                cwd=root,
                text=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                check=False,
            )

        self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
        self.assertIn("missing-reference", result.stdout)
        self.assertIn("[Missing reference][missing-ref]", result.stdout)
        self.assertIn("guide.md:5", result.stdout)
        self.assertIn("missing-file", result.stdout)
        self.assertIn("./missing.md", result.stdout)
        self.assertNotIn("[8][8]", result.stdout)
        self.assertNotIn("[a-zA-Z_][a-zA-Z0-9_]", result.stdout)
        self.assertNotIn("[Valid reference][target-ref]", result.stdout)
        self.assertNotIn("[Collapsed reference][]", result.stdout)

    def test_rejects_absolute_paths_and_symlink_escapes(self):
        with tempfile.TemporaryDirectory() as tmp, tempfile.TemporaryDirectory() as outside_tmp:
            root = Path(tmp)
            outside = Path(outside_tmp)
            (outside / "secret.md").write_text("# Secret\n", encoding="utf-8")
            docs = root / "docs"
            docs.mkdir()
            directory_with_readme = docs / "directory"
            directory_with_readme.mkdir()
            source = docs / "guide.md"
            direct_link_path = docs / "escape.md"
            readme_link_path = directory_with_readme / "README.md"
            try:
                direct_link_path.symlink_to(outside / "secret.md")
                readme_link_path.symlink_to(outside / "secret.md")
            except OSError as error:
                self.skipTest(f"symlink creation unavailable: {error}")
            source.write_text(
                "\n".join(
                    [
                        "[Absolute](/etc/passwd)",
                        "[Symlink escape](./escape.md#secret)",
                        "[Extensionless symlink fallback](./escape#secret)",
                        "[Directory README symlink escape](./directory/#secret)",
                    ]
                ),
                encoding="utf-8",
            )

            result = subprocess.run(
                [sys.executable, str(SCRIPT), str(source)],
                cwd=root,
                text=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                check=False,
            )

        self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
        self.assertIn("unsafe-path", result.stdout)
        self.assertIn("/etc/passwd", result.stdout)
        self.assertIn("escape.md#secret", result.stdout)
        self.assertIn("escape#secret", result.stdout)
        self.assertIn("directory/#secret", result.stdout)

    def test_duplicate_headings_use_github_style_suffixes(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            docs = root / "docs"
            docs.mkdir()
            (docs / "guide.md").write_text(
                "\n".join(["# Guide", "[Second API](./target.md#api-1)"]),
                encoding="utf-8",
            )
            (docs / "target.md").write_text(
                "\n".join(["# API", "## API", ""]),
                encoding="utf-8",
            )

            result = subprocess.run(
                [sys.executable, str(SCRIPT), str(docs / "guide.md")],
                cwd=root,
                text=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                check=False,
            )

        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_github_slugger_preserves_emoji_variation_selector_anchors(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            source = root / "README.md"
            source.write_text(
                "\n".join(
                    [
                        "# Index",
                        "",
                        "[Component Map](#️-system-design-components-map)",
                        "",
                        "## 🗺️ System Design Components Map",
                    ]
                ),
                encoding="utf-8",
            )

            result = subprocess.run(
                [sys.executable, str(SCRIPT), str(source)],
                cwd=root,
                text=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                check=False,
            )

        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def run_anchor_case(self, target_text, links):
        """Run the checker on a source file that links to anchors in target.md."""
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            docs = root / "docs"
            docs.mkdir()
            source = docs / "guide.md"
            source.write_text(
                "\n".join(["# Guide", ""] + ["[x](./target.md#%s)" % link for link in links]),
                encoding="utf-8",
            )
            (docs / "target.md").write_text(target_text, encoding="utf-8")
            return subprocess.run(
                [sys.executable, str(SCRIPT), str(source)],
                cwd=root,
                text=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                check=False,
            )

    def test_unicode_letter_headings_match_lowercase_anchors(self):
        result = self.run_anchor_case(
            "# Target\n\n## Caf\u00e9 \u00dcn\u00efcode\n\n## \u041f\u0440\u0438\u0432\u0435\u0442 \u043c\u0438\u0440\n"
            "\n## \u65e5\u672c\u8a9e \u306e \u898b\u51fa\u3057\n",
            ["caf\u00e9-\u00fcn\u00efcode", "\u043f\u0440\u0438\u0432\u0435\u0442-\u043c\u0438\u0440",
             "\u65e5\u672c\u8a9e-\u306e-\u898b\u51fa\u3057"],
        )
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_percent_encoded_and_mixed_case_fragments_resolve(self):
        result = self.run_anchor_case(
            "# Target\n\n## Caf\u00e9 Menu\n\n## API Notes\n",
            ["caf%C3%A9-menu", "CAF%C3%A9-MENU", "API-Notes", "api%2Dnotes"],
        )
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_punctuation_is_dropped_and_spaces_become_hyphens(self):
        result = self.run_anchor_case(
            "# Target\n\n## C++ & Go: Basics!\n\n## Q&A (FAQ)\n\n## Hello, World?\n\n## a.b.c v1.2\n",
            ["c--go-basics", "qa-faq", "hello-world", "abc-v12"],
        )
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_three_duplicate_headings_get_numbered_suffixes(self):
        result = self.run_anchor_case(
            "# Target\n\n## API\n\n## API\n\n## API\n",
            ["api", "api-1", "api-2"],
        )
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        missing = self.run_anchor_case("# Target\n\n## API\n\n## API\n", ["api-2"])
        self.assertEqual(missing.returncode, 1, missing.stdout + missing.stderr)
        self.assertIn("missing-anchor", missing.stdout)

    def test_headings_inside_code_fences_are_not_anchors(self):
        fence = "`" * 3
        result = self.run_anchor_case(
            "# Target\n\n%s\n## Hidden Heading\n%s\n\n## Real\n" % (fence, fence),
            ["hidden-heading"],
        )
        self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
        self.assertIn("missing-anchor", result.stdout)

    def test_link_text_in_heading_uses_visible_text_only(self):
        # GitHub builds the anchor from the visible text ("link-text-heading").
        result = self.run_anchor_case(
            "# Target\n\n## [Link text](http://example.com/x) heading\n",
            ["link-text-heading"],
        )
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_reference_and_image_links_in_heading_use_visible_text(self):
        result = self.run_anchor_case(
            "# Target\n\n## [Ref text][r] and ![alt](pic.png) end\n\n[r]: http://example.com\n",
            ["ref-text-and--end"],
        )
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_badge_link_in_heading_vanishes_from_the_anchor(self):
        # GitHub: "# Awesome React [![Awesome](badge.svg)](url)" has the anchor "awesome-react-".
        result = self.run_anchor_case(
            "# Target\n\n## Awesome React [![Awesome](badge.svg)](https://github.com/sindresorhus/awesome)\n",
            ["awesome-react-"],
        )
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_badge_url_does_not_leak_into_the_anchor(self):
        result = self.run_anchor_case(
            "# Target\n\n## Awesome React [![Awesome](badge.svg)](https://github.com/x/y)\n",
            ["awesome-react-awesomehttpsgithubcomxy"],
        )
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("missing-anchor", result.stdout)

    def test_decomposed_accent_is_kept_in_anchor(self):
        result = self.run_anchor_case("# Target\n\n## Cafe\u0301 menu\n", ["cafe\u0301-menu"])
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_combining_marks_are_kept_in_anchors(self):
        # GitHub keeps combining marks (Devanagari vowel signs, decomposed accents).
        result = self.run_anchor_case(
            "# Target\n\n## \u0928\u092e\u0938\u094d\u0924\u0947 \u0926\u0941\u0928\u093f\u092f\u093e\n",
            ["\u0928\u092e\u0938\u094d\u0924\u0947-\u0926\u0941\u0928\u093f\u092f\u093e"],
        )
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_root_scan_skips_and_explicit_input_rejects_temp_upload(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "README.md").write_text("# Root\n", encoding="utf-8")
            blocked_dir = root / "temp_upload"
            blocked_dir.mkdir()
            (blocked_dir / "payload.md").write_text("[Broken](./missing.md)\n", encoding="utf-8")

            root_result = subprocess.run(
                [sys.executable, str(SCRIPT)],
                cwd=root,
                text=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                check=False,
            )
            explicit_result = subprocess.run(
                [sys.executable, str(SCRIPT), str(blocked_dir / "payload.md")],
                cwd=root,
                text=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                check=False,
            )

        self.assertEqual(root_result.returncode, 0, root_result.stdout + root_result.stderr)
        self.assertIn("checked 1 markdown file", root_result.stdout)
        self.assertNotIn("missing.md", root_result.stdout)
        self.assertEqual(explicit_result.returncode, 2, explicit_result.stdout + explicit_result.stderr)
        self.assertIn("refusing to scan temp_upload", explicit_result.stderr)

    def test_rejects_links_into_temp_upload_before_anchor_read(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            docs = root / "docs"
            docs.mkdir()
            blocked_dir = root / "temp_upload"
            blocked_dir.mkdir()
            (blocked_dir / "payload.md").write_text("# Secret Anchor\n", encoding="utf-8")
            (docs / "guide.md").write_text(
                "[Blocked](../temp_upload/payload.md#secret-anchor)\n",
                encoding="utf-8",
            )

            result = subprocess.run(
                [sys.executable, str(SCRIPT), str(docs / "guide.md")],
                cwd=root,
                text=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                check=False,
            )

        self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
        self.assertIn("blocked-source-path", result.stdout)
        self.assertNotIn("missing-anchor", result.stdout)

    def test_reports_invalid_encoding_without_crashing(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            docs = root / "docs"
            docs.mkdir()
            (docs / "cp1252.md").write_bytes(
                b"# Title\n\nNorth-South traffic\x97entering.\n"
            )
            (docs / "valid.md").write_text(
                "\n".join(
                    [
                        "# Valid",
                        "",
                        "[Anchor in undecodable](./cp1252.md#title)",
                        "[Missing](./missing.md)",
                    ]
                ),
                encoding="utf-8",
            )

            result = subprocess.run(
                [sys.executable, str(SCRIPT), str(docs)],
                cwd=root,
                text=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                check=False,
            )

        self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
        self.assertEqual(result.stderr, "")
        self.assertIn("docs/cp1252.md:0: invalid-encoding:", result.stdout)
        self.assertIn("docs/valid.md:3: invalid-encoding: ./cp1252.md#title", result.stdout)
        self.assertIn("not valid UTF-8", result.stdout)
        self.assertIn("docs/valid.md:4: missing-file: ./missing.md", result.stdout)
        self.assertIn("checked 2 markdown files", result.stdout)


if __name__ == "__main__":
    unittest.main()
