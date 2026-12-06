# Phase 2: Instinct AI prompts (site audit 2026-12-05)

This file holds one self-contained prompt per Phase 1 task: 97 prompts in all (90 page tasks and 7 cross-cutting tasks). Give each prompt to its own Instinct AI task. They are independent, so run them in parallel.

## How to use
1. Copy one prompt block (everything between its `BEGIN PROMPT` and `END PROMPT` lines) into a new Instinct task. Attach or point it at the repository `mukundajmera/computer-science-interview-prep`, branch `main`.
2. Each prompt writes exactly one report file and opens one pull request. Nothing else changes.
3. Start a prompt only when its Phase 1 report exists on `main` (the prompt checks this and stops if it is missing).
4. When all Phase 2 PRs are merged, every page folder holds both rounds side by side, and `SUMMARY.md` is updated with the combined verdicts and the final fix plan.

## Report folder layout (shared by Phase 1 and Phase 2)
```text
docs/audit/site-audit-2026-12-05/
  SUMMARY.md                      Phase 1 findings ranked by severity, plus the fix plan
  PHASE-2-INSTINCT-PROMPTS.md     this file
  evidence/                       rendered-crawl and link-check data per task (JSON/CSV)
  <section>/P1-<TASK>.md          Phase 1 report (AGY CLI on the Linux laptop)
  <section>/P2-<TASK>.md          Phase 2 report (Instinct AI), written next to its Phase 1 report
```
Sections: `theory`, `patterns`, `lld`, `hld-concepts`, `hld`, `genai`, `coding`, `case-studies`, `interview`, `reveal`, `flashcards`, `quizzes`, `resources`, `core`, `cross-cutting`.

## Required output format (every prompt)
- Header: task id, `Round: Phase 2 (Instinct AI)`, date, the Phase 1 report path, and whether the live site was reachable.
- Table `Finding check`: `ID | Verdict | Evidence`. Verdict is CONFIRMED, NOT SUPPORTED or CANNOT TELL. Evidence quotes a repo file and line, or a live URL.
- Table `New findings`: `ID | Page | Check (1-7) | Severity | Evidence | Recommended fix`. IDs `P2-<TASK>-N01`, ...
- Table `Still failing`: every P0 and P1 not fixed on `main` today, with the file that must change.
- Table `Level comparison`: `Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?`.
- Section `Not checked`: what you could not reach and why. Never write that something was checked if it was not.
- Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

## The seven checks (used by every page prompt)
1. RENDERS: loads, one clear title (one `h1`), no raw Markdown, no raw diagram text, no broken layout, no empty sections.
2. COMPLETE: the whole lesson is on the page; it does not send the reader to GitHub or elsewhere for code, docs or answers.
3. LINKS: every site, GitHub and external link works.
4. LEVEL: the beginner / intermediate / advanced label fits the content (rubric: `docs/backlog/site-audit/LEVEL-RUBRIC.md`).
5. ORDER: the page's place in its list makes sense from beginner to advanced.
6. NAVIGATION: back to section, previous and next, without the browser back button.
7. TONE: serious interview-prep writing, no filler, no toy wording, no empty cards.

---

## P2-CASESTUDIES-01: second inspection of P1-CASESTUDIES-01

Task: P1-CASESTUDIES-01 Case studies pages 1 of 3. Section folder: `case-studies/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/case-studies/P1-CASESTUDIES-01.md`. Your output: `docs/audit/site-audit-2026-12-05/case-studies/P2-CASESTUDIES-01.md`.

````text
BEGIN PROMPT P2-CASESTUDIES-01
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-CASESTUDIES-01. It re-checks Phase 1 task P1-CASESTUDIES-01 (P1-CASESTUDIES-01 Case studies pages 1 of 3).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/case-studies/P1-CASESTUDIES-01.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-CASESTUDIES-01.json
- Original task text: docs/backlog/site-audit/phase1/P1-CASESTUDIES-01.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/case-studies/` | advanced |
| `/case-studies/airbnb-search/` | advanced |
| `/case-studies/amazon-orders/` | advanced |
| `/case-studies/chatgpt-inference/` | advanced |
| `/case-studies/diagrams/` | advanced |
| `/case-studies/discord-messaging-storage/` | advanced |
| `/case-studies/github-copilot/` | advanced |
| `/case-studies/google-spanner-truetime/` | advanced |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/case-studies/P1-CASESTUDIES-01.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/case-studies/P2-CASESTUDIES-01.md, with:
- Header: task id P2-CASESTUDIES-01, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-CASESTUDIES-01-N01, P2-CASESTUDIES-01-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-casestudies-01, commit message "docs: site audit phase 2 P2-CASESTUDIES-01", and open one pull request that touches only docs/audit/site-audit-2026-12-05/case-studies/P2-CASESTUDIES-01.md. Do not merge it.
END PROMPT P2-CASESTUDIES-01
````

---

## P2-CASESTUDIES-02: second inspection of P1-CASESTUDIES-02

Task: P1-CASESTUDIES-02 Case studies pages 2 of 3. Section folder: `case-studies/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/case-studies/P1-CASESTUDIES-02.md`. Your output: `docs/audit/site-audit-2026-12-05/case-studies/P2-CASESTUDIES-02.md`.

````text
BEGIN PROMPT P2-CASESTUDIES-02
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-CASESTUDIES-02. It re-checks Phase 1 task P1-CASESTUDIES-02 (P1-CASESTUDIES-02 Case studies pages 2 of 3).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/case-studies/P1-CASESTUDIES-02.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-CASESTUDIES-02.json
- Original task text: docs/backlog/site-audit/phase1/P1-CASESTUDIES-02.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/case-studies/instagram-feed/` | advanced |
| `/case-studies/linkedin-feed/` | advanced |
| `/case-studies/meta-memcache-tao/` | advanced |
| `/case-studies/netflix-streaming/` | advanced |
| `/case-studies/shopify-flash-sale/` | advanced |
| `/case-studies/snowflake-data-warehouse/` | advanced |
| `/case-studies/spotify-streaming/` | advanced |
| `/case-studies/stripe-ledger-engine/` | advanced |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/case-studies/P1-CASESTUDIES-02.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/case-studies/P2-CASESTUDIES-02.md, with:
- Header: task id P2-CASESTUDIES-02, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-CASESTUDIES-02-N01, P2-CASESTUDIES-02-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-casestudies-02, commit message "docs: site audit phase 2 P2-CASESTUDIES-02", and open one pull request that touches only docs/audit/site-audit-2026-12-05/case-studies/P2-CASESTUDIES-02.md. Do not merge it.
END PROMPT P2-CASESTUDIES-02
````

---

## P2-CASESTUDIES-03: second inspection of P1-CASESTUDIES-03

Task: P1-CASESTUDIES-03 Case studies pages 3 of 3. Section folder: `case-studies/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/case-studies/P1-CASESTUDIES-03.md`. Your output: `docs/audit/site-audit-2026-12-05/case-studies/P2-CASESTUDIES-03.md`.

````text
BEGIN PROMPT P2-CASESTUDIES-03
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-CASESTUDIES-03. It re-checks Phase 1 task P1-CASESTUDIES-03 (P1-CASESTUDIES-03 Case studies pages 3 of 3).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/case-studies/P1-CASESTUDIES-03.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-CASESTUDIES-03.json
- Original task text: docs/backlog/site-audit/phase1/P1-CASESTUDIES-03.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (4), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/case-studies/twitter-timeline/` | advanced |
| `/case-studies/uber-realtime/` | advanced |
| `/case-studies/whatsapp-messaging/` | advanced |
| `/case-studies/youtube-video/` | advanced |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/case-studies/P1-CASESTUDIES-03.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/case-studies/P2-CASESTUDIES-03.md, with:
- Header: task id P2-CASESTUDIES-03, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-CASESTUDIES-03-N01, P2-CASESTUDIES-03-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-casestudies-03, commit message "docs: site audit phase 2 P2-CASESTUDIES-03", and open one pull request that touches only docs/audit/site-audit-2026-12-05/case-studies/P2-CASESTUDIES-03.md. Do not merge it.
END PROMPT P2-CASESTUDIES-03
````

---

## P2-CODING-01: second inspection of P1-CODING-01

Task: P1-CODING-01 Coding problems pages 1 of 4. Section folder: `coding/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/coding/P1-CODING-01.md`. Your output: `docs/audit/site-audit-2026-12-05/coding/P2-CODING-01.md`.

````text
BEGIN PROMPT P2-CODING-01
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-CODING-01. It re-checks Phase 1 task P1-CODING-01 (P1-CODING-01 Coding problems pages 1 of 4).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/coding/P1-CODING-01.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-CODING-01.json
- Original task text: docs/backlog/site-audit/phase1/P1-CODING-01.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/coding/` | intermediate |
| `/coding/01-two-pointers/` | intermediate |
| `/coding/02-sliding-window/` | intermediate |
| `/coding/03-intervals/` | intermediate |
| `/coding/04-stacks/` | intermediate |
| `/coding/05-linked-list/` | intermediate |
| `/coding/06-binary-search/` | intermediate |
| `/coding/07-heap/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/coding/P1-CODING-01.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/coding/P2-CODING-01.md, with:
- Header: task id P2-CODING-01, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-CODING-01-N01, P2-CODING-01-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-coding-01, commit message "docs: site audit phase 2 P2-CODING-01", and open one pull request that touches only docs/audit/site-audit-2026-12-05/coding/P2-CODING-01.md. Do not merge it.
END PROMPT P2-CODING-01
````

---

## P2-CODING-02: second inspection of P1-CODING-02

Task: P1-CODING-02 Coding problems pages 2 of 4. Section folder: `coding/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/coding/P1-CODING-02.md`. Your output: `docs/audit/site-audit-2026-12-05/coding/P2-CODING-02.md`.

````text
BEGIN PROMPT P2-CODING-02
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-CODING-02. It re-checks Phase 1 task P1-CODING-02 (P1-CODING-02 Coding problems pages 2 of 4).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/coding/P1-CODING-02.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-CODING-02.json
- Original task text: docs/backlog/site-audit/phase1/P1-CODING-02.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/coding/08-dfs/` | intermediate |
| `/coding/09-bfs/` | intermediate |
| `/coding/10-backtracking/` | intermediate |
| `/coding/11-graphs/` | intermediate |
| `/coding/12-dynamic-programming/` | intermediate |
| `/coding/13-greedy/` | intermediate |
| `/coding/14-trie/` | intermediate |
| `/coding/15-prefix-sum/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/coding/P1-CODING-02.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/coding/P2-CODING-02.md, with:
- Header: task id P2-CODING-02, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-CODING-02-N01, P2-CODING-02-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-coding-02, commit message "docs: site audit phase 2 P2-CODING-02", and open one pull request that touches only docs/audit/site-audit-2026-12-05/coding/P2-CODING-02.md. Do not merge it.
END PROMPT P2-CODING-02
````

---

## P2-CODING-03: second inspection of P1-CODING-03

Task: P1-CODING-03 Coding problems pages 3 of 4. Section folder: `coding/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/coding/P1-CODING-03.md`. Your output: `docs/audit/site-audit-2026-12-05/coding/P2-CODING-03.md`.

````text
BEGIN PROMPT P2-CODING-03
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-CODING-03. It re-checks Phase 1 task P1-CODING-03 (P1-CODING-03 Coding problems pages 3 of 4).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/coding/P1-CODING-03.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-CODING-03.json
- Original task text: docs/backlog/site-audit/phase1/P1-CODING-03.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/coding/16-matrices/` | intermediate |
| `/coding/17-union-find/` | intermediate |
| `/coding/backtracking/` | intermediate |
| `/coding/bfs-dfs/` | intermediate |
| `/coding/binary-search/` | intermediate |
| `/coding/dynamic-programming/` | intermediate |
| `/coding/greedy/` | intermediate |
| `/coding/heap-priority-queue/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/coding/P1-CODING-03.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/coding/P2-CODING-03.md, with:
- Header: task id P2-CODING-03, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-CODING-03-N01, P2-CODING-03-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-coding-03, commit message "docs: site audit phase 2 P2-CODING-03", and open one pull request that touches only docs/audit/site-audit-2026-12-05/coding/P2-CODING-03.md. Do not merge it.
END PROMPT P2-CODING-03
````

---

## P2-CODING-04: second inspection of P1-CODING-04

Task: P1-CODING-04 Coding problems pages 4 of 4. Section folder: `coding/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/coding/P1-CODING-04.md`. Your output: `docs/audit/site-audit-2026-12-05/coding/P2-CODING-04.md`.

````text
BEGIN PROMPT P2-CODING-04
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-CODING-04. It re-checks Phase 1 task P1-CODING-04 (P1-CODING-04 Coding problems pages 4 of 4).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/coding/P1-CODING-04.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-CODING-04.json
- Original task text: docs/backlog/site-audit/phase1/P1-CODING-04.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (4), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/coding/sliding-window/` | intermediate |
| `/coding/trie/` | intermediate |
| `/coding/two-pointers/` | intermediate |
| `/coding/union-find/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/coding/P1-CODING-04.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/coding/P2-CODING-04.md, with:
- Header: task id P2-CODING-04, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-CODING-04-N01, P2-CODING-04-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-coding-04, commit message "docs: site audit phase 2 P2-CODING-04", and open one pull request that touches only docs/audit/site-audit-2026-12-05/coding/P2-CODING-04.md. Do not merge it.
END PROMPT P2-CODING-04
````

---

## P2-CORE-01: second inspection of P1-CORE-01

Task: P1-CORE-01 Home, start, learning paths and progress pages. Section folder: `core/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/core/P1-CORE-01.md`. Your output: `docs/audit/site-audit-2026-12-05/core/P2-CORE-01.md`.

````text
BEGIN PROMPT P2-CORE-01
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-CORE-01. It re-checks Phase 1 task P1-CORE-01 (P1-CORE-01 Home, start, learning paths and progress pages).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/core/P1-CORE-01.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-CORE-01.json
- Original task text: docs/backlog/site-audit/phase1/P1-CORE-01.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (5), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/` | - |
| `/start/` | - |
| `/start-here/` | - |
| `/learning-paths/` | - |
| `/progress/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/core/P1-CORE-01.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/core/P2-CORE-01.md, with:
- Header: task id P2-CORE-01, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-CORE-01-N01, P2-CORE-01-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-core-01, commit message "docs: site audit phase 2 P2-CORE-01", and open one pull request that touches only docs/audit/site-audit-2026-12-05/core/P2-CORE-01.md. Do not merge it.
END PROMPT P2-CORE-01
````

---

## P2-FLASHCARDS-01: second inspection of P1-FLASHCARDS-01

Task: P1-FLASHCARDS-01 Flashcards pages 1 of 3. Section folder: `flashcards/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/flashcards/P1-FLASHCARDS-01.md`. Your output: `docs/audit/site-audit-2026-12-05/flashcards/P2-FLASHCARDS-01.md`.

````text
BEGIN PROMPT P2-FLASHCARDS-01
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-FLASHCARDS-01. It re-checks Phase 1 task P1-FLASHCARDS-01 (P1-FLASHCARDS-01 Flashcards pages 1 of 3).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/flashcards/P1-FLASHCARDS-01.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-FLASHCARDS-01.json
- Original task text: docs/backlog/site-audit/phase1/P1-FLASHCARDS-01.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (10), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/flashcards/` | intermediate |
| `/flashcards/ai-coding-interview/` | - |
| `/flashcards/ai-coding-interviews/` | - |
| `/flashcards/applied-ml-system-design/` | - |
| `/flashcards/backtracking/` | - |
| `/flashcards/behavioral-interviews/` | - |
| `/flashcards/bfs-dfs/` | - |
| `/flashcards/binary-search/` | - |
| `/flashcards/database-internals/` | - |
| `/flashcards/design-patterns/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/flashcards/P1-FLASHCARDS-01.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/flashcards/P2-FLASHCARDS-01.md, with:
- Header: task id P2-FLASHCARDS-01, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-FLASHCARDS-01-N01, P2-FLASHCARDS-01-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-flashcards-01, commit message "docs: site audit phase 2 P2-FLASHCARDS-01", and open one pull request that touches only docs/audit/site-audit-2026-12-05/flashcards/P2-FLASHCARDS-01.md. Do not merge it.
END PROMPT P2-FLASHCARDS-01
````

---

## P2-FLASHCARDS-02: second inspection of P1-FLASHCARDS-02

Task: P1-FLASHCARDS-02 Flashcards pages 2 of 3. Section folder: `flashcards/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/flashcards/P1-FLASHCARDS-02.md`. Your output: `docs/audit/site-audit-2026-12-05/flashcards/P2-FLASHCARDS-02.md`.

````text
BEGIN PROMPT P2-FLASHCARDS-02
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-FLASHCARDS-02. It re-checks Phase 1 task P1-FLASHCARDS-02 (P1-FLASHCARDS-02 Flashcards pages 2 of 3).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/flashcards/P1-FLASHCARDS-02.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-FLASHCARDS-02.json
- Original task text: docs/backlog/site-audit/phase1/P1-FLASHCARDS-02.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (10), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/flashcards/distributed-storage-consensus/` | - |
| `/flashcards/distributed-systems-core/` | - |
| `/flashcards/dynamic-programming/` | - |
| `/flashcards/genai-inference-serving/` | - |
| `/flashcards/genai-rag-and-vectors/` | - |
| `/flashcards/genai-system-design/` | - |
| `/flashcards/greedy/` | - |
| `/flashcards/heap-priority-queue/` | - |
| `/flashcards/hld-concepts/` | - |
| `/flashcards/hld-projects/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/flashcards/P1-FLASHCARDS-02.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/flashcards/P2-FLASHCARDS-02.md, with:
- Header: task id P2-FLASHCARDS-02, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-FLASHCARDS-02-N01, P2-FLASHCARDS-02-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-flashcards-02, commit message "docs: site audit phase 2 P2-FLASHCARDS-02", and open one pull request that touches only docs/audit/site-audit-2026-12-05/flashcards/P2-FLASHCARDS-02.md. Do not merge it.
END PROMPT P2-FLASHCARDS-02
````

---

## P2-FLASHCARDS-03: second inspection of P1-FLASHCARDS-03

Task: P1-FLASHCARDS-03 Flashcards pages 3 of 3. Section folder: `flashcards/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/flashcards/P1-FLASHCARDS-03.md`. Your output: `docs/audit/site-audit-2026-12-05/flashcards/P2-FLASHCARDS-03.md`.

````text
BEGIN PROMPT P2-FLASHCARDS-03
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-FLASHCARDS-03. It re-checks Phase 1 task P1-FLASHCARDS-03 (P1-FLASHCARDS-03 Flashcards pages 3 of 3).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/flashcards/P1-FLASHCARDS-03.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-FLASHCARDS-03.json
- Original task text: docs/backlog/site-audit/phase1/P1-FLASHCARDS-03.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (9), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/flashcards/infra-technologies/` | - |
| `/flashcards/lld-concepts/` | - |
| `/flashcards/lld-projects/` | - |
| `/flashcards/networking-and-protocols/` | - |
| `/flashcards/salary-negotiation/` | - |
| `/flashcards/sliding-window/` | - |
| `/flashcards/trie/` | - |
| `/flashcards/two-pointers/` | - |
| `/flashcards/union-find/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/flashcards/P1-FLASHCARDS-03.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/flashcards/P2-FLASHCARDS-03.md, with:
- Header: task id P2-FLASHCARDS-03, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-FLASHCARDS-03-N01, P2-FLASHCARDS-03-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-flashcards-03, commit message "docs: site audit phase 2 P2-FLASHCARDS-03", and open one pull request that touches only docs/audit/site-audit-2026-12-05/flashcards/P2-FLASHCARDS-03.md. Do not merge it.
END PROMPT P2-FLASHCARDS-03
````

---

## P2-GENAI-01: second inspection of P1-GENAI-01

Task: P1-GENAI-01 GenAI systems pages 1 of 7. Section folder: `genai/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/genai/P1-GENAI-01.md`. Your output: `docs/audit/site-audit-2026-12-05/genai/P2-GENAI-01.md`.

````text
BEGIN PROMPT P2-GENAI-01
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-GENAI-01. It re-checks Phase 1 task P1-GENAI-01 (P1-GENAI-01 GenAI systems pages 1 of 7).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/genai/P1-GENAI-01.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-GENAI-01.json
- Original task text: docs/backlog/site-audit/phase1/P1-GENAI-01.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/genai/` | advanced |
| `/genai/concepts/agents-mcp-memory/` | advanced |
| `/genai/concepts/attention-variants-gqa-mqa/` | advanced |
| `/genai/concepts/dpo-preference-optimization/` | advanced |
| `/genai/concepts/fine-tuning-and-adaptation/` | advanced |
| `/genai/concepts/genai-design-patterns/` | advanced |
| `/genai/concepts/inference-serving/` | advanced |
| `/genai/concepts/llm-evaluation/` | advanced |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/genai/P1-GENAI-01.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/genai/P2-GENAI-01.md, with:
- Header: task id P2-GENAI-01, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-GENAI-01-N01, P2-GENAI-01-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-genai-01, commit message "docs: site audit phase 2 P2-GENAI-01", and open one pull request that touches only docs/audit/site-audit-2026-12-05/genai/P2-GENAI-01.md. Do not merge it.
END PROMPT P2-GENAI-01
````

