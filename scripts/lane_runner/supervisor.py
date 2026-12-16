#!/usr/bin/env python3
"""Unattended driver for lane_runner: one task at a time, forever, from its own clone.

Each cycle: publish finished work (PR, wait for CI, squash merge), top up the queue with
test tasks for untested Java classes, run exactly one task, write STATUS.md, rest.
Every step is re-entrant, so a crash, a restart or a reboot resumes where it stopped.

Python 3.8 compatible, standard library only. Stop it with: touch ~/.lane-runner/PAUSE
"""
import json
import os
import re
import shutil
import signal
import socket
import subprocess
import sys
import time
from datetime import datetime, timezone

HOME = os.path.expanduser("~")
STATE = os.environ.get("LANE_RUNNER_HOME", os.path.join(HOME, ".lane-runner"))
REPO = os.environ.get("LANE_REPO", os.path.join(STATE, "repo"))
QUEUE = os.path.join(STATE, "queue")

SETTINGS = {
    "queue_target": 3,        # pending tasks kept ready
    "daily_cap": 40,          # tasks started per UTC day
    "pace": 180,              # rest between tasks, seconds
    "task_timeout": 2400,     # whole task, all lanes
    "batch": 3,               # finished tasks per pull request
    "batch_max_age": 3600,    # publish a smaller batch after this long
    "max_wait": 10800,        # park a task that has waited this long on cooling lanes
    "max_timeouts": 2,
    "idle_sleep": 1800,
}

ATTRIBUTION = (
    '<!-- claude-projects-attribution: {"github_login":"mukundajmera"} -->\n'
    "_Requested by **Mukund** · [project thread](https://claude.ai/code/project/chan_01SAaittKMqJ98pQFrTdr1de"
    "?thread=cmsg_01SAaittKMqJ98pQFrTdr1de3BGVzmUL3kTfV2zE3TDybZ)_")
FOOTER = "\U0001F916 Generated with [Claude Code](https://claude.com/claude-code)"

# Things a unit test of a teaching class never needs. A hit sends the file to a person.
FORBIDDEN = re.compile(
    r"Runtime\s*\.|ProcessBuilder|java\.net\.|java\.nio\.file|java\.io\.File|System\s*\.\s*(getenv|exit|load)|"
    r"java\.lang\.reflect|Class\s*\.\s*forName|assertTrue\s*\(\s*true\s*[,)]|AKIA[0-9A-Z]{16}|-----BEGIN")
TEST_PATH = re.compile(r"^[0-9]{2}-[^/]+/.*/java/tests/[A-Za-z0-9_]+Test\.java$")


def log(msg):
    sys.stderr.write("%s\n" % msg)
    sys.stderr.flush()


def notify(message):
    """sd_notify without libsystemd; a no-op outside systemd."""
    addr = os.environ.get("NOTIFY_SOCKET")
    if not addr:
        return
    if addr.startswith("@"):
        addr = "\0" + addr[1:]
    sock = socket.socket(socket.AF_UNIX, socket.SOCK_DGRAM)
    try:
        sock.sendto(message.encode(), addr)
    finally:
        sock.close()


def nap(seconds):
    end = time.time() + seconds
    while True:
        notify("WATCHDOG=1")
        left = end - time.time()
        if left <= 0:
            return
        time.sleep(min(30, left))


def kill_tree(pid):
    """Kill a process and all descendants (lane CLIs start their own process groups)."""
    children = {}
    for name in os.listdir("/proc"):
        if name.isdigit():
            try:
                with open("/proc/%s/stat" % name) as fh:
                    ppid = int(fh.read().rsplit(")", 1)[1].split()[1])
            except (OSError, ValueError, IndexError):
                continue
            children.setdefault(ppid, []).append(int(name))
    todo = [pid]
    while todo:
        p = todo.pop()
        todo.extend(children.get(p, []))
        try:
            os.kill(p, signal.SIGKILL)
        except OSError:
            pass


