"""Build and maintain the exact-once site-audit finding ledger."""
import argparse
import csv
import re
import sys
from collections import Counter
from pathlib import Path

try:
    from .coverage import SLICES
except ImportError:
    from coverage import SLICES

ROOT = Path(__file__).resolve().parents[2]
AUDIT = Path("docs/audit/site-audit-2026-12-05")
INDEX_FIELDS = ["rank", "severity", "theme", "id", "section", "report", "page", "check"]
LEDGER_FIELDS = ["id", "severity", "theme", "section", "report", "page", "slice", "status", "evidence", "fix_location"]
SLICE_FIELDS = ["id", "status", "evidence", "fix_location"]
STATUSES = {"unknown", "closed", "open", "blocked-owner", "not-reproducible"}


def _csv_read(path):
    with path.open(newline="", encoding="utf-8") as handle:
        return list(csv.DictReader(handle))


def _csv_write(path, fields, rows):
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", newline="", encoding="utf-8") as handle:
        writer = csv.DictWriter(handle, fieldnames=fields, lineterminator="\n")
        writer.writeheader()
        writer.writerows(rows)


def _slice_for(row):
    finding_id = row["id"]
    section = row["section"]
    report = row["report"].rsplit("/", 1)[-1][:-3].rstrip(".")
    number_match = re.search(r"-F(\d+)$", finding_id)
    number = int(number_match.group(1)) if number_match else None
    for key, configured_section, reports, severity, number_range, owns_new in SLICES:
        if configured_section != section:
            continue
        if finding_id.startswith("P2-") and "-N" in finding_id:
            if not owns_new:
                continue
            p1_report = report.replace("P2-", "P1-", 1)
            if p1_report not in reports:
                continue
        elif report.replace("P2-", "P1-", 1) not in reports:
            continue
        if severity and row["severity"] != severity:
            continue
        if number_range and "-N" not in finding_id and (number is None or not number_range[0] <= number <= number_range[1]):
            continue
        return key
    return None


def _fix_location(audit_dir, row):
    section = row["section"]
    report_path = audit_dir / section / (row["report"].rsplit("/", 1)[-1] + ".md")
    if not report_path.exists():
        return "content"
    text = report_path.read_text(encoding="utf-8")
    finding_id = row["id"]
    # The finding row is the most precise source; P2 New findings carry their own fix.
    active = False
    for line in text.splitlines():
        if finding_id in line:
            active = True
        if active:
            if "apps/portal/src/" in line:
                return "portal"
            if line.startswith("|") and finding_id not in line and active:
                break
    return "content"


def _parse_new_findings(audit_dir):
    rows = []
    for path in sorted(audit_dir.glob("*/P2-*.md")):
        text = path.read_text(encoding="utf-8")
        in_table = False
        for line in text.splitlines():
            if line.strip() == "## New findings":
                in_table = True
                continue
            if in_table and line.startswith("## "):
                break
            if in_table and re.match(r"^\|\s*P2-[A-Z0-9-]+-N\d+\s*\|", line):
                cells = [cell.strip() for cell in line.strip().strip("|").split("|")]
                if len(cells) >= 5:
                    finding_id, page = cells[0], cells[1]
                    severity_index = 3 if len(cells) >= 6 else 2
                    severity = cells[severity_index]
                    if severity not in ("P0", "P1", "P2"):
                        severity = "P2"
                    evidence = cells[severity_index + 1] if len(cells) > severity_index + 1 else ""
                    fix = cells[severity_index + 2] if len(cells) > severity_index + 2 else ""
                    check = cells[2] if len(cells) > 2 else ""
                    rows.append({"id": finding_id, "severity": severity, "theme": "Phase 2 new finding", "section": path.parent.name,
                                 "report": path.name, "page": page, "check": check, "evidence": evidence, "fix": fix})
    return rows