---

## P2-GENAI-02: second inspection of P1-GENAI-02

Task: P1-GENAI-02 GenAI systems pages 2 of 7. Section folder: `genai/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/genai/P1-GENAI-02.md`. Your output: `docs/audit/site-audit-2026-12-05/genai/P2-GENAI-02.md`.

````text
BEGIN PROMPT P2-GENAI-02
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-GENAI-02. It re-checks Phase 1 task P1-GENAI-02 (P1-GENAI-02 GenAI systems pages 2 of 7).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/genai/P1-GENAI-02.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-GENAI-02.json
- Original task text: docs/backlog/site-audit/phase1/P1-GENAI-02.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/genai/concepts/llm-system-design/` | advanced |
| `/genai/concepts/llmops-observability/` | advanced |
| `/genai/concepts/ml-generalization/` | advanced |
| `/genai/concepts/model-adaptation-lora/` | advanced |
| `/genai/concepts/model-routing-orchestration/` | advanced |
| `/genai/concepts/prompting-tools-agents/` | advanced |
| `/genai/concepts/rag-architecture/` | advanced |
| `/genai/concepts/rope-positional-embedding/` | advanced |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/genai/P1-GENAI-02.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/genai/P2-GENAI-02.md, with:
- Header: task id P2-GENAI-02, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-GENAI-02-N01, P2-GENAI-02-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-genai-02, commit message "docs: site audit phase 2 P2-GENAI-02", and open one pull request that touches only docs/audit/site-audit-2026-12-05/genai/P2-GENAI-02.md. Do not merge it.
END PROMPT P2-GENAI-02
````

---

## P2-GENAI-03: second inspection of P1-GENAI-03

Task: P1-GENAI-03 GenAI systems pages 3 of 7. Section folder: `genai/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/genai/P1-GENAI-03.md`. Your output: `docs/audit/site-audit-2026-12-05/genai/P2-GENAI-03.md`.

````text
BEGIN PROMPT P2-GENAI-03
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-GENAI-03. It re-checks Phase 1 task P1-GENAI-03 (P1-GENAI-03 GenAI systems pages 3 of 7).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/genai/P1-GENAI-03.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-GENAI-03.json
- Original task text: docs/backlog/site-audit/phase1/P1-GENAI-03.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/genai/concepts/safety-eval/` | advanced |
| `/genai/concepts/safety-governance/` | advanced |
| `/genai/concepts/streaming-kv-cache/` | advanced |
| `/genai/concepts/token-cost-latency/` | advanced |
| `/genai/concepts/vector-databases/` | advanced |
| `/genai/hld/agentic-workflow-orchestrator/` | advanced |
| `/genai/hld/ai-coding-copilot/` | advanced |
| `/genai/hld/ai-search-engine/` | advanced |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/genai/P1-GENAI-03.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/genai/P2-GENAI-03.md, with:
- Header: task id P2-GENAI-03, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-GENAI-03-N01, P2-GENAI-03-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-genai-03, commit message "docs: site audit phase 2 P2-GENAI-03", and open one pull request that touches only docs/audit/site-audit-2026-12-05/genai/P2-GENAI-03.md. Do not merge it.
END PROMPT P2-GENAI-03
````

---

## P2-GENAI-04: second inspection of P1-GENAI-04

Task: P1-GENAI-04 GenAI systems pages 4 of 7. Section folder: `genai/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/genai/P1-GENAI-04.md`. Your output: `docs/audit/site-audit-2026-12-05/genai/P2-GENAI-04.md`.

````text
BEGIN PROMPT P2-GENAI-04
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-GENAI-04. It re-checks Phase 1 task P1-GENAI-04 (P1-GENAI-04 GenAI systems pages 4 of 7).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/genai/P1-GENAI-04.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-GENAI-04.json
- Original task text: docs/backlog/site-audit/phase1/P1-GENAI-04.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/genai/hld/document-qa-rag/` | advanced |
| `/genai/hld/fine-tuning-pipeline/` | advanced |
| `/genai/hld/inference-serving-platform/` | advanced |
| `/genai/hld/llm-eval-benchmark-platform/` | advanced |
| `/genai/hld/llm-evaluation-safety-platform/` | advanced |
| `/genai/hld/llm-inference-serving-engine/` | advanced |
| `/genai/hld/llm-safety-eval-platform/` | advanced |
| `/genai/hld/multi-tenant-chat-assistant/` | advanced |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/genai/P1-GENAI-04.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/genai/P2-GENAI-04.md, with:
- Header: task id P2-GENAI-04, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-GENAI-04-N01, P2-GENAI-04-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-genai-04, commit message "docs: site audit phase 2 P2-GENAI-04", and open one pull request that touches only docs/audit/site-audit-2026-12-05/genai/P2-GENAI-04.md. Do not merge it.
END PROMPT P2-GENAI-04
````

---

## P2-GENAI-05: second inspection of P1-GENAI-05

Task: P1-GENAI-05 GenAI systems pages 5 of 7. Section folder: `genai/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/genai/P1-GENAI-05.md`. Your output: `docs/audit/site-audit-2026-12-05/genai/P2-GENAI-05.md`.

````text
BEGIN PROMPT P2-GENAI-05
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-GENAI-05. It re-checks Phase 1 task P1-GENAI-05 (P1-GENAI-05 GenAI systems pages 5 of 7).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/genai/P1-GENAI-05.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-GENAI-05.json
- Original task text: docs/backlog/site-audit/phase1/P1-GENAI-05.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/genai/hld/multi-tenant-enterprise-rag/` | advanced |
| `/genai/hld/recommendation-feature-store/` | advanced |
| `/genai/hld/semantic-retrieval-platform/` | advanced |
| `/genai/hld/text-to-sql-assistant/` | advanced |
| `/genai/hld/voice-assistant/` | advanced |
| `/genai/lld/ai-safety-guardrails/` | advanced |
| `/genai/lld/chunker-metadata-indexer/` | advanced |
| `/genai/lld/context-window-manager/` | advanced |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/genai/P1-GENAI-05.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/genai/P2-GENAI-05.md, with:
- Header: task id P2-GENAI-05, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-GENAI-05-N01, P2-GENAI-05-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-genai-05, commit message "docs: site audit phase 2 P2-GENAI-05", and open one pull request that touches only docs/audit/site-audit-2026-12-05/genai/P2-GENAI-05.md. Do not merge it.
END PROMPT P2-GENAI-05
````

---

## P2-GENAI-06: second inspection of P1-GENAI-06

Task: P1-GENAI-06 GenAI systems pages 6 of 7. Section folder: `genai/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/genai/P1-GENAI-06.md`. Your output: `docs/audit/site-audit-2026-12-05/genai/P2-GENAI-06.md`.

````text
BEGIN PROMPT P2-GENAI-06
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-GENAI-06. It re-checks Phase 1 task P1-GENAI-06 (P1-GENAI-06 GenAI systems pages 6 of 7).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/genai/P1-GENAI-06.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-GENAI-06.json
- Original task text: docs/backlog/site-audit/phase1/P1-GENAI-06.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/genai/lld/conversation-memory-store/` | advanced |
| `/genai/lld/embedding-service/` | advanced |
| `/genai/lld/evaluation-harness/` | advanced |
| `/genai/lld/llm-request-orchestrator/` | advanced |
| `/genai/lld/multi-agent-orchestrator/` | advanced |
| `/genai/lld/prompt-builder/` | advanced |
| `/genai/lld/retriever-ranker/` | advanced |
| `/genai/lld/safety-filter-policy-engine/` | advanced |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/genai/P1-GENAI-06.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/genai/P2-GENAI-06.md, with:
- Header: task id P2-GENAI-06, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-GENAI-06-N01, P2-GENAI-06-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-genai-06, commit message "docs: site audit phase 2 P2-GENAI-06", and open one pull request that touches only docs/audit/site-audit-2026-12-05/genai/P2-GENAI-06.md. Do not merge it.
END PROMPT P2-GENAI-06
````

---

## P2-GENAI-07: second inspection of P1-GENAI-07

Task: P1-GENAI-07 GenAI systems pages 7 of 7. Section folder: `genai/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/genai/P1-GENAI-07.md`. Your output: `docs/audit/site-audit-2026-12-05/genai/P2-GENAI-07.md`.

````text
BEGIN PROMPT P2-GENAI-07
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-GENAI-07. It re-checks Phase 1 task P1-GENAI-07 (P1-GENAI-07 GenAI systems pages 7 of 7).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/genai/P1-GENAI-07.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-GENAI-07.json
- Original task text: docs/backlog/site-audit/phase1/P1-GENAI-07.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (6), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/genai/lld/semantic-embedding-cache/` | advanced |
| `/genai/lld/speculative-decoding-cache/` | advanced |
| `/genai/lld/streaming-token-aggregator/` | advanced |
| `/genai/lld/token-streaming-server/` | advanced |
| `/genai/lld/tool-router/` | advanced |
| `/genai/lld/vector-store-inverted-index/` | advanced |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/genai/P1-GENAI-07.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/genai/P2-GENAI-07.md, with:
- Header: task id P2-GENAI-07, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-GENAI-07-N01, P2-GENAI-07-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-genai-07, commit message "docs: site audit phase 2 P2-GENAI-07", and open one pull request that touches only docs/audit/site-audit-2026-12-05/genai/P2-GENAI-07.md. Do not merge it.
END PROMPT P2-GENAI-07
````

---

## P2-HLD-01: second inspection of P1-HLD-01

Task: P1-HLD-01 HLD projects pages 1 of 7. Section folder: `hld/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/hld/P1-HLD-01.md`. Your output: `docs/audit/site-audit-2026-12-05/hld/P2-HLD-01.md`.

````text
BEGIN PROMPT P2-HLD-01
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-HLD-01. It re-checks Phase 1 task P1-HLD-01 (P1-HLD-01 HLD projects pages 1 of 7).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/hld/P1-HLD-01.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-HLD-01.json
- Original task text: docs/backlog/site-audit/phase1/P1-HLD-01.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/hld/` | advanced |
| `/hld/ad-click-aggregator/` | advanced |
| `/hld/api-gateway/` | intermediate |
| `/hld/bot-detection-platform/` | advanced |
| `/hld/bot-detection/` | intermediate |
| `/hld/brokerage-platform/` | advanced |
| `/hld/chat-service/` | intermediate |
| `/hld/collaborative-doc-editor/` | advanced |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/hld/P1-HLD-01.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/hld/P2-HLD-01.md, with:
- Header: task id P2-HLD-01, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-HLD-01-N01, P2-HLD-01-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-hld-01, commit message "docs: site audit phase 2 P2-HLD-01", and open one pull request that touches only docs/audit/site-audit-2026-12-05/hld/P2-HLD-01.md. Do not merge it.
END PROMPT P2-HLD-01
````

---

## P2-HLD-02: second inspection of P1-HLD-02

Task: P1-HLD-02 HLD projects pages 2 of 7. Section folder: `hld/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/hld/P1-HLD-02.md`. Your output: `docs/audit/site-audit-2026-12-05/hld/P2-HLD-02.md`.

````text
BEGIN PROMPT P2-HLD-02
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-HLD-02. It re-checks Phase 1 task P1-HLD-02 (P1-HLD-02 HLD projects pages 2 of 7).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/hld/P1-HLD-02.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-HLD-02.json
- Original task text: docs/backlog/site-audit/phase1/P1-HLD-02.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/hld/content-delivery-network/` | intermediate |
| `/hld/content-moderation-platform/` | advanced |
| `/hld/content-moderation/` | intermediate |
| `/hld/digital-wallet/` | advanced |
| `/hld/distributed-cache/` | intermediate |
| `/hld/distributed-cloud-storage-s3/` | advanced |
| `/hld/distributed-email-service/` | intermediate |
| `/hld/distributed-lock/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/hld/P1-HLD-02.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/hld/P2-HLD-02.md, with:
- Header: task id P2-HLD-02, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-HLD-02-N01, P2-HLD-02-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-hld-02, commit message "docs: site audit phase 2 P2-HLD-02", and open one pull request that touches only docs/audit/site-audit-2026-12-05/hld/P2-HLD-02.md. Do not merge it.
END PROMPT P2-HLD-02
````

---

## P2-HLD-03: second inspection of P1-HLD-03

Task: P1-HLD-03 HLD projects pages 3 of 7. Section folder: `hld/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/hld/P1-HLD-03.md`. Your output: `docs/audit/site-audit-2026-12-05/hld/P2-HLD-03.md`.

````text
BEGIN PROMPT P2-HLD-03
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-HLD-03. It re-checks Phase 1 task P1-HLD-03 (P1-HLD-03 HLD projects pages 3 of 7).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/hld/P1-HLD-03.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-HLD-03.json
- Original task text: docs/backlog/site-audit/phase1/P1-HLD-03.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/hld/distributed-object-storage/` | intermediate |
| `/hld/distributed-tracing-system/` | intermediate |
| `/hld/distributed-tracing/` | intermediate |
| `/hld/distributed-unique-id-snowflake/` | intermediate |
| `/hld/distributed-workflow-orchestrator/` | intermediate |
| `/hld/ecommerce-backend/` | intermediate |
| `/hld/file-storage/` | intermediate |
| `/hld/google-maps/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/hld/P1-HLD-03.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/hld/P2-HLD-03.md, with:
- Header: task id P2-HLD-03, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-HLD-03-N01, P2-HLD-03-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-hld-03, commit message "docs: site audit phase 2 P2-HLD-03", and open one pull request that touches only docs/audit/site-audit-2026-12-05/hld/P2-HLD-03.md. Do not merge it.
END PROMPT P2-HLD-03
````

---

## P2-HLD-04: second inspection of P1-HLD-04

Task: P1-HLD-04 HLD projects pages 4 of 7. Section folder: `hld/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/hld/P1-HLD-04.md`. Your output: `docs/audit/site-audit-2026-12-05/hld/P2-HLD-04.md`.

````text
BEGIN PROMPT P2-HLD-04
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-HLD-04. It re-checks Phase 1 task P1-HLD-04 (P1-HLD-04 HLD projects pages 4 of 7).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/hld/P1-HLD-04.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-HLD-04.json
- Original task text: docs/backlog/site-audit/phase1/P1-HLD-04.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/hld/job-scheduler/` | advanced |
| `/hld/kafka-distributed-broker/` | intermediate |
| `/hld/key-value-store/` | intermediate |
| `/hld/live-comments/` | advanced |
| `/hld/live-video-streaming-pipeline/` | intermediate |
| `/hld/metrics-monitoring/` | intermediate |
| `/hld/multi-region-active-active/` | intermediate |
| `/hld/nearby-friends/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/hld/P1-HLD-04.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/hld/P2-HLD-04.md, with:
- Header: task id P2-HLD-04, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-HLD-04-N01, P2-HLD-04-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-hld-04, commit message "docs: site audit phase 2 P2-HLD-04", and open one pull request that touches only docs/audit/site-audit-2026-12-05/hld/P2-HLD-04.md. Do not merge it.
END PROMPT P2-HLD-04
````

---

## P2-HLD-05: second inspection of P1-HLD-05

Task: P1-HLD-05 HLD projects pages 5 of 7. Section folder: `hld/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/hld/P1-HLD-05.md`. Your output: `docs/audit/site-audit-2026-12-05/hld/P2-HLD-05.md`.

````text
BEGIN PROMPT P2-HLD-05
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-HLD-05. It re-checks Phase 1 task P1-HLD-05 (P1-HLD-05 HLD projects pages 5 of 7).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/hld/P1-HLD-05.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-HLD-05.json
- Original task text: docs/backlog/site-audit/phase1/P1-HLD-05.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/hld/news-feed/` | intermediate |
| `/hld/notification-service/` | intermediate |
| `/hld/online-auction/` | advanced |
| `/hld/pastebin/` | beginner |
| `/hld/payment-system/` | advanced |
| `/hld/price-tracking-service/` | advanced |
| `/hld/proximity-service-yelp/` | intermediate |
| `/hld/quick-commerce-delivery/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/hld/P1-HLD-05.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/hld/P2-HLD-05.md, with:
- Header: task id P2-HLD-05, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-HLD-05-N01, P2-HLD-05-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-hld-05, commit message "docs: site audit phase 2 P2-HLD-05", and open one pull request that touches only docs/audit/site-audit-2026-12-05/hld/P2-HLD-05.md. Do not merge it.
END PROMPT P2-HLD-05
````

---

## P2-HLD-06: second inspection of P1-HLD-06

Task: P1-HLD-06 HLD projects pages 6 of 7. Section folder: `hld/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/hld/P1-HLD-06.md`. Your output: `docs/audit/site-audit-2026-12-05/hld/P2-HLD-06.md`.

````text
BEGIN PROMPT P2-HLD-06
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-HLD-06. It re-checks Phase 1 task P1-HLD-06 (P1-HLD-06 HLD projects pages 6 of 7).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/hld/P1-HLD-06.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-HLD-06.json
- Original task text: docs/backlog/site-audit/phase1/P1-HLD-06.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/hld/realtime-gaming-leaderboard/` | intermediate |
| `/hld/realtime-metrics-platform/` | intermediate |
| `/hld/ride-sharing/` | intermediate |
| `/hld/search-autocomplete/` | intermediate |
| `/hld/social-graph-engine-tao/` | intermediate |
| `/hld/social-post-search/` | advanced |
| `/hld/stock-exchange-matching-engine/` | intermediate |
| `/hld/ticketing-platform/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/hld/P1-HLD-06.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/hld/P2-HLD-06.md, with:
- Header: task id P2-HLD-06, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-HLD-06-N01, P2-HLD-06-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-hld-06, commit message "docs: site audit phase 2 P2-HLD-06", and open one pull request that touches only docs/audit/site-audit-2026-12-05/hld/P2-HLD-06.md. Do not merge it.
END PROMPT P2-HLD-06
````

---

## P2-HLD-07: second inspection of P1-HLD-07

Task: P1-HLD-07 HLD projects pages 7 of 7. Section folder: `hld/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/hld/P1-HLD-07.md`. Your output: `docs/audit/site-audit-2026-12-05/hld/P2-HLD-07.md`.

````text
BEGIN PROMPT P2-HLD-07
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-HLD-07. It re-checks Phase 1 task P1-HLD-07 (P1-HLD-07 HLD projects pages 7 of 7).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/hld/P1-HLD-07.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-HLD-07.json
- Original task text: docs/backlog/site-audit/phase1/P1-HLD-07.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (7), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/hld/tools/` | intermediate |
| `/hld/typeahead-autocomplete/` | intermediate |
| `/hld/unique-id-generator/` | intermediate |
| `/hld/url-shortener/` | beginner |
| `/hld/video-recommendations/` | intermediate |
| `/hld/video-streaming/` | advanced |
| `/hld/web-crawler/` | advanced |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/hld/P1-HLD-07.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/hld/P2-HLD-07.md, with:
- Header: task id P2-HLD-07, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-HLD-07-N01, P2-HLD-07-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-hld-07, commit message "docs: site audit phase 2 P2-HLD-07", and open one pull request that touches only docs/audit/site-audit-2026-12-05/hld/P2-HLD-07.md. Do not merge it.
END PROMPT P2-HLD-07
````

