# P2-HLDCONCEPTS-05 Findings

- Task ID: P2-HLDCONCEPTS-05
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-05.md`
- Live site reachable: yes. Fetched `/hld-concepts/message-queues/` on 2026-12-06; the page loads with the title "Message Queues". All other evidence is from `main` source (commit 7770d27e) plus the live-link checks described under F05. Crawl counters such as `h1_count`, `prev_next_links` and the 390px overflow measurements were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 4 CONFIRMED, 0 NOT SUPPORTED, 1 CANNOT TELL. 5 findings in all. The CANNOT TELL row is the 390px overflow count (F04), which needs a rendered mobile-width DOM; see that row.

| ID | Verdict | Evidence |
|---|---|---|
| P1-HLDCONCEPTS-05-F01 | CONFIRMED | Each of the eight concept directories has exactly one fence-aware `# ` heading in `THEORY.md` and one in `INTERVIEW-QA.md`; both render under the wrapper `<h1>` (`ContentArticlePage.tsx:66`, concepts route) = 3 `<h1>`s per page. Crawl `h1_count` not re-measured. |
| P1-HLDCONCEPTS-05-F02 | CONFIRMED | `loader.ts:86` sorts directory names alphabetically, `registry.ts:242-251` uses that order, and `PrevNext.tsx:22-27` inherits it. Sorted positions 32-39 are exactly message-queues, microservice-security, microservices-communication, mlops, mongodb, monitoring-observability, multi-region-active-active, mysql. Live prev/next text not re-measured. |
| P1-HLDCONCEPTS-05-F03 | CONFIRMED | `mlops/THEORY.md:7` says two guides "go deep" on feature consistency and serving cost/latency, linking `feature-store-architecture.md` and `model-inference-serving.md`; both files exist in the folder but the concepts registry registers only `THEORY.md` and `INTERVIEW-QA.md` (`registry.ts:244-257`), so the guides are GitHub-only. The two files are referenced 5 times across THEORY and INTERVIEW-QA (2 + 3); P1's "9 GitHub links total" count was not reproduced exactly, but the repeated-link substance holds. |
| P1-HLDCONCEPTS-05-F04 | CANNOT TELL | The 390px overflow counts (`wide: 1` microservice-security, `wide: 10` mongodb) are crawl measurements at a mobile viewport. The rendering and article markup are as described, but which elements overflow at 390px cannot be established from source. No mobile-width DOM is re-measured here. Kept as CANNOT TELL, not cleared. |
| P1-HLDCONCEPTS-05-F05 | CONFIRMED | The five MySQL 8.4 refman links appear in both `mysql/THEORY.md` (5) and `mysql/INTERVIEW-QA.md` (5). Live check on 2026-12-06: `https://dev.mysql.com/doc/refman/8.4/en/innodb-introduction.html` returns 403 to a browser-like User-Agent and 200 to a plain request, so the URLs exist but are bot-gated. The crawl's `broken_or_blocked_links` 403 entries reproduce; the pages are reachable for humans. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All eight pages | P1-HLDCONCEPTS-05-F01 | P1 | Three `<h1>`s per page: wrapper title plus both source-doc titles. | Demote document titles in `03-hld-concepts/<concept>/*.md`, or demote rendered titles in the concepts route / `ContentArticlePage.tsx`. |
| All eight pages | P1-HLDCONCEPTS-05-F02 | P1 | Alphabetical reading order instead of a curated learning path. | Curated concept order in `apps/portal/src/content/registry.ts`. |
| `/hld-concepts/mlops/` | P1-HLDCONCEPTS-05-F03 | P1 | Two deep-dive guides linked from the lesson are GitHub-only. | Register the guides in `apps/portal/src/content/registry.ts` or add an in-site section/link. |

## Level comparison

All eight pages show `intermediate` (uniform assignment at `registry.ts:250`; badge rendering not re-measured). P1 proposes promoting microservice-security, mlops, monitoring-observability and multi-region-active-active to `advanced` and retaining `intermediate` for message-queues, microservices-communication, mongodb and mysql. The mechanisms behind the per-page depth claims were spot-checked during verification. I agree with all eight proposals.

## Not checked

- The 390px overflow counts (F04) were not re-measured (mobile-width DOM).
- Live-site badge text and crawl counters beyond the single fetched page: not re-measured.
- Reviewer-follow-up from prior rounds: none.