def _parse_f23(audit_dir):
    path = audit_dir / "genai/P1-GENAI-03.md"
    for line in path.read_text(encoding="utf-8").splitlines():
        match = re.match(r"\|\s*(P1-GENAI-03-F23)\s*\|\s*(.*?)\s*\|\s*\d+\s*\|\s*(P[0-2])\s*\|\s*(.*?)\s*\|\s*(.*?)\s*\|", line)
        if match:
            finding_id, page, severity, evidence, fix = match.groups()
            return {"rank": "", "severity": severity, "theme": "Level hard-coded per section and wrong for many pages", "id": finding_id,
                    "section": "genai", "report": "genai/P1-GENAI-03.md", "page": page, "check": "4", "fix": fix}
    raise ValueError("P1-GENAI-03-F23 was not found")


def init_ledger(root=ROOT):
    audit_dir = root / AUDIT
    indexed = _csv_read(audit_dir / "FINDINGS-INDEX.csv")
    rows = [{key: item.get(key, "") for key in LEDGER_FIELDS[:6]} for item in indexed]
    f23_path = audit_dir / "genai/P1-GENAI-03.md"
    if f23_path.exists():
        f23 = _parse_f23(audit_dir)
        rows.append({key: f23.get(key, "") for key in LEDGER_FIELDS[:6]})
    for item in _parse_new_findings(audit_dir):
        rows.append({key: item.get(key, "") for key in LEDGER_FIELDS[:6]})
    for row in rows:
        row["slice"] = _slice_for(row) or ""
        row["status"] = "unknown"
        row["evidence"] = ""
        row["fix_location"] = ""
    ledger_path = audit_dir / "recheck/FINDINGS-LEDGER.csv"
    _csv_write(ledger_path, LEDGER_FIELDS, rows)
    for key, _, _, _, _, _ in SLICES:
        chosen = [{field: row[field] for field in SLICE_FIELDS} for row in rows if row["slice"] == key]
        _csv_write(audit_dir / "recheck/slices/{}.csv".format(key), SLICE_FIELDS, chosen)
    return rows


def _read_ledger(root=ROOT):
    return _csv_read(root / AUDIT / "recheck/FINDINGS-LEDGER.csv")


def _sync_slice(root, key, ledger_rows):
    members = {row["id"]: row for row in ledger_rows if row["slice"] == key}
    _csv_write(root / AUDIT / "recheck/slices/{}.csv".format(key), SLICE_FIELDS,
               [{field: row[field] for field in SLICE_FIELDS} for row in members.values()])


def validate(root=ROOT):
    rows = _read_ledger(root)
    ids = [row["id"] for row in rows]
    duplicates = len(ids) - len(set(ids))
    by_id = {row["id"]: row for row in rows}
    assignments = Counter()
    slice_files = list((root / AUDIT / "recheck/slices").glob("*.csv"))
    for path in slice_files:
        for item in _csv_read(path):
            assignments[item["id"]] += 1
            expected = by_id.get(item["id"])
            if expected is None or any(item[field] != expected[field] for field in SLICE_FIELDS) or expected["slice"] != path.stem:
                raise ValueError("slice file inconsistent: {}:{}".format(path.name, item["id"]))
    unassigned = sum(1 for row in rows if assignments[row["id"]] != 1 or not row["slice"])
    expected_rows = 1044 if root == ROOT else len(rows)
    expected_slices = 57 if root == ROOT else len(SLICES)
    if len(rows) != expected_rows or duplicates or unassigned or len(slice_files) != expected_slices:
        raise ValueError("ledger coverage invalid: {} findings, {} slices, {} unassigned, {} duplicates".format(len(rows), len(slice_files), unassigned, duplicates))
    for row in rows:
        if row["status"] == "open" and row["fix_location"] not in ("portal", "content"):
            raise ValueError("open finding missing fix_location: {}".format(row["id"]))
    return "{} findings, {} slices, {} unassigned, {} duplicates".format(len(rows), len(slice_files), unassigned, duplicates)


