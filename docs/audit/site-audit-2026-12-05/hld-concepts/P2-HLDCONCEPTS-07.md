# P2-HLDCONCEPTS-07 Findings

- Task ID: P2-HLDCONCEPTS-07
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-07.md`
- Live site reachable: yes. Fetched `/hld-concepts/redis/` on 2026-12-06; the page loads with the title "Redis". All other evidence is from `main` source (commit a29b1595). Crawl counters such as `h1_count`, `prev_next_links` and `level_badges_shown` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 12 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 12 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-HLDCONCEPTS-07-F01 | CONFIRMED | Each of the eight concept directories has exactly one fence-aware `# ` heading in `THEORY.md` and one in `INTERVIEW-QA.md`; both render under the wrapper `<h1>` (`ContentArticlePage.tsx:66`, `hld-concepts/[concept]/page.tsx:51-63`) = 3 `<h1>`s per page. Crawl `h1_count` not re-measured. |
| P1-HLDCONCEPTS-07-F02 | CONFIRMED | Sorted position: read-scaling 48th, between rate-limiting and real-time-updates (`loader.ts:86`, `registry.ts:242-251`, `PrevNext.tsx:22-27`). `03-hld-concepts/README.md:144` places Read Scaling between caches and replicas; line 174 names Caching, Database Replication and CDN as its prerequisites. Live prev/next text not re-measured. |
| P1-HLDCONCEPTS-07-F03 | CONFIRMED | Sorted position: real-time-updates 49th, between read-scaling and redis. `README.md:72-74` groups it with communication concepts and lists WebSockets as a related follow-up. |
| P1-HLDCONCEPTS-07-F04 | CONFIRMED | Sorted position: redis 50th, between real-time-updates and relational-databases. `README.md:26` relates Redis to caching and rate limiting. |
| P1-HLDCONCEPTS-07-F05 | CONFIRMED | Sorted position: relational-databases 51st, between redis and resilience. `README.md:43-45` lists Relational Databases as a prerequisite of SQL Fundamentals and PostgreSQL. |
| P1-HLDCONCEPTS-07-F06 | CONFIRMED | Sorted position: search-systems 54th, between resilience-patterns and service-discovery. `README.md:54-55` pairs Search Systems with Elasticsearch and indexing basics. |
| P1-HLDCONCEPTS-07-F07 | CONFIRMED | Sorted position: service-discovery 55th, next sql-fundamentals (56th). `README.md:104-105` relates Service Discovery to Load Balancing; line 172 puts Distributed Coordination / ZooKeeper later. |
| P1-HLDCONCEPTS-07-F08 | CONFIRMED | `README.md:174` names the three prerequisites; `read-scaling/THEORY.md` covers sizing and failure modes in the cited range (44-64, spot-checked). Uniform intermediate badge (`registry.ts:250`). |
| P1-HLDCONCEPTS-07-F09 | CONFIRMED | `redis/THEORY.md:1` is `# Redis: Deep Dive and Architecture (Staff Level)`, verbatim. The cited sizing/failure-mode ranges (133-158, 215-236) exist. |
| P1-HLDCONCEPTS-07-F10 | CONFIRMED | `relational-databases/THEORY.md` covers PostgreSQL internals, WAL, partitioning and replication in the cited ranges (227-305, 425-509; spot-checked section presence). |
| P1-HLDCONCEPTS-07-F11 | CONFIRMED | `resilience-patterns/THEORY.md:35` is `## 6. Cell-Based Architecture (Staff/Principal Extension)`, verbatim, within the cited 29-41 range. |
| P1-HLDCONCEPTS-07-F12 | CONFIRMED | `search-systems/THEORY.md` covers distributed shard/replica architecture in the cited ranges (96-159, 393-425; spot-checked), and `INTERVIEW-QA.md:230-309` holds the advanced questions. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/hld-concepts/read-scaling/` | P1-HLDCONCEPTS-07-F02 | P1 | Alphabetical sequencing instead of a prerequisite-led path. | Curated concept order in `apps/portal/src/content/registry.ts`. |
| `/hld-concepts/real-time-updates/` | P1-HLDCONCEPTS-07-F03 | P1 | Same ordering defect. | Same. |
| `/hld-concepts/redis/` | P1-HLDCONCEPTS-07-F04 | P1 | Same ordering defect. | Same. |
| `/hld-concepts/relational-databases/` | P1-HLDCONCEPTS-07-F05 | P1 | Same ordering defect. | Same. |
| `/hld-concepts/search-systems/` | P1-HLDCONCEPTS-07-F06 | P1 | Same ordering defect. | Same. |
| `/hld-concepts/service-discovery/` | P1-HLDCONCEPTS-07-F07 | P1 | Same ordering defect. | Same. |
| `/hld-concepts/read-scaling/` | P1-HLDCONCEPTS-07-F08 | P1 | Level badge mismatch: advanced material under intermediate badge. | Difficulty assignment in `apps/portal/src/content/registry.ts`. |
| `/hld-concepts/redis/` | P1-HLDCONCEPTS-07-F09 | P1 | Level badge mismatch (source self-identifies as staff level). | Same. |
| `/hld-concepts/relational-databases/` | P1-HLDCONCEPTS-07-F10 | P1 | Level badge mismatch. | Same. |
| `/hld-concepts/resilience-patterns/` | P1-HLDCONCEPTS-07-F11 | P1 | Level badge mismatch (staff/principal extension under intermediate badge). | Same. |
| `/hld-concepts/search-systems/` | P1-HLDCONCEPTS-07-F12 | P1 | Level badge mismatch. | Same. |

## Level comparison

All eight pages show `intermediate` (uniform assignment at `registry.ts:250`; badge rendering not re-measured). P1 proposes promoting read-scaling, redis, relational-databases, resilience-patterns and search-systems to `advanced` and retaining `intermediate` for real-time-updates, resilience and service-discovery. The cited evidence exists in source (verified above). I agree with all eight proposals.

## Not checked

- Live-site badge text and crawl counters (`h1_count`, `prev_next_links`) beyond the single fetched page: not re-measured.
- Reviewer-follow-up from prior rounds: none.