---

## P2-HLDCONCEPTS-01: second inspection of P1-HLDCONCEPTS-01

Task: P1-HLDCONCEPTS-01 HLD concepts pages 1 of 9. Section folder: `hld-concepts/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-01.md`. Your output: `docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-01.md`.

````text
BEGIN PROMPT P2-HLDCONCEPTS-01
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-HLDCONCEPTS-01. It re-checks Phase 1 task P1-HLDCONCEPTS-01 (P1-HLDCONCEPTS-01 HLD concepts pages 1 of 9).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-01.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-01.json
- Original task text: docs/backlog/site-audit/phase1/P1-HLDCONCEPTS-01.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/hld-concepts/` | intermediate |
| `/hld-concepts/api-design/` | intermediate |
| `/hld-concepts/api-gateway/` | intermediate |
| `/hld-concepts/cache-invalidation-patterns/` | intermediate |
| `/hld-concepts/caching/` | intermediate |
| `/hld-concepts/cap-theorem/` | intermediate |
| `/hld-concepts/cassandra/` | intermediate |
| `/hld-concepts/cdn/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-01.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-01.md, with:
- Header: task id P2-HLDCONCEPTS-01, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-HLDCONCEPTS-01-N01, P2-HLDCONCEPTS-01-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-hldconcepts-01, commit message "docs: site audit phase 2 P2-HLDCONCEPTS-01", and open one pull request that touches only docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-01.md. Do not merge it.
END PROMPT P2-HLDCONCEPTS-01
````

---

## P2-HLDCONCEPTS-02: second inspection of P1-HLDCONCEPTS-02

Task: P1-HLDCONCEPTS-02 HLD concepts pages 2 of 9. Section folder: `hld-concepts/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-02.md`. Your output: `docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-02.md`.

````text
BEGIN PROMPT P2-HLDCONCEPTS-02
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-HLDCONCEPTS-02. It re-checks Phase 1 task P1-HLDCONCEPTS-02 (P1-HLDCONCEPTS-02 HLD concepts pages 2 of 9).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-02.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-02.json
- Original task text: docs/backlog/site-audit/phase1/P1-HLDCONCEPTS-02.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/hld-concepts/consistent-hashing/` | intermediate |
| `/hld-concepts/contention-control/` | intermediate |
| `/hld-concepts/data-partitioning/` | intermediate |
| `/hld-concepts/database-isolation-levels/` | intermediate |
| `/hld-concepts/database-live-resharding/` | intermediate |
| `/hld-concepts/database-replication/` | intermediate |
| `/hld-concepts/database-sharding/` | intermediate |
| `/hld-concepts/distributed-consensus-raft/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-02.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-02.md, with:
- Header: task id P2-HLDCONCEPTS-02, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-HLDCONCEPTS-02-N01, P2-HLDCONCEPTS-02-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-hldconcepts-02, commit message "docs: site audit phase 2 P2-HLDCONCEPTS-02", and open one pull request that touches only docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-02.md. Do not merge it.
END PROMPT P2-HLDCONCEPTS-02
````

---

## P2-HLDCONCEPTS-03: second inspection of P1-HLDCONCEPTS-03

Task: P1-HLDCONCEPTS-03 HLD concepts pages 3 of 9. Section folder: `hld-concepts/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-03.md`. Your output: `docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-03.md`.

````text
BEGIN PROMPT P2-HLDCONCEPTS-03
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-HLDCONCEPTS-03. It re-checks Phase 1 task P1-HLDCONCEPTS-03 (P1-HLDCONCEPTS-03 HLD concepts pages 3 of 9).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-03.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-03.json
- Original task text: docs/backlog/site-audit/phase1/P1-HLDCONCEPTS-03.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/hld-concepts/distributed-coordination/` | intermediate |
| `/hld-concepts/distributed-rate-limiting-scale/` | intermediate |
| `/hld-concepts/distributed-transactions-saga-outbox/` | intermediate |
| `/hld-concepts/distributed-transactions/` | intermediate |
| `/hld-concepts/distributed-unique-id/` | intermediate |
| `/hld-concepts/dns/` | intermediate |
| `/hld-concepts/dynamodb/` | intermediate |
| `/hld-concepts/elasticsearch/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-03.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-03.md, with:
- Header: task id P2-HLDCONCEPTS-03, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-HLDCONCEPTS-03-N01, P2-HLDCONCEPTS-03-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-hldconcepts-03, commit message "docs: site audit phase 2 P2-HLDCONCEPTS-03", and open one pull request that touches only docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-03.md. Do not merge it.
END PROMPT P2-HLDCONCEPTS-03
````

---

## P2-HLDCONCEPTS-04: second inspection of P1-HLDCONCEPTS-04

Task: P1-HLDCONCEPTS-04 HLD concepts pages 4 of 9. Section folder: `hld-concepts/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-04.md`. Your output: `docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-04.md`.

````text
BEGIN PROMPT P2-HLDCONCEPTS-04
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-HLDCONCEPTS-04. It re-checks Phase 1 task P1-HLDCONCEPTS-04 (P1-HLDCONCEPTS-04 HLD concepts pages 4 of 9).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-04.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-04.json
- Original task text: docs/backlog/site-audit/phase1/P1-HLDCONCEPTS-04.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/hld-concepts/flink/` | intermediate |
| `/hld-concepts/idempotency/` | intermediate |
| `/hld-concepts/kafka/` | intermediate |
| `/hld-concepts/large-blob-handling/` | intermediate |
| `/hld-concepts/load-balancing/` | intermediate |
| `/hld-concepts/logical-clocks-truetime/` | intermediate |
| `/hld-concepts/long-running-tasks/` | intermediate |
| `/hld-concepts/message-queue-evolution/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-04.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-04.md, with:
- Header: task id P2-HLDCONCEPTS-04, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-HLDCONCEPTS-04-N01, P2-HLDCONCEPTS-04-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-hldconcepts-04, commit message "docs: site audit phase 2 P2-HLDCONCEPTS-04", and open one pull request that touches only docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-04.md. Do not merge it.
END PROMPT P2-HLDCONCEPTS-04
````

---

## P2-HLDCONCEPTS-05: second inspection of P1-HLDCONCEPTS-05

Task: P1-HLDCONCEPTS-05 HLD concepts pages 5 of 9. Section folder: `hld-concepts/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-05.md`. Your output: `docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-05.md`.

````text
BEGIN PROMPT P2-HLDCONCEPTS-05
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-HLDCONCEPTS-05. It re-checks Phase 1 task P1-HLDCONCEPTS-05 (P1-HLDCONCEPTS-05 HLD concepts pages 5 of 9).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-05.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-05.json
- Original task text: docs/backlog/site-audit/phase1/P1-HLDCONCEPTS-05.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/hld-concepts/message-queues/` | intermediate |
| `/hld-concepts/microservice-security/` | intermediate |
| `/hld-concepts/microservices-communication/` | intermediate |
| `/hld-concepts/mlops/` | intermediate |
| `/hld-concepts/mongodb/` | intermediate |
| `/hld-concepts/monitoring-observability/` | intermediate |
| `/hld-concepts/multi-region-active-active/` | intermediate |
| `/hld-concepts/mysql/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-05.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-05.md, with:
- Header: task id P2-HLDCONCEPTS-05, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-HLDCONCEPTS-05-N01, P2-HLDCONCEPTS-05-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-hldconcepts-05, commit message "docs: site audit phase 2 P2-HLDCONCEPTS-05", and open one pull request that touches only docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-05.md. Do not merge it.
END PROMPT P2-HLDCONCEPTS-05
````

---

## P2-HLDCONCEPTS-06: second inspection of P1-HLDCONCEPTS-06

Task: P1-HLDCONCEPTS-06 HLD concepts pages 6 of 9. Section folder: `hld-concepts/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-06.md`. Your output: `docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-06.md`.

````text
BEGIN PROMPT P2-HLDCONCEPTS-06
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-HLDCONCEPTS-06. It re-checks Phase 1 task P1-HLDCONCEPTS-06 (P1-HLDCONCEPTS-06 HLD concepts pages 6 of 9).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-06.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-06.json
- Original task text: docs/backlog/site-audit/phase1/P1-HLDCONCEPTS-06.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/hld-concepts/network-protocol-evolution/` | intermediate |
| `/hld-concepts/nosql-databases/` | intermediate |
| `/hld-concepts/object-storage/` | intermediate |
| `/hld-concepts/observability/` | intermediate |
| `/hld-concepts/pacelc-theorem/` | intermediate |
| `/hld-concepts/pattern-selection/` | intermediate |
| `/hld-concepts/postgresql/` | intermediate |
| `/hld-concepts/rate-limiting/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-06.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-06.md, with:
- Header: task id P2-HLDCONCEPTS-06, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-HLDCONCEPTS-06-N01, P2-HLDCONCEPTS-06-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-hldconcepts-06, commit message "docs: site audit phase 2 P2-HLDCONCEPTS-06", and open one pull request that touches only docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-06.md. Do not merge it.
END PROMPT P2-HLDCONCEPTS-06
````

---

## P2-HLDCONCEPTS-07: second inspection of P1-HLDCONCEPTS-07

Task: P1-HLDCONCEPTS-07 HLD concepts pages 7 of 9. Section folder: `hld-concepts/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-07.md`. Your output: `docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-07.md`.

````text
BEGIN PROMPT P2-HLDCONCEPTS-07
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-HLDCONCEPTS-07. It re-checks Phase 1 task P1-HLDCONCEPTS-07 (P1-HLDCONCEPTS-07 HLD concepts pages 7 of 9).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-07.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-07.json
- Original task text: docs/backlog/site-audit/phase1/P1-HLDCONCEPTS-07.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/hld-concepts/read-scaling/` | intermediate |
| `/hld-concepts/real-time-updates/` | intermediate |
| `/hld-concepts/redis/` | intermediate |
| `/hld-concepts/relational-databases/` | intermediate |
| `/hld-concepts/resilience-patterns/` | intermediate |
| `/hld-concepts/resilience/` | intermediate |
| `/hld-concepts/search-systems/` | intermediate |
| `/hld-concepts/service-discovery/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-07.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-07.md, with:
- Header: task id P2-HLDCONCEPTS-07, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-HLDCONCEPTS-07-N01, P2-HLDCONCEPTS-07-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-hldconcepts-07, commit message "docs: site audit phase 2 P2-HLDCONCEPTS-07", and open one pull request that touches only docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-07.md. Do not merge it.
END PROMPT P2-HLDCONCEPTS-07
````

---

## P2-HLDCONCEPTS-08: second inspection of P1-HLDCONCEPTS-08

Task: P1-HLDCONCEPTS-08 HLD concepts pages 8 of 9. Section folder: `hld-concepts/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-08.md`. Your output: `docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-08.md`.

````text
BEGIN PROMPT P2-HLDCONCEPTS-08
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-HLDCONCEPTS-08. It re-checks Phase 1 task P1-HLDCONCEPTS-08 (P1-HLDCONCEPTS-08 HLD concepts pages 8 of 9).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-08.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-08.json
- Original task text: docs/backlog/site-audit/phase1/P1-HLDCONCEPTS-08.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/hld-concepts/sql-fundamentals/` | intermediate |
| `/hld-concepts/sql-vs-nosql/` | intermediate |
| `/hld-concepts/storage-engine-internals/` | intermediate |
| `/hld-concepts/stream-processing/` | intermediate |
| `/hld-concepts/time-series-databases/` | intermediate |
| `/hld-concepts/websockets/` | intermediate |
| `/hld-concepts/workflow-orchestration/` | intermediate |
| `/hld-concepts/write-scaling/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-08.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-08.md, with:
- Header: task id P2-HLDCONCEPTS-08, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-HLDCONCEPTS-08-N01, P2-HLDCONCEPTS-08-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-hldconcepts-08, commit message "docs: site audit phase 2 P2-HLDCONCEPTS-08", and open one pull request that touches only docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-08.md. Do not merge it.
END PROMPT P2-HLDCONCEPTS-08
````

---

## P2-HLDCONCEPTS-09: second inspection of P1-HLDCONCEPTS-09

Task: P1-HLDCONCEPTS-09 HLD concepts pages 9 of 9. Section folder: `hld-concepts/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-09.md`. Your output: `docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-09.md`.

````text
BEGIN PROMPT P2-HLDCONCEPTS-09
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-HLDCONCEPTS-09. It re-checks Phase 1 task P1-HLDCONCEPTS-09 (P1-HLDCONCEPTS-09 HLD concepts pages 9 of 9).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-09.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-09.json
- Original task text: docs/backlog/site-audit/phase1/P1-HLDCONCEPTS-09.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (1), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/hld-concepts/zookeeper/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-09.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-09.md, with:
- Header: task id P2-HLDCONCEPTS-09, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-HLDCONCEPTS-09-N01, P2-HLDCONCEPTS-09-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-hldconcepts-09, commit message "docs: site audit phase 2 P2-HLDCONCEPTS-09", and open one pull request that touches only docs/audit/site-audit-2026-12-05/hld-concepts/P2-HLDCONCEPTS-09.md. Do not merge it.
END PROMPT P2-HLDCONCEPTS-09
````

---

## P2-INTERVIEW-01: second inspection of P1-INTERVIEW-01

Task: P1-INTERVIEW-01 Interview mode pages 1 of 8. Section folder: `interview/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-01.md`. Your output: `docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-01.md`.

````text
BEGIN PROMPT P2-INTERVIEW-01
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-INTERVIEW-01. It re-checks Phase 1 task P1-INTERVIEW-01 (P1-INTERVIEW-01 Interview mode pages 1 of 8).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-01.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-INTERVIEW-01.json
- Original task text: docs/backlog/site-audit/phase1/P1-INTERVIEW-01.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (14), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/interview/` | advanced |
| `/interview/behavioral/behavioral-big-three/` | - |
| `/interview/behavioral/behavioral-leadership-deep-dive/` | - |
| `/interview/behavioral/behavioral-special-rounds/` | - |
| `/interview/coding/backtracking-pack/` | - |
| `/interview/coding/bfs-dfs-pack/` | - |
| `/interview/coding/binary-search-pack/` | - |
| `/interview/coding/dynamic-programming-pack/` | - |
| `/interview/coding/greedy-pack/` | - |
| `/interview/coding/heap-priority-queue-pack/` | - |
| `/interview/coding/sliding-window-pack/` | - |
| `/interview/coding/trie-pack/` | - |
| `/interview/coding/two-pointers-pack/` | - |
| `/interview/coding/union-find-pack/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-01.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-01.md, with:
- Header: task id P2-INTERVIEW-01, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-INTERVIEW-01-N01, P2-INTERVIEW-01-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-interview-01, commit message "docs: site audit phase 2 P2-INTERVIEW-01", and open one pull request that touches only docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-01.md. Do not merge it.
END PROMPT P2-INTERVIEW-01
````

---

## P2-INTERVIEW-02: second inspection of P1-INTERVIEW-02

Task: P1-INTERVIEW-02 Interview mode pages 2 of 8. Section folder: `interview/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-02.md`. Your output: `docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-02.md`.

````text
BEGIN PROMPT P2-INTERVIEW-02
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-INTERVIEW-02. It re-checks Phase 1 task P1-INTERVIEW-02 (P1-INTERVIEW-02 Interview mode pages 2 of 8).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-02.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-INTERVIEW-02.json
- Original task text: docs/backlog/site-audit/phase1/P1-INTERVIEW-02.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (14), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/interview/genai-hld/agentic-workflow-orchestrator/` | - |
| `/interview/genai-hld/ai-coding-copilot/` | - |
| `/interview/genai-hld/ai-search-engine/` | - |
| `/interview/genai-hld/document-qa-rag/` | - |
| `/interview/genai-hld/fine-tuning-pipeline/` | - |
| `/interview/genai-hld/inference-serving-platform/` | - |
| `/interview/genai-hld/llm-eval-benchmark-platform/` | - |
| `/interview/genai-hld/llm-inference-serving-engine/` | - |
| `/interview/genai-hld/multi-tenant-chat-assistant/` | - |
| `/interview/genai-hld/multi-tenant-enterprise-rag/` | - |
| `/interview/genai-hld/recommendation-feature-store/` | - |
| `/interview/genai-hld/semantic-retrieval-platform/` | - |
| `/interview/genai-hld/text-to-sql-assistant/` | - |
| `/interview/genai-hld/voice-assistant/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-02.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-02.md, with:
- Header: task id P2-INTERVIEW-02, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-INTERVIEW-02-N01, P2-INTERVIEW-02-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-interview-02, commit message "docs: site audit phase 2 P2-INTERVIEW-02", and open one pull request that touches only docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-02.md. Do not merge it.
END PROMPT P2-INTERVIEW-02
````

---

## P2-INTERVIEW-03: second inspection of P1-INTERVIEW-03

Task: P1-INTERVIEW-03 Interview mode pages 3 of 8. Section folder: `interview/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-03.md`. Your output: `docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-03.md`.

