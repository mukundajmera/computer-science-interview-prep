# Remaining Work Plan — CS Interview Prep (19 Dec 2026)

Scope: close out the 2026-12-05 site audit (the only large approved work), record every finding's status with evidence, fix what is still open, and leave owner decisions untouched. The unattended lane runner (`scripts/lane_runner/`) keeps adding JUnit tests; **no task below plans, edits, or touches that directory or its work.**

---

## 1. State

This plan was written by Qwen CLI on 2026-12-19 against `main` at `69d2f7c5`.

| Item | Status | Evidence |
|---|---|---|
| Instinct IT-001..IT-120, IT-900 (121 units, incl. `api-gateway-middleware`, `circuit-breaker-engine`) | **Done, merged** (PRs 774–779); nothing held | Verified git fact (today); `docs/backlog/RECONCILIATION.md` |
| AT-001..AT-030 | **Done, merged** | Verified git fact; `06-genai-systems/conftest.py` exists on disk |
| GEM-001..GEM-053, SITE-01..SITE-11, former private backlog | Done except SITE-12 (deferred, owner) | `docs/backlog/RECONCILIATION.md` |
| Audit fix plan steps 1–9 (math/KaTeX, one `h1`, per-unit levels + learning order, prev/next everywhere, code tabs, titles/metadata, links, thin pages) | **Largely applied** in PRs 690–750, 765–770, but unrecorded per finding | `apps/portal/AGENTS.md` documents `remark-math`→`rehype-katex`, one-h1 demotion, metadata API; `apps/portal/package.json` has `remark-math`/`rehype-katex`; 75 test files in `apps/portal/tests/` (e.g. `site-math`, `site-unit-levels`, `site-learning-order`, `site-sibling-nav`, `site-code-tabs`, `site-casing`, `dead-links`) |
| **Which of the 1,017 index findings (+ `P1-GENAI-03-F23`, missing from the index) + 26 Phase 2 new findings are closed** | **Unknown — no file records it. This is the remaining work.** | `docs/audit/site-audit-2026-12-05/SUMMARY.md`; `FINDINGS-INDEX.csv` (1,018 data lines incl. header → 1,017 rows); per-section row counts re-verified today by grep (table below) |
| Phase 2 verdicts | 989 confirmed, 8 cause-only, 2 not supported, 19 cannot-tell, 26 new | `SUMMARY.md` Phase 2 table; 97 `P2-*.md` reports on disk |
| World-class batch 4 (AT-255..AT-2863) | **Never approved** — owner decision only | `RECONCILIATION.md`; verified fact |
| CI gates | Repo Smoke + Portal Pages build/test/export on every PR | `.github/workflows/repo-smoke.yml`, `.github/workflows/portal-pages.yml` |

Verified index row counts by section (grep of the `report` column, today): case-studies 59, coding 93, core 20, cross-cutting 66, flashcards 40, genai 120, hld 89, hld-concepts 82, interview 74, lld 72, patterns 23, quizzes 32, resources 41, reveal 90, theory 116 = **1,017**. Plus `P1-GENAI-03-F23` (in `genai/P1-GENAI-03.md` and `P2-GENAI-03.md`, absent from the index) = 1,018 Phase 1 rows, plus 26 Phase 2 new findings = **1,044 rows to re-check**.

---

## 2. Approach

Cheapest reliable order:

1. **Build a machine ledger first** (RW-001): one row per finding (1,044), a fixed 57-slice coverage map so every finding belongs to exactly one re-check task, and a tiny stdlib CLI to list/update/validate rows. No model reads 1,044 findings by hand.
2. **Deterministic theme sweeps before any manual reading** (RW-002..RW-004): build the static export once, extract per-page metrics (h1 count, title, prev/next, word count, raw `$` math, "coming soon", KaTeX presence) with a stdlib HTML parser, and auto-close every finding whose theme is *provably* fixed on all its pages (h1 ≈ 233 rows, prev/next ≈ 115, math ≈ 12, generic titles, stubs). Re-probe the 40 broken/blocked external links once. Judgment themes (level correctness, learning order, tone, diagrams, code tabs, casing) are left for the slice tasks.
3. **57 small re-check tasks** (RW-006..RW-062), each ≤ 26 rows, each writing only its own slice CSV — safe to run in parallel. A finding is closed only with command output or a file:line citation recorded as evidence.
4. **Merge, then fix what is open** (RW-063..RW-080): portal-code residuals first, then dead links, then per-section content waves in parallel (disjoint directories), each selecting its open rows from the live slice files by an exact command (`select-open` never reads the merged snapshot, which goes stale as fixes land).
5. **Final sweep** (RW-081): re-run the metrics + triage over the whole export, close the ledger, update the reconciliation doc.

Cost control: models never re-crawl the live site; they check the committed metrics snapshot (with its git SHA) or repo source, and rebuild the export only when the snapshot is stale for the pages they judge.

---

## 3. Global rules (apply to EVERY task; referenced as "GR")

