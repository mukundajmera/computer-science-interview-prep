# P2-HLDCONCEPTS-02 Findings

- Task ID: P2-HLDCONCEPTS-02
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-02.md`
- Live site reachable: yes. Fetched `/hld-concepts/consistent-hashing/` on 2026-12-06; the page loads with the title "Consistent Hashing". All other evidence is from `main` source (commit 31585278). Crawl counters such as `h1_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 3 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 3 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-HLDCONCEPTS-02-F01 | CONFIRMED | Each of the eight concept directories has exactly one fence-aware `# ` heading in `THEORY.md` and one in `INTERVIEW-QA.md`; both render under the wrapper `<h1>` (`ContentArticlePage.tsx:66`, concepts route) = 3 `<h1>`s per page. Crawl `h1_count` not re-measured. |
| P1-HLDCONCEPTS-02-F02 | CONFIRMED | `data-partitioning/README.md:3` introduces the unit; lines 11-19 tabulate the v1-simple / v2-extended / v3-optimized partitioner versions in `java/` and `python/` (the README says each version folder compiles and runs on its own). The registry registers only `THEORY.md` and `INTERVIEW-QA.md` for concepts (`registry.ts:244-257`), so the README and the code versions are not surfaced on the portal page. |
| P1-HLDCONCEPTS-02-F03 | CONFIRMED | `loader.ts:86` sorts directory names alphabetically, `registry.ts:242-251` uses that order, and `PrevNext.tsx:22-27` inherits it. Sorted positions 8-15 of `03-hld-concepts` are exactly consistent-hashing, contention-control, data-partitioning, database-isolation-levels, database-live-resharding, database-replication, database-sharding, distributed-consensus-raft. Live prev/next text not re-measured. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All eight listed pages | P1-HLDCONCEPTS-02-F01 | P1 | Three `<h1>`s per page: wrapper title plus both source-doc titles. | Demote document titles in `03-hld-concepts/<concept>/*.md`, or demote rendered titles in the concepts route / `ContentArticlePage.tsx`. |
| `/hld-concepts/data-partitioning/` | P1-HLDCONCEPTS-02-F02 | P1 | README and Java/Python partitioner code versions are not surfaced on the portal page. | `apps/portal/src/content/registry.ts` (register the README / code versions) or an in-site link from the THEORY doc. |
| HLD concepts sequence | P1-HLDCONCEPTS-02-F03 | P1 | Alphabetical reading order instead of a curated learning path across all eight pages. | Curated concept order in `apps/portal/src/content/registry.ts`. |

## Level comparison

All eight pages show `intermediate` (uniform assignment at `registry.ts:250`; badge rendering not re-measured). P1 proposes retaining `intermediate` for consistent-hashing, data-partitioning, database-isolation-levels and database-sharding, and promoting contention-control, database-live-resharding, database-replication and distributed-consensus-raft to `advanced`. Spot checks corroborate the depth claims: contention-control's multi-node distributed-lock pitfalls (THEORY.md:35-38), live-resharding's zero-downtime dual-write migration (THEORY.md:4,18), replication's failover material (THEORY.md:190), and Raft's leader-election terms (THEORY.md:18-19). I agree with all eight proposals.

## Not checked

- Live-site badge text and crawl counters (`h1_count`, `prev_next_links`) beyond the single fetched page: not re-measured.
- Reviewer-follow-up from prior rounds: none.