````text
BEGIN PROMPT P2-INTERVIEW-03
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-INTERVIEW-03. It re-checks Phase 1 task P1-INTERVIEW-03 (P1-INTERVIEW-03 Interview mode pages 3 of 8).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-03.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-INTERVIEW-03.json
- Original task text: docs/backlog/site-audit/phase1/P1-INTERVIEW-03.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (14), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/interview/hld/ad-click-aggregator/` | - |
| `/interview/hld/bot-detection-platform/` | - |
| `/interview/hld/bot-detection/` | - |
| `/interview/hld/brokerage-platform/` | - |
| `/interview/hld/collaborative-doc-editor/` | - |
| `/interview/hld/content-moderation-platform/` | - |
| `/interview/hld/content-moderation/` | - |
| `/interview/hld/distributed-cache/` | - |
| `/interview/hld/job-scheduler/` | - |
| `/interview/hld/live-comments/` | - |
| `/interview/hld/metrics-monitoring/` | - |
| `/interview/hld/news-feed/` | - |
| `/interview/hld/online-auction/` | - |
| `/interview/hld/payment-system/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-03.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-03.md, with:
- Header: task id P2-INTERVIEW-03, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-INTERVIEW-03-N01, P2-INTERVIEW-03-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-interview-03, commit message "docs: site audit phase 2 P2-INTERVIEW-03", and open one pull request that touches only docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-03.md. Do not merge it.
END PROMPT P2-INTERVIEW-03
````

---

## P2-INTERVIEW-04: second inspection of P1-INTERVIEW-04

Task: P1-INTERVIEW-04 Interview mode pages 4 of 8. Section folder: `interview/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-04.md`. Your output: `docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-04.md`.

````text
BEGIN PROMPT P2-INTERVIEW-04
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-INTERVIEW-04. It re-checks Phase 1 task P1-INTERVIEW-04 (P1-INTERVIEW-04 Interview mode pages 4 of 8).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-04.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-INTERVIEW-04.json
- Original task text: docs/backlog/site-audit/phase1/P1-INTERVIEW-04.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (14), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/interview/hld/price-tracking-service/` | - |
| `/interview/hld/quick-commerce-delivery/` | - |
| `/interview/hld/realtime-metrics-platform/` | - |
| `/interview/hld/ride-sharing/` | - |
| `/interview/hld/scaling-patterns/` | - |
| `/interview/hld/social-post-search/` | - |
| `/interview/hld/ticketing-platform/` | - |
| `/interview/hld/url-shortener/` | - |
| `/interview/hld/video-recommendations/` | - |
| `/interview/hld/video-streaming/` | - |
| `/interview/hld/web-crawler/` | - |
| `/interview/lld/ad-click-aggregator/` | - |
| `/interview/lld/amazon-locker/` | - |
| `/interview/lld/atm-system/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-04.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-04.md, with:
- Header: task id P2-INTERVIEW-04, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-INTERVIEW-04-N01, P2-INTERVIEW-04-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-interview-04, commit message "docs: site audit phase 2 P2-INTERVIEW-04", and open one pull request that touches only docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-04.md. Do not merge it.
END PROMPT P2-INTERVIEW-04
````

---

## P2-INTERVIEW-05: second inspection of P1-INTERVIEW-05

Task: P1-INTERVIEW-05 Interview mode pages 5 of 8. Section folder: `interview/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-05.md`. Your output: `docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-05.md`.

````text
BEGIN PROMPT P2-INTERVIEW-05
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-INTERVIEW-05. It re-checks Phase 1 task P1-INTERVIEW-05 (P1-INTERVIEW-05 Interview mode pages 5 of 8).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-05.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-INTERVIEW-05.json
- Original task text: docs/backlog/site-audit/phase1/P1-INTERVIEW-05.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (14), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/interview/lld/car-rental/` | - |
| `/interview/lld/chess-game/` | - |
| `/interview/lld/connect-four/` | - |
| `/interview/lld/deck-of-cards/` | - |
| `/interview/lld/distributed-counter/` | - |
| `/interview/lld/dynamic-config-service/` | - |
| `/interview/lld/elevator-system/` | - |
| `/interview/lld/file-system/` | - |
| `/interview/lld/finite-state-machine/` | - |
| `/interview/lld/food-delivery-platform/` | - |
| `/interview/lld/hotel-management-system/` | - |
| `/interview/lld/hotel-reservation/` | - |
| `/interview/lld/instagram-core/` | - |
| `/interview/lld/inventory-management/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-05.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-05.md, with:
- Header: task id P2-INTERVIEW-05, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-INTERVIEW-05-N01, P2-INTERVIEW-05-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-interview-05, commit message "docs: site audit phase 2 P2-INTERVIEW-05", and open one pull request that touches only docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-05.md. Do not merge it.
END PROMPT P2-INTERVIEW-05
````

---

## P2-INTERVIEW-06: second inspection of P1-INTERVIEW-06

Task: P1-INTERVIEW-06 Interview mode pages 6 of 8. Section folder: `interview/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-06.md`. Your output: `docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-06.md`.

````text
BEGIN PROMPT P2-INTERVIEW-06
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-INTERVIEW-06. It re-checks Phase 1 task P1-INTERVIEW-06 (P1-INTERVIEW-06 Interview mode pages 6 of 8).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-06.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-INTERVIEW-06.json
- Original task text: docs/backlog/site-audit/phase1/P1-INTERVIEW-06.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (14), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/interview/lld/job-scheduler/` | - |
| `/interview/lld/key-value-store-lsm/` | - |
| `/interview/lld/library-management/` | - |
| `/interview/lld/linkedin-connection/` | - |
| `/interview/lld/live-comments/` | - |
| `/interview/lld/logging-framework/` | - |
| `/interview/lld/lru-cache/` | - |
| `/interview/lld/meeting-room-scheduler/` | - |
| `/interview/lld/message-queue/` | - |
| `/interview/lld/movie-ticket-booking/` | - |
| `/interview/lld/multi-policy-cache/` | - |
| `/interview/lld/notification-service/` | - |
| `/interview/lld/online-auction/` | - |
| `/interview/lld/online-code-judge/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-06.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-06.md, with:
- Header: task id P2-INTERVIEW-06, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-INTERVIEW-06-N01, P2-INTERVIEW-06-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-interview-06, commit message "docs: site audit phase 2 P2-INTERVIEW-06", and open one pull request that touches only docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-06.md. Do not merge it.
END PROMPT P2-INTERVIEW-06
````

---

## P2-INTERVIEW-07: second inspection of P1-INTERVIEW-07

Task: P1-INTERVIEW-07 Interview mode pages 7 of 8. Section folder: `interview/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-07.md`. Your output: `docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-07.md`.

````text
BEGIN PROMPT P2-INTERVIEW-07
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-INTERVIEW-07. It re-checks Phase 1 task P1-INTERVIEW-07 (P1-INTERVIEW-07 Interview mode pages 7 of 8).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-07.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-INTERVIEW-07.json
- Original task text: docs/backlog/site-audit/phase1/P1-INTERVIEW-07.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (14), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/interview/lld/online-shopping-cart/` | - |
| `/interview/lld/parking-lot/` | - |
| `/interview/lld/payment-gateway-router/` | - |
| `/interview/lld/payment-system/` | - |
| `/interview/lld/price-tracking-service/` | - |
| `/interview/lld/rate-limiter/` | - |
| `/interview/lld/restaurant-management/` | - |
| `/interview/lld/ride-sharing-system/` | - |
| `/interview/lld/rideshare-matching-engine/` | - |
| `/interview/lld/snake-and-ladder/` | - |
| `/interview/lld/social-post-search/` | - |
| `/interview/lld/splitwise/` | - |
| `/interview/lld/stack-overflow/` | - |
| `/interview/lld/task-planner/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-07.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-07.md, with:
- Header: task id P2-INTERVIEW-07, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-INTERVIEW-07-N01, P2-INTERVIEW-07-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-interview-07, commit message "docs: site audit phase 2 P2-INTERVIEW-07", and open one pull request that touches only docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-07.md. Do not merge it.
END PROMPT P2-INTERVIEW-07
````

---

## P2-INTERVIEW-08: second inspection of P1-INTERVIEW-08

Task: P1-INTERVIEW-08 Interview mode pages 8 of 8. Section folder: `interview/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-08.md`. Your output: `docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-08.md`.

````text
BEGIN PROMPT P2-INTERVIEW-08
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-INTERVIEW-08. It re-checks Phase 1 task P1-INTERVIEW-08 (P1-INTERVIEW-08 Interview mode pages 8 of 8).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-08.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-INTERVIEW-08.json
- Original task text: docs/backlog/site-audit/phase1/P1-INTERVIEW-08.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (7), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/interview/lld/text-editor/` | - |
| `/interview/lld/tic-tac-toe/` | - |
| `/interview/lld/unix-vfs/` | - |
| `/interview/lld/vending-machine/` | - |
| `/interview/lld/web-crawler/` | - |
| `/interview/lld/webhook-dispatcher/` | - |
| `/interview/lld/youtube-top-k/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-08.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-08.md, with:
- Header: task id P2-INTERVIEW-08, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-INTERVIEW-08-N01, P2-INTERVIEW-08-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-interview-08, commit message "docs: site audit phase 2 P2-INTERVIEW-08", and open one pull request that touches only docs/audit/site-audit-2026-12-05/interview/P2-INTERVIEW-08.md. Do not merge it.
END PROMPT P2-INTERVIEW-08
````

---

## P2-LLD-01: second inspection of P1-LLD-01

Task: P1-LLD-01 LLD projects pages 1 of 8. Section folder: `lld/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/lld/P1-LLD-01.md`. Your output: `docs/audit/site-audit-2026-12-05/lld/P2-LLD-01.md`.

````text
BEGIN PROMPT P2-LLD-01
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-LLD-01. It re-checks Phase 1 task P1-LLD-01 (P1-LLD-01 LLD projects pages 1 of 8).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/lld/P1-LLD-01.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-LLD-01.json
- Original task text: docs/backlog/site-audit/phase1/P1-LLD-01.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/lld/` | beginner |
| `/lld/ad-click-aggregator/` | advanced |
| `/lld/amazon-locker/` | intermediate |
| `/lld/api-gateway-middleware/` | intermediate |
| `/lld/api-gateway/` | intermediate |
| `/lld/atm-system/` | intermediate |
| `/lld/car-rental/` | intermediate |
| `/lld/chess-game/` | advanced |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/lld/P1-LLD-01.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/lld/P2-LLD-01.md, with:
- Header: task id P2-LLD-01, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-LLD-01-N01, P2-LLD-01-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-lld-01, commit message "docs: site audit phase 2 P2-LLD-01", and open one pull request that touches only docs/audit/site-audit-2026-12-05/lld/P2-LLD-01.md. Do not merge it.
END PROMPT P2-LLD-01
````

---

## P2-LLD-02: second inspection of P1-LLD-02

Task: P1-LLD-02 LLD projects pages 2 of 8. Section folder: `lld/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/lld/P1-LLD-02.md`. Your output: `docs/audit/site-audit-2026-12-05/lld/P2-LLD-02.md`.

````text
BEGIN PROMPT P2-LLD-02
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-LLD-02. It re-checks Phase 1 task P1-LLD-02 (P1-LLD-02 LLD projects pages 2 of 8).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/lld/P1-LLD-02.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-LLD-02.json
- Original task text: docs/backlog/site-audit/phase1/P1-LLD-02.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/lld/circuit-breaker-engine/` | intermediate |
| `/lld/circuit-breaker/` | intermediate |
| `/lld/connect-four/` | beginner |
| `/lld/deck-of-cards/` | beginner |
| `/lld/distributed-counter/` | intermediate |
| `/lld/dynamic-config-feature-flag/` | intermediate |
| `/lld/dynamic-config-service/` | intermediate |
| `/lld/elevator-system/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/lld/P1-LLD-02.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/lld/P2-LLD-02.md, with:
- Header: task id P2-LLD-02, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-LLD-02-N01, P2-LLD-02-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-lld-02, commit message "docs: site audit phase 2 P2-LLD-02", and open one pull request that touches only docs/audit/site-audit-2026-12-05/lld/P2-LLD-02.md. Do not merge it.
END PROMPT P2-LLD-02
````

---

## P2-LLD-03: second inspection of P1-LLD-03

Task: P1-LLD-03 LLD projects pages 3 of 8. Section folder: `lld/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/lld/P1-LLD-03.md`. Your output: `docs/audit/site-audit-2026-12-05/lld/P2-LLD-03.md`.

````text
BEGIN PROMPT P2-LLD-03
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-LLD-03. It re-checks Phase 1 task P1-LLD-03 (P1-LLD-03 LLD projects pages 3 of 8).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/lld/P1-LLD-03.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-LLD-03.json
- Original task text: docs/backlog/site-audit/phase1/P1-LLD-03.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/lld/event-bus-pubsub-broker/` | intermediate |
| `/lld/file-system/` | advanced |
| `/lld/finite-state-machine/` | advanced |
| `/lld/food-delivery-platform/` | intermediate |
| `/lld/food-delivery-system/` | intermediate |
| `/lld/hotel-management-system/` | intermediate |
| `/lld/hotel-reservation/` | intermediate |
| `/lld/in-memory-event-bus/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/lld/P1-LLD-03.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/lld/P2-LLD-03.md, with:
- Header: task id P2-LLD-03, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-LLD-03-N01, P2-LLD-03-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-lld-03, commit message "docs: site audit phase 2 P2-LLD-03", and open one pull request that touches only docs/audit/site-audit-2026-12-05/lld/P2-LLD-03.md. Do not merge it.
END PROMPT P2-LLD-03
````

---

## P2-LLD-04: second inspection of P1-LLD-04

Task: P1-LLD-04 LLD projects pages 4 of 8. Section folder: `lld/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/lld/P1-LLD-04.md`. Your output: `docs/audit/site-audit-2026-12-05/lld/P2-LLD-04.md`.

````text
BEGIN PROMPT P2-LLD-04
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-LLD-04. It re-checks Phase 1 task P1-LLD-04 (P1-LLD-04 LLD projects pages 4 of 8).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/lld/P1-LLD-04.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-LLD-04.json
- Original task text: docs/backlog/site-audit/phase1/P1-LLD-04.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/lld/instagram-core/` | advanced |
| `/lld/inventory-management/` | intermediate |
| `/lld/job-scheduler/` | advanced |
| `/lld/key-value-store-lsm/` | advanced |
| `/lld/library-management/` | intermediate |
| `/lld/linkedin-connection/` | advanced |
| `/lld/live-comments/` | advanced |
| `/lld/logging-framework/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/lld/P1-LLD-04.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/lld/P2-LLD-04.md, with:
- Header: task id P2-LLD-04, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-LLD-04-N01, P2-LLD-04-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-lld-04, commit message "docs: site audit phase 2 P2-LLD-04", and open one pull request that touches only docs/audit/site-audit-2026-12-05/lld/P2-LLD-04.md. Do not merge it.
END PROMPT P2-LLD-04
````

---

## P2-LLD-05: second inspection of P1-LLD-05

Task: P1-LLD-05 LLD projects pages 5 of 8. Section folder: `lld/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/lld/P1-LLD-05.md`. Your output: `docs/audit/site-audit-2026-12-05/lld/P2-LLD-05.md`.

````text
BEGIN PROMPT P2-LLD-05
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-LLD-05. It re-checks Phase 1 task P1-LLD-05 (P1-LLD-05 LLD projects pages 5 of 8).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/lld/P1-LLD-05.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-LLD-05.json
- Original task text: docs/backlog/site-audit/phase1/P1-LLD-05.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/lld/lru-cache/` | beginner |
| `/lld/market-alert-engine/` | advanced |
| `/lld/meeting-room-scheduler/` | intermediate |
| `/lld/message-queue/` | advanced |
| `/lld/movie-ticket-booking/` | intermediate |
| `/lld/multi-policy-cache/` | advanced |
| `/lld/notification-service/` | intermediate |
| `/lld/online-auction/` | advanced |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/lld/P1-LLD-05.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/lld/P2-LLD-05.md, with:
- Header: task id P2-LLD-05, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-LLD-05-N01, P2-LLD-05-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-lld-05, commit message "docs: site audit phase 2 P2-LLD-05", and open one pull request that touches only docs/audit/site-audit-2026-12-05/lld/P2-LLD-05.md. Do not merge it.
END PROMPT P2-LLD-05
````

---

## P2-LLD-06: second inspection of P1-LLD-06

Task: P1-LLD-06 LLD projects pages 6 of 8. Section folder: `lld/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/lld/P1-LLD-06.md`. Your output: `docs/audit/site-audit-2026-12-05/lld/P2-LLD-06.md`.

````text
BEGIN PROMPT P2-LLD-06
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-LLD-06. It re-checks Phase 1 task P1-LLD-06 (P1-LLD-06 LLD projects pages 6 of 8).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/lld/P1-LLD-06.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-LLD-06.json
- Original task text: docs/backlog/site-audit/phase1/P1-LLD-06.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/lld/online-code-judge/` | intermediate |
| `/lld/online-shopping-cart/` | intermediate |
| `/lld/parking-lot/` | beginner |
| `/lld/payment-gateway-router/` | advanced |
| `/lld/payment-system/` | advanced |
| `/lld/price-tracking-service/` | advanced |
| `/lld/rate-limiter/` | advanced |
| `/lld/restaurant-management/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/lld/P1-LLD-06.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/lld/P2-LLD-06.md, with:
- Header: task id P2-LLD-06, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-LLD-06-N01, P2-LLD-06-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-lld-06, commit message "docs: site audit phase 2 P2-LLD-06", and open one pull request that touches only docs/audit/site-audit-2026-12-05/lld/P2-LLD-06.md. Do not merge it.
END PROMPT P2-LLD-06
````

---

## P2-LLD-07: second inspection of P1-LLD-07

Task: P1-LLD-07 LLD projects pages 7 of 8. Section folder: `lld/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/lld/P1-LLD-07.md`. Your output: `docs/audit/site-audit-2026-12-05/lld/P2-LLD-07.md`.

````text
BEGIN PROMPT P2-LLD-07
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-LLD-07. It re-checks Phase 1 task P1-LLD-07 (P1-LLD-07 LLD projects pages 7 of 8).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/lld/P1-LLD-07.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-LLD-07.json
- Original task text: docs/backlog/site-audit/phase1/P1-LLD-07.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/lld/ride-sharing-system/` | advanced |
| `/lld/rideshare-matching-engine/` | intermediate |
| `/lld/snake-and-ladder/` | beginner |
| `/lld/social-post-search/` | advanced |
| `/lld/splitwise/` | advanced |
| `/lld/stack-overflow/` | advanced |
| `/lld/task-planner/` | intermediate |
| `/lld/text-editor/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/lld/P1-LLD-07.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/lld/P2-LLD-07.md, with:
- Header: task id P2-LLD-07, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-LLD-07-N01, P2-LLD-07-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-lld-07, commit message "docs: site audit phase 2 P2-LLD-07", and open one pull request that touches only docs/audit/site-audit-2026-12-05/lld/P2-LLD-07.md. Do not merge it.
END PROMPT P2-LLD-07
````

---

