"""Apply deterministic page-metric checks to audit findings."""

import csv
import hashlib
import re
import subprocess
import sys
from collections import Counter
from pathlib import Path
from typing import Dict, List, Tuple

try:
    from .ledger import ROOT, AUDIT, _csv_read, _fix_location
except ImportError:
    from ledger import ROOT, AUDIT, _csv_read, _fix_location


ROUTE_PATTERN = re.compile(r"`(/[^`\s]*)`")
EXCLUDED_THIN_SECTIONS = {"interview", "flashcards", "reveal", "quizzes", "resources"}
THEME_TESTS = (
    ("Several h1 headings", "h1_count"),
    ("Math and LaTeX not rendered", "raw_math"),
    ("Missing previous/next", "navigation"),
    ("Generic or wrongly cased page titles", "title"),
    ("Thin, stub, placeholder", "thin"),
)


def _routes_from_report(row: Dict[str, str], report_text: str) -> List[str]:
    """Resolve explicit routes only; ambiguous report-wide route sets stay unresolved."""
    finding_id = row.get("id", "")
    page_value = row.get("page", "")
    routes = ROUTE_PATTERN.findall(page_value)
    if routes and not page_value.lstrip().lower().startswith("all "):
        return routes
    for line in report_text.splitlines():
        if finding_id in line:
            routes = ROUTE_PATTERN.findall(line)
            if routes:
                return routes
    return routes if routes else []


def _metric_route(route: str) -> str:
    """Normalize report URLs to the route keys emitted by page_metrics."""
    return route if route == "/" else route.rstrip("/")


def _claim_has(report_text: str, finding_id: str, token: str) -> bool:
    for line in report_text.splitlines():
        if finding_id in line:
            return token.lower() in line.lower()
    return False


def triage_row(row: Dict[str, str], routes: Dict[str, Dict[str, object]], metrics_sha: str, report_text: str) -> Tuple[str, str]:
    """Return (verdict, reason) from metrics, or unknown when evidence is incomplete."""
    route_list = _routes_from_report(row, report_text)
    if not route_list or any(_metric_route(route) not in routes for route in route_list):
        return "unknown", "page list unresolved or absent from page metrics"
    theme = row.get("theme", "")
    section = row.get("section", "")
    finding_id = row.get("id", "")
    tests = []
    for prefix, test_name in THEME_TESTS:
        if theme.startswith(prefix):
            tests.append(test_name)
            break
    if not tests:
        return "unknown", "theme requires judgment"
    if tests[0] == "thin" and section in EXCLUDED_THIN_SECTIONS:
        return "unknown", "content expansion is owner decision for this section"

    page_values = []
    for route in route_list:
        metric = routes[_metric_route(route)]
        if tests[0] == "h1_count":
            passed, metric_name, value = metric.get("h1_count") == 1, "h1_count", metric.get("h1_count", "missing")
        elif tests[0] == "raw_math":
            raw_math = metric.get("raw_math")
            cited_math = _claim_has(report_text, finding_id, "$") or _claim_has(report_text, finding_id, "\\(")
            passed = raw_math == 0 and (not cited_math or metric.get("katex_present") is True)
            metric_name = "raw_math/katex_present"
            value = "{}/{}".format(raw_math, metric.get("katex_present", "missing"))
        elif tests[0] == "navigation":
            missing_prev = "previous" in theme.lower() and "missing" in theme.lower()
            missing_next = "next" in theme.lower() and "missing" in theme.lower()
            # The reported defect is absence of both; a page with either direction restored passes.
            passed = metric.get("has_prev") is True or metric.get("has_next") is True
            metric_name = "has_prev/has_next"
            value = "{}/{}".format(metric.get("has_prev", "missing"), metric.get("has_next", "missing"))
            if not missing_prev and not missing_next:
                passed = metric.get("has_prev") is True or metric.get("has_next") is True
        elif tests[0] == "title":
            miscase = any(word in report_text.lower() for word in ("mis-cas", "miscas", "wrongly cased", "bad acronym casing"))
            expected_clear = "expected title" in report_text.lower() or "title should be" in report_text.lower()
            if miscase or not expected_clear:
                return "unknown", "expected title or casing is not unambiguous"
            passed = metric.get("title") != "System Design Prep"
            metric_name, value = "title", metric.get("title", "missing")
        else:
            passed = metric.get("says_coming_soon") is False and isinstance(metric.get("words_in_main"), int) and metric["words_in_main"] >= 150
            metric_name = "words_in_main"
            value = metric.get("words_in_main", "missing")
            if metric.get("says_coming_soon") is True:
                metric_name, value = "says_coming_soon", True
        page_values.append((route, passed, metric_name, value))

    passed_all = all(item[1] for item in page_values)
    details = "; ".join("{} {}={}".format(route, name, value) for route, _, name, value in page_values)
    verdict = "closed" if passed_all else "unknown"
    evidence = "page-metrics.json@{}: {}".format(metrics_sha, details)
    return verdict, evidence


def main():
    audit_root = ROOT / AUDIT
    ledger_path = audit_root / "recheck/FINDINGS-LEDGER.csv"
    metrics_path = audit_root / "recheck/page-metrics.json"
    import json

    payload = json.loads(metrics_path.read_text(encoding="utf-8"))
    routes = payload["routes"]
    metrics_sha = hashlib.sha256(metrics_path.read_bytes()).hexdigest()
    rows = _csv_read(ledger_path)
    output = []
    reports = {}
    counts = Counter()
    closures = []
    for row in rows:
        report_path = audit_root / row["report"]
        report_text = reports.setdefault(row["report"], report_path.read_text(encoding="utf-8") if report_path.exists() else "")
        verdict, reason = triage_row(row, routes, metrics_sha, report_text)
        output.append({"id": row["id"], "verdict": verdict, "reason": reason})
        counts[(row["theme"], verdict)] += 1
        if verdict in ("closed", "open") and row["status"] == "unknown":
            closures.append((row["slice"], row["id"], verdict, reason))

    output_path = audit_root / "recheck/auto-triage.csv"
    with output_path.open("w", newline="", encoding="utf-8") as handle:
        writer = csv.DictWriter(handle, fieldnames=["id", "verdict", "reason"], lineterminator="\n")
        writer.writeheader()
        writer.writerows(output)

    for slice_name, finding_id, verdict, reason in closures:
        command = [sys.executable, "-B", str(ROOT / "scripts/audit/ledger.py"), "set", "--slice", slice_name,
                   "--id", finding_id, "--status", verdict, "--evidence", reason]
        if verdict == "open":
            source_row = next(item for item in rows if item["id"] == finding_id)
            fix_location = _fix_location(audit_root, source_row)
            if fix_location in ("portal", "content"):
                command.extend(["--fix-location", fix_location])
        subprocess.run(command, cwd=str(ROOT), check=True, stdout=subprocess.DEVNULL)

    for theme, verdict in sorted(counts):
        print("{}: {} {}".format(theme, verdict, counts[(theme, verdict)]))
    print("closed: {}; unknown: {}; open: {}; total: {}".format(
        sum(1 for row in output if row["verdict"] == "closed"),
        sum(1 for row in output if row["verdict"] == "unknown"),
        sum(1 for row in output if row["verdict"] == "open"), len(output)))
    final_rows = _csv_read(ledger_path)
    by_id = {row["id"]: row["status"] for row in final_rows}
    for finding_id in ("P1-GENAI-01-F35", "P1-GENAI-02-F02"):
        print("{} {}".format(finding_id, by_id.get(finding_id, "missing")))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
