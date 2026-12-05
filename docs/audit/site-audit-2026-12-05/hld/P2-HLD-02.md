# P2-HLD-02 Findings

- Task ID: P2-HLD-02
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/hld/P1-HLD-02.md`
- Live site reachable: not fetched for this task. All evidence below is from `main` source (commit d76d63de). Crawl counters such as `h1_count`, `prev_next_links` and `level_badges_shown` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 8 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 8 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-HLD-02-F01 | CONFIRMED | The HLD route renders the 8 mapped docs (`registry.ts:263-279`, `app/hld/[project]/page.tsx:51-69`), each opening with one `# ` heading, under the wrapper `<h1>` (`ContentArticlePage.tsx:66`): 9 `<h1>`s per page. Fence-aware heading counts match: 6 of the 8 projects have exactly 8 Markdown files with 8 headings; `content-delivery-network` has 10 files and `distributed-cloud-storage-s3` has 9, but the extras (`CAPACITY.md`, `CODE-WALKTHROUGH.md`) are not in the docs map, so the rendered count stays 9. Crawl `h1_count` not re-measured. |
| P1-HLD-02-F02 | CONFIRMED | `content-delivery-network/DESIGN.md:46,58,67` confirmed verbatim: base sizing and the ~580,000 requests/s average live in `CAPACITY.md` and are not restated; `CAPACITY.md:7-14,22-36` holds the 50B/day, ~580K average / 1.16M peak QPS and per-node derivations. `CAPACITY.md` is linked from `DESIGN.md:46` and `RUBRIC.md:48` (`Capacity Estimation`) and is not in the registry docs map, so the links resolve to GitHub via the `githubSourceHref` fallback (`resource-links.ts:400-403`). |
| P1-HLD-02-F03 | CONFIRMED | Badge `intermediate` from `getDifficulty` while `content-delivery-network/PROBLEM.md:15-31` states 1B-DAU-class capacity assumptions and purge fan-out and `DESIGN.md:46-67` compares tier sizing and hit-ratio sensitivity. Level proposal assessed in the level table. |
| P1-HLD-02-F04 | CONFIRMED | Badge `intermediate` while `content-moderation/PROBLEM.md:15-31` states 1B posts/day multi-region with precision guardrails and `DESIGN.md:100-158` describes the distributed policy engine with partition fallbacks. Level proposal assessed in the level table. |
| P1-HLD-02-F05 | CONFIRMED | Badge `intermediate` while `distributed-cache/DESIGN.md:21-43` specifies 99.99% availability, <10ms P99 and QPS targets with replication/sharding, and later sections cover consistency, rebalancing and hot keys. Level proposal assessed in the level table. |
| P1-HLD-02-F06 | CONFIRMED | Badge `intermediate` while `distributed-email-service/DESIGN.md:20-36` specifies global-availability targets and asynchronous ingest and `APPROACH.md` covers protocol boundaries and partitioned storage. Level proposal assessed in the level table. |
| P1-HLD-02-F07 | CONFIRMED | Badge `intermediate` while `distributed-lock/PROBLEM.md:1-6,35-40` requires fault-tolerant linearizable leases, fencing tokens and safe release, with consensus alternatives and paused-client failure modes in DESIGN/APPROACH. Level proposal assessed in the level table. |
| P1-HLD-02-F08 | CONFIRMED | Sorted directory order (`loader.ts:86`, `registry.ts:263-279`; `PrevNext.tsx:22-27` inherits it) gives exactly the cited sequence: `collaborative-doc-editor` (7th) → `content-delivery-network` (8th) → `content-moderation` (9th) → `content-moderation-platform` (10th) → `digital-wallet` (11th) → `distributed-cache` (12th) → `distributed-cloud-storage-s3` (13th) → `distributed-email-service` (14th) → `distributed-lock` (15th). Crawl `prev_next_links` not re-measured. |

## New findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P2-HLD-02-N01 | `/hld/content-delivery-network/`, `/hld/distributed-cloud-storage-s3/` | 2 COMPLETE | P2 | Both folders contain `CODE-WALKTHROUGH.md` (each opening with its own `# ` heading), but the HLD registry docs map (`registry.ts:263-279`) maps only the 8 standard docs — `walkthrough` exists only in the LLD map (`registry.ts:231`) — so the walkthroughs are not rendered or linked. Same gap as P2-HLD-01-N01 (`api-gateway`). | Add `CODE-WALKTHROUGH.md` to the HLD docs map with a corresponding tab, or link it from a rendered doc. |

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-HLD-02-F02 | `/hld/content-delivery-network/` | P1 | `apps/portal/src/content/registry.ts` / `app/hld/[project]/page.tsx` (render `CAPACITY.md`) or `resource-links.ts` (internal route) |
| P1-HLD-02-F03, F04, F05, F06, F07 | 5 HLD project pages | P1 | `apps/portal/src/content/registry.ts` (`DIFFICULTY` overrides) |
| P1-HLD-02-F08 | HLD project sequence | P1 | `apps/portal/src/content/registry.ts` / `loader.ts` (explicit learning order) |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/hld/content-delivery-network/` | intermediate | advanced | advanced (1B-DAU tiered capacity, purge fan-out, hit-ratio sensitivity) | Yes |
| `/hld/content-moderation-platform/` | advanced | advanced | advanced (billion-item scale, reviewer queues, model/policy rollback) | Yes |
| `/hld/content-moderation/` | intermediate | advanced | advanced (multi-region ML moderation, policy safety, partition fallbacks) | Yes |
| `/hld/digital-wallet/` | advanced | advanced | advanced (linearizable ledger, cross-shard transfers, consensus failures) | Yes |
| `/hld/distributed-cache/` | intermediate | advanced | advanced (sharded/replicated design, rebalancing, hot-key failures) | Yes |
| `/hld/distributed-cloud-storage-s3/` | advanced | advanced | advanced (object storage at scale, erasure coding, repair) | Yes |
| `/hld/distributed-email-service/` | intermediate | advanced | advanced (global throughput, protocol federation, durable ingest) | Yes |
| `/hld/distributed-lock/` | intermediate | advanced | advanced (linearizable leases, fencing tokens, paused-client safety) | Yes |

## Not checked

- Crawl counters (`h1_count`, `prev_next_links`, `level_badges_shown`, `github_link_samples` contents) were not re-measured; no live page was fetched for this task. Heading counts and ordering are confirmed through fence-aware source checks instead.
- Interactive client-side behaviors (tabs, theme toggle, `MarkCompleteButton`, `PrevNext` clicks) were not exercised.
- Visual quality, contrast and dark-mode styling of rendered Mermaid diagrams were not inspected.
- The external GitHub targets of the `CAPACITY.md` links (F02) were not re-fetched; the finding is about content living off-portal, not link health.
- The other HLD project pages are covered by P2-HLD-01 and P2-HLD-03 through P2-HLD-07.