## P2-LLD-08: second inspection of P1-LLD-08

Task: P1-LLD-08 LLD projects pages 8 of 8. Section folder: `lld/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/lld/P1-LLD-08.md`. Your output: `docs/audit/site-audit-2026-12-05/lld/P2-LLD-08.md`.

````text
BEGIN PROMPT P2-LLD-08
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-LLD-08. It re-checks Phase 1 task P1-LLD-08 (P1-LLD-08 LLD projects pages 8 of 8).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/lld/P1-LLD-08.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-LLD-08.json
- Original task text: docs/backlog/site-audit/phase1/P1-LLD-08.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (6), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/lld/tic-tac-toe/` | beginner |
| `/lld/unix-vfs/` | intermediate |
| `/lld/vending-machine/` | beginner |
| `/lld/web-crawler/` | advanced |
| `/lld/webhook-dispatcher/` | advanced |
| `/lld/youtube-top-k/` | advanced |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/lld/P1-LLD-08.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/lld/P2-LLD-08.md, with:
- Header: task id P2-LLD-08, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-LLD-08-N01, P2-LLD-08-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-lld-08, commit message "docs: site audit phase 2 P2-LLD-08", and open one pull request that touches only docs/audit/site-audit-2026-12-05/lld/P2-LLD-08.md. Do not merge it.
END PROMPT P2-LLD-08
````

---

## P2-PATTERNS-01: second inspection of P1-PATTERNS-01

Task: P1-PATTERNS-01 Design patterns pages 1 of 4. Section folder: `patterns/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/patterns/P1-PATTERNS-01.md`. Your output: `docs/audit/site-audit-2026-12-05/patterns/P2-PATTERNS-01.md`.

````text
BEGIN PROMPT P2-PATTERNS-01
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-PATTERNS-01. It re-checks Phase 1 task P1-PATTERNS-01 (P1-PATTERNS-01 Design patterns pages 1 of 4).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/patterns/P1-PATTERNS-01.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-PATTERNS-01.json
- Original task text: docs/backlog/site-audit/phase1/P1-PATTERNS-01.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/patterns/` | intermediate |
| `/patterns/behavioral/` | intermediate |
| `/patterns/behavioral/chain-of-responsibility/` | intermediate |
| `/patterns/behavioral/command/` | intermediate |
| `/patterns/behavioral/interpreter/` | intermediate |
| `/patterns/behavioral/iterator/` | intermediate |
| `/patterns/behavioral/mediator/` | intermediate |
| `/patterns/behavioral/memento/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/patterns/P1-PATTERNS-01.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/patterns/P2-PATTERNS-01.md, with:
- Header: task id P2-PATTERNS-01, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-PATTERNS-01-N01, P2-PATTERNS-01-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-patterns-01, commit message "docs: site audit phase 2 P2-PATTERNS-01", and open one pull request that touches only docs/audit/site-audit-2026-12-05/patterns/P2-PATTERNS-01.md. Do not merge it.
END PROMPT P2-PATTERNS-01
````

---

## P2-PATTERNS-02: second inspection of P1-PATTERNS-02

Task: P1-PATTERNS-02 Design patterns pages 2 of 4. Section folder: `patterns/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/patterns/P1-PATTERNS-02.md`. Your output: `docs/audit/site-audit-2026-12-05/patterns/P2-PATTERNS-02.md`.

````text
BEGIN PROMPT P2-PATTERNS-02
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-PATTERNS-02. It re-checks Phase 1 task P1-PATTERNS-02 (P1-PATTERNS-02 Design patterns pages 2 of 4).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/patterns/P1-PATTERNS-02.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-PATTERNS-02.json
- Original task text: docs/backlog/site-audit/phase1/P1-PATTERNS-02.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/patterns/behavioral/observer/` | intermediate |
| `/patterns/behavioral/state/` | intermediate |
| `/patterns/behavioral/strategy/` | intermediate |
| `/patterns/behavioral/template-method/` | intermediate |
| `/patterns/behavioral/visitor/` | intermediate |
| `/patterns/creational/` | intermediate |
| `/patterns/creational/abstract-factory/` | intermediate |
| `/patterns/creational/builder/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/patterns/P1-PATTERNS-02.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/patterns/P2-PATTERNS-02.md, with:
- Header: task id P2-PATTERNS-02, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-PATTERNS-02-N01, P2-PATTERNS-02-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-patterns-02, commit message "docs: site audit phase 2 P2-PATTERNS-02", and open one pull request that touches only docs/audit/site-audit-2026-12-05/patterns/P2-PATTERNS-02.md. Do not merge it.
END PROMPT P2-PATTERNS-02
````

---

## P2-PATTERNS-03: second inspection of P1-PATTERNS-03

Task: P1-PATTERNS-03 Design patterns pages 3 of 4. Section folder: `patterns/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/patterns/P1-PATTERNS-03.md`. Your output: `docs/audit/site-audit-2026-12-05/patterns/P2-PATTERNS-03.md`.

````text
BEGIN PROMPT P2-PATTERNS-03
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-PATTERNS-03. It re-checks Phase 1 task P1-PATTERNS-03 (P1-PATTERNS-03 Design patterns pages 3 of 4).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/patterns/P1-PATTERNS-03.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-PATTERNS-03.json
- Original task text: docs/backlog/site-audit/phase1/P1-PATTERNS-03.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/patterns/creational/factory-method/` | intermediate |
| `/patterns/creational/prototype/` | intermediate |
| `/patterns/creational/singleton/` | intermediate |
| `/patterns/structural/` | intermediate |
| `/patterns/structural/adapter/` | intermediate |
| `/patterns/structural/bridge/` | intermediate |
| `/patterns/structural/composite/` | intermediate |
| `/patterns/structural/decorator/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/patterns/P1-PATTERNS-03.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/patterns/P2-PATTERNS-03.md, with:
- Header: task id P2-PATTERNS-03, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-PATTERNS-03-N01, P2-PATTERNS-03-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-patterns-03, commit message "docs: site audit phase 2 P2-PATTERNS-03", and open one pull request that touches only docs/audit/site-audit-2026-12-05/patterns/P2-PATTERNS-03.md. Do not merge it.
END PROMPT P2-PATTERNS-03
````

---

## P2-PATTERNS-04: second inspection of P1-PATTERNS-04

Task: P1-PATTERNS-04 Design patterns pages 4 of 4. Section folder: `patterns/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/patterns/P1-PATTERNS-04.md`. Your output: `docs/audit/site-audit-2026-12-05/patterns/P2-PATTERNS-04.md`.

````text
BEGIN PROMPT P2-PATTERNS-04
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-PATTERNS-04. It re-checks Phase 1 task P1-PATTERNS-04 (P1-PATTERNS-04 Design patterns pages 4 of 4).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/patterns/P1-PATTERNS-04.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-PATTERNS-04.json
- Original task text: docs/backlog/site-audit/phase1/P1-PATTERNS-04.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (3), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/patterns/structural/facade/` | intermediate |
| `/patterns/structural/flyweight/` | intermediate |
| `/patterns/structural/proxy/` | intermediate |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/patterns/P1-PATTERNS-04.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/patterns/P2-PATTERNS-04.md, with:
- Header: task id P2-PATTERNS-04, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-PATTERNS-04-N01, P2-PATTERNS-04-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-patterns-04, commit message "docs: site audit phase 2 P2-PATTERNS-04", and open one pull request that touches only docs/audit/site-audit-2026-12-05/patterns/P2-PATTERNS-04.md. Do not merge it.
END PROMPT P2-PATTERNS-04
````

---

## P2-QUIZZES-01: second inspection of P1-QUIZZES-01

Task: P1-QUIZZES-01 Quizzes pages 1 of 5. Section folder: `quizzes/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-01.md`. Your output: `docs/audit/site-audit-2026-12-05/quizzes/P2-QUIZZES-01.md`.

````text
BEGIN PROMPT P2-QUIZZES-01
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-QUIZZES-01. It re-checks Phase 1 task P1-QUIZZES-01 (P1-QUIZZES-01 Quizzes pages 1 of 5).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-01.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-QUIZZES-01.json
- Original task text: docs/backlog/site-audit/phase1/P1-QUIZZES-01.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (10), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/quizzes/` | - |
| `/quizzes/ai-coding-interview/` | - |
| `/quizzes/ai-coding-interviews/` | - |
| `/quizzes/api-gateway-rate-limiting/` | - |
| `/quizzes/applied-ml-system-design/` | - |
| `/quizzes/backtracking/` | - |
| `/quizzes/behavioral-interviews/` | - |
| `/quizzes/bfs-dfs/` | - |
| `/quizzes/binary-search/` | - |
| `/quizzes/bit-manipulation/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-01.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/quizzes/P2-QUIZZES-01.md, with:
- Header: task id P2-QUIZZES-01, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-QUIZZES-01-N01, P2-QUIZZES-01-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-quizzes-01, commit message "docs: site audit phase 2 P2-QUIZZES-01", and open one pull request that touches only docs/audit/site-audit-2026-12-05/quizzes/P2-QUIZZES-01.md. Do not merge it.
END PROMPT P2-QUIZZES-01
````

---

## P2-QUIZZES-02: second inspection of P1-QUIZZES-02

Task: P1-QUIZZES-02 Quizzes pages 2 of 5. Section folder: `quizzes/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-02.md`. Your output: `docs/audit/site-audit-2026-12-05/quizzes/P2-QUIZZES-02.md`.

````text
BEGIN PROMPT P2-QUIZZES-02
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-QUIZZES-02. It re-checks Phase 1 task P1-QUIZZES-02 (P1-QUIZZES-02 Quizzes pages 2 of 5).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-02.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-QUIZZES-02.json
- Original task text: docs/backlog/site-audit/phase1/P1-QUIZZES-02.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (10), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/quizzes/caching-strategies/` | - |
| `/quizzes/database-internals/` | - |
| `/quizzes/design-patterns/` | - |
| `/quizzes/distributed-storage-consensus/` | - |
| `/quizzes/distributed-systems-core/` | - |
| `/quizzes/dynamic-programming/` | - |
| `/quizzes/genai-system-design/` | - |
| `/quizzes/graph-algorithms/` | - |
| `/quizzes/greedy/` | - |
| `/quizzes/heap-priority-queue/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-02.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/quizzes/P2-QUIZZES-02.md, with:
- Header: task id P2-QUIZZES-02, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-QUIZZES-02-N01, P2-QUIZZES-02-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-quizzes-02, commit message "docs: site audit phase 2 P2-QUIZZES-02", and open one pull request that touches only docs/audit/site-audit-2026-12-05/quizzes/P2-QUIZZES-02.md. Do not merge it.
END PROMPT P2-QUIZZES-02
````

---

## P2-QUIZZES-03: second inspection of P1-QUIZZES-03

Task: P1-QUIZZES-03 Quizzes pages 3 of 5. Section folder: `quizzes/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-03.md`. Your output: `docs/audit/site-audit-2026-12-05/quizzes/P2-QUIZZES-03.md`.

````text
BEGIN PROMPT P2-QUIZZES-03
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-QUIZZES-03. It re-checks Phase 1 task P1-QUIZZES-03 (P1-QUIZZES-03 Quizzes pages 3 of 5).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-03.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-QUIZZES-03.json
- Original task text: docs/backlog/site-audit/phase1/P1-QUIZZES-03.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (10), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/quizzes/hld-concepts/` | - |
| `/quizzes/hld-projects/` | - |
| `/quizzes/infra-technologies/` | - |
| `/quizzes/intervals-sweepline/` | - |
| `/quizzes/lld-interview-framework/` | - |
| `/quizzes/lld-machine-coding/` | - |
| `/quizzes/lld-projects/` | - |
| `/quizzes/llm-agents-tool-use/` | - |
| `/quizzes/llm-evaluation-safety/` | - |
| `/quizzes/llm-inference-optimization/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-03.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/quizzes/P2-QUIZZES-03.md, with:
- Header: task id P2-QUIZZES-03, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-QUIZZES-03-N01, P2-QUIZZES-03-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-quizzes-03, commit message "docs: site audit phase 2 P2-QUIZZES-03", and open one pull request that touches only docs/audit/site-audit-2026-12-05/quizzes/P2-QUIZZES-03.md. Do not merge it.
END PROMPT P2-QUIZZES-03
````

---

## P2-QUIZZES-04: second inspection of P1-QUIZZES-04

Task: P1-QUIZZES-04 Quizzes pages 4 of 5. Section folder: `quizzes/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-04.md`. Your output: `docs/audit/site-audit-2026-12-05/quizzes/P2-QUIZZES-04.md`.

````text
BEGIN PROMPT P2-QUIZZES-04
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-QUIZZES-04. It re-checks Phase 1 task P1-QUIZZES-04 (P1-QUIZZES-04 Quizzes pages 4 of 5).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-04.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-QUIZZES-04.json
- Original task text: docs/backlog/site-audit/phase1/P1-QUIZZES-04.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (10), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/quizzes/message-queues-streaming/` | - |
| `/quizzes/monotonic-stack/` | - |
| `/quizzes/networking-fundamentals/` | - |
| `/quizzes/os-concurrency/` | - |
| `/quizzes/rag-vector-db/` | - |
| `/quizzes/salary-negotiation/` | - |
| `/quizzes/security-auth/` | - |
| `/quizzes/sharding-partitioning/` | - |
| `/quizzes/sliding-window/` | - |
| `/quizzes/trie/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-04.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/quizzes/P2-QUIZZES-04.md, with:
- Header: task id P2-QUIZZES-04, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-QUIZZES-04-N01, P2-QUIZZES-04-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-quizzes-04, commit message "docs: site audit phase 2 P2-QUIZZES-04", and open one pull request that touches only docs/audit/site-audit-2026-12-05/quizzes/P2-QUIZZES-04.md. Do not merge it.
END PROMPT P2-QUIZZES-04
````

---

## P2-QUIZZES-05: second inspection of P1-QUIZZES-05

Task: P1-QUIZZES-05 Quizzes pages 5 of 5. Section folder: `quizzes/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-05.md`. Your output: `docs/audit/site-audit-2026-12-05/quizzes/P2-QUIZZES-05.md`.

````text
BEGIN PROMPT P2-QUIZZES-05
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-QUIZZES-05. It re-checks Phase 1 task P1-QUIZZES-05 (P1-QUIZZES-05 Quizzes pages 5 of 5).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-05.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-QUIZZES-05.json
- Original task text: docs/backlog/site-audit/phase1/P1-QUIZZES-05.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (2), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/quizzes/two-pointers/` | - |
| `/quizzes/union-find/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/quizzes/P1-QUIZZES-05.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/quizzes/P2-QUIZZES-05.md, with:
- Header: task id P2-QUIZZES-05, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-QUIZZES-05-N01, P2-QUIZZES-05-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-quizzes-05, commit message "docs: site audit phase 2 P2-QUIZZES-05", and open one pull request that touches only docs/audit/site-audit-2026-12-05/quizzes/P2-QUIZZES-05.md. Do not merge it.
END PROMPT P2-QUIZZES-05
````

---

## P2-RESOURCES-01: second inspection of P1-RESOURCES-01

Task: P1-RESOURCES-01 Resources pages 1 of 6. Section folder: `resources/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-01.md`. Your output: `docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-01.md`.

````text
BEGIN PROMPT P2-RESOURCES-01
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-RESOURCES-01. It re-checks Phase 1 task P1-RESOURCES-01 (P1-RESOURCES-01 Resources pages 1 of 6).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-01.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-RESOURCES-01.json
- Original task text: docs/backlog/site-audit/phase1/P1-RESOURCES-01.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (10), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/resources/` | - |
| `/resources/cheatsheets/` | - |
| `/resources/cheatsheets/complexity-reference/` | - |
| `/resources/cheatsheets/genai-system-design-one-pager/` | - |
| `/resources/cheatsheets/hld-components-map/` | - |
| `/resources/cheatsheets/pattern-decision-tree/` | - |
| `/resources/cheatsheets/rag-architecture-cheatsheet/` | - |
| `/resources/cheatsheets/trade-offs-matrix/` | - |
| `/resources/interview-tips/` | - |
| `/resources/interview-tips/ai-codebase-orientation/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-01.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-01.md, with:
- Header: task id P2-RESOURCES-01, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-RESOURCES-01-N01, P2-RESOURCES-01-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-resources-01, commit message "docs: site audit phase 2 P2-RESOURCES-01", and open one pull request that touches only docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-01.md. Do not merge it.
END PROMPT P2-RESOURCES-01
````

---

## P2-RESOURCES-02: second inspection of P1-RESOURCES-02

Task: P1-RESOURCES-02 Resources pages 2 of 6. Section folder: `resources/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-02.md`. Your output: `docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-02.md`.

````text
BEGIN PROMPT P2-RESOURCES-02
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-RESOURCES-02. It re-checks Phase 1 task P1-RESOURCES-02 (P1-RESOURCES-02 Resources pages 2 of 6).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-02.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-RESOURCES-02.json
- Original task text: docs/backlog/site-audit/phase1/P1-RESOURCES-02.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (10), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/resources/interview-tips/ai-coding-interview-playbook/` | - |
| `/resources/interview-tips/ai-coding-practice-drills/` | - |
| `/resources/interview-tips/architecture-review-defense/` | - |
| `/resources/interview-tips/behavioral-big-tech-calibration/` | - |
| `/resources/interview-tips/behavioral-big-three/` | - |
| `/resources/interview-tips/behavioral-interview-framework/` | - |
| `/resources/interview-tips/behavioral-pitfalls/` | - |
| `/resources/interview-tips/behavioral-practice-roadmap/` | - |
| `/resources/interview-tips/behavioral-special-interview-types/` | - |
| `/resources/interview-tips/build-vs-buy/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-02.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-02.md, with:
- Header: task id P2-RESOURCES-02, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-RESOURCES-02-N01, P2-RESOURCES-02-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-resources-02, commit message "docs: site audit phase 2 P2-RESOURCES-02", and open one pull request that touches only docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-02.md. Do not merge it.
END PROMPT P2-RESOURCES-02
````

---

## P2-RESOURCES-03: second inspection of P1-RESOURCES-03

Task: P1-RESOURCES-03 Resources pages 3 of 6. Section folder: `resources/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-03.md`. Your output: `docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-03.md`.

````text
BEGIN PROMPT P2-RESOURCES-03
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-RESOURCES-03. It re-checks Phase 1 task P1-RESOURCES-03 (P1-RESOURCES-03 Resources pages 3 of 6).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-03.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-RESOURCES-03.json
- Original task text: docs/backlog/site-audit/phase1/P1-RESOURCES-03.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (10), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/resources/interview-tips/capacity-planning-and-cost/` | - |
| `/resources/interview-tips/common-pitfalls/` | - |
| `/resources/interview-tips/communication-guide/` | - |
| `/resources/interview-tips/engineering-strategy/` | - |
| `/resources/interview-tips/hld-checklist/` | - |
| `/resources/interview-tips/interview-framework/` | - |
| `/resources/interview-tips/lld-checklist/` | - |
| `/resources/interview-tips/salary-negotiation-playbook/` | - |
| `/resources/interview-tips/staff-engineer-archetypes/` | - |
| `/resources/study-plans/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-03.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-03.md, with:
- Header: task id P2-RESOURCES-03, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-RESOURCES-03-N01, P2-RESOURCES-03-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-resources-03, commit message "docs: site audit phase 2 P2-RESOURCES-03", and open one pull request that touches only docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-03.md. Do not merge it.
END PROMPT P2-RESOURCES-03
````

