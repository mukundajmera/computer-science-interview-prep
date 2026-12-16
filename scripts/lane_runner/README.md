# lane_runner

A small, deterministic runner that works through a queue of coding tasks one at a time, using
whichever free or cheap AI lane is healthy, and leaves each result as a local commit on its own
branch. It never pushes and never opens a pull request; a person does that (see "Getting results
to main").

Python 3.8+, standard library only. Tests (13, including a real git fallback run): `python3 -m unittest discover -s scripts/lane_runner/tests`.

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

## Running it on a schedule (not enabled)

`systemd/lane-runner.service` and `.timer` run one queue pass every 20 minutes with 2 minutes
between tasks, which gives a steady one-after-another pace. To turn it on, a person runs:

```bash
mkdir -p ~/.config/systemd/user && cp scripts/lane_runner/systemd/lane-runner.* ~/.config/systemd/user/ && systemctl --user daemon-reload && systemctl --user enable --now lane-runner.timer
```

## Getting results to main

The runner leaves `lane/<task>-<lane>` branches locally. Per branch, a person (or an approved
agent) reviews the diff, pushes the branch, opens a PR, and merges when CI is green. The runner
stays out of that on purpose: branch protection and merging are outside its authority.

## Secrets

Keys are read from the environment, then `~/.config/lane-runner/env`, then plain `export` lines in
`~/.bashrc`, and only for names listed in `lanes.json`. Values are redacted from logs.
