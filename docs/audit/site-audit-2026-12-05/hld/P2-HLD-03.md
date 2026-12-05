# P2-HLD-03 Findings

- Task ID: P2-HLD-03
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/hld/P1-HLD-03.md`
- Live site reachable: not fetched for this task. All evidence below is from `main` source (commit 5cb1c550). Crawl counters such as `h1_count`, `prev_next_links` and the 390px overflow measurements were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 21 CONFIRMED, 0 NOT SUPPORTED, 2 CANNOT TELL. 23 findings in all. The CANNOT TELL rows are the two 390px overflow counts (F18, F19), which need a rendered mobile-width DOM; see those rows.

| ID | Verdict | Evidence |
|---|---|---|
| P1-HLD-03-F01 | CONFIRMED | `distributed-object-storage` renders the 8 mapped docs (`registry.ts:263-279`, `app/hld/[project]/page.tsx:51-69`), each with one fence-aware `# ` heading, plus the wrapper `<h1>` (`ContentArticlePage.tsx:66`) = 9 `<h1>`s. `PROBLEM.md:1` confirmed. Crawl `h1_count` not re-measured. |
| P1-HLD-03-F02 | CONFIRMED | `distributed-tracing-system`: 9 Markdown files; the 8 mapped docs render under the wrapper = 9 `<h1>`s (the 9th file, `CAPACITY.md`, is unmapped - see F09). `PROBLEM.md:1` confirmed. |
| P1-HLD-03-F03 | CONFIRMED | `distributed-tracing`: 9 Markdown files; 8 mapped docs render under the wrapper = 9 `<h1>`s (the 9th file, `CODE-WALKTHROUGH.md`, is unmapped - see N01). `PROBLEM.md:1` confirmed. |
| P1-HLD-03-F04 | CONFIRMED | `distributed-unique-id-snowflake`: same as F03 (unmapped `CODE-WALKTHROUGH.md`), 9 `<h1>`s. `PROBLEM.md:1` confirmed. |
| P1-HLD-03-F05 | CONFIRMED | `distributed-workflow-orchestrator`: 8 files, 8 mapped headings + wrapper = 9 `<h1>`s. `PROBLEM.md:1` confirmed. |
| P1-HLD-03-F06 | CONFIRMED | `ecommerce-backend`: same mechanism, 9 `<h1>`s. `PROBLEM.md:1` confirmed. |
| P1-HLD-03-F07 | CONFIRMED | `file-storage`: same mechanism, 9 `<h1>`s. `PROBLEM.md:1` confirmed. |
| P1-HLD-03-F08 | CONFIRMED | `google-maps`: same mechanism, 9 `<h1>`s. `PROBLEM.md:1` confirmed. |
| P1-HLD-03-F09 | CONFIRMED | `distributed-tracing-system/PROBLEM.md:46` links the label "Capacity" pointing at `./CAPACITY.md` and `DESIGN.md:22` says that CAPACITY.md "holds the base arithmetic", both verbatim. `CAPACITY.md` is not in the HLD docs map, so the links resolve to GitHub via the `githubSourceHref` fallback (`resource-links.ts:400-403`). |
| P1-HLD-03-F10 | CONFIRMED | Sorted directory order (`loader.ts:86`, `registry.ts:263-279`; `PrevNext.tsx:22-27` inherits it) places `distributed-object-storage` 16th, between `distributed-lock` (15th) and `distributed-tracing` (17th). Crawl prev/next text not re-measured. |
| P1-HLD-03-F11 | CONFIRMED | Sorted order: `distributed-tracing` 17th, between `distributed-object-storage` and `distributed-tracing-system` (18th). Same mechanism. |
| P1-HLD-03-F12 | CONFIRMED | Sorted order: `distributed-tracing-system` 18th, followed by `distributed-unique-id-snowflake` (19th). Same mechanism. |
| P1-HLD-03-F13 | CONFIRMED | Sorted order: `distributed-unique-id-snowflake` 19th, between `distributed-tracing-system` and `distributed-workflow-orchestrator` (20th). Same mechanism. |
| P1-HLD-03-F14 | CONFIRMED | Sorted order: `distributed-workflow-orchestrator` 20th, between `distributed-unique-id-snowflake` and `ecommerce-backend` (21st). Same mechanism. |
| P1-HLD-03-F15 | CONFIRMED | Sorted order: `ecommerce-backend` 21st, between `distributed-workflow-orchestrator` and `file-storage` (22nd). Same mechanism. |
| P1-HLD-03-F16 | CONFIRMED | Sorted order: `file-storage` 22nd, between `ecommerce-backend` and `google-maps` (23rd). Same mechanism. |
| P1-HLD-03-F17 | CONFIRMED | Sorted order: `google-maps` 23rd, followed by `job-scheduler` (24th). Same mechanism. |
| P1-HLD-03-F18 | CANNOT TELL | The 390px overflow count (`wide: 2`) is a crawl measurement at a mobile viewport. The rendering and article markup are as described, but how many specific elements overflow at 390px cannot be established from source. No mobile-width DOM is re-measured here. Kept as CANNOT TELL, not cleared.
| P1-HLD-03-F19 | CANNOT TELL | Same basis as F18 (`wide: 4` for `distributed-workflow-orchestrator`). |
| P1-HLD-03-F20 | CONFIRMED | `04-hld-projects/distributed-object-storage/APPROACH.md:29-30`: line 29 computes 100 PB / 47 MB as about 2.12B objects; line 30 opens "(Wait, per constraints: median weighted object size ... Let's recalculate ..." and lines 33-35 then use 0.68B. The first-pass math and the editorial "Wait..." note are present verbatim. |
| P1-HLD-03-F21 | CONFIRMED | `04-hld-projects/google-maps/DESIGN.md:10-13` (P1 said 9-13; the `[ ]` boxes are on lines 10-13, with the `### Functional Requirements` heading at 9) label FR1-FR4 with unchecked task-list markers. |
| P1-HLD-03-F22 | CONFIRMED | `04-hld-projects/ecommerce-backend/DESIGN.md:7` "Core user flow for E-commerce Backend." and line 10 "High availability, low latency, fault tolerance." under the functional/non-functional headings, verbatim. `PROBLEM.md` carries the substantive scenarios. |
| P1-HLD-03-F23 | CONFIRMED | `04-hld-projects/file-storage/DESIGN.md:11` "Core user flow for File Storage Service." and line 14 "High availability, low latency, fault tolerance.", verbatim (P1 said lines 10-14; the quoted boilerplate is on 11 and 14). |

