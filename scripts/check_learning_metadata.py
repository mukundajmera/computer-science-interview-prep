#!/usr/bin/env python3
"""Validate optional learning-metadata frontmatter on content pages.

Schema (resources/LEARNING-METADATA.md): minutes (positive int),
difficulty (1..3), prerequisites (repo-relative markdown paths that must
exist), tags (list of strings). Pages without frontmatter are skipped.
Also checks the prerequisite graph for cycles. Python 3.8-safe, stdlib only.
"""
import os
import sys

ROOTS = [
    "00-theory", "01-design-patterns", "02-lld-projects", "03-hld-concepts",
    "04-hld-projects", "05-coding-problems", "06-genai-systems",
    "case-studies",
]
KNOWN = ("minutes", "difficulty", "prerequisites", "tags")


def parse_frontmatter(text):
    lines = text.split("\n")
    if not lines or lines[0].strip() != "---":
        return None
    end = -1
    for i in range(1, len(lines)):
        if lines[i].strip() == "---":
            end = i
            break
    if end == -1:
        return None
    meta = {}
    current = None
    for line in lines[1:end]:
        stripped = line.strip()
        if stripped.startswith("- ") and current in ("prerequisites", "tags"):
            meta[current].append(stripped[2:].strip())
            continue
        if ":" in line and not line.startswith((" ", "\t")):
            key, _, value = line.partition(":")
            key = key.strip()
            value = value.strip()
            if key not in KNOWN:
                current = None
                continue
            if key in ("prerequisites", "tags"):
                if value == "":
                    meta[key] = []
                elif value.startswith("["):
                    meta[key] = [v.strip() for v in value.strip("[]").split(",") if v.strip()]
                else:
                    meta[key] = [value]
                current = key
            else:
                meta[key] = value
                current = None
        else:
            current = None
    return meta if any(k in meta for k in KNOWN) else None


def main():
    repo = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    findings = []
    graph = {}
    for root in ROOTS:
        base = os.path.join(repo, root)
        if not os.path.isdir(base):
            continue
        for dirpath, dirnames, filenames in os.walk(base):
            dirnames[:] = [d for d in dirnames if not d.startswith(".")]
            for name in filenames:
                if not name.endswith(".md"):
                    continue
                full = os.path.join(dirpath, name)
                rel = os.path.relpath(full, repo).replace(os.sep, "/")
                with open(full, encoding="utf-8") as fh:
                    meta = parse_frontmatter(fh.read())
                if not meta:
                    continue
                if "minutes" in meta:
                    try:
                        if int(meta["minutes"]) <= 0:
                            raise ValueError
                    except ValueError:
                        findings.append("%s: minutes must be a positive int" % rel)
                if "difficulty" in meta:
                    if meta["difficulty"] not in ("1", "2", "3"):
                        findings.append("%s: difficulty must be 1, 2 or 3" % rel)
                for pre in meta.get("prerequisites", []):
                    if pre.startswith("/") or ".." in pre.split("/"):
                        findings.append("%s: bad prerequisite path: %s" % (rel, pre))
                    elif not os.path.exists(os.path.join(repo, pre)):
                        findings.append("%s: prerequisite does not exist: %s" % (rel, pre))
                graph[rel] = list(meta.get("prerequisites", []))

    state = {}

    def visit(node, stack):
        if state.get(node) == "done":
            return
        if state.get(node) == "visiting":
            findings.append("cycle in prerequisites: %s" % " -> ".join(stack))
            return
        state[node] = "visiting"
        for nxt in graph.get(node, []):
            if nxt in graph:
                visit(nxt, stack + [nxt])
        state[node] = "done"

    for node in graph:
        visit(node, [node])

    pages = len(graph)
    print("checked %d page(s) with learning metadata" % pages)
    if findings:
        for f in findings:
            print("FAIL", f)
        print("learning-metadata: FAIL (%d finding(s))" % len(findings))
        return 1
    print("learning-metadata: PASS")
    return 0


if __name__ == "__main__":
    sys.exit(main())