---

## P2-RESOURCES-04: second inspection of P1-RESOURCES-04

Task: P1-RESOURCES-04 Resources pages 4 of 6. Section folder: `resources/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-04.md`. Your output: `docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-04.md`.

````text
BEGIN PROMPT P2-RESOURCES-04
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-RESOURCES-04. It re-checks Phase 1 task P1-RESOURCES-04 (P1-RESOURCES-04 Resources pages 4 of 6).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-04.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-RESOURCES-04.json
- Original task text: docs/backlog/site-audit/phase1/P1-RESOURCES-04.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (10), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/resources/study-plans/1-month-plan/` | - |
| `/resources/study-plans/1-week-plan/` | - |
| `/resources/study-plans/60-day-plan/` | - |
| `/resources/study-plans/90-day-plan/` | - |
| `/resources/study-plans/genai-crash-track/` | - |
| `/resources/study-plans/genai-deep-dive/` | - |
| `/resources/study-plans/system-design-in-a-hurry/` | - |
| `/resources/study-plans/topic-based-plan/` | - |
| `/resources/templates/` | - |
| `/resources/templates/behavioral-story-template/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-04.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-04.md, with:
- Header: task id P2-RESOURCES-04, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-RESOURCES-04-N01, P2-RESOURCES-04-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-resources-04, commit message "docs: site audit phase 2 P2-RESOURCES-04", and open one pull request that touches only docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-04.md. Do not merge it.
END PROMPT P2-RESOURCES-04
````

---

## P2-RESOURCES-05: second inspection of P1-RESOURCES-05

Task: P1-RESOURCES-05 Resources pages 5 of 6. Section folder: `resources/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-05.md`. Your output: `docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-05.md`.

````text
BEGIN PROMPT P2-RESOURCES-05
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-RESOURCES-05. It re-checks Phase 1 task P1-RESOURCES-05 (P1-RESOURCES-05 Resources pages 5 of 6).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-05.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-RESOURCES-05.json
- Original task text: docs/backlog/site-audit/phase1/P1-RESOURCES-05.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (10), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/resources/templates/coding-pattern-pack-template/` | - |
| `/resources/templates/curriculum-evidence-contract/` | - |
| `/resources/templates/distributed-systems-architecture-rubric/` | - |
| `/resources/templates/genai-concept-template/` | - |
| `/resources/templates/genai-hld-project-template/` | - |
| `/resources/templates/genai-lld-project-template/` | - |
| `/resources/templates/hld-concept-template/` | - |
| `/resources/templates/hld-project-pack-template/` | - |
| `/resources/templates/hld-template/` | - |
| `/resources/templates/lld-project-pack-template/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-05.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-05.md, with:
- Header: task id P2-RESOURCES-05, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-RESOURCES-05-N01, P2-RESOURCES-05-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-resources-05, commit message "docs: site audit phase 2 P2-RESOURCES-05", and open one pull request that touches only docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-05.md. Do not merge it.
END PROMPT P2-RESOURCES-05
````

---

## P2-RESOURCES-06: second inspection of P1-RESOURCES-06

Task: P1-RESOURCES-06 Resources pages 6 of 6. Section folder: `resources/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-06.md`. Your output: `docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-06.md`.

````text
BEGIN PROMPT P2-RESOURCES-06
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-RESOURCES-06. It re-checks Phase 1 task P1-RESOURCES-06 (P1-RESOURCES-06 Resources pages 6 of 6).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-06.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-RESOURCES-06.json
- Original task text: docs/backlog/site-audit/phase1/P1-RESOURCES-06.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/resources/templates/lld-template/` | - |
| `/resources/templates/practice-genai-hld/` | - |
| `/resources/templates/practice-hld-core-concepts/` | - |
| `/resources/templates/practice-hld/` | - |
| `/resources/templates/practice-lld/` | - |
| `/resources/templates/practice-salary-negotiation/` | - |
| `/resources/templates/salary-negotiation-mock-scorecard/` | - |
| `/resources/templates/topic-review-rubric/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-06.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-06.md, with:
- Header: task id P2-RESOURCES-06, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-RESOURCES-06-N01, P2-RESOURCES-06-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-resources-06, commit message "docs: site audit phase 2 P2-RESOURCES-06", and open one pull request that touches only docs/audit/site-audit-2026-12-05/resources/P2-RESOURCES-06.md. Do not merge it.
END PROMPT P2-RESOURCES-06
````

---

## P2-REVEAL-01: second inspection of P1-REVEAL-01

Task: P1-REVEAL-01 Reveal (model answers) pages 1 of 13. Section folder: `reveal/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-01.md`. Your output: `docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-01.md`.

````text
BEGIN PROMPT P2-REVEAL-01
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-REVEAL-01. It re-checks Phase 1 task P1-REVEAL-01 (P1-REVEAL-01 Reveal (model answers) pages 1 of 13).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-01.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-01.json
- Original task text: docs/backlog/site-audit/phase1/P1-REVEAL-01.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (12), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/reveal/quiz-answer/ai-coding-interview/` | - |
| `/reveal/quiz-answer/ai-coding-interviews/` | - |
| `/reveal/quiz-answer/api-gateway-rate-limiting/` | - |
| `/reveal/quiz-answer/applied-ml-system-design/` | - |
| `/reveal/quiz-answer/backtracking/` | - |
| `/reveal/quiz-answer/behavioral-interviews/` | - |
| `/reveal/quiz-answer/bfs-dfs/` | - |
| `/reveal/quiz-answer/binary-search/` | - |
| `/reveal/quiz-answer/bit-manipulation/` | - |
| `/reveal/quiz-answer/caching-strategies/` | - |
| `/reveal/quiz-answer/database-internals/` | - |
| `/reveal/quiz-answer/design-patterns/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-01.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-01.md, with:
- Header: task id P2-REVEAL-01, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-REVEAL-01-N01, P2-REVEAL-01-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-reveal-01, commit message "docs: site audit phase 2 P2-REVEAL-01", and open one pull request that touches only docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-01.md. Do not merge it.
END PROMPT P2-REVEAL-01
````

---

## P2-REVEAL-02: second inspection of P1-REVEAL-02

Task: P1-REVEAL-02 Reveal (model answers) pages 2 of 13. Section folder: `reveal/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-02.md`. Your output: `docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-02.md`.

````text
BEGIN PROMPT P2-REVEAL-02
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-REVEAL-02. It re-checks Phase 1 task P1-REVEAL-02 (P1-REVEAL-02 Reveal (model answers) pages 2 of 13).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-02.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-02.json
- Original task text: docs/backlog/site-audit/phase1/P1-REVEAL-02.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (12), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/reveal/quiz-answer/distributed-storage-consensus/` | - |
| `/reveal/quiz-answer/distributed-systems-core/` | - |
| `/reveal/quiz-answer/dynamic-programming/` | - |
| `/reveal/quiz-answer/genai-system-design/` | - |
| `/reveal/quiz-answer/graph-algorithms/` | - |
| `/reveal/quiz-answer/greedy/` | - |
| `/reveal/quiz-answer/heap-priority-queue/` | - |
| `/reveal/quiz-answer/hld-concepts/` | - |
| `/reveal/quiz-answer/hld-projects/` | - |
| `/reveal/quiz-answer/infra-technologies/` | - |
| `/reveal/quiz-answer/intervals-sweepline/` | - |
| `/reveal/quiz-answer/lld-interview-framework/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-02.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-02.md, with:
- Header: task id P2-REVEAL-02, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-REVEAL-02-N01, P2-REVEAL-02-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-reveal-02, commit message "docs: site audit phase 2 P2-REVEAL-02", and open one pull request that touches only docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-02.md. Do not merge it.
END PROMPT P2-REVEAL-02
````

---

## P2-REVEAL-03: second inspection of P1-REVEAL-03

Task: P1-REVEAL-03 Reveal (model answers) pages 3 of 13. Section folder: `reveal/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-03.md`. Your output: `docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-03.md`.

````text
BEGIN PROMPT P2-REVEAL-03
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-REVEAL-03. It re-checks Phase 1 task P1-REVEAL-03 (P1-REVEAL-03 Reveal (model answers) pages 3 of 13).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-03.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-03.json
- Original task text: docs/backlog/site-audit/phase1/P1-REVEAL-03.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (12), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/reveal/quiz-answer/lld-machine-coding/` | - |
| `/reveal/quiz-answer/lld-projects/` | - |
| `/reveal/quiz-answer/llm-agents-tool-use/` | - |
| `/reveal/quiz-answer/llm-evaluation-safety/` | - |
| `/reveal/quiz-answer/llm-inference-optimization/` | - |
| `/reveal/quiz-answer/message-queues-streaming/` | - |
| `/reveal/quiz-answer/monotonic-stack/` | - |
| `/reveal/quiz-answer/networking-fundamentals/` | - |
| `/reveal/quiz-answer/os-concurrency/` | - |
| `/reveal/quiz-answer/rag-vector-db/` | - |
| `/reveal/quiz-answer/salary-negotiation/` | - |
| `/reveal/quiz-answer/security-auth/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-03.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-03.md, with:
- Header: task id P2-REVEAL-03, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-REVEAL-03-N01, P2-REVEAL-03-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-reveal-03, commit message "docs: site audit phase 2 P2-REVEAL-03", and open one pull request that touches only docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-03.md. Do not merge it.
END PROMPT P2-REVEAL-03
````

---

## P2-REVEAL-04: second inspection of P1-REVEAL-04

Task: P1-REVEAL-04 Reveal (model answers) pages 4 of 13. Section folder: `reveal/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-04.md`. Your output: `docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-04.md`.

````text
BEGIN PROMPT P2-REVEAL-04
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-REVEAL-04. It re-checks Phase 1 task P1-REVEAL-04 (P1-REVEAL-04 Reveal (model answers) pages 4 of 13).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-04.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-04.json
- Original task text: docs/backlog/site-audit/phase1/P1-REVEAL-04.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (12), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/reveal/quiz-answer/sharding-partitioning/` | - |
| `/reveal/quiz-answer/sliding-window/` | - |
| `/reveal/quiz-answer/trie/` | - |
| `/reveal/quiz-answer/two-pointers/` | - |
| `/reveal/quiz-answer/union-find/` | - |
| `/reveal/solution/behavioral/behavioral-big-three/` | - |
| `/reveal/solution/behavioral/behavioral-leadership-deep-dive/` | - |
| `/reveal/solution/behavioral/behavioral-special-rounds/` | - |
| `/reveal/solution/coding/backtracking-pack/` | - |
| `/reveal/solution/coding/bfs-dfs-pack/` | - |
| `/reveal/solution/coding/binary-search-pack/` | - |
| `/reveal/solution/coding/dynamic-programming-pack/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-04.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-04.md, with:
- Header: task id P2-REVEAL-04, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-REVEAL-04-N01, P2-REVEAL-04-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-reveal-04, commit message "docs: site audit phase 2 P2-REVEAL-04", and open one pull request that touches only docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-04.md. Do not merge it.
END PROMPT P2-REVEAL-04
````

---

## P2-REVEAL-05: second inspection of P1-REVEAL-05

Task: P1-REVEAL-05 Reveal (model answers) pages 5 of 13. Section folder: `reveal/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-05.md`. Your output: `docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-05.md`.

````text
BEGIN PROMPT P2-REVEAL-05
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-REVEAL-05. It re-checks Phase 1 task P1-REVEAL-05 (P1-REVEAL-05 Reveal (model answers) pages 5 of 13).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-05.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-05.json
- Original task text: docs/backlog/site-audit/phase1/P1-REVEAL-05.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (12), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/reveal/solution/coding/greedy-pack/` | - |
| `/reveal/solution/coding/heap-priority-queue-pack/` | - |
| `/reveal/solution/coding/sliding-window-pack/` | - |
| `/reveal/solution/coding/trie-pack/` | - |
| `/reveal/solution/coding/two-pointers-pack/` | - |
| `/reveal/solution/coding/union-find-pack/` | - |
| `/reveal/solution/genai-hld/agentic-workflow-orchestrator/` | - |
| `/reveal/solution/genai-hld/ai-coding-copilot/` | - |
| `/reveal/solution/genai-hld/ai-search-engine/` | - |
| `/reveal/solution/genai-hld/document-qa-rag/` | - |
| `/reveal/solution/genai-hld/fine-tuning-pipeline/` | - |
| `/reveal/solution/genai-hld/inference-serving-platform/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-05.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-05.md, with:
- Header: task id P2-REVEAL-05, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-REVEAL-05-N01, P2-REVEAL-05-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-reveal-05, commit message "docs: site audit phase 2 P2-REVEAL-05", and open one pull request that touches only docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-05.md. Do not merge it.
END PROMPT P2-REVEAL-05
````

---

## P2-REVEAL-06: second inspection of P1-REVEAL-06

Task: P1-REVEAL-06 Reveal (model answers) pages 6 of 13. Section folder: `reveal/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-06.md`. Your output: `docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-06.md`.

````text
BEGIN PROMPT P2-REVEAL-06
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-REVEAL-06. It re-checks Phase 1 task P1-REVEAL-06 (P1-REVEAL-06 Reveal (model answers) pages 6 of 13).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-06.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-06.json
- Original task text: docs/backlog/site-audit/phase1/P1-REVEAL-06.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (12), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/reveal/solution/genai-hld/llm-eval-benchmark-platform/` | - |
| `/reveal/solution/genai-hld/llm-inference-serving-engine/` | - |
| `/reveal/solution/genai-hld/multi-tenant-chat-assistant/` | - |
| `/reveal/solution/genai-hld/multi-tenant-enterprise-rag/` | - |
| `/reveal/solution/genai-hld/recommendation-feature-store/` | - |
| `/reveal/solution/genai-hld/semantic-retrieval-platform/` | - |
| `/reveal/solution/genai-hld/text-to-sql-assistant/` | - |
| `/reveal/solution/genai-hld/voice-assistant/` | - |
| `/reveal/solution/hld/ad-click-aggregator/` | - |
| `/reveal/solution/hld/bot-detection-platform/` | - |
| `/reveal/solution/hld/bot-detection/` | - |
| `/reveal/solution/hld/brokerage-platform/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-06.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-06.md, with:
- Header: task id P2-REVEAL-06, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-REVEAL-06-N01, P2-REVEAL-06-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-reveal-06, commit message "docs: site audit phase 2 P2-REVEAL-06", and open one pull request that touches only docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-06.md. Do not merge it.
END PROMPT P2-REVEAL-06
````

---

## P2-REVEAL-07: second inspection of P1-REVEAL-07

Task: P1-REVEAL-07 Reveal (model answers) pages 7 of 13. Section folder: `reveal/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-07.md`. Your output: `docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-07.md`.

````text
BEGIN PROMPT P2-REVEAL-07
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-REVEAL-07. It re-checks Phase 1 task P1-REVEAL-07 (P1-REVEAL-07 Reveal (model answers) pages 7 of 13).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-07.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-07.json
- Original task text: docs/backlog/site-audit/phase1/P1-REVEAL-07.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (12), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/reveal/solution/hld/collaborative-doc-editor/` | - |
| `/reveal/solution/hld/content-moderation-platform/` | - |
| `/reveal/solution/hld/content-moderation/` | - |
| `/reveal/solution/hld/distributed-cache/` | - |
| `/reveal/solution/hld/job-scheduler/` | - |
| `/reveal/solution/hld/live-comments/` | - |
| `/reveal/solution/hld/metrics-monitoring/` | - |
| `/reveal/solution/hld/news-feed/` | - |
| `/reveal/solution/hld/online-auction/` | - |
| `/reveal/solution/hld/payment-system/` | - |
| `/reveal/solution/hld/price-tracking-service/` | - |
| `/reveal/solution/hld/quick-commerce-delivery/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-07.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-07.md, with:
- Header: task id P2-REVEAL-07, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-REVEAL-07-N01, P2-REVEAL-07-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-reveal-07, commit message "docs: site audit phase 2 P2-REVEAL-07", and open one pull request that touches only docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-07.md. Do not merge it.
END PROMPT P2-REVEAL-07
````

---

## P2-REVEAL-08: second inspection of P1-REVEAL-08

Task: P1-REVEAL-08 Reveal (model answers) pages 8 of 13. Section folder: `reveal/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-08.md`. Your output: `docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-08.md`.

````text
BEGIN PROMPT P2-REVEAL-08
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-REVEAL-08. It re-checks Phase 1 task P1-REVEAL-08 (P1-REVEAL-08 Reveal (model answers) pages 8 of 13).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-08.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-08.json
- Original task text: docs/backlog/site-audit/phase1/P1-REVEAL-08.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (12), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/reveal/solution/hld/realtime-metrics-platform/` | - |
| `/reveal/solution/hld/ride-sharing/` | - |
| `/reveal/solution/hld/scaling-patterns/` | - |
| `/reveal/solution/hld/social-post-search/` | - |
| `/reveal/solution/hld/ticketing-platform/` | - |
| `/reveal/solution/hld/url-shortener/` | - |
| `/reveal/solution/hld/video-recommendations/` | - |
| `/reveal/solution/hld/video-streaming/` | - |
| `/reveal/solution/hld/web-crawler/` | - |
| `/reveal/solution/lld/ad-click-aggregator/` | - |
| `/reveal/solution/lld/amazon-locker/` | - |
| `/reveal/solution/lld/atm-system/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-08.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-08.md, with:
- Header: task id P2-REVEAL-08, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-REVEAL-08-N01, P2-REVEAL-08-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-reveal-08, commit message "docs: site audit phase 2 P2-REVEAL-08", and open one pull request that touches only docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-08.md. Do not merge it.
END PROMPT P2-REVEAL-08
````

---

## P2-REVEAL-09: second inspection of P1-REVEAL-09

Task: P1-REVEAL-09 Reveal (model answers) pages 9 of 13. Section folder: `reveal/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-09.md`. Your output: `docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-09.md`.

````text
BEGIN PROMPT P2-REVEAL-09
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-REVEAL-09. It re-checks Phase 1 task P1-REVEAL-09 (P1-REVEAL-09 Reveal (model answers) pages 9 of 13).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-09.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-09.json
- Original task text: docs/backlog/site-audit/phase1/P1-REVEAL-09.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (12), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/reveal/solution/lld/car-rental/` | - |
| `/reveal/solution/lld/chess-game/` | - |
| `/reveal/solution/lld/connect-four/` | - |
| `/reveal/solution/lld/deck-of-cards/` | - |
| `/reveal/solution/lld/distributed-counter/` | - |
| `/reveal/solution/lld/dynamic-config-service/` | - |
| `/reveal/solution/lld/elevator-system/` | - |
| `/reveal/solution/lld/file-system/` | - |
| `/reveal/solution/lld/finite-state-machine/` | - |
| `/reveal/solution/lld/food-delivery-platform/` | - |
| `/reveal/solution/lld/hotel-management-system/` | - |
| `/reveal/solution/lld/hotel-reservation/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-09.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-09.md, with:
- Header: task id P2-REVEAL-09, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-REVEAL-09-N01, P2-REVEAL-09-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-reveal-09, commit message "docs: site audit phase 2 P2-REVEAL-09", and open one pull request that touches only docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-09.md. Do not merge it.
END PROMPT P2-REVEAL-09
````