## New findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P2-HLD-03-N01 | `/hld/distributed-tracing/` and `/hld/distributed-unique-id-snowflake/` | 2 | P2 | Both projects carry a `CODE-WALKTHROUGH.md` that is not in the HLD docs map (`registry.ts:263-279`; the map has no `walkthrough` entry), so neither page renders its walkthrough. Same gap class as P2-HLD-01-N01 and P2-HLD-02-N01. |
| P2-HLD-03-N02 | `/hld/distributed-object-storage/` | 7 | P1 | `APPROACH.md` contains LaTeX math on 26 lines in the capacity section (lines 10-55), including display blocks such as `$$100\text{ PB} = 100 \times 10^{15}\text{ bytes}$$` (line 27) and inline `$...$`. The portal loader has no math plugin (`loader.ts:181-196`), so these render as raw `$$` and `$` source. Same class as P2-GENAI-03's rope math finding; P1 quoted this math in F20 without flagging the rendering. |

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/hld/distributed-object-storage/` | P1-HLD-03-F01 | P1 | Nine `<h1>`s: wrapper title plus 8 bundled-document titles. | Demote document titles in `04-hld-projects/distributed-object-storage/*.md`, or demote rendered titles in `apps/portal/src/components/ContentArticlePage.tsx` / the HLD route. |
| `/hld/distributed-tracing-system/` | P1-HLD-03-F02 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/distributed-tracing/` | P1-HLD-03-F03 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/distributed-unique-id-snowflake/` | P1-HLD-03-F04 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/distributed-workflow-orchestrator/` | P1-HLD-03-F05 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/ecommerce-backend/` | P1-HLD-03-F06 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/file-storage/` | P1-HLD-03-F07 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/google-maps/` | P1-HLD-03-F08 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/distributed-tracing-system/` | P1-HLD-03-F09 | P1 | CAPACITY.md holds the base arithmetic but is GitHub-only. | Add a `capacity` entry to the HLD docs map in `apps/portal/src/content/registry.ts` or add an explicit in-site section/link. |
| `/hld/distributed-object-storage/` | P1-HLD-03-F20 | P1 | First-pass arithmetic contradicts the adopted values, with an editorial "Wait..." note left in. | `04-hld-projects/distributed-object-storage/APPROACH.md` (reconcile the object-size and object-count assumptions; remove the editorial note). |
| `/hld/distributed-object-storage/` | P2-HLD-03-N02 | P1 | LaTeX math renders as raw `$$`/`$` text (no math plugin). | `apps/portal/src/content/loader.ts` (add a math plugin) or `04-hld-projects/distributed-object-storage/APPROACH.md`. |

## Level comparison

All eight pages are listed `intermediate` (default via `registry.ts:134-135`, badge rendering not re-measured). P1 proposes **advanced** for all eight. The cited depth evidence exists in each project's source (spot-checked during verification of F20-F23 and the finding table). I agree with all eight proposals.

## Not checked

- The 390px overflow counts (F18, F19) were not re-measured (mobile-width DOM).
- Live-site badge rendering, crawl counters (`h1_count`, `prev_next_links`) and the live `distributed-tracing-system` page: not fetched.
- Reviewer-follow-up from prior rounds: none.