def set_row(root, key, finding_id, status, evidence, fix_location=None):
    if status not in STATUSES - {"unknown"}:
        raise ValueError("unsupported status")
    if status == "closed" and not evidence.strip():
        raise ValueError("closed requires evidence")
    if status == "open" and fix_location not in ("portal", "content"):
        raise ValueError("open requires --fix-location portal|content")
    rows = _read_ledger(root)
    found = False
    for row in rows:
        if row["id"] == finding_id and row["slice"] == key:
            row.update(status=status, evidence=evidence, fix_location=fix_location or "")
            found = True
            break
    if not found:
        raise ValueError("finding is not in slice: {}".format(finding_id))
    _csv_write(root / AUDIT / "recheck/FINDINGS-LEDGER.csv", LEDGER_FIELDS, rows)
    _sync_slice(root, key, rows)


def select_open(root, section="all", fix_location=None):
    rows = _read_ledger(root)
    live = {}
    for path in (root / AUDIT / "recheck/slices").glob("*.csv"):
        live.update((item["id"], item) for item in _csv_read(path))
    ranks = {row["id"]: int(row["rank"]) for row in _csv_read(root / AUDIT / "FINDINGS-INDEX.csv")}
    candidates = []
    for row in rows:
        current = live.get(row["id"])
        if not current or current["status"] != "open":
            continue
        if section != "all" and row["section"] != section:
            continue
        if fix_location and current["fix_location"] != fix_location:
            continue
        candidates.append(row)
    return [r["id"] for r in sorted(candidates, key=lambda item: ranks.get(item["id"], 10**9))]


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    init_parser = sub.add_parser("init")
    init_parser.add_argument("--root", type=Path, default=ROOT)
    rows_parser = sub.add_parser("rows")
    rows_parser.add_argument("--slice", required=True)
    rows_parser.add_argument("--status")
    rows_parser.add_argument("--count", action="store_true")
    set_parser = sub.add_parser("set")
    set_parser.add_argument("--slice", required=True)
    set_parser.add_argument("--id", required=True)
    set_parser.add_argument("--status", required=True)
    set_parser.add_argument("--evidence", required=True)
    set_parser.add_argument("--fix-location", choices=("portal", "content"))
    valid_parser = sub.add_parser("validate")
    merge_parser = sub.add_parser("merge")
    merge_parser.add_argument("--out", required=True)
    select_parser = sub.add_parser("select-open")
    select_parser.add_argument("--section", required=True)
    select_parser.add_argument("--fix-location", choices=("portal", "content"))
    args = parser.parse_args(argv)
    try:
        if args.command == "init":
            rows = init_ledger(args.root)
            print("Initialized {} findings across {} slices".format(len(rows), len(SLICES)))
        elif args.command == "validate":
            print(validate())
        elif args.command == "rows":
            found = [r for r in _read_ledger(ROOT) if r["slice"] == args.slice and (not args.status or r["status"] == args.status)]
            if args.count:
                print(len(found))
            else:
                for row in found:
                    print("{}\t{}\t{}\t{}".format(row["id"], row["status"], row["evidence"], row["fix_location"]))
        elif args.command == "set":
            set_row(ROOT, args.slice, args.id, args.status, args.evidence, args.fix_location)
            print("{} {}".format(args.id, args.status))
        elif args.command == "merge":
            rows = _read_ledger(ROOT)
            if any(row["status"] == "unknown" for row in rows):
                raise ValueError("cannot merge while unknown findings remain")
            output = Path(args.out)
            if not output.is_absolute():
                output = (ROOT / AUDIT / output) if str(output).startswith("recheck/") else (ROOT / output)
            _csv_write(output, LEDGER_FIELDS, rows)
            print("Merged {} findings, 0 unknown".format(len(rows)))
        elif args.command == "select-open":
            for finding_id in select_open(ROOT, args.section, args.fix_location):
                print(finding_id)
    except (OSError, ValueError) as exc:
        print(str(exc), file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