---

## P2-REVEAL-10: second inspection of P1-REVEAL-10

Task: P1-REVEAL-10 Reveal (model answers) pages 10 of 13. Section folder: `reveal/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-10.md`. Your output: `docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-10.md`.

````text
BEGIN PROMPT P2-REVEAL-10
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-REVEAL-10. It re-checks Phase 1 task P1-REVEAL-10 (P1-REVEAL-10 Reveal (model answers) pages 10 of 13).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-10.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-10.json
- Original task text: docs/backlog/site-audit/phase1/P1-REVEAL-10.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (12), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/reveal/solution/lld/instagram-core/` | - |
| `/reveal/solution/lld/inventory-management/` | - |
| `/reveal/solution/lld/job-scheduler/` | - |
| `/reveal/solution/lld/key-value-store-lsm/` | - |
| `/reveal/solution/lld/library-management/` | - |
| `/reveal/solution/lld/linkedin-connection/` | - |
| `/reveal/solution/lld/live-comments/` | - |
| `/reveal/solution/lld/logging-framework/` | - |
| `/reveal/solution/lld/lru-cache/` | - |
| `/reveal/solution/lld/meeting-room-scheduler/` | - |
| `/reveal/solution/lld/message-queue/` | - |
| `/reveal/solution/lld/movie-ticket-booking/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-10.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-10.md, with:
- Header: task id P2-REVEAL-10, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-REVEAL-10-N01, P2-REVEAL-10-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-reveal-10, commit message "docs: site audit phase 2 P2-REVEAL-10", and open one pull request that touches only docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-10.md. Do not merge it.
END PROMPT P2-REVEAL-10
````

---

## P2-REVEAL-11: second inspection of P1-REVEAL-11

Task: P1-REVEAL-11 Reveal (model answers) pages 11 of 13. Section folder: `reveal/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-11.md`. Your output: `docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-11.md`.

````text
BEGIN PROMPT P2-REVEAL-11
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-REVEAL-11. It re-checks Phase 1 task P1-REVEAL-11 (P1-REVEAL-11 Reveal (model answers) pages 11 of 13).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-11.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-11.json
- Original task text: docs/backlog/site-audit/phase1/P1-REVEAL-11.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (12), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/reveal/solution/lld/multi-policy-cache/` | - |
| `/reveal/solution/lld/notification-service/` | - |
| `/reveal/solution/lld/online-auction/` | - |
| `/reveal/solution/lld/online-code-judge/` | - |
| `/reveal/solution/lld/online-shopping-cart/` | - |
| `/reveal/solution/lld/parking-lot/` | - |
| `/reveal/solution/lld/payment-gateway-router/` | - |
| `/reveal/solution/lld/payment-system/` | - |
| `/reveal/solution/lld/price-tracking-service/` | - |
| `/reveal/solution/lld/rate-limiter/` | - |
| `/reveal/solution/lld/restaurant-management/` | - |
| `/reveal/solution/lld/ride-sharing-system/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-11.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-11.md, with:
- Header: task id P2-REVEAL-11, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-REVEAL-11-N01, P2-REVEAL-11-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-reveal-11, commit message "docs: site audit phase 2 P2-REVEAL-11", and open one pull request that touches only docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-11.md. Do not merge it.
END PROMPT P2-REVEAL-11
````

---

## P2-REVEAL-12: second inspection of P1-REVEAL-12

Task: P1-REVEAL-12 Reveal (model answers) pages 12 of 13. Section folder: `reveal/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-12.md`. Your output: `docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-12.md`.

````text
BEGIN PROMPT P2-REVEAL-12
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-REVEAL-12. It re-checks Phase 1 task P1-REVEAL-12 (P1-REVEAL-12 Reveal (model answers) pages 12 of 13).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-12.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-12.json
- Original task text: docs/backlog/site-audit/phase1/P1-REVEAL-12.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (12), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/reveal/solution/lld/rideshare-matching-engine/` | - |
| `/reveal/solution/lld/snake-and-ladder/` | - |
| `/reveal/solution/lld/social-post-search/` | - |
| `/reveal/solution/lld/splitwise/` | - |
| `/reveal/solution/lld/stack-overflow/` | - |
| `/reveal/solution/lld/task-planner/` | - |
| `/reveal/solution/lld/text-editor/` | - |
| `/reveal/solution/lld/tic-tac-toe/` | - |
| `/reveal/solution/lld/unix-vfs/` | - |
| `/reveal/solution/lld/vending-machine/` | - |
| `/reveal/solution/lld/web-crawler/` | - |
| `/reveal/solution/lld/webhook-dispatcher/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-12.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-12.md, with:
- Header: task id P2-REVEAL-12, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-REVEAL-12-N01, P2-REVEAL-12-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-reveal-12, commit message "docs: site audit phase 2 P2-REVEAL-12", and open one pull request that touches only docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-12.md. Do not merge it.
END PROMPT P2-REVEAL-12
````

---

## P2-REVEAL-13: second inspection of P1-REVEAL-13

Task: P1-REVEAL-13 Reveal (model answers) pages 13 of 13. Section folder: `reveal/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-13.md`. Your output: `docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-13.md`.

````text
BEGIN PROMPT P2-REVEAL-13
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-REVEAL-13. It re-checks Phase 1 task P1-REVEAL-13 (P1-REVEAL-13 Reveal (model answers) pages 13 of 13).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-13.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-13.json
- Original task text: docs/backlog/site-audit/phase1/P1-REVEAL-13.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (1), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/reveal/solution/lld/youtube-top-k/` | - |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-13.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-13.md, with:
- Header: task id P2-REVEAL-13, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-REVEAL-13-N01, P2-REVEAL-13-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-reveal-13, commit message "docs: site audit phase 2 P2-REVEAL-13", and open one pull request that touches only docs/audit/site-audit-2026-12-05/reveal/P2-REVEAL-13.md. Do not merge it.
END PROMPT P2-REVEAL-13
````

---

## P2-THEORY-01: second inspection of P1-THEORY-01

Task: P1-THEORY-01 Theory pages 1 of 12. Section folder: `theory/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-01.md`. Your output: `docs/audit/site-audit-2026-12-05/theory/P2-THEORY-01.md`.

````text
BEGIN PROMPT P2-THEORY-01
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-THEORY-01. It re-checks Phase 1 task P1-THEORY-01 (P1-THEORY-01 Theory pages 1 of 12).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/theory/P1-THEORY-01.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-01.json
- Original task text: docs/backlog/site-audit/phase1/P1-THEORY-01.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/theory/` | beginner |
| `/theory/big-data-structures/` | beginner |
| `/theory/big-data-structures/README/` | beginner |
| `/theory/big-data-structures/merkle-tree/` | beginner |
| `/theory/big-data-structures/trie/` | beginner |
| `/theory/cheat-sheets/` | beginner |
| `/theory/cheat-sheets/complexity-reference/` | beginner |
| `/theory/cheat-sheets/design-tradeoffs/` | beginner |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/theory/P1-THEORY-01.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/theory/P2-THEORY-01.md, with:
- Header: task id P2-THEORY-01, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-THEORY-01-N01, P2-THEORY-01-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-theory-01, commit message "docs: site audit phase 2 P2-THEORY-01", and open one pull request that touches only docs/audit/site-audit-2026-12-05/theory/P2-THEORY-01.md. Do not merge it.
END PROMPT P2-THEORY-01
````

---

## P2-THEORY-02: second inspection of P1-THEORY-02

Task: P1-THEORY-02 Theory pages 2 of 12. Section folder: `theory/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-02.md`. Your output: `docs/audit/site-audit-2026-12-05/theory/P2-THEORY-02.md`.

````text
BEGIN PROMPT P2-THEORY-02
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-THEORY-02. It re-checks Phase 1 task P1-THEORY-02 (P1-THEORY-02 Theory pages 2 of 12).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/theory/P1-THEORY-02.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-02.json
- Original task text: docs/backlog/site-audit/phase1/P1-THEORY-02.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/theory/cheat-sheets/interview-followups/` | beginner |
| `/theory/cheat-sheets/lld-patterns-guide/` | beginner |
| `/theory/cheat-sheets/performance-numbers/` | beginner |
| `/theory/complexity-analysis/` | beginner |
| `/theory/complexity-analysis/big-o-notation/` | beginner |
| `/theory/complexity-analysis/common-complexities/` | beginner |
| `/theory/concurrency/` | beginner |
| `/theory/concurrency/deadlock-theory-and-coffman-conditions/` | beginner |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/theory/P1-THEORY-02.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/theory/P2-THEORY-02.md, with:
- Header: task id P2-THEORY-02, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-THEORY-02-N01, P2-THEORY-02-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-theory-02, commit message "docs: site audit phase 2 P2-THEORY-02", and open one pull request that touches only docs/audit/site-audit-2026-12-05/theory/P2-THEORY-02.md. Do not merge it.
END PROMPT P2-THEORY-02
````

---

## P2-THEORY-03: second inspection of P1-THEORY-03

Task: P1-THEORY-03 Theory pages 3 of 12. Section folder: `theory/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-03.md`. Your output: `docs/audit/site-audit-2026-12-05/theory/P2-THEORY-03.md`.

````text
BEGIN PROMPT P2-THEORY-03
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-THEORY-03. It re-checks Phase 1 task P1-THEORY-03 (P1-THEORY-03 Theory pages 3 of 12).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/theory/P1-THEORY-03.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-03.json
- Original task text: docs/backlog/site-audit/phase1/P1-THEORY-03.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/theory/concurrency/lock-free-data-structures-and-aba/` | beginner |
| `/theory/concurrency/ring-buffers/` | beginner |
| `/theory/concurrency/synchronization-primitives-and-barriers/` | beginner |
| `/theory/data-structures/` | beginner |
| `/theory/data-structures/advanced-hash-tables/` | beginner |
| `/theory/data-structures/b-trees-and-b-plus-trees/` | beginner |
| `/theory/data-structures/big-data-structures/` | beginner |
| `/theory/data-structures/inverted-indexes-and-roaring-bitmaps/` | beginner |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/theory/P1-THEORY-03.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/theory/P2-THEORY-03.md, with:
- Header: task id P2-THEORY-03, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-THEORY-03-N01, P2-THEORY-03-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-theory-03, commit message "docs: site audit phase 2 P2-THEORY-03", and open one pull request that touches only docs/audit/site-audit-2026-12-05/theory/P2-THEORY-03.md. Do not merge it.
END PROMPT P2-THEORY-03
````

---

## P2-THEORY-04: second inspection of P1-THEORY-04

Task: P1-THEORY-04 Theory pages 4 of 12. Section folder: `theory/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-04.md`. Your output: `docs/audit/site-audit-2026-12-05/theory/P2-THEORY-04.md`.

````text
BEGIN PROMPT P2-THEORY-04
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-THEORY-04. It re-checks Phase 1 task P1-THEORY-04 (P1-THEORY-04 Theory pages 4 of 12).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/theory/P1-THEORY-04.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-04.json
- Original task text: docs/backlog/site-audit/phase1/P1-THEORY-04.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/theory/data-structures/ring-buffers-and-gorilla-compression/` | beginner |
| `/theory/data-structures/spatial-and-multidimensional-indexing/` | beginner |
| `/theory/database-concepts/` | beginner |
| `/theory/database-concepts/acid-properties/` | beginner |
| `/theory/database-concepts/aries-recovery-algorithm/` | beginner |
| `/theory/database-concepts/b-plus-tree-indexing-and-latch-crabbing/` | beginner |
| `/theory/database-concepts/change-data-capture/` | beginner |
| `/theory/database-concepts/columnar-storage/` | beginner |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/theory/P1-THEORY-04.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/theory/P2-THEORY-04.md, with:
- Header: task id P2-THEORY-04, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-THEORY-04-N01, P2-THEORY-04-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-theory-04, commit message "docs: site audit phase 2 P2-THEORY-04", and open one pull request that touches only docs/audit/site-audit-2026-12-05/theory/P2-THEORY-04.md. Do not merge it.
END PROMPT P2-THEORY-04
````

---

## P2-THEORY-05: second inspection of P1-THEORY-05

Task: P1-THEORY-05 Theory pages 5 of 12. Section folder: `theory/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-05.md`. Your output: `docs/audit/site-audit-2026-12-05/theory/P2-THEORY-05.md`.

````text
BEGIN PROMPT P2-THEORY-05
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-THEORY-05. It re-checks Phase 1 task P1-THEORY-05 (P1-THEORY-05 Theory pages 5 of 12).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/theory/P1-THEORY-05.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-05.json
- Original task text: docs/backlog/site-audit/phase1/P1-THEORY-05.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/theory/database-concepts/data-modeling/` | beginner |
| `/theory/database-concepts/database-normalization-theory/` | beginner |
| `/theory/database-concepts/indexing/` | beginner |
| `/theory/database-concepts/replication/` | beginner |
| `/theory/database-concepts/rum-conjecture/` | beginner |
| `/theory/database-concepts/sharding/` | beginner |
| `/theory/database-concepts/sql-vs-nosql/` | beginner |
| `/theory/distributed-systems/` | beginner |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/theory/P1-THEORY-05.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/theory/P2-THEORY-05.md, with:
- Header: task id P2-THEORY-05, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-THEORY-05-N01, P2-THEORY-05-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-theory-05, commit message "docs: site audit phase 2 P2-THEORY-05", and open one pull request that touches only docs/audit/site-audit-2026-12-05/theory/P2-THEORY-05.md. Do not merge it.
END PROMPT P2-THEORY-05
````

---

## P2-THEORY-06: second inspection of P1-THEORY-06

Task: P1-THEORY-06 Theory pages 6 of 12. Section folder: `theory/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-06.md`. Your output: `docs/audit/site-audit-2026-12-05/theory/P2-THEORY-06.md`.

````text
BEGIN PROMPT P2-THEORY-06
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-THEORY-06. It re-checks Phase 1 task P1-THEORY-06 (P1-THEORY-06 Theory pages 6 of 12).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/theory/P1-THEORY-06.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-06.json
- Original task text: docs/backlog/site-audit/phase1/P1-THEORY-06.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/theory/distributed-systems/atomic-commit-2pc-3pc/` | beginner |
| `/theory/distributed-systems/crdt-conflict-free-replicated-data-types/` | beginner |
| `/theory/distributed-systems/crdt-foundations/` | beginner |
| `/theory/distributed-systems/fallacies-of-distributed-computing/` | beginner |
| `/theory/distributed-systems/kafka-storage-internals/` | beginner |
| `/theory/distributed-systems/logical-time-and-vector-clocks/` | beginner |
| `/theory/distributed-systems/paxos-consensus-family/` | beginner |
| `/theory/distributed-systems/paxos-consensus-variants/` | beginner |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/theory/P1-THEORY-06.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/theory/P2-THEORY-06.md, with:
- Header: task id P2-THEORY-06, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-THEORY-06-N01, P2-THEORY-06-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-theory-06, commit message "docs: site audit phase 2 P2-THEORY-06", and open one pull request that touches only docs/audit/site-audit-2026-12-05/theory/P2-THEORY-06.md. Do not merge it.
END PROMPT P2-THEORY-06
````

---

## P2-THEORY-07: second inspection of P1-THEORY-07

Task: P1-THEORY-07 Theory pages 7 of 12. Section folder: `theory/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-07.md`. Your output: `docs/audit/site-audit-2026-12-05/theory/P2-THEORY-07.md`.

````text
BEGIN PROMPT P2-THEORY-07
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-THEORY-07. It re-checks Phase 1 task P1-THEORY-07 (P1-THEORY-07 Theory pages 7 of 12).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/theory/P1-THEORY-07.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-07.json
- Original task text: docs/backlog/site-audit/phase1/P1-THEORY-07.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/theory/distributed-systems/quorum-consistency-and-anti-entropy/` | beginner |
| `/theory/distributed-systems/raft-consensus-protocol/` | beginner |
| `/theory/distributed-systems/swim-gossip-protocol/` | beginner |
| `/theory/distributed-systems/time-clocks-and-ordering/` | beginner |
| `/theory/distributed-systems/two-phase-and-three-phase-commit/` | beginner |
| `/theory/distributed-systems/wal-and-lsm-trees/` | beginner |
| `/theory/networking-basics/` | beginner |
| `/theory/networking-basics/grpc/` | beginner |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/theory/P1-THEORY-07.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/theory/P2-THEORY-07.md, with:
- Header: task id P2-THEORY-07, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-THEORY-07-N01, P2-THEORY-07-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-theory-07, commit message "docs: site audit phase 2 P2-THEORY-07", and open one pull request that touches only docs/audit/site-audit-2026-12-05/theory/P2-THEORY-07.md. Do not merge it.
END PROMPT P2-THEORY-07
````

---

## P2-THEORY-08: second inspection of P1-THEORY-08

Task: P1-THEORY-08 Theory pages 8 of 12. Section folder: `theory/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-08.md`. Your output: `docs/audit/site-audit-2026-12-05/theory/P2-THEORY-08.md`.

````text
BEGIN PROMPT P2-THEORY-08
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-THEORY-08. It re-checks Phase 1 task P1-THEORY-08 (P1-THEORY-08 Theory pages 8 of 12).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/theory/P1-THEORY-08.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-08.json
- Original task text: docs/backlog/site-audit/phase1/P1-THEORY-08.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/theory/networking-basics/http-https/` | beginner |
| `/theory/networking-basics/networking-essentials/` | beginner |
| `/theory/networking-basics/rest-api-design/` | beginner |
| `/theory/networking-basics/tcp-udp-and-congestion-control/` | beginner |
| `/theory/networking-basics/websockets/` | beginner |
| `/theory/oop-principles/` | beginner |
| `/theory/oop-principles/composition-vs-inheritance/` | beginner |
| `/theory/oop-principles/dry-kiss-yagni/` | beginner |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/theory/P1-THEORY-08.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/theory/P2-THEORY-08.md, with:
- Header: task id P2-THEORY-08, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-THEORY-08-N01, P2-THEORY-08-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-theory-08, commit message "docs: site audit phase 2 P2-THEORY-08", and open one pull request that touches only docs/audit/site-audit-2026-12-05/theory/P2-THEORY-08.md. Do not merge it.
END PROMPT P2-THEORY-08
````

---

## P2-THEORY-09: second inspection of P1-THEORY-09

Task: P1-THEORY-09 Theory pages 9 of 12. Section folder: `theory/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-09.md`. Your output: `docs/audit/site-audit-2026-12-05/theory/P2-THEORY-09.md`.

````text
BEGIN PROMPT P2-THEORY-09
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-THEORY-09. It re-checks Phase 1 task P1-THEORY-09 (P1-THEORY-09 Theory pages 9 of 12).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/theory/P1-THEORY-09.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-09.json
- Original task text: docs/backlog/site-audit/phase1/P1-THEORY-09.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/theory/oop-principles/encapsulation-abstraction/` | beginner |
| `/theory/oop-principles/solid-principles/` | beginner |
| `/theory/security-and-auth/` | beginner |
| `/theory/security-and-auth/application-security-and-threat-modeling/` | beginner |
| `/theory/security-and-auth/authentication-sessions-and-jwts/` | beginner |
| `/theory/security-and-auth/authorization-rbac-abac-rebac/` | beginner |
| `/theory/security-and-auth/cryptography-tls-and-password-hashing/` | beginner |
| `/theory/security-and-auth/oauth2-and-oidc-protocols/` | beginner |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/theory/P1-THEORY-09.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/theory/P2-THEORY-09.md, with:
- Header: task id P2-THEORY-09, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-THEORY-09-N01, P2-THEORY-09-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-theory-09, commit message "docs: site audit phase 2 P2-THEORY-09", and open one pull request that touches only docs/audit/site-audit-2026-12-05/theory/P2-THEORY-09.md. Do not merge it.
END PROMPT P2-THEORY-09
````

