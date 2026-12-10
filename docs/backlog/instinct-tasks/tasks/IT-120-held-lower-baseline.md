# IT-120: Lower the version-tracks ceiling to 0

- id: IT-120
- type: chore
- size: S
- branch: `agent-task/it-120-lower-version-tracks-ceiling`
- commit message: `chore: lower the version-tracks ceiling to 0`
- PR title: `chore: lower the version-tracks ceiling to 0`
- step: 5 of 5 in the held-unit pack
- depends_on: IT-116, IT-117, IT-118, IT-119 merged
- merge rule: open the PR and stop. A human merges it.

## Allowed files
- `.github/workflows/repo-smoke.yml` (only the `check_version_tracks.py` line of the `BASELINE` list)

## Steps
1. On current `main` run `python3 -B scripts/check_version_tracks.py | tail -1`. It must read `0 findings`. If not, change nothing and report which lines remain.
2. In `repo-smoke.yml` change the number on the `check_version_tracks.py` line from `8` to `0`.
3. Run `python3 -B scripts/check_doc_depth.py | tail -1`: it must read `0 thin`. Report it if not.

## Acceptance checks
- `python3 -B scripts/check_repo_smoke.py` exits 0 with no `FAIL` or `BLOCKED` line.
- `git diff --stat main...HEAD` shows only `.github/workflows/repo-smoke.yml`, one line changed.

## Done when
The ceiling reads 0 and CI is green.
