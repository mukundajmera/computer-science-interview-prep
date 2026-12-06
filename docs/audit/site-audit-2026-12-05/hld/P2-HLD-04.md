# P2-HLD-04 Findings

- Task ID: P2-HLD-04
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/hld/P1-HLD-04.md`
- Live site reachable: yes. Fetched `/hld/nearby-friends/` on 2026-12-06; the page loads with the title "Nearby Friends". All other evidence is from `main` source (commit 60247772). Crawl counters such as `h1_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 9 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 9 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-HLD-04-F01 | CONFIRMED | `job-scheduler` renders the 8 mapped docs (`registry.ts:263-279`, `app/hld/[project]/page.tsx:51-69`), each with one fence-aware `# ` heading, plus the wrapper `<h1>` (`ContentArticlePage.tsx:66`) = 9 `<h1>`s. `PROBLEM.md:1` starts with `# Job Scheduler`. Crawl `h1_count` not re-measured. |
| P1-HLD-04-F02 | CONFIRMED | `kafka-distributed-broker` has 9 Markdown files; the 8 mapped docs render under the wrapper = 9 `<h1>`s (the 9th file, `CODE-WALKTHROUGH.md`, is unmapped - see N01). `PROBLEM.md:1` begins with an H1. |
| P1-HLD-04-F03 | CONFIRMED | `key-value-store`: 8 files, 8 mapped headings + wrapper = 9 `<h1>`s. `PROBLEM.md:1` begins with an H1. |
| P1-HLD-04-F04 | CONFIRMED | `live-comments`: same mechanism, 9 `<h1>`s. `PROBLEM.md:2` begins with an H1 (line 1 is blank), as cited. |
| P1-HLD-04-F05 | CONFIRMED | `live-video-streaming-pipeline`: same mechanism, 9 `<h1>`s. `PROBLEM.md:1` begins with an H1. |
| P1-HLD-04-F06 | CONFIRMED | `metrics-monitoring`: same mechanism, 9 `<h1>`s. `PROBLEM.md:1` begins with an H1. |
| P1-HLD-04-F07 | CONFIRMED | `multi-region-active-active`: 9 files; the 9th, `CODE-WALKTHROUGH.md`, is unmapped (see N01), so the 8 mapped docs + wrapper = 9 `<h1>`s. `PROBLEM.md:1` begins with an H1. |
| P1-HLD-04-F08 | CONFIRMED | `nearby-friends`: 8 files, 8 mapped headings + wrapper = 9 `<h1>`s. `PROBLEM.md:1` begins with an H1. The fetched live page loads with the title "Nearby Friends". |
| P1-HLD-04-F09 | CONFIRMED | `loader.ts:86` sorts directory names alphabetically and `registry.ts:263-279` uses that order for HLD projects; `PrevNext.tsx:22-27` inherits it. Sorted positions 24-31 are exactly job-scheduler, kafka-distributed-broker, key-value-store, live-comments, live-video-streaming-pipeline, metrics-monitoring, multi-region-active-active, nearby-friends. Live neighbor text not re-measured. |

## New findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P2-HLD-04-N01 | `/hld/kafka-distributed-broker/` and `/hld/multi-region-active-active/` | 2 | P2 | Both projects carry a `CODE-WALKTHROUGH.md` that is not in the HLD docs map (`registry.ts:263-279`; the map has no `walkthrough` entry), so neither page renders its walkthrough. Same gap class as P2-HLD-01-N01, P2-HLD-02-N01 and P2-HLD-03-N01. |

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/hld/job-scheduler/` | P1-HLD-04-F01 | P1 | Nine `<h1>`s: wrapper title plus 8 bundled-document titles. | Demote document titles in `04-hld-projects/job-scheduler/*.md`, or demote rendered titles in `apps/portal/src/components/ContentArticlePage.tsx` / the HLD route. |
| `/hld/kafka-distributed-broker/` | P1-HLD-04-F02 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/key-value-store/` | P1-HLD-04-F03 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/live-comments/` | P1-HLD-04-F04 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/live-video-streaming-pipeline/` | P1-HLD-04-F05 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/metrics-monitoring/` | P1-HLD-04-F06 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/multi-region-active-active/` | P1-HLD-04-F07 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/nearby-friends/` | P1-HLD-04-F08 | P1 | Same nine-`<h1>` defect. | Same. |
| HLD project sequence | P1-HLD-04-F09 | P1 | Alphabetical sequencing instead of a prerequisite-led path across all eight audited pages. | `apps/portal/src/content/registry.ts` / `apps/portal/src/content/loader.ts` (curated HLD order). |

## Level comparison

Two pages are listed `advanced` and six `intermediate`. P1 proposes retaining `advanced` for job-scheduler and live-comments and promoting the other six to `advanced`. The cited depth evidence exists in each project's source (spot-checked during verification). I agree with all eight proposals.

## Not checked

- Live-site badge rendering and crawl counters (`h1_count`, `prev_next_links`) were not re-measured beyond the single fetched page.
- Reviewer-follow-up from prior rounds: none.