---

## P2-THEORY-10: second inspection of P1-THEORY-10

Task: P1-THEORY-10 Theory pages 10 of 12. Section folder: `theory/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-10.md`. Your output: `docs/audit/site-audit-2026-12-05/theory/P2-THEORY-10.md`.

````text
BEGIN PROMPT P2-THEORY-10
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-THEORY-10. It re-checks Phase 1 task P1-THEORY-10 (P1-THEORY-10 Theory pages 10 of 12).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/theory/P1-THEORY-10.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-10.json
- Original task text: docs/backlog/site-audit/phase1/P1-THEORY-10.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/theory/system-design-fundamentals/` | beginner |
| `/theory/system-design-fundamentals/back-of-envelope/` | beginner |
| `/theory/system-design-fundamentals/byzantine-fault-tolerance/` | beginner |
| `/theory/system-design-fundamentals/cap-theorem/` | beginner |
| `/theory/system-design-fundamentals/client-server-architecture/` | beginner |
| `/theory/system-design-fundamentals/concurrency-in-lld/` | beginner |
| `/theory/system-design-fundamentals/concurrency-paradigms/` | beginner |
| `/theory/system-design-fundamentals/distributed-snapshots-chandy-lamport/` | beginner |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/theory/P1-THEORY-10.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/theory/P2-THEORY-10.md, with:
- Header: task id P2-THEORY-10, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-THEORY-10-N01, P2-THEORY-10-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-theory-10, commit message "docs: site audit phase 2 P2-THEORY-10", and open one pull request that touches only docs/audit/site-audit-2026-12-05/theory/P2-THEORY-10.md. Do not merge it.
END PROMPT P2-THEORY-10
````

---

## P2-THEORY-11: second inspection of P1-THEORY-11

Task: P1-THEORY-11 Theory pages 11 of 12. Section folder: `theory/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-11.md`. Your output: `docs/audit/site-audit-2026-12-05/theory/P2-THEORY-11.md`.

````text
BEGIN PROMPT P2-THEORY-11
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-THEORY-11. It re-checks Phase 1 task P1-THEORY-11 (P1-THEORY-11 Theory pages 11 of 12).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/theory/P1-THEORY-11.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-11.json
- Original task text: docs/backlog/site-audit/phase1/P1-THEORY-11.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (8), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/theory/system-design-fundamentals/flp-impossibility/` | beginner |
| `/theory/system-design-fundamentals/horizontal-vs-vertical-scaling/` | beginner |
| `/theory/system-design-fundamentals/lambda-vs-kappa-architecture/` | beginner |
| `/theory/system-design-fundamentals/memory-models-and-cache-coherence/` | beginner |
| `/theory/system-design-fundamentals/monolith-vs-microservices/` | beginner |
| `/theory/system-design-fundamentals/pacelc-theorem/` | beginner |
| `/theory/system-design-fundamentals/stateless-vs-stateful/` | beginner |
| `/theory/system-design-fundamentals/sync-vs-async/` | beginner |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/theory/P1-THEORY-11.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/theory/P2-THEORY-11.md, with:
- Header: task id P2-THEORY-11, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-THEORY-11-N01, P2-THEORY-11-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-theory-11, commit message "docs: site audit phase 2 P2-THEORY-11", and open one pull request that touches only docs/audit/site-audit-2026-12-05/theory/P2-THEORY-11.md. Do not merge it.
END PROMPT P2-THEORY-11
````

---

## P2-THEORY-12: second inspection of P1-THEORY-12

Task: P1-THEORY-12 Theory pages 12 of 12. Section folder: `theory/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-12.md`. Your output: `docs/audit/site-audit-2026-12-05/theory/P2-THEORY-12.md`.

````text
BEGIN PROMPT P2-THEORY-12
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-THEORY-12. It re-checks Phase 1 task P1-THEORY-12 (P1-THEORY-12 Theory pages 12 of 12).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/theory/P1-THEORY-12.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-12.json
- Original task text: docs/backlog/site-audit/phase1/P1-THEORY-12.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Pages in scope (1), live base URL `https://mukundajmera.github.io/computer-science-interview-prep`:

| Page | Level now |
|---|---|
| `/theory/system-design-fundamentals/system-design-interview-delivery-framework/` | beginner |

Steps:
1. Check that docs/audit/site-audit-2026-12-05/theory/P1-THEORY-12.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. For every page above, open the live page (if you have web access) and read the Markdown or route code that builds it (`apps/portal/src/content/registry.ts`, `apps/portal/src/app/`, `apps/portal/src/components/`, and the content folder for that page). Run the seven checks yourself before you read the Phase 1 verdicts in detail, so your pass stays independent.
3. For every Phase 1 finding, give a verdict: CONFIRMED (the source or live page shows it), NOT SUPPORTED (the source or live page contradicts it) or CANNOT TELL (needs something you cannot reach). Quote the file path and line, or the live URL, as evidence.
4. List what Phase 1 missed as new findings: cut-off content, missing sections, duplicate `h1`, raw Markdown, unrendered diagrams, code or answers only on GitHub, dead links (run `python scripts/check_markdown_links.py`), placeholder text, wrong level against the rubric, wrong position in the list, missing previous/next.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Give your own level and position proposal for every page and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/theory/P2-THEORY-12.md, with:
- Header: task id P2-THEORY-12, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-THEORY-12-N01, P2-THEORY-12-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-theory-12, commit message "docs: site audit phase 2 P2-THEORY-12", and open one pull request that touches only docs/audit/site-audit-2026-12-05/theory/P2-THEORY-12.md. Do not merge it.
END PROMPT P2-THEORY-12
````

---

## P2-X01: second inspection of P1-X01

Task: P1-X01 Level model and ranking across the whole site. Section folder: `cross-cutting/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/cross-cutting/P1-X01.md`. Your output: `docs/audit/site-audit-2026-12-05/cross-cutting/P2-X01.md`.

````text
BEGIN PROMPT P2-X01
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-X01. It re-checks Phase 1 task P1-X01 (P1-X01 Level model and ranking across the whole site).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/cross-cutting/P1-X01.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-X01.json
- Original task text: docs/backlog/site-audit/phase1/P1-X01.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Scope: cross-cutting task. The original task text is in `docs/backlog/site-audit/phase1/P1-X01.md`; read it first for the goal and method.

Steps:
1. Check that docs/audit/site-audit-2026-12-05/cross-cutting/P1-X01.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. Repeat the task's method independently, using the repository source (and the live site if you have web access). Do not copy Phase 1 numbers; recount them.
3. For every Phase 1 finding, give a verdict: CONFIRMED, NOT SUPPORTED or CANNOT TELL, with the file path and line, or live URL, as evidence.
4. List what Phase 1 missed as new findings.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Where the task proposes levels or an order, give your own proposal and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/cross-cutting/P2-X01.md, with:
- Header: task id P2-X01, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-X01-N01, P2-X01-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-x01, commit message "docs: site audit phase 2 P2-X01", and open one pull request that touches only docs/audit/site-audit-2026-12-05/cross-cutting/P2-X01.md. Do not merge it.
END PROMPT P2-X01
````

---

## P2-X02: second inspection of P1-X02

Task: P1-X02 Live-site link crawl (internal, GitHub and external links). Section folder: `cross-cutting/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/cross-cutting/P1-X02.md`. Your output: `docs/audit/site-audit-2026-12-05/cross-cutting/P2-X02.md`.

````text
BEGIN PROMPT P2-X02
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-X02. It re-checks Phase 1 task P1-X02 (P1-X02 Live-site link crawl (internal, GitHub and external links)).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/cross-cutting/P1-X02.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-X02.json
- Original task text: docs/backlog/site-audit/phase1/P1-X02.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Scope: cross-cutting task. The original task text is in `docs/backlog/site-audit/phase1/P1-X02.md`; read it first for the goal and method.

Steps:
1. Check that docs/audit/site-audit-2026-12-05/cross-cutting/P1-X02.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. Repeat the task's method independently, using the repository source (and the live site if you have web access). Do not copy Phase 1 numbers; recount them.
3. For every Phase 1 finding, give a verdict: CONFIRMED, NOT SUPPORTED or CANNOT TELL, with the file path and line, or live URL, as evidence.
4. List what Phase 1 missed as new findings.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Where the task proposes levels or an order, give your own proposal and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/cross-cutting/P2-X02.md, with:
- Header: task id P2-X02, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-X02-N01, P2-X02-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-x02, commit message "docs: site audit phase 2 P2-X02", and open one pull request that touches only docs/audit/site-audit-2026-12-05/cross-cutting/P2-X02.md. Do not merge it.
END PROMPT P2-X02
````

---

## P2-X03: second inspection of P1-X03

Task: P1-X03 Navigation and dead ends. Section folder: `cross-cutting/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/cross-cutting/P1-X03.md`. Your output: `docs/audit/site-audit-2026-12-05/cross-cutting/P2-X03.md`.

````text
BEGIN PROMPT P2-X03
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-X03. It re-checks Phase 1 task P1-X03 (P1-X03 Navigation and dead ends).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/cross-cutting/P1-X03.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-X03.json
- Original task text: docs/backlog/site-audit/phase1/P1-X03.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Scope: cross-cutting task. The original task text is in `docs/backlog/site-audit/phase1/P1-X03.md`; read it first for the goal and method.

Steps:
1. Check that docs/audit/site-audit-2026-12-05/cross-cutting/P1-X03.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. Repeat the task's method independently, using the repository source (and the live site if you have web access). Do not copy Phase 1 numbers; recount them.
3. For every Phase 1 finding, give a verdict: CONFIRMED, NOT SUPPORTED or CANNOT TELL, with the file path and line, or live URL, as evidence.
4. List what Phase 1 missed as new findings.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Where the task proposes levels or an order, give your own proposal and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/cross-cutting/P2-X03.md, with:
- Header: task id P2-X03, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-X03-N01, P2-X03-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-x03, commit message "docs: site audit phase 2 P2-X03", and open one pull request that touches only docs/audit/site-audit-2026-12-05/cross-cutting/P2-X03.md. Do not merge it.
END PROMPT P2-X03
````

---

## P2-X04: second inspection of P1-X04

Task: P1-X04 Content split across pages or sent to GitHub. Section folder: `cross-cutting/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/cross-cutting/P1-X04.md`. Your output: `docs/audit/site-audit-2026-12-05/cross-cutting/P2-X04.md`.

````text
BEGIN PROMPT P2-X04
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-X04. It re-checks Phase 1 task P1-X04 (P1-X04 Content split across pages or sent to GitHub).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/cross-cutting/P1-X04.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-X04.json
- Original task text: docs/backlog/site-audit/phase1/P1-X04.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Scope: cross-cutting task. The original task text is in `docs/backlog/site-audit/phase1/P1-X04.md`; read it first for the goal and method.

Steps:
1. Check that docs/audit/site-audit-2026-12-05/cross-cutting/P1-X04.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. Repeat the task's method independently, using the repository source (and the live site if you have web access). Do not copy Phase 1 numbers; recount them.
3. For every Phase 1 finding, give a verdict: CONFIRMED, NOT SUPPORTED or CANNOT TELL, with the file path and line, or live URL, as evidence.
4. List what Phase 1 missed as new findings.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Where the task proposes levels or an order, give your own proposal and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/cross-cutting/P2-X04.md, with:
- Header: task id P2-X04, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-X04-N01, P2-X04-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-x04, commit message "docs: site audit phase 2 P2-X04", and open one pull request that touches only docs/audit/site-audit-2026-12-05/cross-cutting/P2-X04.md. Do not merge it.
END PROMPT P2-X04
````

---

## P2-X05: second inspection of P1-X05

Task: P1-X05 Tone and quality of the entry pages. Section folder: `cross-cutting/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/cross-cutting/P1-X05.md`. Your output: `docs/audit/site-audit-2026-12-05/cross-cutting/P2-X05.md`.

````text
BEGIN PROMPT P2-X05
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-X05. It re-checks Phase 1 task P1-X05 (P1-X05 Tone and quality of the entry pages).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/cross-cutting/P1-X05.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-X05.json
- Original task text: docs/backlog/site-audit/phase1/P1-X05.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Scope: cross-cutting task. The original task text is in `docs/backlog/site-audit/phase1/P1-X05.md`; read it first for the goal and method.

Steps:
1. Check that docs/audit/site-audit-2026-12-05/cross-cutting/P1-X05.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. Repeat the task's method independently, using the repository source (and the live site if you have web access). Do not copy Phase 1 numbers; recount them.
3. For every Phase 1 finding, give a verdict: CONFIRMED, NOT SUPPORTED or CANNOT TELL, with the file path and line, or live URL, as evidence.
4. List what Phase 1 missed as new findings.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Where the task proposes levels or an order, give your own proposal and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/cross-cutting/P2-X05.md, with:
- Header: task id P2-X05, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-X05-N01, P2-X05-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-x05, commit message "docs: site audit phase 2 P2-X05", and open one pull request that touches only docs/audit/site-audit-2026-12-05/cross-cutting/P2-X05.md. Do not merge it.
END PROMPT P2-X05
````

---

## P2-X06: second inspection of P1-X06

Task: P1-X06 Rendering and mobile sample. Section folder: `cross-cutting/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/cross-cutting/P1-X06.md`. Your output: `docs/audit/site-audit-2026-12-05/cross-cutting/P2-X06.md`.

````text
BEGIN PROMPT P2-X06
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-X06. It re-checks Phase 1 task P1-X06 (P1-X06 Rendering and mobile sample).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/cross-cutting/P1-X06.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-X06.json
- Original task text: docs/backlog/site-audit/phase1/P1-X06.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Scope: cross-cutting task. The original task text is in `docs/backlog/site-audit/phase1/P1-X06.md`; read it first for the goal and method.

Steps:
1. Check that docs/audit/site-audit-2026-12-05/cross-cutting/P1-X06.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. Repeat the task's method independently, using the repository source (and the live site if you have web access). Do not copy Phase 1 numbers; recount them.
3. For every Phase 1 finding, give a verdict: CONFIRMED, NOT SUPPORTED or CANNOT TELL, with the file path and line, or live URL, as evidence.
4. List what Phase 1 missed as new findings.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Where the task proposes levels or an order, give your own proposal and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/cross-cutting/P2-X06.md, with:
- Header: task id P2-X06, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-X06-N01, P2-X06-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-x06, commit message "docs: site audit phase 2 P2-X06", and open one pull request that touches only docs/audit/site-audit-2026-12-05/cross-cutting/P2-X06.md. Do not merge it.
END PROMPT P2-X06
````

---

## P2-X07: second inspection of P1-X07

Task: P1-X07 Sort order inside every section index. Section folder: `cross-cutting/`. Phase 1 report: `docs/audit/site-audit-2026-12-05/cross-cutting/P1-X07.md`. Your output: `docs/audit/site-audit-2026-12-05/cross-cutting/P2-X07.md`.

````text
BEGIN PROMPT P2-X07
You are Instinct AI doing an independent second inspection (Phase 2) of a site audit for the GitHub Pages site of the repository mukundajmera/computer-science-interview-prep (branch main). This is a findings-only task: do NOT change the portal code, the content or any file other than your one report.

Task id: P2-X07. It re-checks Phase 1 task P1-X07 (P1-X07 Sort order inside every section index).

Inputs (all in the repository):
- Phase 1 report: docs/audit/site-audit-2026-12-05/cross-cutting/P1-X07.md
- Phase 1 evidence (rendered crawl and link checks, if present): docs/audit/site-audit-2026-12-05/evidence/P1-X07.json
- Original task text: docs/backlog/site-audit/phase1/P1-X07.md
- Level rubric: docs/backlog/site-audit/LEVEL-RUBRIC.md
- Audit summary: docs/audit/site-audit-2026-12-05/SUMMARY.md
- Portal source: apps/portal/src/ (content/registry.ts, app routes, components) and the content folders the pages are built from.

Scope: cross-cutting task. The original task text is in `docs/backlog/site-audit/phase1/P1-X07.md`; read it first for the goal and method.

Steps:
1. Check that docs/audit/site-audit-2026-12-05/cross-cutting/P1-X07.md exists on main. If it does not, stop and reply "BLOCKED: Phase 1 report missing" and do nothing else.
2. Repeat the task's method independently, using the repository source (and the live site if you have web access). Do not copy Phase 1 numbers; recount them.
3. For every Phase 1 finding, give a verdict: CONFIRMED, NOT SUPPORTED or CANNOT TELL, with the file path and line, or live URL, as evidence.
4. List what Phase 1 missed as new findings.
5. List every P0 and P1 that still fails on `main` today, with the file that has to change.
6. Where the task proposes levels or an order, give your own proposal and mark where you disagree with Phase 1.

The seven checks: (1) RENDERS one h1, no raw Markdown or diagram text, no empty sections; (2) COMPLETE, nothing pushed to GitHub or elsewhere; (3) LINKS all work; (4) LEVEL fits the rubric; (5) ORDER fits beginner to advanced; (6) NAVIGATION back, previous and next; (7) TONE serious interview prep. Severity: P0 broken or unreadable, P1 wrong or missing, P2 polish.

Output: write exactly one file, docs/audit/site-audit-2026-12-05/cross-cutting/P2-X07.md, with:
- Header: task id P2-X07, "Round: Phase 2 (Instinct AI)", date, Phase 1 report path, and whether you could reach the live site.
- Table "Finding check": ID | Verdict | Evidence (one row per Phase 1 finding ID).
- Table "New findings": ID | Page | Check (1-7) | Severity | Evidence | Recommended fix. IDs P2-X07-N01, P2-X07-N02, ...
- Table "Still failing": ID | Page | Severity | File to change.
- Table "Level comparison": Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree?
- Section "Not checked": anything you could not reach and why. Never claim a check you did not do.

Before you finish, run `python scripts/check_markdown_links.py` and `python scripts/check_readability_style.py`; both must pass. Use branch site-audit/p2-x07, commit message "docs: site audit phase 2 P2-X07", and open one pull request that touches only docs/audit/site-audit-2026-12-05/cross-cutting/P2-X07.md. Do not merge it.
END PROMPT P2-X07
````

---