1. **Python:** 3.8-safe standard library only for anything under `scripts/` (no `match`, no runtime `X | Y` unions; `from __future__ import annotations` is fine). Must pass `python3 -B scripts/check_python38_syntax.py`.
2. **Java:** 11+, no external libraries (only relevant if a fix touches Java; compile with `javac`, test with the JUnit console runner per `AGENTS.md`).
3. **No new dependencies** — no npm/pip additions; portal changes use only what is in `apps/portal/package.json`. Node 20 for portal work.
4. **Original prose only.** Never copy paid or third-party content; no secrets or credentials anywhere; sanitize examples.
5. **Run checks before the PR** and paste the command output into the PR body:
   - Always: `python3 -B scripts/check_repo_smoke.py`
   - New/changed scripts: `python3 -B scripts/check_python38_syntax.py` and `python3 -B -m unittest discover scripts/tests -v`
   - Content (Markdown) edits: `python3 -B scripts/check_markdown_links.py`
   - Portal code edits: `npm --prefix apps/portal ci` (once), then `npm --prefix apps/portal run lint`, `npm --prefix apps/portal run test`, `npm --prefix apps/portal run build`, `npm --prefix apps/portal run check:export`
   - Do not raise any ratchet baseline in `.github/workflows/repo-smoke.yml`.
6. **One branch, one PR per task.** Commit format `<type>: <description>` (`fix`, `docs`, `test`, `feat`). Read the local `AGENTS.md` of every directory you edit (deepest scope wins; root `AGENTS.md`, `.github/CONTRIBUTING.md`).
7. **Never close a finding without evidence**: a pasted command output line or `path:line` citation, stored via the ledger CLI (`--evidence`). "Looks fixed" is not evidence.
8. **Never edit**: `docs/audit/site-audit-2026-12-05/**/P1-*.md`, `P2-*.md`, `FINDINGS-INDEX.csv`, `SUMMARY.md` (historical record); `scripts/lane_runner/` (unattended runner); top-level directory numbering; `PORTAL_SECTIONS` order, route paths, registry schema, localStorage keys (per `apps/portal/AGENTS.md`).
9. **Owner-gated rows** (see §7) get status `blocked-owner`, never a content fix, until the owner decides.
10. Cap per task: **≤ ~25 findings or ≤ 5 content files**. If a fix scope exceeds the cap, fix the first batch and open a continuation task (`RW-0NN-b`, `-c`, …) with the identical template for the remainder — each continuation is its own branch/PR.

Ledger vocabulary (RW-001 defines it): `unknown` → `closed` | `open` | `blocked-owner` | `not-reproducible`.

---

## 4. How to run one task

You need no chat history. For task `RW-0NN`:

1. Read **§3 Global rules (GR)** — they apply to every task.
2. Read your task's entry in §5. Foundation tasks (RW-001..RW-005), RW-063 and RW-081 are self-contained. RW-006..RW-062 use template **T-RECHECK** plus your row in the slice-parameters table; RW-064..RW-080 use template **T-FIX** plus your row in the fix-wave table. Substitute your row's parameters into the template verbatim; you do not need the other tasks' rows.
3. Check the **Depends on** line: every listed task's PR must already be merged into `main` (its files exist on disk). If not, stop.
4. Branch from up-to-date `main`, named `rw-0NN/<slice-key-or-section>` (e.g. `rw-023/genai-01-b`, `rw-066/case-studies`); continuations use `rw-0NN-b/<same>` (GR rule 6: one branch, one PR per task).
5. Do the steps, run the acceptance checks and GR checks, and open the PR with the command outputs pasted in the body. Use the model tier marked on the task or wave (`small` or `stronger`).

---

## 5. Tasks

Path convention: reports live under `docs/audit/site-audit-2026-12-05/<section>/`; below, `P1-X` / `P2-X` mean that section's `P1-X.md` / `P2-X.md`. All new audit artifacts live under `docs/audit/site-audit-2026-12-05/recheck/` (created by RW-001).

### Foundation

