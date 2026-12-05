# P2-HLDCONCEPTS-09 Findings

- Task ID: P2-HLDCONCEPTS-09
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-09.md`
- Live site reachable: yes. Fetched `/hld-concepts/zookeeper/` on 2026-12-06; the page loads with the title "Zookeeper". All other evidence is from `main` source (commit 7dd58263). Crawl counters such as `h1_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 3 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 3 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-HLDCONCEPTS-09-F01 | CONFIRMED | `zookeeper/THEORY.md` and `zookeeper/INTERVIEW-QA.md` each have exactly one fence-aware `# ` heading; both render under the wrapper `<h1>` (`ContentArticlePage.tsx:66`, `hld-concepts/[concept]/page.tsx:51-63`) = 3 `<h1>`s. Crawl `h1_count` not re-measured. |
| P1-HLDCONCEPTS-09-F02 | CONFIRMED | `zookeeper/README.md:3` describes the unit as pairing theory with Java and Python models; lines 11-23 tabulate the v1-simple / v2-extended / v3-optimized code versions and how to run them. The concepts route loads only THEORY and INTERVIEW-QA (`hld-concepts/[concept]/page.tsx:51-55`, `registry.ts:244-257`), so the README and code versions are not surfaced on the portal page. Same gap class as P1-HLDCONCEPTS-02-F02. |
| P1-HLDCONCEPTS-09-F03 | CONFIRMED | `loader.ts:86` sorts directory names alphabetically, `registry.ts:242-251` uses that order, and `PrevNext.tsx:22-27` inherits it. `zookeeper` sorts last (64th of 64 concept directories), with `write-scaling` (63rd) as its previous item. Live prev/next text not re-measured. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/hld-concepts/zookeeper/` | P1-HLDCONCEPTS-09-F01 | P1 | Three `<h1>`s: wrapper title plus both source-doc titles. | Demote document titles in `03-hld-concepts/zookeeper/*.md`, or demote rendered titles in the concepts route / `ContentArticlePage.tsx`. |
| `/hld-concepts/zookeeper/` | P1-HLDCONCEPTS-09-F02 | P1 | README and Java/Python code versions are not surfaced on the portal page. | Register the README / code versions in `apps/portal/src/content/registry.ts`, or add an in-site link. |

## Level comparison

The page shows `intermediate` (uniform assignment at `registry.ts:250`; badge rendering not re-measured). P1 proposes retaining `intermediate`. The lesson assumes coordination and quorum concepts but stays at a single-concept depth, so I agree.

## Not checked

- Live-site badge text and crawl counters (`h1_count`, `prev_next_links`) beyond the single fetched page: not re-measured.
- Reviewer-follow-up from prior rounds: none.
