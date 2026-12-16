# lane_runner

A small, deterministic runner that works through a queue of coding tasks one at a time, using
whichever free or cheap AI lane is healthy, and leaves each result as a local commit on its own
branch. `lane_runner.py` never pushes; `supervisor.py` publishes its own test tasks (see "Running
unattended").

Python 3.8+, standard library only. Tests (including a real git fallback run): `python3 -m unittest discover -s scripts/lane_runner/tests`.

## How a task is fed

One JSON file per task in `scripts/lane_runner/queue/`, processed in file-name order
(prefix with `001-`, `002-`). A task file is self-contained:

| Field | Meaning |
|---|---|
| `id` | Unique name; also the branch suffix and state key |
| `repo`, `base` | Repository path and the ref to branch from (default `origin/main`) |
| `brief` | What to do, in plain words |
| `context_files` | Files whose text is pasted into the prompt for lanes that cannot read the repo |
| `allowed_files` | The only paths the lane may create or change |
| `checks` | argv lists run in the worktree; all must exit 0 |

`tasks/saga-extra-test.json` is the worked example (the benchmark task).

## What happens per task

1. Skip lanes that are cooling down (quota, auth, model gone, repeated failure).
2. Make a fresh git worktree at `base`. Agent lanes edit it directly; chat lanes return
   `=== FILE: path ===` blocks that the runner writes, but only if the path is in `allowed_files`.
   OpenCode runs in a scratch export with its own history, because it maps any clone or worktree
   of this repo back to the main checkout and writes there.
3. Fail the attempt if any file outside `allowed_files` changed, or if the main checkout got dirty.
4. Run `checks`. Only a task whose checks pass is committed, on `lane/<task>-<lane>`.
5. On failure: retry the same lane with exponential backoff and jitter, then move to the next
   lane. A quota answer cools the lane until its stated reset (codex prints it, `agy usage`
   prints it); auth and unknown-model answers cool it for an hour.
   A lane that merely gave a wrong answer (checks failed, no diff, wrong files) is skipped for
   that task only and is not cooled, so it stays available for the next task. If every lane has
   failed a task, the task is marked `failed` for a person to look at and the queue moves on.
6. If every lane is cooling, exit 75 ("try later"), or with `--sleep-until-reset` sleep until the
   earliest reset. The queue never skips ahead past a stuck task, so order is preserved.

## Restarts

All progress is in `~/.lane-runner/state.json` (written atomically, corrupt files are kept aside).
On start the runner takes a lock, removes orphan worktrees, and turns any task left `running`
back into `pending`. Cooldowns survive restarts. `results.jsonl` has one line per attempt.

## Health check

`lane_runner.py health` probes every lane cheaply (a one-word prompt for API lanes,
`agy usage`, `opencode models`, `codex login status` for CLIs) and cools the ones that are down.
Codex's login check cannot see a usage limit; the first real call does.

## Running unattended

`supervisor.py` runs the queue around the clock as the user service `lane-supervisor`, from its own
clone in `~/.lane-runner/repo`, so it never touches your checkout. Install or update:

```bash
bash scripts/lane_runner/install_supervisor.sh
```

One cycle: follow the open PR (squash merge only when every check is green), open a PR for finished
work (3 tasks, or fewer after an hour), top the queue up with tests for untested Java classes, run one
task, write `~/.lane-runner/STATUS.md`, rest 3 minutes. At most 40 tasks a day.

| Failure | What happens |
|---|---|
| Lane error or quota | Retry with backoff, cool the lane, use the next one |
| Every lane cooling | Sleep until the first reset; park the task after 3 hours |
| Task runs over 40 minutes | Its processes are killed; parked after the second time |
| Supervisor hangs | systemd watchdog restarts it after 5 minutes |
| Crash or reboot | Service restarts (needs linger); state on disk says where to resume |
| CI red | One rerun, then publishing pauses and STATUS.md names the blocker |
| OmniRoute down | Started again on 127.0.0.1 |

Pause with `touch ~/.lane-runner/PAUSE`. Stop for good with
`systemctl --user disable --now lane-supervisor`.

Safety: model-written code is compiled and run in `bwrap` with no network, an empty home directory
and no API keys. Only new `*/java/tests/*Test.java` files are published, and files using processes,
network, file system, environment or reflection APIs are refused.

Limits: a task is the unit of checkpointing (a killed task restarts from its beginning). After a
reboot with nobody logged in, `gh` may be unable to read its token from the login keyring; tasks keep
running and PRs wait until someone logs in.

## Getting results to main

The supervisor does this for the Java test tasks it generates. Tasks you queue by hand with
`lane_runner.py` stay as local `lane/*` branches for review.

## Secrets

Keys are read from the environment, then `~/.config/lane-runner/env`, then plain `export` lines in
`~/.bashrc`, and only for names listed in `lanes.json`. Values are redacted from logs.
