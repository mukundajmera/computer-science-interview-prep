#!/usr/bin/env python3
"""Write a lane-runner task file that asks for a JUnit 5 test of one untested Java class.

Usage: make_test_task.py <java source path relative to repo root> <queue file name> [--min-tests N]

The brief is written for a weak model: exact file, exact steps, exact limits, no guessing.
The check compiles every source of the same version folder together with the new test and
requires at least N tests successful and none failed.
"""
import argparse
import json
import os
import sys

JUNIT = "$LANE_JUNIT_JAR"


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("source")
    ap.add_argument("out")
    ap.add_argument("--min-tests", type=int, default=3)
    ap.add_argument("--repo", default="~/Projects/computer-science-interview-prep")
    args = ap.parse_args()
    repo = os.path.expanduser(args.repo)
    src = args.source
    cls = os.path.basename(src)[:-5]
    vdir = os.path.dirname(src)
    tests_dir = vdir.split("/java/")[0] + "/java/tests"
    test_rel = "%s/%sTest.java" % (tests_dir, cls)
    pkg = ""
    with open(os.path.join(repo, src)) as fh:
        for line in fh:
            if line.startswith("package "):
                pkg = line.strip()[len("package "):].rstrip(";").strip()
                break
    siblings = sorted(f for f in os.listdir(os.path.join(repo, vdir)) if f.endswith(".java"))
    context = ["%s/%s" % (vdir, f) for f in siblings]
    brief = "\n".join([
        "TASK: write a JUnit 5 (Jupiter) test class named %sTest for the Java class %s." % (cls, cls),
        "",
        "Create exactly one new file: %s" % test_rel,
        "Do not create, edit or delete any other file. Do not change %s." % src,
        "",
        "Rules:",
        ("1. The first line of the file must be exactly: package %s;  (the class under test is in that package, "
         "so the test must be in it too). Do not use reflection." % pkg) if pkg else
        "1. No package declaration (the class under test is in the default package, like the other tests in that folder).",
        "2. Imports only from java.* and org.junit.jupiter.api (Test, Assertions). No other libraries.",
        "3. Write at least %d @Test methods: one normal case, one edge case (empty, zero or boundary input), "
        "and one case that checks an error or rejection if the class has one. Use only methods and fields "
        "that really exist in the source shown below. Do not guess names." % args.min_tests,
        "4. Every test must be deterministic: no sleeping, no random numbers without a fixed seed, no clock.",
        "5. Give each test a clear method name that says what it checks.",
        "6. Java 11 syntax only (no records, no switch expressions, no text blocks).",
        "7. Call at least %d assert methods (Assertions.assertEquals, assertThrows and so on) that check real "
        "values. Never write assertTrue(true)." % args.min_tests,
        "8. Do not use files, network, processes, System.getenv, System.exit or reflection.",
    ])
    check = (
        'set -e; o=$(mktemp -d); trap \'rm -rf "$o"\' EXIT; '
        'javac -Xlint:all -d "$o" -cp "%s" %s/*.java %s 2>"$o/javac.log" || { cat "$o/javac.log"; exit 1; }; '
        '! grep -q "%sTest.java.*warning" "$o/javac.log" || { cat "$o/javac.log"; exit 1; }; '
        'r=$(java -jar "%s" execute --class-path "$o" --select-class %s%sTest 2>&1); echo "$r" | tail -15; '
        '[ "$(grep -oE "assert[A-Za-z]+ *\\(" "%s" | wc -l)" -ge %d ] || { echo "need more assert calls"; exit 1; }; '
        'n=$(echo "$r" | sed -n \'s/.*\\([0-9][0-9]*\\) tests successful.*/\\1/p\' | head -1); '
        'echo "$r" | grep -q "0 tests failed" && [ "${n:-0}" -ge %d ]'
    ) % (JUNIT, vdir, test_rel, cls, JUNIT, (pkg + ".") if pkg else "", cls, test_rel, args.min_tests, args.min_tests)
    task = {"id": "test-%s-%s" % (vdir.split("/")[0].split("-")[0] + "-" + vdir.split("/")[1], cls.lower()),
            "repo": args.repo, "base": "origin/main", "brief": brief, "context_files": context,
            "allowed_files": [test_rel], "checks": [["bash", "-c", check]]}
    with open(args.out, "w") as fh:
        json.dump(task, fh, indent=1)
        fh.write("\n")
    print("wrote %s (%s)" % (args.out, task["id"]))


if __name__ == "__main__":
    sys.exit(main())
