#!/usr/bin/env python3
"""Deterministic, resumable task runner that walks an ordered list of AI lanes.

One task at a time: make a git worktree, try lanes in the configured order with
retries and exponential backoff, fall back to the next lane on failure or quota,
check that only allowed files changed, run the task's checks, commit locally.
State is kept in a JSON file so a restart resumes where it stopped.

Python 3.8 compatible, standard library only. Nothing is ever pushed.

Commands:
  run     --task FILE            run one task (resumes if state says so)
  queue   --dir DIR              run every task file in DIR, one after another
  bench   --task FILE --rounds N try each lane on its own (no fallback) and log
  report                         print the results table (markdown)
  status                         show queue state and lane cooldowns
"""
import argparse
import fcntl
import json
import os
import random
import re
import shlex
import shutil
import signal
import subprocess
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime, timezone

HERE = os.path.dirname(os.path.abspath(__file__))
HOME = os.path.expanduser("~")
DEFAULT_STATE_DIR = os.environ.get("LANE_RUNNER_HOME", os.path.join(HOME, ".lane-runner"))
EXIT_TEMPFAIL = 75

QUOTA_PATTERNS = re.compile(
    r"usage limit|quota|insufficient_quota|credits? (?:are|have been)? ?(?:used|exhausted)|"
    r"exceeded your current|limit reached|billing|free limit|out of credits|weekly limit",
    re.I)
RATE_PATTERNS = re.compile(r"\b429\b|rate.?limit|too many requests|resource_exhausted|overloaded|try again", re.I)
AUTH_PATTERNS = re.compile(r"\b401\b|\b403\b|unauthori[sz]ed|invalid api key|api key not valid|forbidden|not logged in|login required", re.I)
MODEL_PATTERNS = re.compile(r"\b404\b|model.{0,40}not (?:found|available)|no longer available|unknown model|does not exist", re.I)


def now():
    return time.time()