def run(argv, cwd=None, timeout=300):
    """Run a command, feeding the watchdog while it works. Returns (code, output); code None = timeout."""
    out_path = os.path.join(STATE, "cmd.out")
    with open(out_path, "w") as out:
        proc = subprocess.Popen(argv, cwd=cwd, stdin=subprocess.DEVNULL, stdout=out, stderr=subprocess.STDOUT)
        end = time.time() + timeout
        while proc.poll() is None:
            notify("WATCHDOG=1")
            if time.time() > end:
                kill_tree(proc.pid)
                proc.wait()
                return None, ""
            time.sleep(1)
    with open(out_path, errors="replace") as fh:
        return proc.returncode, fh.read()


def must(argv, cwd=None, timeout=300):
    code, out = run(argv, cwd, timeout)
    if code != 0:
        raise RuntimeError("%s failed (%s): %s" % (" ".join(argv[:3]), code, out[-300:]))
    return out


def read_json(path, default):
    try:
        with open(path) as fh:
            return json.load(fh)
    except (OSError, ValueError):
        return default


def write_json(path, data):
    with open(path + ".tmp", "w") as fh:
        json.dump(data, fh, indent=1, sort_keys=True)
        fh.flush()
        os.fsync(fh.fileno())
    os.replace(path + ".tmp", path)


def today():
    return datetime.now(timezone.utc).strftime("%Y-%m-%d")


# --------------------------------------------------------------------------- task generation

def task_id(source):
    """The id make_test_task.py will give this source file."""
    vdir = os.path.dirname(source)
    cls = os.path.basename(source)[:-5]
    return "test-%s-%s" % (vdir.split("/")[0].split("-")[0] + "-" + vdir.split("/")[1], cls.lower())


def candidates(repo):
    """Untested concrete classes, highest version track first for each (tests dir, class)."""
    best = {}
    files = must(["git", "ls-files", "*.java"], repo).split()
    names = {os.path.basename(f) for f in files}
    for path in files:
        m = re.match(r"^(0[1-4]-[^/]+/.+)/java/(v(\d)[^/]*)/([A-Za-z0-9_]+)\.java$", path)
        if not m:
            continue
        unit, _, version, cls = m.groups()
        if cls + "Test.java" in names or re.search(r"(Demo|Main|Exception|Test)$", cls):
            continue
        with open(os.path.join(repo, path), errors="replace") as fh:
            text = fh.read()
        if not 25 <= len(text.splitlines()) <= 220:
            continue
        if not re.search(r"^(public )?(final )?class %s\b" % cls, text, re.M):
            continue
        key = (unit, cls)
        if key not in best or int(version) > best[key][0]:
            best[key] = (int(version), path)
    return [best[k][1] for k in sorted(best)]


def compiles(repo, vdir):
    """A version folder that does not compile on its own would fail every lane: skip it."""
    out = os.path.join(STATE, "compile-probe")
    shutil.rmtree(out, ignore_errors=True)
    os.makedirs(out)
    srcs = [os.path.join(vdir, f) for f in os.listdir(os.path.join(repo, vdir)) if f.endswith(".java")]
    code, _ = run(["javac", "-d", out] + srcs, repo, 180)
    shutil.rmtree(out, ignore_errors=True)
    return code == 0


def pending_tasks():
    return sorted(f for f in os.listdir(QUEUE) if f.endswith(".json"))


def top_up(repo, meta):
    have = pending_tasks()
    if len(have) >= SETTINGS["queue_target"]:
        return
    seen = set(meta["seen"])
    seen.update(read_json(os.path.join(STATE, "state.json"), {}).get("tasks", {}))
    units_queued = set()
    for source in candidates(repo):
        if len(pending_tasks()) >= SETTINGS["queue_target"]:
            return
        tid = task_id(source)
        unit = source.split("/java/")[0]
        if tid in seen or unit in units_queued:
            continue
        meta["seen"].append(tid)
        if not compiles(repo, os.path.dirname(source)):
            continue
        meta["counter"] += 1
        name = os.path.join(QUEUE, "%05d-%s.json" % (meta["counter"], tid))
        must([sys.executable, os.path.join(repo, "scripts/lane_runner/make_test_task.py"), source, name,
              "--repo", repo], repo)
        units_queued.add(unit)


# --------------------------------------------------------------------------- one task

def park(path, where):
    dest = os.path.join(STATE, "queue-" + where)
    os.makedirs(dest, exist_ok=True)
    os.replace(path, os.path.join(dest, os.path.basename(path)))