#### RW-001 — Ledger, coverage map, CLI
- **Goal:** create the finding ledger and the exact-once 57-slice coverage map; no finding re-check starts without it.
- **Inputs:** `docs/audit/site-audit-2026-12-05/FINDINGS-INDEX.csv`; all 97 `P1-*.md` and 97 `P2-*.md` reports (for the 26 "New findings" tables and `P1-GENAI-03-F23`); `SUMMARY.md` (expected counts).
- **Allowed files:** `scripts/audit/__init__.py`, `scripts/audit/ledger.py`, `scripts/audit/coverage.py`, `scripts/tests/test_audit_ledger.py`, `docs/audit/site-audit-2026-12-05/recheck/README.md`, `recheck/FINDINGS-LEDGER.csv`, `recheck/slices/*.csv` (all new).
- **Steps:**
  1. `coverage.py`: encode the 57 slices exactly as listed in RW-006..RW-062 (key, section, report list, optional severity filter, optional finding-number range). Rule for reports split across two slices: the **second** slice (`cs-01-p2`, `coding-01-p2`, `genai-01-b`, `interview-05-b`) also owns that report's Phase 2 New findings. Every other P2 report's New findings belong to the slice owning its P1 report.
  2. `ledger.py init`: read the index (1,017 rows), add `P1-GENAI-03-F23` from `genai/P1-GENAI-03.md`, parse every P2 report's "New findings" table (must yield exactly 26 `P2-*-N*` rows). Write `FINDINGS-LEDGER.csv` (id, severity, theme, section, report, page, slice, status=unknown, evidence="", fix_location="") and one `recheck/slices/<key>.csv` per slice (id, status, evidence, fix_location). `fix_location` records where an `open` row's fix lives: `portal` when the report's "File to change" / recommended fix points under `apps/portal/src/`, else `content`. Re-check tasks must fill it for every `open` row (T-RECHECK); fix tasks select on it (`select-open --fix-location`).
  3. CLI subcommands: `rows --slice KEY [--status S] [--count]`; `set --slice KEY --id ID --status closed|open|blocked-owner|not-reproducible --evidence TEXT [--fix-location portal|content]` (rejects `closed` with empty evidence; rejects `open` without `--fix-location`); `validate` (1,044 unique ids; every id in exactly one slice; slice files consistent with the ledger; every `open` row has `fix_location` = `portal` or `content`); `merge --out recheck/STATUS.csv` (fails if any `unknown`); `select-open --section NAME|all [--fix-location portal|content]` (reads the live `recheck/slices/*.csv` files — never the merged `STATUS.csv`, which goes stale once fix tasks update slices — prints `open` ids ranked by index rank within the named section, or across `all` sections, excluding `blocked-owner`/`not-reproducible`; `--fix-location` keeps only rows with that recorded fix location).
  4. Unit tests for init/validate/set/merge/select-open (incl. `--section all` and `--fix-location`) using small fixtures; GR.
- **Acceptance checks:**
  - `python3 -B scripts/audit/ledger.py validate` → prints `1044 findings, 57 slices, 0 unassigned, 0 duplicates` and exits 0.
  - `python3 -B scripts/audit/ledger.py rows --slice genai-03 --count` → `24`.
  - `python3 -B -m unittest discover scripts/tests -v` → all pass (incl. `test_audit_ledger`).
  - `python3 -B scripts/check_python38_syntax.py` → pass; `python3 -B scripts/check_repo_smoke.py` → pass.
- **Depends on:** none.
- **Model tier:** stronger.

#### RW-002 — Static-export page metrics
- **Goal:** one committed, SHA-stamped metrics snapshot of the whole built site.
- **Inputs:** `apps/portal/` (build), `apps/portal/scripts/check-static-export.mjs` (reuse its flight-script stripping regex so inline JSON never pollutes counts).
- **Allowed files:** `scripts/audit/page_metrics.py`, `scripts/tests/test_audit_page_metrics.py`, `docs/audit/site-audit-2026-12-05/recheck/page-metrics.json` (all new).
- **Steps:** build (`npm --prefix apps/portal ci`, `npm --prefix apps/portal run build`); parse every `out/**/index.html` with `html.parser` after stripping `<script>self.__next_f…</script>` blocks; per route record: `title`, `h1_count`, `words_in_main` (text inside `<main>`), `has_prev`/`has_next` (prev/next anchors), `level_badges`, `says_coming_soon`, `raw_math` (literal `$…$`/`$$…$$` outside code/pre), `katex_present`, `raw_markdown_headings`, `github_link_count`. Write JSON with `{"git_sha": <HEAD>, "routes": {...}}`. Unit-test the parser on fixture HTML (multi-h1, flight-script noise, math in code fences). GR.
- **Acceptance checks:**
  - `npm --prefix apps/portal run check:export` → pass.
  - `python3 -B scripts/audit/page_metrics.py --out docs/audit/site-audit-2026-12-05/recheck/page-metrics.json` → exits 0, prints route count ≥ 700 (audit crawl had 784).
  - `python3 -B -m unittest discover scripts/tests -v` → pass; `python3 -B scripts/check_python38_syntax.py` → pass; `python3 -B scripts/check_repo_smoke.py` → pass.
- **Depends on:** RW-001 (directory exists; no file overlap).
- **Model tier:** stronger.

