#!/usr/bin/env python3
"""Re-probe URLs listed in the site audit evidence."""

import csv
import datetime
import re
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path
from typing import Dict, List
from urllib.parse import urlparse


ROOT = Path(__file__).resolve().parents[2]
INPUT_PATH = ROOT / "docs/audit/site-audit-2026-12-05/evidence/links.csv"
OUTPUT_PATH = ROOT / "docs/audit/site-audit-2026-12-05/recheck/links-2026-12.csv"
TIMEOUT_SECONDS = 20
MIN_REQUEST_INTERVAL = 0.5
USER_AGENT = "Mozilla/5.0 (compatible; SiteAuditLinkCheck/1.0)"


def _source_urls(root: Path) -> set:
    """Collect absolute HTTP(S) URLs present in Markdown source files."""
    found = set()
    for path in root.rglob("*.md"):
        if ".git" in path.parts:
            continue
        try:
            content = path.read_text(encoding="utf-8")
        except (OSError, UnicodeError):
            continue
        found.update(
            match.group(0).rstrip(".,);]")
            for match in re.finditer(r"https?://[^\s<>\"']+", content)
        )
    return found


def _classify(status: str) -> str:
    """Map an HTTP status or transport result to the audit vocabulary."""
    try:
        code = int(status)
    except (TypeError, ValueError):
        return "error"
    if code in (404, 410):
        return "dead"
    if code in (403, 429):
        return "blocked"
    if 200 <= code < 400:
        return "ok"
    return "error"


def _request(url: str, method: str, last_request: Dict[str, float]) -> str:
    """Make one polite request and return its HTTP code or an error label."""
    host = (urlparse(url).hostname or "").lower()
    now = time.monotonic()
    wait_for = MIN_REQUEST_INTERVAL - (now - last_request.get(host, now))
    if wait_for > 0:
        time.sleep(wait_for)
    last_request[host] = time.monotonic()
    request = urllib.request.Request(
        url, method=method, headers={"User-Agent": USER_AGENT}
    )
    try:
        with urllib.request.urlopen(request, timeout=TIMEOUT_SECONDS) as response:
            return str(response.getcode())
    except urllib.error.HTTPError as error:
        return str(error.code)
    except (urllib.error.URLError, TimeoutError, OSError) as error:
        reason = getattr(error, "reason", error)
        return "error: {}".format(reason.__class__.__name__)


def _read_unique_urls(path: Path) -> List[str]:
    with path.open(encoding="utf-8", newline="") as source:
        return sorted({row["link"].strip() for row in csv.DictReader(source) if row.get("link")})


def check_links(root: Path = ROOT) -> List[Dict[str, str]]:
    """Check each unique audit URL once and return output rows."""
    input_path = root / INPUT_PATH.relative_to(ROOT)
    urls = _read_unique_urls(input_path)
    source_urls = _source_urls(root)
    last_request: Dict[str, float] = {}
    checked_at = datetime.datetime.now(datetime.timezone.utc).replace(microsecond=0).isoformat()
    rows = []
    for url in urls:
        if url not in source_urls:
            rows.append({
                "url": url,
                "status": "removed-from-source",
                "class": "removed-from-source",
                "head_status": "",
                "get_status": "",
                "checked_at": checked_at,
            })
            continue
        head_status = _request(url, "HEAD", last_request)
        get_status = _request(url, "GET", last_request)
        status = get_status if not get_status.startswith("error:") else head_status
        rows.append({
            "url": url,
            "status": status,
            "class": _classify(status),
            "head_status": head_status,
            "get_status": get_status,
            "checked_at": checked_at,
        })
    return rows


def main() -> int:
    """Write the current URL probe results to the task output CSV."""
    try:
        rows = check_links()
        OUTPUT_PATH.parent.mkdir(parents=True, exist_ok=True)
        with OUTPUT_PATH.open("w", encoding="utf-8", newline="") as output:
            writer = csv.DictWriter(
                output,
                fieldnames=["url", "status", "class", "head_status", "get_status", "checked_at"],
            )
            writer.writeheader()
            writer.writerows(rows)
    except (OSError, KeyError, csv.Error) as error:
        print("link check failed: {}".format(error), file=sys.stderr)
        return 1
    print("Wrote {} unique URL results to {}".format(len(rows), OUTPUT_PATH.relative_to(ROOT)))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
