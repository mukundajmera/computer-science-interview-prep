# P2-HLDCONCEPTS-03 Findings

- Task ID: P2-HLDCONCEPTS-03
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-03.md`
- Live site reachable: yes. Fetched `/hld-concepts/dns/` on 2026-12-06; the page loads with the title "Dns". All other evidence is from `main` source (commit 13747417) plus the live-link check described under F02. Crawl counters such as `h1_count`, `prev_next_links` and `level_badges_shown` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 13 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 13 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-HLDCONCEPTS-03-F01 | CONFIRMED | Each of the eight concept directories has exactly one fence-aware `# ` heading in `THEORY.md` and one in `INTERVIEW-QA.md`; both render under the wrapper `<h1>` (`ContentArticlePage.tsx:66`, concepts route) = 3 `<h1>`s per page. Crawl `h1_count` not re-measured. |
| P1-HLDCONCEPTS-03-F02 | CONFIRMED | The link is at `distributed-coordination/THEORY.md:79`. Live check on 2026-12-06: `https://zookeeper.apache.org/doc/current/zookeeperProgrammers.html` redirects to `https://zookeeper.apache.org/zookeeperProgrammers.html`, which returns HTTP 404 (verified with curl; a browser fetch follows the redirect and shows a generic page, a soft-404). The current versioned guide lives under `/doc/r3.10.0/developer/programmers-guide/`. |
| P1-HLDCONCEPTS-03-F03 | CONFIRMED | `distributed-coordination/THEORY.md` covers ZooKeeper fully in lines 1-429 (headings at 5, 9, 27, 123, 305, 321, 337, 348, 366, 376, 414, 426), then starts a second `## ZooKeeper Overview` at line 431 whose subheadings repeat the first pass almost exactly (`Why do we need it?` at 9 and 433; `When to use` at 305 and 486; `When NOT to use` at 321 and 492; `Trade-offs` at 337 and 498; `Key Takeaways` at 414 and 521). |
| P1-HLDCONCEPTS-03-F04 | CONFIRMED | `loader.ts:86` sorts directory names alphabetically, `registry.ts:242-252` emits concepts in that order, and `PrevNext.tsx:22-27` inherits it. Sorted positions 16-23 are exactly distributed-coordination, distributed-rate-limiting-scale, distributed-transactions, distributed-transactions-saga-outbox, distributed-unique-id, dns, dynamodb, elasticsearch. Live prev/next text not re-measured. |
| P1-HLDCONCEPTS-03-F05 | CONFIRMED | `slugToTitle` (`utils.ts:2-7`) title-cases the slug with no acronym exceptions, so `dns` becomes "Dns"; the fetched live page's title is "Dns", corroborating the crawl's `title_tag`. |
| P1-HLDCONCEPTS-03-F06 | CONFIRMED | Same mechanism (`registry.ts:248`, `utils.ts:2-7`): `dynamodb` becomes "Dynamodb". Title rendering not re-measured, but the mechanism is identical to F05, which was corroborated live. |
| P1-HLDCONCEPTS-03-F07 | CONFIRMED | `distributed-coordination/THEORY.md:96-98` covers the ZAB protocol and stale follower reads; the doc also covers watch/session handling and consistency behavior in the cited ranges. Advanced material under the uniform intermediate badge (`registry.ts:250`). |
| P1-HLDCONCEPTS-03-F08 | CONFIRMED | `distributed-rate-limiting-scale/THEORY.md:35-37` opens the concurrency problem for multiple gateway instances; the cited range covers Redis partitions and 1M+ QPS token batching. As stated. |
| P1-HLDCONCEPTS-03-F09 | CONFIRMED | `distributed-transactions-saga-outbox/THEORY.md:3-60` compares 2PC/Saga and orchestration/choreography and covers outbox/CDC and deduplication (spot-checked the section heads in the cited range). As stated. |
| P1-HLDCONCEPTS-03-F10 | CONFIRMED | `distributed-transactions/THEORY.md:45-59` compares transaction patterns; the cited ranges cover failure semantics and sizing (spot-checked). As stated. |
| P1-HLDCONCEPTS-03-F11 | CONFIRMED | `distributed-unique-id/THEORY.md:17-19` opens the mathematical capacity analysis and epoch rollover section; the cited range covers clock drift and worker lifecycle. As stated. |
| P1-HLDCONCEPTS-03-F12 | CONFIRMED | `dynamodb/THEORY.md:22-24` describes the write/read path routed by partition key; the cited range covers consistency, global tables and capacity. As stated. |
| P1-HLDCONCEPTS-03-F13 | CONFIRMED | `elasticsearch/THEORY.md:8-10` introduces documents, indexes and shards; the cited range covers sizing and shard/refresh/mapping failure modes. As stated. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/hld-concepts/distributed-coordination/` | P1-HLDCONCEPTS-03-F02 | P1 | ZooKeeper documentation link redirects to a 404. | `03-hld-concepts/distributed-coordination/THEORY.md` (point to the versioned `/doc/r3.10.0/developer/programmers-guide/` URL). |
| All eight listed pages | P1-HLDCONCEPTS-03-F04 | P1 | Alphabetical reading order instead of a curated learning path. | Curated concept order in `apps/portal/src/content/registry.ts`. |
| `/hld-concepts/distributed-coordination/` | P1-HLDCONCEPTS-03-F07 | P1 | Level badge mismatch: advanced material under intermediate badge. | Difficulty assignment in `apps/portal/src/content/registry.ts`. |
| `/hld-concepts/distributed-rate-limiting-scale/` | P1-HLDCONCEPTS-03-F08 | P1 | Level badge mismatch. | Same. |
| `/hld-concepts/distributed-transactions-saga-outbox/` | P1-HLDCONCEPTS-03-F09 | P1 | Level badge mismatch. | Same. |
| `/hld-concepts/distributed-transactions/` | P1-HLDCONCEPTS-03-F10 | P1 | Level badge mismatch. | Same. |
| `/hld-concepts/distributed-unique-id/` | P1-HLDCONCEPTS-03-F11 | P1 | Level badge mismatch. | Same. |
| `/hld-concepts/dynamodb/` | P1-HLDCONCEPTS-03-F12 | P1 | Level badge mismatch. | Same. |
| `/hld-concepts/elasticsearch/` | P1-HLDCONCEPTS-03-F13 | P1 | Level badge mismatch. | Same. |

P1-HLDCONCEPTS-03-F03 (the duplicated ZooKeeper block) is recorded at severity P2, so it does not appear in the Still failing table above.

## Level comparison

All eight pages show `intermediate` (uniform assignment at `registry.ts:250`; badge rendering not re-measured). P1 proposes retaining `intermediate` for dns and promoting the other seven to `advanced`. The cited content evidence exists in source (verified above). I agree with all eight proposals.

## Not checked

- Live-site badge text and crawl counters (`h1_count`, `prev_next_links`) beyond the single fetched page: not re-measured.
- Reviewer-follow-up from prior rounds: none.
