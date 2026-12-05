# P1-HLD-02 — HLD projects pages 2 of 7

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Live-site evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-HLD-02.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-HLD-02-F01 | All eight listed pages | 1 | P2 | Evidence `h1_count` is `9` on each page (for example, `/hld/content-delivery-network/`); `ContentArticlePage.tsx:65-67` adds the page `<h1>`, while `MarkdownRenderer.tsx:7-11` inserts each source document's HTML unchanged. The included Markdown files each contribute their own top-level heading. | Keep the page title as the sole `<h1>` and normalize included document headings to nested levels while preserving their visual style and anchors. |
| P1-HLD-02-F02 | `/hld/content-delivery-network/` | 2 | P1 | Evidence `github_link_samples` sends “CAPACITY.md” and “Capacity Estimation” to `04-hld-projects/content-delivery-network/CAPACITY.md` on GitHub. `04-hld-projects/content-delivery-network/DESIGN.md:46,58,67` says the base sizing/request-rate estimates live there and are not restated in the page; `CAPACITY.md:7-14,22-36` contains the 50B/day, ~580K average / 1.16M peak QPS and per-node derivations. | Bring the capacity derivation onto the lesson page (or render the linked capacity document as part of it); retain the link only as a source/download option. |
| P1-HLD-02-F03 | `/hld/content-delivery-network/` | 4 | P1 | Evidence `level_badges_shown` is `intermediate`. `04-hld-projects/content-delivery-network/PROBLEM.md:15-31` assumes 1B DAU, 10,000 edge nodes and 100 Tbps; `DESIGN.md:46-67` compares tier sizing and hit-ratio sensitivity; `APPROACH.md` covers routing, purge fan-out and coalescing trade-offs. | Propose **advanced**: the scale assumptions, multi-tier trade-offs, and failure/traffic-shaping concerns exceed the rubric's standard interview-application level. |
| P1-HLD-02-F04 | `/hld/content-moderation/` | 4 | P1 | Evidence `level_badges_shown` is `intermediate`. `04-hld-projects/content-moderation/PROBLEM.md:15-31` assumes a billion-item/day, multi-region system and precision guardrails; `DESIGN.md:100-158` describes distributed policy evaluation, sharding and partition behavior; related sections address appeals, review capacity and safe fallbacks. | Propose **advanced**: this combines high-volume ML moderation, policy safety, human-review capacity and distributed failure handling. |
| P1-HLD-02-F05 | `/hld/distributed-cache/` | 4 | P1 | Evidence `level_badges_shown` is `intermediate`. `04-hld-projects/distributed-cache/DESIGN.md:21-43,53-80` specifies 100K QPS, replication, sharding and failure recovery; later sections address consistency, rebalancing and hot keys. | Propose **advanced**: the scale-driven partitioning/replication decisions and operational failure trade-offs fit the rubric's deeper production-design signals. |
| P1-HLD-02-F06 | `/hld/distributed-email-service/` | 4 | P1 | Evidence `level_badges_shown` is `intermediate`. `04-hld-projects/distributed-email-service/DESIGN.md:20-36,42-64` specifies 1B DAU-class traffic, 460K inbound QPS and strong mailbox consistency; `APPROACH.md` covers SMTP/IMAP protocol boundaries, partitioned storage and asynchronous ingestion. | Propose **advanced**: the page assumes global scale and combines legacy protocol federation, durable ingest, partitioning and consistency choices. |
| P1-HLD-02-F07 | `/hld/distributed-lock/` | 4 | P1 | Evidence `level_badges_shown` is `intermediate`. `04-hld-projects/distributed-lock/PROBLEM.md:1-6,35-56` requires linearizable leases, fencing tokens, quorum durability and 80K peak writes/s; `DESIGN.md` and `APPROACH.md` compare consensus and lock alternatives and cover paused clients/failure modes. | Propose **advanced**: correctness under pauses/partitions, consensus, fencing and quantified production trade-offs are senior-level material. |
| P1-HLD-02-F08 | HLD project sequence (including the eight listed pages) | 5 | P1 | Evidence `prev_next_links`: CDN follows “Collaborative Doc Editor”; Content Moderation follows CDN; Content Moderation Platform follows Content Moderation; Digital Wallet follows Content Moderation Platform; Distributed Cache follows Digital Wallet; S3 follows Distributed Cache; Email follows S3; Distributed Lock follows Email. `loader.ts:75-86` sorts directories alphabetically and `PrevNext.tsx:23-26,39-42,50-63` uses that registry order directly. This is not the rubric's prerequisites-first, then level/frequency order. | Replace alphabetical neighbor order with an explicit learning sequence. Place foundational/intermediate cache and CDN material before advanced systems; group advanced lessons by prerequisites (for example, introduce consensus/consistency foundations before wallet and lock designs). |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/hld/content-delivery-network/` | intermediate | advanced | Global scale, tiered capacity, purge fan-out and routing trade-offs. |
| `/hld/content-moderation-platform/` | advanced | advanced | Billion-item scale, precision guardrails, reviewer queues and model/policy rollback are advanced signals. |
| `/hld/content-moderation/` | intermediate | advanced | Multi-region ML moderation, policy safety, appeals and review-capacity constraints. |
| `/hld/digital-wallet/` | advanced | advanced | Linearizable ledger, cross-shard transfers and consensus/failure handling. |
| `/hld/distributed-cache/` | intermediate | advanced | 100K-QPS sharded/replicated design with rebalancing and failure trade-offs. |
| `/hld/distributed-cloud-storage-s3/` | advanced | advanced | Large-scale object storage, metadata consistency, erasure coding and repair. |
| `/hld/distributed-email-service/` | intermediate | advanced | Global throughput, SMTP/IMAP federation, durable ingest and consistency choices. |
| `/hld/distributed-lock/` | intermediate | advanced | Linearizable leases, fencing, consensus and client-pause safety. |

## Not checked

- No additional live browser session was opened during this report-writing step. The live-page observations and link results are taken from the supplied 2026-12-05 Playwright evidence file as instructed; this round did not independently repeat the crawl.
- The supplied crawl records no blocked/dead links for these pages (`broken_or_blocked_links: []` on all eight). It reports no external links. GitHub links were assessed as supplementary-source links from the evidence and local source; no external `403`/`429` was reported.
- Check 7 was reviewed against the listed source material for interview-prep tone; no filler/toy-language finding was identified. Automated `headings_with_no_body` entries were not treated alone as empty-section defects because the source headings commonly introduce populated nested subsections.
