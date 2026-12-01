# W10: Final audits (audit)

12 tasks, first ID AT-2852, last ID AT-2863 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-2852: Full link check and anchor check on main

- id: AT-2852
- status: PLANNED
- type: sync | wave: W10 | size: S
- depends_on: AT-276, AT-2851
- branch: `agent-task/at-2852-full-link-check-and-anchor-check-on-main`
- allowed files: `docs/backlog/world-class/FINAL-AUDIT.md`
- goal: Run and record results; open follow-ups only as new backlog entries.
- checks: python3 scripts/check_repo_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Full link check and anchor check on main`

### AT-2853: Full readability and style pass report

- id: AT-2853
- status: PLANNED
- type: sync | wave: W10 | size: S
- depends_on: all AT-2851..AT-2852
- branch: `agent-task/at-2853-full-readability-and-style-pass-report`
- allowed files: `docs/backlog/world-class/FINAL-AUDIT.md`
- goal: Run and record results; open follow-ups only as new backlog entries.
- checks: python3 scripts/check_repo_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Full readability and style pass report`

### AT-2854: Re-run every checker and publish the final baseline

- id: AT-2854
- status: PLANNED
- type: sync | wave: W10 | size: S
- depends_on: all AT-2851..AT-2853
- branch: `agent-task/at-2854-re-run-every-checker-and-publish-the-final-baselin`
- allowed files: `docs/backlog/world-class/FINAL-AUDIT.md`
- goal: Run and record results; open follow-ups only as new backlog entries.
- checks: python3 scripts/check_repo_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Re-run every checker and publish the final baseline`

### AT-2855: Verify all Mermaid diagrams render in CI and the portal

- id: AT-2855
- status: PLANNED
- type: sync | wave: W10 | size: S
- depends_on: all AT-2851..AT-2854
- branch: `agent-task/at-2855-verify-all-mermaid-diagrams-render-in-ci-and-the-p`
- allowed files: `docs/backlog/world-class/FINAL-AUDIT.md`
- goal: Run and record results; open follow-ups only as new backlog entries.
- checks: python3 scripts/check_repo_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Verify all Mermaid diagrams render in CI and the portal`

### AT-2856: Re-audit unit structure across all six sections

- id: AT-2856
- status: PLANNED
- type: sync | wave: W10 | size: S
- depends_on: all AT-2851..AT-2855
- branch: `agent-task/at-2856-re-audit-unit-structure-across-all-six-sections`
- allowed files: `docs/backlog/world-class/FINAL-AUDIT.md`
- goal: Run and record results; open follow-ups only as new backlog entries.
- checks: python3 scripts/check_repo_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Re-audit unit structure across all six sections`

### AT-2857: Re-audit version tracks and tests

- id: AT-2857
- status: PLANNED
- type: sync | wave: W10 | size: S
- depends_on: all AT-2851..AT-2856
- branch: `agent-task/at-2857-re-audit-version-tracks-and-tests`
- allowed files: `docs/backlog/world-class/FINAL-AUDIT.md`
- goal: Run and record results; open follow-ups only as new backlog entries.
- checks: python3 scripts/check_repo_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Re-audit version tracks and tests`

### AT-2858: Duplicate-content scan across units

- id: AT-2858
- status: PLANNED
- type: sync | wave: W10 | size: S
- depends_on: all AT-2851..AT-2857
- branch: `agent-task/at-2858-duplicate-content-scan-across-units`
- allowed files: `docs/backlog/world-class/FINAL-AUDIT.md`
- goal: Run and record results; open follow-ups only as new backlog entries.
- checks: python3 scripts/check_repo_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Duplicate-content scan across units`

### AT-2859: Secret and personal-data scan of tracked files

- id: AT-2859
- status: PLANNED
- type: sync | wave: W10 | size: S
- depends_on: all AT-2851..AT-2858
- branch: `agent-task/at-2859-secret-and-personal-data-scan-of-tracked-files`
- allowed files: `docs/backlog/world-class/FINAL-AUDIT.md`
- goal: Run and record results; open follow-ups only as new backlog entries.
- checks: python3 scripts/check_repo_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Secret and personal-data scan of tracked files`

### AT-2860: Check licensing and originality notes in README

- id: AT-2860
- status: PLANNED
- type: sync | wave: W10 | size: S
- depends_on: all AT-2851..AT-2859
- branch: `agent-task/at-2860-check-licensing-and-originality-notes-in-readme`
- allowed files: `docs/backlog/world-class/FINAL-AUDIT.md`
- goal: Run and record results; open follow-ups only as new backlog entries.
- checks: python3 scripts/check_repo_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Check licensing and originality notes in README`

### AT-2861: Portal full build, size gate and a11y suite

- id: AT-2861
- status: PLANNED
- type: sync | wave: W10 | size: S
- depends_on: all AT-2851..AT-2860
- branch: `agent-task/at-2861-portal-full-build-size-gate-and-a11y-suite`
- allowed files: `docs/backlog/world-class/FINAL-AUDIT.md`
- goal: Run and record results; open follow-ups only as new backlog entries.
- checks: python3 scripts/check_repo_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Portal full build, size gate and a11y suite`

### AT-2862: Update docs/backlog README with the closed batch summary

- id: AT-2862
- status: PLANNED
- type: sync | wave: W10 | size: S
- depends_on: all AT-2851..AT-2861
- branch: `agent-task/at-2862-update-docs-backlog-readme-with-the-closed-batch-s`
- allowed files: `docs/backlog/world-class/FINAL-AUDIT.md`
- goal: Run and record results; open follow-ups only as new backlog entries.
- checks: python3 scripts/check_repo_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Update docs/backlog README with the closed batch summary`

### AT-2863: Write the retro: gaps left, next batch candidates

- id: AT-2863
- status: PLANNED
- type: sync | wave: W10 | size: S
- depends_on: all AT-2851..AT-2862
- branch: `agent-task/at-2863-write-the-retro-gaps-left-next-batch-candidates`
- allowed files: `docs/backlog/world-class/FINAL-AUDIT.md`
- goal: Run and record results; open follow-ups only as new backlog entries.
- checks: python3 scripts/check_repo_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `chore: Write the retro: gaps left, next batch candidates`
