# P2-HLDCONCEPTS-05 Second inspection of P1-HLDCONCEPTS-05

Phase: 2 (Instinct pass). DO NOT START until every phase 1 PR is merged to main. Check that `docs/backlog/site-audit/findings/P1-HLDCONCEPTS-05.md` exists on main; if it does not, stop and report.
Type: independent re-check. This task has no network access: use only files in this repository.

## Inputs (all in this repository)
- `docs/backlog/site-audit/phase1/P1-HLDCONCEPTS-05.md` (what was asked) and `docs/backlog/site-audit/findings/P1-HLDCONCEPTS-05.md` (what was found).
- The portal source in `apps/portal/src/` (routes, `content/registry.ts`, components) and the content folders the pages are built from.
- `docs/backlog/site-audit/LEVEL-RUBRIC.md`.

## What to do
1. For every finding in the findings file, check it against the repository source and say CONFIRMED (the source shows the cause), NOT SUPPORTED (the source contradicts it) or CANNOT TELL FROM SOURCE (needs the live site). Quote file path and line for the evidence.
2. For every page in the phase 1 task, re-read the Markdown or the route code that produces it. List problems the findings missed: cut-off content, missing sections, wrong level against the rubric, links in the Markdown that point to files that do not exist (run `python scripts/check_markdown_links.py`), empty or placeholder text.
3. List what still fails: every P0 and P1 that is not fixed in the current source, with the file that has to change.
4. Give your own level proposal for each page and mark where it differs from the phase 1 proposal.

## Output
`docs/backlog/site-audit/findings/P2-HLDCONCEPTS-05.md` with tables `Finding check` (`ID | Verdict | Evidence`), `New findings` (`ID | Page | Severity | Evidence | Fix`), `Still failing` and `Level comparison`. IDs for new findings `P2-HLDCONCEPTS-05-N01`...

## Rules
Docs only, touch only the findings file named above. Branch `site-audit/p2-hldconcepts-05`, one PR, commit `docs: site audit second inspection P2-HLDCONCEPTS-05`. Run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py` first; both must pass.