def run_one(repo, meta):
    """Run the oldest queued task. Returns seconds to rest."""
    names = pending_tasks()
    if not names:
        return SETTINGS["idle_sleep"]
    if meta["day"] != today():
        meta.update(day=today(), started=0)
    if meta["started"] >= SETTINGS["daily_cap"]:
        return SETTINGS["idle_sleep"]
    path = os.path.join(QUEUE, names[0])
    tid = read_json(path, {}).get("id")
    if not tid:
        park(path, "failed")
        return 5
    code, out = run([sys.executable, os.path.join(repo, "scripts/lane_runner/lane_runner.py"), "--state-dir", STATE,
                     "run", "--task", path], repo, SETTINGS["task_timeout"])
    sys.stderr.write(out[-4000:])
    status = read_json(os.path.join(STATE, "state.json"), {}).get("tasks", {}).get(tid, {}).get("status")
    if status in ("done", "failed"):
        meta["started"] += 1
        meta["waiting"].pop(tid, None)
        park(path, status)
        return SETTINGS["pace"]
    if code is None:
        meta["timeouts"][tid] = meta["timeouts"].get(tid, 0) + 1
        if meta["timeouts"][tid] >= SETTINGS["max_timeouts"]:
            park(path, "parked")
        return SETTINGS["pace"]
    if code != 75:
        raise RuntimeError("lane_runner exit %s: %s" % (code, out[-300:]))
    first = meta["waiting"].setdefault(tid, time.time())
    if time.time() - first > SETTINGS["max_wait"]:
        park(path, "parked")
        return SETTINGS["pace"]
    lanes = read_json(os.path.join(STATE, "state.json"), {}).get("lanes", {})
    waits = [v.get("cooldown_until", 0) - time.time() for v in lanes.values()]
    waits = [w for w in waits if w > 0]
    return max(60, min([SETTINGS["idle_sleep"]] + waits))


# --------------------------------------------------------------------------- publishing

def validate(path, text):
    """Reason to refuse a generated file, or '' if it may be published."""
    if not TEST_PATH.match(path):
        return "not a new Java test file: " + path
    hit = FORBIDDEN.search(text)
    if hit:
        return "forbidden construct %r in %s" % (hit.group(0), path)
    if len(re.findall(r"@Test\b", text)) < 3 or len(re.findall(r"\bassert[A-Za-z]+\s*\(", text)) < 3:
        return "fewer than 3 tests or assertions in " + path
    if os.path.basename(path)[:-9] not in text:
        return "never names the class under test: " + path
    return ""


def check_state(rollup):
    """'pending', 'green' or 'red' for a statusCheckRollup list."""
    if not rollup:
        return "pending"
    results = [(c.get("conclusion") or c.get("state") or "").upper() for c in rollup]
    if any(r in ("FAILURE", "CANCELLED", "TIMED_OUT", "ERROR", "ACTION_REQUIRED", "STARTUP_FAILURE") for r in results):
        return "red"
    required = any(c.get("name") == "Stable validation" for c in rollup)  # do not merge before it has registered
    if required and all(r in ("SUCCESS", "SKIPPED", "NEUTRAL") for r in results):
        return "green"
    return "pending"


def follow_pr(repo, pub):
    pr = pub["open"]
    info = json.loads(must(["gh", "pr", "view", pr["url"], "--json", "state,statusCheckRollup,headRefOid"], repo))
    if info["state"] == "OPEN":
        checks = check_state(info["statusCheckRollup"])
        if checks == "pending":
            return
        if checks == "red":
            if pr.get("reruns", 0) < 1:
                runs = json.loads(must(["gh", "run", "list", "--commit", info["headRefOid"], "--json",
                                        "databaseId,conclusion"], repo))
                for r in runs:
                    if r["conclusion"] not in ("success", "skipped"):
                        run(["gh", "run", "rerun", str(r["databaseId"]), "--failed"], repo)
                pr["reruns"] = 1
            else:
                pub["blocker"] = "CI is red on %s after one rerun; publishing is paused until it is merged or closed" % pr["url"]
            return
        must(["gh", "pr", "merge", pr["url"], "--squash", "--match-head-commit", info["headRefOid"]], repo)
        run(["git", "push", "-q", "origin", "--delete", pr["branch"]], repo)
        info["state"] = "MERGED"
    if info["state"] == "MERGED":
        pub["merged"].append({"url": pr["url"], "ids": pr["ids"], "at": today()})
        pub["published"].extend(pr["ids"])
    else:  # closed by a person: respect it, do not reopen
        pub["rejected"].update({i: "PR closed by a person" for i in pr["ids"]})
    pub["open"] = None
    pub["blocker"] = ""