def iso(ts=None):
    return datetime.fromtimestamp(ts if ts is not None else now(), timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def log(msg):
    sys.stderr.write("[%s] %s\n" % (datetime.now().strftime("%H:%M:%S"), msg))
    sys.stderr.flush()


# --------------------------------------------------------------------------- env / secrets

def load_secrets(names):
    """Fill os.environ for the requested key names without ever printing values.

    Order: already in the environment, ~/.config/lane-runner/env, then plain
    `export NAME=value` lines in ~/.bashrc (names are whitelisted by the caller).
    """
    wanted = set(n for n in names if n and not os.environ.get(n))
    if not wanted:
        return
    sources = [os.path.join(HOME, ".config", "lane-runner", "env"), os.path.join(HOME, ".omniroute", ".env"), os.path.join(HOME, ".bashrc")]
    pat = re.compile(r"^\s*(?:export\s+)?([A-Z][A-Z0-9_]*)=(.*)$")
    for path in sources:
        if not os.path.isfile(path):
            continue
        with open(path, errors="ignore") as fh:
            for line in fh:
                m = pat.match(line.rstrip("\n"))
                if m and m.group(1) in wanted:
                    val = m.group(2).strip().strip("'\"")
                    if val and "$" not in val:
                        os.environ[m.group(1)] = val
                        wanted.discard(m.group(1))


def redact(text):
    for k, v in os.environ.items():
        if re.search(r"KEY|TOKEN|SECRET", k) and v and len(v) > 8:
            text = text.replace(v, "***")
    return text


# --------------------------------------------------------------------------- state

class State(object):
    """Atomic JSON state: per-task progress and per-lane cooldowns."""

    def __init__(self, path):
        self.path = path
        self.data = {"tasks": {}, "lanes": {}, "version": 1}
        if os.path.isfile(path):
            try:
                with open(path) as fh:
                    self.data = json.load(fh)
            except (ValueError, OSError):
                shutil.copy(path, "%s.corrupt-%d" % (path, now()))
        self.data.setdefault("tasks", {})
        self.data.setdefault("lanes", {})

    def save(self):
        tmp = self.path + ".tmp"
        with open(tmp, "w") as fh:
            json.dump(self.data, fh, indent=1, sort_keys=True)
            fh.flush()
            os.fsync(fh.fileno())
        os.replace(tmp, self.path)

    def task(self, tid):
        return self.data["tasks"].setdefault(tid, {"status": "pending", "attempts": []})

    def lane(self, name):
        return self.data["lanes"].setdefault(name, {"cooldown_until": 0, "reason": "", "failures": 0})

    def cooling(self, name):
        return max(0.0, self.lane(name).get("cooldown_until", 0) - now())

    def cool(self, name, seconds, reason):
        ln = self.lane(name)
        ln["cooldown_until"] = now() + seconds
        ln["reason"] = reason
        ln["failures"] = ln.get("failures", 0) + 1
        self.save()

    def heal(self, name):
        ln = self.lane(name)
        ln["failures"] = 0
        ln["cooldown_until"] = 0
        ln["reason"] = ""
        self.save()


# --------------------------------------------------------------------------- failure classification

def classify(text, http_status=None, timed_out=False):
    """Return (cause, retryable_on_same_lane)."""
    if timed_out:
        return "timeout", True
    if http_status in (401, 403):
        return "auth", False
    if http_status == 404:
        return "model_not_found", False
    if http_status == 429:
        return ("quota", False) if QUOTA_PATTERNS.search(text) else ("rate_limit", True)
    if http_status and http_status >= 500:
        return "server_error", True
    if QUOTA_PATTERNS.search(text):
        return "quota", False
    if AUTH_PATTERNS.search(text):
        return "auth", False
    if MODEL_PATTERNS.search(text):
        return "model_not_found", False
    if RATE_PATTERNS.search(text):
        return "rate_limit", True
    return "error", True


def parse_reset_seconds(text, lane=None):
    """Seconds until a quota resets, from provider text; None when no time can be found.

    Understands the codex line 'try again at Jan 1st, 2027 2:34 AM' (local time) and, for agy,
    the ISO reset stamp printed by `agy usage` for an exhausted five-hour window.
    """
    m = re.search(r"try again at ([A-Z][a-z]{2}) (\d{1,2})(?:st|nd|rd|th)?, (\d{4}) (\d{1,2}):(\d{2}) ([AP]M)", text)
    if m:
        try:
            stamp = datetime.strptime("%s %s %s %s:%s %s" % m.groups(), "%b %d %Y %I:%M %p")
            return max(60.0, time.mktime(stamp.timetuple()) - now())
        except ValueError:
            pass
    if lane and lane["argv"][0] == "agy":
        out = run_cmd(["agy", "usage"], timeout=60)
        m = re.search(r"Five Hour Limit Remaining\s+0%\s+(\d{4}-\d\d-\d\dT\d\d:\d\d:\d\dZ)", out["out"])
        if m:
            stamp = datetime.strptime(m.group(1), "%Y-%m-%dT%H:%M:%SZ").replace(tzinfo=timezone.utc)
            return max(60.0, stamp.timestamp() - now())
    return None


def backoff_seconds(attempt, base=5.0, cap=300.0, rng=random):
    """Exponential backoff with jitter: attempt 0 -> between base/2 and base."""
    ceiling = min(cap, base * (2 ** attempt))
    return ceiling / 2.0 + rng.uniform(0, ceiling / 2.0)


# --------------------------------------------------------------------------- process helper

def run_cmd(argv, cwd=None, timeout=600, env=None):
    """Run a command in its own process group; kill the whole group on timeout."""
    e = dict(os.environ)
    if env:
        e.update(env)
    start = now()
    proc = subprocess.Popen(argv, cwd=cwd, env=e, stdin=subprocess.DEVNULL,
                            stdout=subprocess.PIPE, stderr=subprocess.STDOUT, start_new_session=True,
                            universal_newlines=True, errors="replace")
    timed_out = False
    try:
        out, _ = proc.communicate(timeout=timeout)
    except subprocess.TimeoutExpired:
        timed_out = True
        try:
            os.killpg(proc.pid, signal.SIGKILL)
        except OSError:
            pass
        out, _ = proc.communicate()
    return {"code": proc.returncode, "out": out or "", "secs": round(now() - start, 1), "timed_out": timed_out}


# --------------------------------------------------------------------------- lanes

class LaneResult(object):
    def __init__(self):
        self.ok = False
        self.cause = ""
        self.retryable = True
        self.detail = ""
        self.files = {}        # chat lanes: path -> content
        self.http = None
        self.retry_after = None


FILE_HEADER = re.compile(r"^=== FILE: (.+?)(?: ===)?\s*$", re.M)
FILE_END = re.compile(r"^=== END(?: ===)?\s*$", re.M)


def parse_file_blocks(text):
    """Tolerant parser: header may lack the closing ' ===', the END marker may be missing."""
    files = {}
    heads = list(FILE_HEADER.finditer(text))
    for i, m in enumerate(heads):
        stop = heads[i + 1].start() if i + 1 < len(heads) else len(text)
        body = text[m.end():stop]
        end = FILE_END.search(body)
        if end:
            body = body[:end.start()]
        body = body.strip("\n")
        body = re.sub(r"^```[a-zA-Z]*\n", "", body)
        body = re.sub(r"\n```\s*$", "", body)
        if body.strip():
            files[m.group(1).strip()] = body + "\n"
    return files


def build_chat_prompt(task, repo_dir):
    parts = [task["brief"].strip(), ""]
    for rel in task.get("context_files", []):
        p = os.path.join(repo_dir, rel)
        if os.path.isfile(p):
            with open(p, errors="ignore") as fh:
                parts.append("Existing file %s:\n```\n%s\n```\n" % (rel, fh.read()))
    parts.append(
        "OUTPUT FORMAT (strict). You cannot run tools. Reply with only the complete new file contents, "
        "one block per file, exactly like this and nothing else:\n"
        "=== FILE: <repo-relative path> ===\n<full file content>\n=== END ===\n"
        "Allowed paths: %s" % ", ".join(task["allowed_files"]))
    return "\n".join(parts)


def build_agent_prompt(task):
    return (task["brief"].strip() +
            "\n\nYou are running in the repository root. Create or edit ONLY these files: %s. "
            "Do not run shell commands and do not touch any other file; the caller compiles and tests. "
            "When the file is written, reply with one short line." % ", ".join(task["allowed_files"]))


def http_json(url, payload, headers, timeout):
    req = urllib.request.Request(url, data=json.dumps(payload).encode(), headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8", "replace")), {}
    except urllib.error.HTTPError as err:
        body = err.read().decode("utf-8", "replace")
        try:
            parsed = json.loads(body)
        except ValueError:
            parsed = {"raw": body[:500]}
        return err.code, parsed, dict(err.headers)


def run_chat_lane(lane, task, workdir):
    res = LaneResult()
    prompt = build_chat_prompt(task, workdir)
    key_env = lane.get("key_env", "")
    key = os.environ.get(key_env, "") if key_env else ""
    if key_env and not key:
        res.cause, res.retryable, res.detail = "auth", False, "missing env %s" % key_env
        return res
    timeout = lane.get("timeout", 300)
    try:
        if lane["kind"] == "gemini":
            url = "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent" % lane["model"]
            status, body, hdrs = http_json(url, {"contents": [{"parts": [{"text": prompt}]}],
                                                 "generationConfig": {"temperature": 0.1}},
                                           {"x-goog-api-key": key, "Content-Type": "application/json"}, timeout)
            text = ""
            if status == 200:
                for cand in body.get("candidates", [])[:1]:
                    text = "".join(p.get("text", "") for p in cand.get("content", {}).get("parts", []))
        else:  # openai-compatible chat completions
            hdr = {"Content-Type": "application/json", "User-Agent": "lane-runner/1"}
            if key:
                hdr["Authorization"] = "Bearer " + key
            status, body, hdrs = http_json(lane["base_url"].rstrip("/") + "/chat/completions",
                                           {"model": lane["model"], "temperature": 0.1,
                                            "messages": [{"role": "user", "content": prompt}]}, hdr, timeout)
            text = ""
            if status == 200:
                choices = body.get("choices") or [{}]
                text = (choices[0].get("message") or {}).get("content") or ""
    except (urllib.error.URLError, OSError, ValueError) as exc:
        cause, retry = classify(str(exc), timed_out="timed out" in str(exc))
        res.cause, res.retryable, res.detail = cause, retry, redact(str(exc))[:300]
        return res
    res.http = status
    if status != 200:
        raw = json.dumps(body)[:400]
        res.cause, res.retryable = classify(raw, http_status=status)
        res.detail = "HTTP %s %s" % (status, redact(raw))
        ra = hdrs.get("Retry-After") or hdrs.get("retry-after")
        if ra and str(ra).isdigit():
            res.retry_after = int(ra)
        return res
    files = parse_file_blocks(text)
    if not files:
        res.cause, res.retryable, res.detail = "no_output", True, "reply had no FILE blocks: %r" % text[:160]
        return res
    res.files = files
    res.ok = True
    return res


def run_agent_lane(lane, task, workdir):
    res = LaneResult()
    prompt = build_agent_prompt(task)
    argv = [a.replace("{PROMPT}", prompt) for a in lane["argv"]]
    for needed in lane.get("env_keys", []):
        if not os.environ.get(needed):
            res.cause, res.retryable, res.detail = "auth", False, "missing env %s" % needed
            return res
    out = run_cmd(argv, cwd=workdir, timeout=lane.get("timeout", 600), env=lane.get("env"))
    text = redact(out["out"])
    res.detail = text[-400:].replace("\n", " ")
    if out["timed_out"]:
        res.cause, res.retryable = "timeout", True
        return res
    if out["code"] != 0:
        res.cause, res.retryable = classify(text)
        return res
    res.ok = True
    return res


def run_lane(lane, task, workdir):
    if lane["kind"] == "agent":
        return run_agent_lane(lane, task, workdir)
    return run_chat_lane(lane, task, workdir)


# --------------------------------------------------------------------------- git helpers

def git(args, cwd, check=True):
    out = run_cmd(["git"] + args, cwd=cwd, timeout=120)
    if check and out["code"] != 0:
        raise RuntimeError("git %s failed: %s" % (" ".join(args), out["out"][-300:]))
    return out["out"]


def make_worktree(task, tag, state_dir):
    repo = os.path.expanduser(task["repo"])
    wt_root = os.path.join(state_dir, "worktrees")
    os.makedirs(wt_root, exist_ok=True)
    wt = os.path.join(wt_root, "%s-%s" % (task["id"], tag))
    if os.path.exists(wt):
        remove_worktree(repo, wt)
    git(["fetch", "-q", "origin"], repo, check=False)
    git(["worktree", "add", "-q", "--detach", wt, task.get("base", "origin/main")], repo)
    return wt


def make_export(task, wt, state_dir):
    """Plain copy of the worktree with a fresh, unrelated git history.

    OpenCode keys its project on the repository's first commit, so any clone or worktree of
    this repo is mapped back to the main checkout and edits land there. A fresh `git init`
    gets its own project identity, which keeps the edits in the scratch directory.
    """
    scratch = wt + "-export"
    os.makedirs(scratch)
    tar = subprocess.Popen(["git", "archive", "HEAD"], cwd=wt, stdout=subprocess.PIPE)
    subprocess.check_call(["tar", "-x", "-C", scratch], stdin=tar.stdout)
    tar.wait()
    git(["init", "-q"], scratch)
    git(["add", "-A"], scratch)
    git(["-c", "user.name=lane-runner", "-c", "user.email=lane-runner@localhost", "commit", "-q", "-m", "baseline"], scratch)
    return scratch


def remove_worktree(repo, wt):
    git(["worktree", "remove", "--force", wt], repo, check=False)
    if os.path.exists(wt):
        shutil.rmtree(wt, ignore_errors=True)
    git(["worktree", "prune"], repo, check=False)


IGNORED_PREFIXES = (".omc/", ".pytest_cache/", ".claude/")


def changed_files(wt):
    out = git(["status", "--porcelain", "--untracked-files=all"], wt)
    files = []
    for line in out.splitlines():
        if len(line) > 3:
            path = line[3:].strip().strip('"')
            if " -> " in path:
                path = path.split(" -> ")[-1]
            if not path.startswith(IGNORED_PREFIXES) and "__pycache__" not in path:
                files.append(path)
    return sorted(files)


def apply_chat_files(files, task, wt):
    """Write model-provided files, refusing paths outside the allow-list."""
    for rel, content in files.items():
        norm = os.path.normpath(rel)
        if norm.startswith("..") or os.path.isabs(norm) or norm not in task["allowed_files"]:
            continue
        dest = os.path.join(wt, norm)
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        with open(dest, "w") as fh:
            fh.write(content)


def sandbox_argv(argv, wt, extra_env):
    """Run a check of model-written code with no network, no home directory and no secrets."""
    env = {k: os.path.expanduser(v) for k, v in extra_env.items()}
    box = ["bwrap", "--die-with-parent", "--unshare-net", "--unshare-pid", "--ro-bind", "/", "/", "--dev", "/dev",
           "--proc", "/proc", "--tmpfs", "/run", "--tmpfs", "/tmp", "--tmpfs", HOME, "--clearenv",
           "--setenv", "PATH", "/usr/local/bin:/usr/bin:/bin", "--setenv", "HOME", "/tmp"]
    for name, value in env.items():
        box += ["--setenv", name, value]
        if os.path.isfile(value):
            box += ["--ro-bind", value, value]
    return box + ["--ro-bind", wt, wt, "--chdir", wt] + argv


def run_checks(task, wt, extra_env, sandbox=False):
    extra_env = {k: os.path.expanduser(v) for k, v in extra_env.items()}
    results = []
    for chk in task.get("checks", []):
        argv = chk if isinstance(chk, list) else shlex.split(chk)
        argv = [a.replace("{WT}", wt) for a in argv]
        full = sandbox_argv(argv, wt, extra_env) if sandbox else argv  # no bwrap means the check fails, not runs bare
        out = run_cmd(full, cwd=wt, timeout=task.get("check_timeout", 300), env=extra_env)
        results.append({"cmd": " ".join(argv)[:120], "code": out["code"], "secs": out["secs"], "tail": out["out"][-300:]})
        if out["code"] != 0:
            return False, results
    return True, results


# --------------------------------------------------------------------------- one attempt

def attempt(task, lane, state_dir, tag, extra_env, sandbox=False):
    """Run one lane once in a fresh worktree. Returns a result record (dict)."""
    repo = os.path.expanduser(task["repo"])
    rec = {"task": task["id"], "lane": lane["name"], "model": lane.get("model", lane.get("model_label", "")),
           "start": iso(), "diff": False, "allowed_only": None, "checks_ok": None, "verdict": "", "cause": "", "detail": ""}
    t0 = now()
    before = set(changed_files(repo))
    wt = make_worktree(task, "%s-%s" % (lane["name"], tag), state_dir)
    scratch = make_export(task, wt, state_dir) if lane.get("isolation") == "export" else None
    try:
        res = run_lane(lane, task, scratch or wt)
        if scratch and res.ok:  # carry every changed file back so the scope check sees it
            for rel in changed_files(scratch):
                src, dst = os.path.join(scratch, rel), os.path.join(wt, rel)
                if os.path.isfile(src):
                    os.makedirs(os.path.dirname(dst), exist_ok=True)
                    shutil.copy(src, dst)
        rec["http"] = res.http
        leaked = sorted(set(changed_files(repo)) - before)
        if leaked:  # a lane wrote into the main checkout instead of its worktree
            for rel in leaked:
                if rel in task["allowed_files"]:
                    os.remove(os.path.join(repo, rel))
            rec.update(verdict="ERROR", cause="leaked_to_main", detail=",".join(leaked)[:200], retryable=False)
            return rec
        if not res.ok:
            rec.update(verdict="ERROR", cause=res.cause, detail=res.detail, retryable=res.retryable, retry_after=res.retry_after)
            return rec
        if res.files:
            apply_chat_files(res.files, task, wt)
        files = changed_files(wt)
        rec["files"] = files
        rec["diff"] = bool(files)
        if not files:
            rec.update(verdict="NO_DIFF", cause="no_diff", detail=res.detail[-200:], retryable=True)
            return rec
        extra = [f for f in files if f not in task["allowed_files"]]
        rec["allowed_only"] = not extra
        if extra:
            rec.update(verdict="OUT_OF_SCOPE", cause="touched " + ",".join(extra)[:150], retryable=True)
            return rec
        ok, results = run_checks(task, wt, extra_env, sandbox)
        rec["checks_ok"] = ok
        rec["check_results"] = results
        if not ok:
            rec.update(verdict="CHECKS_FAILED", cause="checks", detail=results[-1]["tail"][-250:], retryable=True)
            return rec
        branch = "lane/%s-%s" % (task["id"], lane["name"])
        git(["checkout", "-q", "-B", branch], wt)
        git(["add", "--"] + files, wt)
        git(["-c", "user.name=lane-runner", "-c", "user.email=lane-runner@localhost", "commit", "-q", "-m",
             "lane-runner: %s via %s" % (task["id"], lane["name"])], wt)
        rec["branch"] = branch
        rec["commit"] = git(["rev-parse", "--short", "HEAD"], wt).strip()
        rec["verdict"] = "PASS"
        return rec
    finally:
        rec["secs"] = round(now() - t0, 1)
        remove_worktree(repo, wt)  # the commit stays on its branch in the main repo
        if scratch:
            shutil.rmtree(scratch, ignore_errors=True)


# --------------------------------------------------------------------------- config / queue

def load_config(path):
    with open(path) as fh:
        return json.load(fh)


def lane_env_names(cfg):
    names = []
    for lane in cfg["lanes"]:
        if lane.get("key_env"):
            names.append(lane["key_env"])
        names.extend(lane.get("env_keys", []))
    return names


def append_result(state_dir, rec):
    with open(os.path.join(state_dir, "results.jsonl"), "a") as fh:
        fh.write(json.dumps(rec) + "\n")


TASK_QUALITY_CAUSES = ("checks", "no_diff", "no_output", "touched")


def is_task_quality(cause):
    return bool(cause) and (cause in TASK_QUALITY_CAUSES or cause.startswith("touched"))


def try_lane(task, lane, state, state_dir, cfg, round_no=None, sleeper=time.sleep):
    """All retries for one lane. Returns the last record."""
    retries = lane.get("retries", cfg.get("retries", 2))
    rec = None
    for n in range(retries + 1):
        rec = attempt(task, lane, state_dir, "r%s-%d" % (round_no if round_no is not None else 0, n), cfg.get("env", {}), cfg.get("sandbox_checks", False))
        rec["try"] = n + 1
        if round_no is not None:
            rec["round"] = round_no
        append_result(state_dir, rec)
        state.task(task["id"])["attempts"].append({k: rec.get(k) for k in ("lane", "verdict", "cause", "secs", "start")})
        state.save()
        log("%s try %d: %s %s (%ss)" % (lane["name"], n + 1, rec["verdict"], rec.get("cause", ""), rec["secs"]))
        if rec["verdict"] == "PASS":
            state.heal(lane["name"])
            return rec
        cause = rec.get("cause", "")
        if cause == "leaked_to_main":
            state.cool(lane["name"], 24 * 3600, cause)  # unsafe lane: park it, do not retry
            return rec
        if cause == "quota":
            wait = parse_reset_seconds(rec.get("detail", ""), lane if lane["kind"] == "agent" else None)
            wait = min(wait, cfg.get("max_quota_cooldown", 7 * 86400)) if wait else lane.get(
                "quota_cooldown", cfg.get("quota_cooldown", 3600))
            state.cool(lane["name"], wait, "quota")
            return rec
        if cause in ("auth", "model_not_found"):
            state.cool(lane["name"], cfg.get("hard_fail_cooldown", 3600), cause)
            return rec
        if n < retries:
            wait = rec.get("retry_after") or backoff_seconds(n, base=lane.get("backoff", cfg.get("backoff", 5)),
                                                             cap=cfg.get("backoff_cap", 300))
            log("%s backoff %.0fs" % (lane["name"], wait))
            sleeper(wait)
    if is_task_quality((rec or {}).get("cause")):
        return rec  # the lane is healthy, this task was just too hard for it: do not punish later tasks
    state.cool(lane["name"], cfg.get("fail_cooldown", 600), (rec or {}).get("cause", "failed"))
    return rec


def run_task(task, cfg, state, state_dir, sleep_until_reset=False, sleeper=time.sleep):
    ts = state.task(task["id"])
    if ts["status"] == "done":
        log("%s already done (%s)" % (task["id"], ts.get("lane")))
        return True
    ts["status"] = "running"
    ts.setdefault("failed_lanes", [])
    state.save()
    deadline = now() + cfg.get("max_wait", 6 * 3600)
    while True:
        tried = False
        for lane in cfg["lanes"]:
            if not lane.get("enabled", True):
                continue
            if lane["name"] in ts["failed_lanes"]:
                continue  # already tried and failed on this very task
            wait = state.cooling(lane["name"])
            if wait > 0:
                log("skip %s (cooling %.0fs: %s)" % (lane["name"], wait, state.lane(lane["name"]).get("reason")))
                continue
            tried = True
            rec = try_lane(task, lane, state, state_dir, cfg, sleeper=sleeper)
            if rec and rec["verdict"] == "PASS":
                ts.update(status="done", lane=lane["name"], branch=rec.get("branch"), commit=rec.get("commit"), finished=iso())
                state.save()
                return True
            if rec and is_task_quality(rec.get("cause")):
                ts["failed_lanes"].append(lane["name"])
                state.save()
        usable = [l for l in cfg["lanes"] if l.get("enabled", True) and l["name"] not in ts["failed_lanes"]]
        if not usable:
            ts["status"] = "failed"  # every lane tried and failed this task: a person must look; queue moves on
            ts["finished"] = iso()
            state.save()
            log("%s FAILED on every lane; needs a person" % task["id"])
            return False
        pending = [state.cooling(l["name"]) for l in usable if state.cooling(l["name"]) > 0]
        if not sleep_until_reset or not pending or now() > deadline:
            ts["status"] = "waiting"
            ts["retry_at"] = iso(now() + (min(pending) if pending else cfg.get("fail_cooldown", 600)))
            state.save()
            return False
        if tried:
            continue
        nap = min(pending) + random.uniform(1, 15)
        log("all lanes cooling; sleeping %.0fs until the earliest reset" % nap)
        sleeper(nap)


def load_task(path):
    with open(path) as fh:
        task = json.load(fh)
    for key in ("id", "repo", "brief", "allowed_files"):
        if key not in task:
            raise SystemExit("task %s missing %r" % (path, key))
    return task


def lock(state_dir):
    fh = open(os.path.join(state_dir, "runner.lock"), "w")
    try:
        fcntl.flock(fh, fcntl.LOCK_EX | fcntl.LOCK_NB)
    except OSError:
        raise SystemExit("another lane-runner is already running")
    return fh


def reset_stale(state, state_dir=None, repo=None):
    """After a crash or restart: running tasks go back to pending, orphan worktrees are removed."""
    if state_dir and repo:
        root = os.path.join(state_dir, "worktrees")
        if os.path.isdir(root):
            for name in os.listdir(root):
                remove_worktree(os.path.expanduser(repo), os.path.join(root, name))
    for ts in state.data["tasks"].values():
        if ts.get("status") == "running":
            ts["status"] = "pending"
    state.save()


# --------------------------------------------------------------------------- health

def probe_lane(lane):
    """Cheap liveness probe, no repo needed. Returns (ok, cause, seconds)."""
    t0 = now()
    if lane["kind"] == "agent":
        exe = lane["argv"][0]
        if not shutil.which(exe):
            return False, "not_installed", 0.0
        probes = {"agy": ["agy", "usage"], "codex": ["codex", "login", "status"], "opencode": ["opencode", "models"]}
        out = run_cmd(probes.get(exe, [exe, "--version"]), timeout=60)
        text = out["out"]
        if exe == "agy":  # parse 'Five Hour Limit Remaining 0%' style output
            m = re.search(r"Five Hour Limit Remaining\s+(\d+)%", text)
            if m and int(m.group(1)) == 0:
                return False, "quota", round(now() - t0, 1)
        if out["code"] != 0 or out["timed_out"]:
            return False, classify(text, timed_out=out["timed_out"])[0], round(now() - t0, 1)
        return True, "", round(now() - t0, 1)
    probe_task = {"brief": "Reply with the single word ok.", "allowed_files": ["x"], "context_files": []}
    lane = dict(lane, timeout=60)
    res = run_chat_lane(lane, probe_task, ".")
    if res.http == 200 or res.cause == "no_output":  # answered; format is irrelevant for a probe
        return True, "", round(now() - t0, 1)
    return False, res.cause, round(now() - t0, 1)


def cmd_health(cfg, state):
    rows = []
    for lane in cfg["lanes"]:
        if not lane.get("enabled", True):
            continue
        ok, cause, secs = probe_lane(lane)
        if ok:
            state.heal(lane["name"])
        elif cause in ("quota", "auth", "model_not_found", "not_installed"):
            state.cool(lane["name"], cfg.get("hard_fail_cooldown", 3600), cause)
        rows.append((lane["name"], "ok" if ok else "DOWN", cause, secs))
    print("| lane | health | cause | seconds |\n|---|---|---|---|")
    for r in rows:
        print("| %s | %s | %s | %s |" % r)


# --------------------------------------------------------------------------- report

def build_report(state_dir):
    path = os.path.join(state_dir, "results.jsonl")
    rows = []
    if os.path.isfile(path):
        with open(path) as fh:
            rows = [json.loads(l) for l in fh if l.strip()]
    lines = ["| round | lane | model | try | seconds | diff | only allowed file | compiles+passes | verdict | cause |",
             "|---|---|---|---|---|---|---|---|---|---|"]

    def yn(v):
        return "-" if v is None else ("yes" if v else "no")
    for r in rows:
        cause = (r.get("cause") or "").replace("|", "/")[:60]
        if r["verdict"] == "ERROR" and r.get("detail"):
            cause += " - " + r["detail"][:90].replace("|", "/")
        lines.append("| %s | %s | %s | %s | %s | %s | %s | %s | %s | %s |" % (
            r.get("round", "-"), r["lane"], r.get("model", ""), r.get("try", 1), r.get("secs", ""), yn(r.get("diff")),
            yn(r.get("allowed_only")), yn(r.get("checks_ok")), r["verdict"], cause))
    return "\n".join(lines)


# --------------------------------------------------------------------------- CLI

def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--config", default=os.path.join(HERE, "lanes.json"))
    ap.add_argument("--state-dir", default=DEFAULT_STATE_DIR)
    sub = ap.add_subparsers(dest="cmd", required=True)
    p = sub.add_parser("run")
    p.add_argument("--task", required=True)
    p.add_argument("--sleep-until-reset", action="store_true")
    p = sub.add_parser("queue")
    p.add_argument("--dir", required=True)
    p.add_argument("--pace", type=int, default=0, help="seconds to rest between tasks")
    p.add_argument("--sleep-until-reset", action="store_true")
    p = sub.add_parser("bench")
    p.add_argument("--task", required=True)
    p.add_argument("--rounds", type=int, default=1)
    p.add_argument("--first-round", type=int, default=1)
    p.add_argument("--lanes", default="", help="comma list of lane names; default all")
    sub.add_parser("report")
    sub.add_parser("status")
    sub.add_parser("health", help="probe every lane and update cooldowns")
    args = ap.parse_args(argv)

    os.makedirs(args.state_dir, exist_ok=True)
    if args.cmd == "report":
        print(build_report(args.state_dir))
        return 0
    cfg = load_config(args.config)
    load_secrets(lane_env_names(cfg))
    state = State(os.path.join(args.state_dir, "state.json"))
    if args.cmd == "status":
        print(json.dumps({"tasks": state.data["tasks"],
                          "lanes": {k: dict(v, cooling_s=round(state.cooling(k))) for k, v in state.data["lanes"].items()}},
                         indent=1))
        return 0
    if args.cmd == "health":
        cmd_health(cfg, state)
        return 0
    _lock = lock(args.state_dir)  # noqa: F841 - held for the process lifetime
    reset_stale(state, args.state_dir, os.environ.get("LANE_REPO") or cfg.get("repo", "~/Projects/computer-science-interview-prep"))

    if args.cmd == "run":
        ok = run_task(load_task(args.task), cfg, state, args.state_dir, args.sleep_until_reset)
        return 0 if ok else EXIT_TEMPFAIL
    if args.cmd == "queue":
        rc = 0
        for name in sorted(f for f in os.listdir(args.dir) if f.endswith(".json")):
            task = load_task(os.path.join(args.dir, name))
            if not run_task(task, cfg, state, args.state_dir, args.sleep_until_reset):
                if state.task(task["id"])["status"] == "failed":
                    rc = 1  # report at the end, keep going
                    continue
                if rc == 0:
                    rc = EXIT_TEMPFAIL
                break  # lanes are cooling: keep order and wait, never skip ahead
            if args.pace:
                time.sleep(args.pace)
        return rc
    if args.cmd == "bench":
        task = load_task(args.task)
        names = [n for n in args.lanes.split(",") if n]
        lanes = [l for l in cfg["lanes"] if not names or l["name"] in names]
        bench_state = State(os.path.join(args.state_dir, "bench-state.json"))
        for rnd in range(args.first_round, args.first_round + args.rounds):
            for lane in lanes:
                try_lane(task, lane, bench_state, args.state_dir, cfg, round_no=rnd)
        print(build_report(args.state_dir))
        return 0
    return 1


if __name__ == "__main__":
    sys.exit(main())
