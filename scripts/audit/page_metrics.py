"""Measure content and navigation signals in a Next.js static export."""

import argparse
from html.parser import HTMLParser
import json
from pathlib import Path
import re
import subprocess
from typing import Dict, List


FLIGHT_SCRIPT_PATTERN = re.compile(r"<script>self\.__next_f\.push[\s\S]*?</script>", re.I)
RAW_MATH_PATTERN = re.compile(r"\$\$[^$\n]+?\$\$|(?<!\$)\$[^$\n]+?\$(?!\$)")
LEVEL_NAMES = {"beginner", "intermediate", "advanced", "easy", "medium", "hard"}


class PageMetricsParser(HTMLParser):
    """Collect the requested page metrics while excluding markup and code from math."""

    def __init__(self) -> None:
        super().__init__(convert_charrefs=True)
        self.title_parts: List[str] = []
        self.main_parts: List[str] = []
        self.math_parts: List[str] = []
        self.h1_count = 0
        self.has_prev = False
        self.has_next = False
        self.level_badges = 0
        self.katex_present = False
        self.github_link_count = 0
        self._stack: List[str] = []
        self._title_depth = 0
        self._main_depth = 0
        self._code_depth = 0
        self._badge_depths: List[int] = []
        self._badge_parts: List[List[str]] = []

    def handle_starttag(self, tag: str, attrs: list) -> None:
        attributes = dict(attrs)
        classes = attributes.get("class", "").lower().split()
        depth = len(self._stack)
        self._stack.append(tag)
        if tag == "title":
            self._title_depth = len(self._stack)
        if tag == "main":
            self._main_depth += 1
        if tag in ("code", "pre"):
            self._code_depth += 1
        if tag == "h1":
            self.h1_count += 1
        rel = attributes.get("rel", "").lower().split()
        self.has_prev = self.has_prev or (tag == "a" and "prev" in rel)
        self.has_next = self.has_next or (tag == "a" and "next" in rel)
        href = attributes.get("href", "").lower()
        if "github.com/" in href:
            self.github_link_count += 1
        if "katex" in classes:
            self.katex_present = True
        if "badge" in classes or "level" in classes or "difficulty" in classes:
            self._badge_depths.append(depth + 1)
            self._badge_parts.append([])

    def handle_endtag(self, tag: str) -> None:
        if tag == "title":
            self._title_depth = 0
        if tag == "main" and self._main_depth:
            self._main_depth -= 1
        if tag in ("code", "pre") and self._code_depth:
            self._code_depth -= 1
        while self._badge_depths and self._badge_depths[-1] == len(self._stack):
            text = " ".join(self._badge_parts.pop()).strip().lower()
            if text in LEVEL_NAMES:
                self.level_badges += 1
            self._badge_depths.pop()
        if self._stack:
            self._stack.pop()

    def handle_data(self, data: str) -> None:
        if self._title_depth:
            self.title_parts.append(data)
        if self._main_depth:
            self.main_parts.append(data)
            if not self._code_depth:
                self.math_parts.append(data)
        for parts in self._badge_parts:
            parts.append(data)

    def metrics(self) -> Dict[str, object]:
        main_text = " ".join(self.main_parts)
        math_text = "\n".join(self.math_parts)
        return {
            "title": " ".join(" ".join(self.title_parts).split()),
            "h1_count": self.h1_count,
            "words_in_main": len(main_text.split()),
            "has_prev": self.has_prev,
            "has_next": self.has_next,
            "level_badges": self.level_badges,
            "says_coming_soon": "coming soon" in main_text.lower(),
            "raw_math": len(RAW_MATH_PATTERN.findall(math_text)),
            "katex_present": self.katex_present,
            "raw_markdown_headings": len(re.findall(r"(?m)^\s{0,3}#{1,6}\s+", math_text)),
            "github_link_count": self.github_link_count,
        }


def parse_html(source: str) -> Dict[str, object]:
    """Parse one exported page after removing Next.js flight-data scripts."""
    parser = PageMetricsParser()
    parser.feed(FLIGHT_SCRIPT_PATTERN.sub("", source))
    parser.close()
    return parser.metrics()


def collect_routes(out_dir: Path) -> Dict[str, Dict[str, object]]:
    """Return metrics for all exported index pages, excluding Pagefind assets."""
    routes: Dict[str, Dict[str, object]] = {}
    for page in sorted(out_dir.rglob("index.html")):
        if "pagefind" in page.relative_to(out_dir).parts:
            continue
        relative = page.relative_to(out_dir).as_posix()
        route = "/" if relative == "index.html" else "/" + relative[:-len("/index.html")]
        routes[route] = parse_html(page.read_text(encoding="utf-8"))
    return routes


def main() -> int:
    """Write a SHA-stamped JSON snapshot and report the route count."""
    argument_parser = argparse.ArgumentParser(description=__doc__)
    argument_parser.add_argument("--out", required=True, type=Path)
    args = argument_parser.parse_args()
    repo_root = Path(__file__).resolve().parents[2]
    out_dir = repo_root / "apps" / "portal" / "out"
    if not out_dir.is_dir():
        argument_parser.error("static export not found at apps/portal/out")
    sha = subprocess.check_output(
        ["git", "rev-parse", "HEAD"], cwd=str(repo_root), universal_newlines=True
    ).strip()
    payload = {"git_sha": sha, "routes": collect_routes(out_dir)}
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(payload, indent=2, sort_keys=True) + "\n", encoding="utf-8")
    print("Routes measured: {}".format(len(payload["routes"])))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