def ready(pub):
    done = read_json(os.path.join(STATE, "state.json"), {}).get("tasks", {})
    skip = set(pub["published"]) | set(pub["rejected"])
    return sorted((t.get("finished", ""), tid, t["branch"]) for tid, t in done.items()
                  if t.get("status") == "done" and t.get("branch") and tid not in skip)


def open_pr(repo, pub):
    todo = ready(pub)
    if not todo:
        return
    oldest = datetime.strptime(todo[0][0], "%Y-%m-%dT%H:%M:%SZ").replace(tzinfo=timezone.utc).timestamp()
    if len(todo) < SETTINGS["batch"] and time.time() - oldest < SETTINGS["batch_max_age"]:
        return
    branch = "lane/batch-%s" % datetime.now(timezone.utc).strftime("%Y%m%d-%H%M%S")
    wt = os.path.join(STATE, "publish-wt")
    run(["git", "worktree", "remove", "--force", wt], repo)
    shutil.rmtree(wt, ignore_errors=True)
    run(["git", "worktree", "prune"], repo)
    must(["git", "fetch", "-q", "origin"], repo)
    must(["git", "worktree", "add", "-q", "-B", branch, wt, "origin/main"], repo)
    try:
        ids, files = [], []
        for _, tid, source in todo[:SETTINGS["batch"]]:
            changed = must(["git", "diff", "--name-status", source + "~1", source], repo).split("\n")
            changed = [c.split("\t") for c in changed if c]
            reason = ""
            for status, path in changed:
                if status != "A":
                    reason = "modifies an existing file: " + path
                elif os.path.exists(os.path.join(wt, path)):
                    reason = "already on main: " + path
                else:
                    reason = validate(path, must(["git", "show", "%s:%s" % (source, path)], repo))
                if reason:
                    break
            if reason:
                pub["rejected"][tid] = reason
                continue
            must(["git", "cherry-pick", "-n", source], wt)
            ids.append(tid)
            files.extend(p for _, p in changed)
        if not ids:
            return
        must(["git", "commit", "-q", "-m", "test: %d JUnit test classes from the lane runner" % len(ids)], wt)
        code, out = run([sys.executable, "-B", "scripts/check_repo_smoke.py"], wt, 900)
        if code != 0:
            pub["rejected"].update({i: "repo smoke failed: " + out[-200:] for i in ids})
            return
        must(["git", "push", "-q", "-u", "origin", branch], wt)
        body = "%s\n\nUnattended lane-runner batch. Each file compiled and passed in a network-less sandbox.\n\n%s\n\n%s" % (
            ATTRIBUTION, "\n".join("- `%s`" % f for f in files), FOOTER)
        url = must(["gh", "pr", "create", "--head", branch, "--base", "main", "--assignee", "mukundajmera",
                    "--title", "test: %d JUnit test classes from the lane runner" % len(ids), "--body", body], wt)
        pub["open"] = {"url": url.strip().split("\n")[-1], "branch": branch, "ids": ids}
    finally:
        run(["git", "worktree", "remove", "--force", wt], repo)


# --------------------------------------------------------------------------- health and status

def ensure_omniroute():
    """The Omni lanes need the local gateway; start it on loopback if it is down."""
    probe = socket.socket()
    probe.settimeout(3)
    try:
        if probe.connect_ex(("127.0.0.1", 20128)) == 0:
            return
    finally:
        probe.close()
    exe = shutil.which("omniroute")
    if exe:
        run(["systemd-run", "--user", "--collect", "--unit=omniroute-lane", "--setenv=OMNIROUTE_SERVER_HOST=127.0.0.1",
             "--setenv=PATH=" + os.environ.get("PATH", ""), exe, "serve"], timeout=60)