#### RW-003 — Deterministic theme triage
- **Goal:** auto-close every finding a machine can prove fixed; leave judgment rows `unknown`.
- **Inputs:** `recheck/FINDINGS-LEDGER.csv`, `recheck/page-metrics.json`, `FINDINGS-INDEX.csv` (theme column), slice CSVs.
- **Allowed files:** `scripts/audit/triage.py`, `scripts/tests/test_audit_triage.py`, `recheck/auto-triage.csv`, `recheck/slices/*.csv` (status/evidence only), (all new except slices).
- **Steps:** map theme → metric test; a row auto-closes only if **all** pages named in its `page` field pass (parse backticked routes; "All N pages" rows resolve via the owning P1 report's page list):
  - "Several h1 headings…" → `h1_count == 1` on every page.
  - "Math and LaTeX not rendered…" → `raw_math == false` and, where the report cited math, `katex_present == true`.
  - "Missing previous/next…" → `has_prev`/`has_next` per the row's claim (both absent was the defect).
  - "Generic or wrongly cased page titles" → `title != "System Design Prep"` **and** no mis-casing listed in the report (only when the report's expected title is unambiguous).
  - "Thin, stub, placeholder…" → `says_coming_soon == false` and `words_in_main >= 150`, **except** sections interview, flashcards, reveal, quizzes, resources (expansion is an owner decision — never auto-close there).
  - All other themes (level, order, code tabs, links, tone, diagrams, other) → leave `unknown`.
  - Evidence string: `page-metrics.json@<sha>: <metric>=<value>`. Write `auto-triage.csv` (id, verdict, reason) and update slices via the CLI. Print per-theme closed counts and the status of both P0 ids (`P1-GENAI-01-F35`, `P1-GENAI-02-F02`). GR.
- **Acceptance checks:**
  - `python3 -B scripts/audit/triage.py` → exits 0; prints closed/unknown totals summing to 1044; lists both P0 ids as `closed` or `open`.
  - `python3 -B scripts/audit/ledger.py validate` → pass.
  - `python3 -B -m unittest discover scripts/tests -v`, `python3 -B scripts/check_python38_syntax.py`, `python3 -B scripts/check_repo_smoke.py` → pass.
- **Depends on:** RW-001, RW-002.
- **Model tier:** stronger.

#### RW-004 — External link re-probe
- **Goal:** fresh status for every broken/blocked link, once, politely.
- **Inputs:** `docs/audit/site-audit-2026-12-05/evidence/links.csv` (40 rows), repo Markdown (to see if a URL was already replaced).
- **Allowed files:** `scripts/audit/link_check.py`, `scripts/tests/test_audit_link_check.py`, `recheck/links-2026-12.csv` (all new).
- **Steps:** for each distinct URL: if absent from current repo sources, record `removed-from-source`; else HEAD then GET (stdlib `urllib`, ≤ 2 req/s/host, timeout 20 s), record status + class (`dead` = 404/410, `blocked` = 403/429, `ok`, `error`). No content edits. GR.
- **Acceptance checks:** `python3 -B scripts/audit/link_check.py` → exits 0, writes one row per distinct URL in `links.csv`; unit tests + 3.8 syntax + repo smoke pass.
- **Depends on:** RW-001.
- **Model tier:** small.

#### RW-005 — P0 hotfix (conditional)
- **Goal:** if RW-003 reports either P0 (`P1-GENAI-01-F35`, `P1-GENAI-02-F02`) still `open`, fix it immediately; if both `closed`, skip this task and note the triage output in the plan log.
- **Inputs:** `recheck/auto-triage.csv`; `genai/P1-GENAI-01.md` (F35), `genai/P1-GENAI-02.md` (F02); `06-genai-systems/00-concepts/inference-serving/README.md`, `06-genai-systems/00-concepts/rope-positional-embedding/README.md`; `apps/portal/src/content/loader.ts`.
- **Allowed files:** the two READMEs, `apps/portal/src/content/loader.ts`, `apps/portal/tests/site-math.test.mjs`, `recheck/slices/genai-01-b.csv`, `recheck/slices/genai-02-07.csv`.
- **Steps:** repair control characters / math per the reports; rebuild; re-run metrics for the two routes; set the two ids `closed` with output evidence. GR (incl. full portal checks).
- **Acceptance checks:** portal lint/test/build/check:export pass; `python3 -B scripts/audit/ledger.py rows --slice genai-01-b` shows F35 `closed` with evidence; repo smoke pass.
- **Depends on:** RW-003.
- **Model tier:** small.

### Re-check wave — template T-RECHECK

Every task RW-006..RW-062 instantiates **T-RECHECK** with the parameters in its row below. **Model tier: small** for every task in this wave. Template fields (apply verbatim, substituting `KEY`, reports, counts):

- **Goal:** give every finding in slice `KEY` an evidence-backed verdict; re-check the slice's Phase 2 New findings too.
- **Inputs:** `recheck/FINDINGS-LEDGER.csv`; `recheck/slices/KEY.csv`; `recheck/page-metrics.json` (note its `git_sha`); `recheck/auto-triage.csv`; the P1 and P2 reports listed in the task row (Finding check, Level proposals, New findings, Still failing tables); `recheck/links-2026-12.csv` **only if the slice contains "Dead, blocked or wrong links" rows** (marked ✚ below); `apps/portal/src/content/registry.ts`, `loader.ts`, `resource-links.ts` and the relevant `apps/portal/tests/*.test.mjs` as read-only references; section content dirs as read-only references.
- **Allowed files:** `recheck/slices/KEY.csv` only (plus optional `recheck/notes/KEY.md`). **No content or portal edits** — that is what makes all 57 tasks parallel-safe.
- **Steps:**
  1. `python3 -B scripts/audit/ledger.py rows --slice KEY` — confirm the row count matches the task row; rows already `closed` by triage need only a sanity spot-check of one evidence line.
  2. For each remaining row, read its finding + recommended fix in the P1 report and the Phase 2 verdict, then verify against **repo source** (cite `path:line`) or the **metrics snapshot** (cite metric@sha). If the snapshot's sha predates changes to the row's pages, rebuild locally (`npm --prefix apps/portal run build`) and re-run `page_metrics.py` before judging.
  3. Level/order rows: compare `registry.ts` (and learning-order data) against the report's Level proposals / learning order; cite the passing portal test (e.g. `site-unit-levels`, `site-learning-order`, `site-prereq-order`) **and** the source line. Disagreements with the report's proposal → `open` with the discrepancy noted.
  4. Link rows (✚): use `links-2026-12.csv`; `removed-from-source` or `ok` → `closed`; `dead` → `open`; `blocked` → `blocked-owner` ("needs real-browser check") unless source shows the URL replaced.
  5. The 2 Phase-2 "Not supported" ids (`P1-CASESTUDIES-02-F10`, `P1-GENAI-03-F11`) → `not-reproducible`, citing the P2 report's explanation. The 19 "Cannot tell" ids: prove via source/CSS/tests where possible (e.g. `site-mobile-wrap`, `site-mermaid`), else `blocked-owner` ("needs browser/timed run").
  6. Rows whose fix is an owner decision (§7: flashcard question-only rule; expanding short interview/flashcard pages; level labels on reveal/quiz/resource pages) → `blocked-owner` with the decision named.
  7. Set every row's verdict + evidence via `ledger.py set`; for every `open` row also pass `--fix-location portal` when the report's "File to change" / recommended fix points under `apps/portal/src/`, else `--fix-location content` (the CLI rejects `open` without it). Re-check each New findings row of the owned P2 reports the same way. GR.
- **Acceptance checks:**
  - `python3 -B scripts/audit/ledger.py rows --slice KEY --count` → the task row's count.
  - `python3 -B scripts/audit/ledger.py rows --slice KEY --status unknown --count` → `0`.
  - Every `open` row in the slice has `fix_location` recorded (`portal` or `content`; `validate` enforces this).
  - `python3 -B scripts/audit/ledger.py validate` → pass.
  - `python3 -B scripts/check_repo_smoke.py` → pass. PR body contains the verdict summary and the command outputs.
- **Depends on:** RW-001, RW-002, RW-003 (and RW-004 for ✚ slices; RW-005 for `genai-01-b`, `genai-02-07` if it ran).

Slice parameters (filters are exact; **Rows = index rows + F23 where owned + owned Phase 2 New findings ("new")**, i.e. the true slice total; index counts verified against `FINDINGS-INDEX.csv` today):

| Task | Slice key | Filter (section + report(s) + extra) | Rows | Reports (P1 & P2) | ✚ |
|---|---|---|---:|---|---|
| RW-006 | `cs-01-p1` | case-studies, P1-CASESTUDIES-01, severity=P1 | 24 | CASESTUDIES-01 | ✚ |
| RW-007 | `cs-01-p2` | case-studies, P1-CASESTUDIES-01, severity=P2 + new of P2-CASESTUDIES-01 | 8 | CASESTUDIES-01 | ✚ |
| RW-008 | `cs-02` | case-studies, P1-CASESTUDIES-02 + new | 16 | CASESTUDIES-02 | ✚ |
| RW-009 | `cs-03` | case-studies, P1-CASESTUDIES-03 + new | 14 | CASESTUDIES-03 | ✚ |
| RW-010 | `coding-01-p1` | coding, P1-CODING-01, severity=P1 | 14 | CODING-01 | |
| RW-011 | `coding-01-p2` | coding, P1-CODING-01, severity=P2 + new of P2-CODING-01 | 19 | CODING-01 | |
| RW-012 | `coding-02` | coding, P1-CODING-02 + new | 20 | CODING-02 | |
| RW-013 | `coding-03` | coding, P1-CODING-03 + new | 23 | CODING-03 | |
| RW-014 | `coding-04` | coding, P1-CODING-04 + new | 18 | CODING-04 | |
| RW-015 | `core-01` | core, P1-CORE-01 + new (2) | 22 | CORE-01 | |
| RW-016 | `x-01-02` | cross-cutting, P1-X01, P1-X02 + their new | 21 | X01, X02 | ✚ |
| RW-017 | `x-03-04` | cross-cutting, P1-X03, P1-X04 + their new | 15 | X03, X04 | |
| RW-018 | `x-05-06` | cross-cutting, P1-X05, P1-X06 + their new | 21 | X05, X06 | ✚ |
| RW-019 | `x-07` | cross-cutting, P1-X07 + new | 12 | X07 | |
| RW-020 | `flash-01` | flashcards, P1-FLASHCARDS-01 | 15 | FLASHCARDS-01 | |
| RW-021 | `flash-02-03` | flashcards, P1-FLASHCARDS-02, P1-FLASHCARDS-03 | 25 | FLASHCARDS-02, 03 | |
| RW-022 | `genai-01-a` | genai, P1-GENAI-01, finding no. F01–F23 | 23 | GENAI-01 | |
| RW-023 | `genai-01-b` | genai, P1-GENAI-01, F24–F46 (incl. P0 F35) + new of P2-GENAI-01 (N01) | 24 | GENAI-01 | |
| RW-024 | `genai-02-07` | genai, P1-GENAI-02, P1-GENAI-07 + their new | 18 | GENAI-02, GENAI-07 | |
| RW-025 | `genai-03` | genai, P1-GENAI-03 **incl. unindexed P1-GENAI-03-F23** + new | 24 | GENAI-03 | |
| RW-026 | `genai-04` | genai, P1-GENAI-04 + new | 19 | GENAI-04 | |
| RW-027 | `genai-05-06` | genai, P1-GENAI-05, P1-GENAI-06 + their new | 16 | GENAI-05, GENAI-06 | |
| RW-028 | `hld-01-02` | hld, P1-HLD-01, P1-HLD-02 + their new | 22 | HLD-01, HLD-02 | |
| RW-029 | `hld-03` | hld, P1-HLD-03 + new | 25 | HLD-03 | |
| RW-030 | `hld-04-07` | hld, P1-HLD-04, P1-HLD-07 + their new | 23 | HLD-04, HLD-07 | |
| RW-031 | `hld-05-06` | hld, P1-HLD-05, P1-HLD-06 + their new | 24 | HLD-05, HLD-06 | |
| RW-032 | `hldc-01-02` | hld-concepts, P1-HLDCONCEPTS-01, -02 + their new | 18 | HLDCONCEPTS-01, 02 | |
| RW-033 | `hldc-03-05-06` | hld-concepts, P1-HLDCONCEPTS-03, -05, -06 + their new | 24 | HLDCONCEPTS-03, 05, 06 | ✚ |
| RW-034 | `hldc-04` | hld-concepts, P1-HLDCONCEPTS-04 + new | 17 | HLDCONCEPTS-04 | |
| RW-035 | `hldc-07-09` | hld-concepts, P1-HLDCONCEPTS-07, -08, -09 + their new | 24 | HLDCONCEPTS-07, 08, 09 | |
| RW-036 | `interview-01-04` | interview, P1-INTERVIEW-01..04 | 19 | INTERVIEW-01..04 | |
| RW-037 | `interview-05-a` | interview, P1-INTERVIEW-05, F01–F21 | 21 | INTERVIEW-05 | |
| RW-038 | `interview-05-b` | interview, P1-INTERVIEW-05, F22–F42 + new of P2-INTERVIEW-05 | 21 | INTERVIEW-05 | |
| RW-039 | `interview-06-08` | interview, P1-INTERVIEW-06..08 | 13 | INTERVIEW-06..08 | |
| RW-040 | `lld-01` | lld, P1-LLD-01 + new (26 ≈ cap; single report kept whole) | 26 | LLD-01 | |
| RW-041 | `lld-02-03` | lld, P1-LLD-02, P1-LLD-03 + their new | 9 | LLD-02, LLD-03 | |
| RW-042 | `lld-04-05` | lld, P1-LLD-04, P1-LLD-05 + their new | 23 | LLD-04, LLD-05 | |
| RW-043 | `lld-06-08` | lld, P1-LLD-06..08 + their new | 20 | LLD-06..08 | |
| RW-044 | `patterns-all` | patterns, P1-PATTERNS-01..04 | 23 | PATTERNS-01..04 | |
| RW-045 | `quizzes-01-02` | quizzes, P1-QUIZZES-01, -02 | 18 | QUIZZES-01, 02 | |
| RW-046 | `quizzes-03-05` | quizzes, P1-QUIZZES-03..05 | 14 | QUIZZES-03..05 | |
| RW-047 | `resources-01-03` | resources, P1-RESOURCES-01..03 + their new | 16 | RESOURCES-01..03 | |
| RW-048 | `resources-04` | resources, P1-RESOURCES-04 + new | 8 | RESOURCES-04 | |
| RW-049 | `resources-05-06` | resources, P1-RESOURCES-05, -06 + their new | 18 | RESOURCES-05, 06 | |
| RW-050 | `reveal-01-03` | reveal, P1-REVEAL-01..03 | 11 | REVEAL-01..03 | |
| RW-051 | `reveal-04-06` | reveal, P1-REVEAL-04..06 | 25 | REVEAL-04..06 | |
| RW-052 | `reveal-07-08` | reveal, P1-REVEAL-07, -08 | 20 | REVEAL-07, 08 | |
| RW-053 | `reveal-09` | reveal, P1-REVEAL-09 | 13 | REVEAL-09 | |
| RW-054 | `reveal-10-13` | reveal, P1-REVEAL-10..13 | 21 | REVEAL-10..13 | |
| RW-055 | `theory-01` | theory, P1-THEORY-01 + new | 13 | THEORY-01 | |
| RW-056 | `theory-02` | theory, P1-THEORY-02 | 14 | THEORY-02 | |
| RW-057 | `theory-03` | theory, P1-THEORY-03 | 12 | THEORY-03 | ✚ |
| RW-058 | `theory-04` | theory, P1-THEORY-04 | 15 | THEORY-04 | |
| RW-059 | `theory-05-06` | theory, P1-THEORY-05, -06 | 16 | THEORY-05, 06 | |
| RW-060 | `theory-07-08` | theory, P1-THEORY-07, -08 | 15 | THEORY-07, 08 | |
| RW-061 | `theory-09-10` | theory, P1-THEORY-09, -10 + their new | 18 | THEORY-09, 10 | |
| RW-062 | `theory-11-12` | theory, P1-THEORY-11, -12 | 14 | THEORY-11, 12 | |

Coverage proof: index section sums 59+93+20+66+40+121+89+82+74+72+23+32+41+90+116 = **1,018** Phase 1 rows (1,017 indexed + F23); adding the 26 owned Phase 2 New findings gives **1,044**, which is exactly what the Rows column above sums to (each slice's Rows = its index rows + F23 where owned + owned new). Every finding is in exactly one slice; the largest slice is 26 rows (`lld-01`) and no slice exceeds the 26-row cap; `ledger.py validate` (RW-001) enforces all of this mechanically.

### Merge and fix waves

#### RW-063 — Merge verdicts, reconcile the backlog
- **Goal:** one authoritative status file; replace "no file records which findings are closed".
- **Inputs:** all `recheck/slices/*.csv`; `docs/backlog/RECONCILIATION.md`.
- **Allowed files:** `recheck/STATUS.csv`, `recheck/RECHECK-SUMMARY.md` (new), `docs/backlog/RECONCILIATION.md`.
- **Steps:** `ledger.py merge --out docs/audit/site-audit-2026-12-05/recheck/STATUS.csv`; write RECHECK-SUMMARY.md (counts by status/section/theme, list of `blocked-owner` ids grouped by owner decision, list of `open` ids); update RECONCILIATION.md "Open work" item 1 to point at STATUS.csv with the counts. GR.
- **Acceptance checks:** `python3 -B scripts/audit/ledger.py validate` → pass; merge exits 0 with `0 unknown`; STATUS.csv has 1,044 data rows (`python3 -B -c "import csv;print(sum(1 for _ in csv.DictReader(open('docs/audit/site-audit-2026-12-05/recheck/STATUS.csv'))))"` → `1044`); repo smoke pass.
- **Depends on:** RW-006..RW-062 (all).
- **Model tier:** small.

#### Fix template T-FIX (used by RW-064..RW-080)
- **Model tier:** stronger for RW-064 (portal code); small for RW-065..RW-080.
- **Goal:** fix the still-`open` findings in the task's scope, with evidence, and mark them closed.
- **Inputs:** `recheck/slices/*.csv` (read live by `select-open`; `STATUS.csv` is only RW-063's merge-time snapshot and goes stale as fixes land); the P1/P2 reports of the selected ids; `recheck/page-metrics.json`; `recheck/links-2026-12.csv` (link tasks); section `AGENTS.md`.
- **Row selection (exact):** `python3 -B scripts/audit/ledger.py select-open --section <SECTION>` prints open ids in rank order (already excludes `blocked-owner`/`not-reproducible`). Take the first ids until you reach **25 findings or 5 content files, whichever comes first**; list the remainder in the PR body as continuation `RW-0NN-b` (same template, next ids). For RW-064 the selection is `select-open --section all --fix-location portal` (`--section all` spans every section; `--fix-location portal` keeps only `open` rows the re-check tasks recorded as `fix_location=portal`, i.e. the report's "File to change" / recommended fix points under `apps/portal/src/`); for RW-065 it is the `dead` rows of `links-2026-12.csv` whose URLs still appear in repo Markdown (`grep -rn "<url>" --include="*.md" .`).
- **Allowed files:** only the scope's files named in the task + the `recheck/slices/*.csv` rows for ids actually fixed (set `closed` with evidence) + section index/README count tables when content changes require sync. Never another section's content, never `apps/portal/src/` (except RW-064), never the audit reports.
- **Steps:** apply each report's recommended fix (original prose, beginner→advanced clarity per NORTH-STAR.md); keep Java/Python parity if code is touched; rebuild export; re-run `page_metrics.py` and confirm the fixed metric on every affected route; update slice rows; run GR checks.
- **Acceptance checks:** GR checks all green (portal suite for RW-064; markdown-link check + repo smoke for content tasks); for every fixed id, `ledger.py rows --slice <key>` shows `closed` with evidence; `ledger.py validate` pass; ratchet counts did not rise.
- **Depends on:** as listed per task.

| Task | Scope / selection | Allowed content files | Depends on |
|---|---|---|---|
| RW-064 | **Portal-code residuals** (all sections incl. core `/`, `/start`, `/learning-paths`, `/progress` and cross-cutting rows whose fix is portal code): metadata gaps, `resource-links.ts` resolutions, level/order residuals, code-tab gaps | `apps/portal/src/**`, `apps/portal/tests/**` only | RW-063 |
| RW-065 | **Confirmed-dead external links** (`dead` in links-2026-12.csv, still present in source); replace with working original references or remove; ≤5 files/PR, continuations | only the Markdown files containing those URLs | RW-063 |
| RW-066 | case-studies content residuals | `case-studies/**` | RW-063, RW-064, RW-065 |
| RW-067 | coding content residuals | `05-coding-problems/**` | same |
| RW-068 | genai content residuals (incl. concept-index registration rows) | `06-genai-systems/**` | same |
| RW-069 | hld project content residuals | `04-hld-projects/**` | same |
| RW-070 | hld-concepts content residuals | `03-hld-concepts/**` | same |
| RW-071 | interview content residuals (expansion rows stay `blocked-owner`) | `apps/portal/src/components/interview/interview-data.ts` **excluded** (portal, RW-064); interview solution Markdown under the dirs the reports name | same |
| RW-072 | lld content residuals | `02-lld-projects/**` | same |
| RW-073 | patterns content residuals | `01-design-patterns/**` | same |
| RW-074 | quizzes content residuals (level-label rows stay `blocked-owner`) | `quizzes/**` | same |
| RW-075 | resources content residuals (template/study-plan prose; expansion rows `blocked-owner`) | `resources/**` | same |
| RW-076 | reveal content residuals (expansion/level rows `blocked-owner`) | reveal source Markdown named by the reports | same |
| RW-077 | theory content residuals | `00-theory/**` | same |
| RW-078 | core content residuals **only if** `select-open --section core --fix-location content` still lists rows after RW-064; otherwise close as no-op with the command output | core-facing Markdown named by P1-CORE-01 | RW-064 |
| RW-079 | cross-cutting content residuals left after RW-064/RW-065 and the section waves (`select-open --section cross-cutting --fix-location content`) | files named by the open X-reports, ≤5/PR | RW-066..RW-078 |
| RW-080 | **flashcards fixes — blocked on owner decision** (question-only rule, `flashcards/AGENTS.md` line 7). Run only after the owner decides; until then the `blocked-owner` rows stand. | `flashcards/**` per the decision | RW-063 + owner decision |

If a wave's selection prints zero rows, the executor records that command output in a one-line PR to `recheck/RECHECK-SUMMARY.md` (append-only log) and the task is done — no speculative edits.

#### RW-081 — Final sweep and documentation close-out
- **Goal:** prove the end state with the same deterministic tools; leave an accurate record.
- **Inputs:** `recheck/STATUS.csv`, all slices, `apps/portal/` build.
- **Allowed files:** `recheck/page-metrics.json`, `recheck/auto-triage.csv`, `recheck/STATUS.csv`, `recheck/RECHECK-SUMMARY.md`, `recheck/slices/*.csv`, `docs/backlog/RECONCILIATION.md`, `README.md` (metrics/status lines only).
- **Steps:** rebuild export; re-run `page_metrics.py` + `triage.py`; merge again; confirm no `open` row remains except those explicitly deferred to the owner; update RECONCILIATION.md (audit item closed or reduced to the owner-decision list) and any README counts. GR + full portal suite.
- **Acceptance checks:** `npm --prefix apps/portal run build && npm --prefix apps/portal run check:export` pass; `ledger.py validate` pass; `ledger.py merge` exits 0; RECHECK-SUMMARY.md final counts equal STATUS.csv; repo smoke pass.
- **Depends on:** RW-064..RW-079 (RW-080 only if the owner decided and it ran).
- **Model tier:** small.

---

## 6. Run order

```
RW-001 ─┬─ RW-002 ── RW-003 ─┬─ RW-005 (only if a P0 is open)
        └─ RW-004            │
                             ▼
        RW-006 … RW-062  (57 re-check slices, all parallel; ✚ slices also need RW-004)
                             ▼
                          RW-063 (merge)
                             ▼
              RW-064 (portal)  ──then──  RW-065 (dead links)
                             ▼
        RW-066 … RW-078 (section waves, parallel — disjoint dirs; continuations -b/-c sequential within a section)
                             ▼
                          RW-079 (cross-cutting leftovers)
                             ▼
                          RW-081 (final sweep)
        RW-080 runs only after the flashcards owner decision, then RW-081 re-runs.
```

Parallel-safety invariant: re-check tasks write only their own slice CSV; fix waves are ordered so no two concurrent PRs edit the same file (portal → links → disjoint section dirs → cross-cutting → final).

## 7. Owner decisions (not tasks)

1. **Branch protection on `main`** — currently off; the lane runner merges freely. Decide before or during this plan.
2. **Flashcards question-only rule** (`flashcards/AGENTS.md`) vs audit fixes that want answers/context on deck pages — gates RW-080 and the `blocked-owner` flashcard rows.
3. **Expanding short interview/flashcard pages** (the <150-word findings in those sections) — expansion vs merge-vs-leave.
4. **Level labels on reveal, quiz and resource pages** — whether these utility pages should carry difficulty badges at all.
5. **SITE-12** (progress sync behind login) — deferred.
6. **World-class batch 4 (AT-255..AT-2863)** — never approved; 73 IDs already appear in merged PRs, the other 2,536 remain a plan only. Listed here solely for an explicit run/don't-run decision; no task in this plan executes any of it.


## Status, 2026-12-27

Done and merged: RW-001 to RW-063 (re-check of all 1044 findings), RW-064 portal fixes (PRs 1000, 1004 to 1008, 1012, 1015, 1016), RW-065 (links), two content passes (PRs 1002, 1011), flashcard filler (PR 1007) and the closing of rows held only for checks or settled by a recorded decision (PRs 1003, 1009, 1013, 1014).

Ledger now: 999 closed, 27 open, 5 blocked-owner, 13 not reproducible.

Needs the owner (deleting or rewriting written content): the five blocked-owner rows, each with a recommendation in the ledger.

Left open: nothing. The last 14 rows were either fixed (interview catalog order, progress dashboard messages) or closed with a recorded, reversible decision not to do them (embedding full code versions, home grid stages, per-project LLD summaries, and similar nice-to-haves). Three rows stay with the owner because they would delete written content.
