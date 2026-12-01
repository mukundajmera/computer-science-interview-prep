from __future__ import annotations

import importlib.util
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
SCRIPT = REPO_ROOT / "scripts" / "check_terminology.py"

spec = importlib.util.spec_from_file_location("check_terminology", str(SCRIPT))
terminology = importlib.util.module_from_spec(spec)
sys.modules["check_terminology"] = terminology
spec.loader.exec_module(terminology)  # type: ignore[union-attr]


def write(root: Path, relative: str, text: str) -> None:
    path = root / relative
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def run_script(root: Path, *extra: str) -> subprocess.CompletedProcess:
    return subprocess.run(
        [sys.executable, "-B", str(SCRIPT), "--root", str(root)] + list(extra),
        text=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=False,
    )


def found(text: str):
    return [(f, c) for _n, f, c in terminology.scan(text)]


class ScanTest(unittest.TestCase):
    def test_canonical_spellings_are_clean(self) -> None:
        text = ("We run Kubernetes, PostgreSQL and Redis behind gRPC. OAuth tokens are JWT. "
                "The WebSocket layer, Node.js workers, GitHub Actions and the OpenAI API.\n")
        self.assertEqual(found(text), [])

    def test_wrong_spellings_are_flagged_with_the_canonical_form(self) -> None:
        cases = {
            "kubernetes": "Kubernetes", "Postgresql": "PostgreSQL", "Postgres SQL": "PostgreSQL",
            "Mongodb": "MongoDB", "Elastic Search": "Elasticsearch", "Rabbitmq": "RabbitMQ",
            "Zookeeper": "ZooKeeper", "GRPC": "gRPC", "Graphql": "GraphQL", "Oauth": "OAuth",
            "Web Socket": "WebSocket", "Github": "GitHub", "Javascript": "JavaScript",
            "Typescript": "TypeScript", "Nodejs": "Node.js", "Node JS": "Node.js",
            "Openai": "OpenAI", "Tensorflow": "TensorFlow", "Macos": "macOS", "Ios": "iOS",
        }
        for wrong, canon in cases.items():
            self.assertEqual(found("We use %s here.\n" % wrong), [(wrong, canon)], wrong)

    def test_every_term_has_a_working_pattern_for_its_canonical_form(self) -> None:
        for canon, pattern in terminology.COMPILED:
            self.assertTrue(pattern.search(canon), canon)

    def test_sentence_final_period_does_not_hide_a_match(self) -> None:
        self.assertEqual(found("We use kubernetes.\n"), [("kubernetes", "Kubernetes")])
        self.assertEqual(found("See kubernetes.io for more.\n"), [])

    def test_link_text_is_prose_and_is_checked(self) -> None:
        self.assertEqual(found("See [the kubernetes docs](https://example.com).\n"), [("kubernetes", "Kubernetes")])

    def test_plural_and_possessive_forms(self) -> None:
        self.assertEqual(found("Many websockets stay open.\n"), [("websockets", "WebSockets")])
        self.assertEqual(found("Many WebSockets stay open. Redis's keys.\n"), [])

    def test_code_links_urls_and_identifiers_are_skipped(self) -> None:
        text = (
            "Run `kubectl get pods` and `kubernetes` here.\n"
            "```python\nimport redis  # kubernetes mongodb\n```\n"
            "    ```sql\n    select 1 from postgresql;\n    ```\n"
            "See [docs](https://kubernetes.io/docs) and https://github.com/x/graphql.\n"
            "Package kubernetes-client, file graphql_schema.md, host mongodb.example.com, @oauth.\n"
            "<a href=\"https://example.com/oauth\">link</a>\n"
        )
        self.assertEqual(found(text), [])

    def test_prose_after_a_closed_fence_is_checked_and_line_numbers_are_right(self) -> None:
        text = "intro\n```\nkubernetes\n```\nafter kubernetes\n"
        self.assertEqual(terminology.scan(text), [(5, "kubernetes", "Kubernetes")])

    def test_longer_fence_is_not_closed_by_a_shorter_one(self) -> None:
        text = "````\n```\nkubernetes\n```\n````\nend\n"
        self.assertEqual(found(text), [])


class CliTest(unittest.TestCase):
    def test_advisory_exit_zero_and_summary(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            write(root, "a.md", "We use kubernetes and Redis.\n")
            write(root, "b.md", "Clean prose about Kubernetes.\n")
            result = run_script(root)
            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertIn("TERM a.md:1: 'kubernetes' should be 'Kubernetes'", result.stdout)
            self.assertIn("terminology: checked 2 files, 1 findings in 1 files (Kubernetes=1)", result.stdout)

    def test_strict_exits_one_on_finding_and_zero_when_clean(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            write(root, "a.md", "Use Github.\n")
            self.assertEqual(run_script(root, "--strict").returncode, 1)
            write(root, "a.md", "Use GitHub.\n")
            self.assertEqual(run_script(root, "--strict").returncode, 0)

    def test_allowlist_excuses_a_file_and_reports_stale_entries(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            write(root, "a.md", "Use Github.\n")
            allow = root / "allow.txt"
            allow.write_text("a.md | quoted original\ngone.md | removed\n", encoding="utf-8")
            result = run_script(root, "--strict", "--allowlist", str(allow))
            self.assertEqual(result.returncode, 0, result.stdout)
            self.assertIn("1 findings allowlisted", result.stdout)
            self.assertIn("STALE-ALLOW gone.md", result.stdout)

    def test_unreadable_allowlist_exits_two(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            result = run_script(Path(tmp), "--allowlist", str(Path(tmp) / "absent.txt"))
            self.assertEqual(result.returncode, 2)
            self.assertIn("cannot read allowlist", result.stderr)

    def test_undecodable_allowlist_exits_two(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            allow = Path(tmp) / "allow.txt"
            allow.write_bytes(b"\xff\xfe\x00bad\n")
            result = run_script(Path(tmp), "--allowlist", str(allow))
            self.assertEqual(result.returncode, 2)
            self.assertIn("cannot read allowlist", result.stderr)

    def test_directory_named_like_markdown_is_skipped(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "weird.md").mkdir()
            write(root, "ok.md", "Fine.\n")
            result = run_script(root)
            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertIn("checked 1 files", result.stdout)

    def test_missing_root_exits_two(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            result = run_script(Path(tmp) / "absent")
            self.assertEqual(result.returncode, 2)
            self.assertIn("not a directory", result.stderr)

    def test_backlog_node_modules_and_hidden_folders_are_skipped(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            write(root, "docs/backlog/x.md", "Use Github.\n")
            write(root, "node_modules/p/README.md", "Use Github.\n")
            write(root, ".hidden/x.md", "Use Github.\n")
            write(root, ".github/CONTRIBUTING.md", "Use Github.\n")
            result = run_script(root)
            self.assertIn("TERM .github/CONTRIBUTING.md:1", result.stdout)
            self.assertIn("checked 1 files, 1 findings", result.stdout)

    def test_real_repo_runs_and_is_advisory(self) -> None:
        result = run_script(REPO_ROOT)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertRegex(result.stdout.splitlines()[-1], r"^terminology: checked \d+ files, \d+ findings")


if __name__ == "__main__":
    unittest.main()