def write_status(meta, pub, note):
    state = read_json(os.path.join(STATE, "state.json"), {})
    tasks = state.get("tasks", {})
    done = [t for t in tasks.values() if t.get("status") == "done"]
    failed = [i for i, t in tasks.items() if t.get("status") == "failed"]
    cooling = ["%s (%s, %d min)" % (n, v.get("reason"), (v["cooldown_until"] - time.time()) / 60)
               for n, v in sorted(state.get("lanes", {}).items()) if v.get("cooldown_until", 0) > time.time()]
    parked = os.path.join(STATE, "queue-parked")
    lines = [
        "# Lane runner status",
        "Updated %s UTC. %s" % (datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M"), note),
        "",
        "- Blocker: %s" % (pub.get("blocker") or "none"),
        "- Tasks started today: %d of %d" % (meta.get("started", 0), SETTINGS["daily_cap"]),
        "- Done: %d. Failed on every lane: %d. Parked: %d. Queued: %d." % (
            len(done), len(failed), len(os.listdir(parked)) if os.path.isdir(parked) else 0, len(pending_tasks())),
        "- Open PR: %s" % (pub["open"]["url"] if pub.get("open") else "none"),
        "- Merged PRs: %d (%d test classes)" % (len(pub["merged"]), sum(len(m["ids"]) for m in pub["merged"])),
        "- Tokens kept off Claude: about %dk (estimate, 6k per finished task)" % (len(done) * 6),
        "- Cooling lanes: %s" % (", ".join(cooling) or "none"),
        "",
        "## Recent merges",
    ] + ["- %s %s" % (m["at"], m["url"]) for m in pub["merged"][-10:]] + [
        "", "## Refused before publishing"] + ["- %s: %s" % kv for kv in sorted(pub["rejected"].items())[-10:]]
    with open(os.path.join(STATE, "STATUS.md"), "w") as fh:
        fh.write("\n".join(lines) + "\n")


def sync_repo(repo):
    """Track origin/main. Returns True when this program itself changed (restart to load it)."""
    me = os.path.join(repo, "scripts/lane_runner/supervisor.py")
    before = os.path.getmtime(me)
    must(["git", "fetch", "-q", "--prune", "origin"], repo)
    must(["git", "checkout", "-q", "-f", "--detach", "origin/main"], repo)
    return os.path.getmtime(me) != before


def main():
    os.makedirs(QUEUE, exist_ok=True)
    meta_path, pub_path = os.path.join(STATE, "supervisor.json"), os.path.join(STATE, "publish.json")
    notify("READY=1")
    errors = 0
    while True:
        meta = read_json(meta_path, {"seen": [], "counter": 0, "day": today(), "started": 0, "timeouts": {}, "waiting": {}})
        pub = read_json(pub_path, {"published": [], "rejected": {}, "merged": [], "open": None, "blocker": ""})
        note, rest = "Running.", SETTINGS["pace"]
        try:
            if os.path.exists(os.path.join(STATE, "PAUSE")):
                note, rest = "Paused: remove the PAUSE file to resume.", 300
            else:
                if sync_repo(REPO):
                    log("supervisor updated from main; restarting")
                    return 0
                ensure_omniroute()
                if pub["open"]:
                    follow_pr(REPO, pub)
                    write_json(pub_path, pub)
                if not pub["open"]:
                    open_pr(REPO, pub)
                    write_json(pub_path, pub)
                top_up(REPO, meta)
                write_status(meta, pub, note)
                write_json(meta_path, meta)
                rest = run_one(REPO, meta)
                if rest >= SETTINGS["idle_sleep"] and pub["open"]:
                    rest = 300
            errors = 0
        except Exception as exc:  # anything unexpected: record it, back off, try again
            errors += 1
            rest = min(1800, 30 * 2 ** min(errors, 6))
            note = "Error %d in a row, retrying in %ds: %s" % (errors, rest, str(exc)[:200])
            log(note)
        write_json(meta_path, meta)
        write_json(pub_path, pub)
        write_status(meta, pub, note)
        nap(rest)


if __name__ == "__main__":
    sys.exit(main())
