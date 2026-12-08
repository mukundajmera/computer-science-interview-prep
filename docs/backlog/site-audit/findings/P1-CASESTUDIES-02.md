# P1-CASESTUDIES-02 Findings

- Task ID: P1-CASESTUDIES-02
- Round A: AGY CLI (Gemini 4 Hydrogen High)
- Round B: Pending (Copilot CLI)
- Date: 2026-12-09
- Evidence: Live site opened in headless Chromium at desktop width (`1440x900`) on 2026-12-08/09, link checks across all 80 unique internal and external URLs via `urllib` and headless Chromium, and comparison with `case-studies/*/README.md` sources.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-CASESTUDIES-02-F01 | `/case-studies/instagram-feed/` | 3 | P1 | Under `📚 Sources`, link `[Instagram Engineering Blog]` -> `https://instagram-engineering.com/` timed out in `urllib`, headless Chromium (`52.4.240.221:443`, `Timeout 15000ms exceeded`), and `curl` (exit 28 after 8s). | Replace `https://instagram-engineering.com/` with a reachable official Meta Engineering / Instagram archive URL or remove the dead link. |
| P1-CASESTUDIES-02-F02 | `/case-studies/instagram-feed/` | 3 | P1 | Under `📚 Sources`, `[High Scalability: "Instagram Architecture"]` -> `http://highscalability.com/` resolves to the generic `https://highscalability.com/` homepage, and `[Wired: "The Inside Story of How Instagram Grew to 500 Million Users"]` -> `https://www.wired.com/` resolves to the generic WIRED homepage rather than the cited articles. | Update both links to the specific article permalinks or replace them with direct primary engineering sources. |
| P1-CASESTUDIES-02-F03 | `/case-studies/instagram-feed/` | 7 | P2 | Below `📚 Sources`, the page includes an internal changelog heading `Interview Mapping Update (March 2026)` referencing unlinked repo paths (`04-hld-projects/news-feed/` and `02-lld-projects/instagram-core/`), and places `Failures, Incidents and What They Changed`, `Evolution Timeline`, `Design It Yourself`, `High-Level Incident Architecture`, and `Deep Dive: Scaling Data with Sharding` after `📚 Sources`. | Remove the internal changelog heading (fold any relevant links into `8. Related Repo Content`) and move `📚 Sources` to the bottom of the page. |
| P1-CASESTUDIES-02-F04 | `/case-studies/linkedin-feed/` | 7 | P2 | In `Evolution Timeline`, all 5 rows (`2003`, `2010`, `2013`, `2015`, `2022`) contain `N/A` in the `Scale` column, and `Failures, Incidents and What They Changed` item 3 (`Feed Generation Latency Spikes (2014)`) lists `Source: none verified (the original link is dead and was removed)`. | Populate verifiable historical scale milestones or remove the empty `Scale` column, and either cite a verified source for the 2014 incident or remove the unsourced item. |
| P1-CASESTUDIES-02-F05 | `/case-studies/meta-memcache-tao/` | 2 | P2 | On a 6,624-word architecture case study, 0 diagrams are rendered (`0` SVGs, `0` Mermaid blocks, `0` `diagrams/*.mmd` files), whereas `case-studies/README.md` specifies architecture evolution with diagrams. | Add Mermaid diagrams covering the look-aside memcache lease/invalidation path and the TAO leader/follower multi-region topology. |
| P1-CASESTUDIES-02-F06 | `/case-studies/meta-memcache-tao/` | 5 | P1 | On `/case-studies/` and in `PREVIOUS`/`NEXT` navigation, `Meta Memcache TAO` (index 4 of 18, 6,624 words of USENIX NSDI/ATC cache-lease, `mcsqueal` invalidation, and multi-region leader/follower consistency internals) sits immediately after `LinkedIn Feed` (#3) and ahead of `Netflix Streaming` (#5), `YouTube Video` (#6), `Spotify Streaming` (#7), `WhatsApp Messaging` (#8), `Uber Realtime` (#10), and `Airbnb Search` (#11). | Move `Meta Memcache TAO` later into the deep distributed-storage and consistency cluster (after `Discord Messaging Storage` / `Stripe Ledger Engine` and before `Google Spanner TrueTime`), keeping `LinkedIn Feed` -> `Netflix Streaming` contiguous. |
| P1-CASESTUDIES-02-F07 | `/case-studies/netflix-streaming/` | 3 | P1 | Under `📚 Sources`, `[High Scalability: "A 360 Degree View Of The Entire Netflix Stack"]` -> `http://highscalability.com/` resolves to the generic `https://highscalability.com/` homepage rather than the cited Netflix stack article. | Replace `http://highscalability.com/` with the specific article permalink or remove the homepage-only link. |
| P1-CASESTUDIES-02-F08 | `/case-studies/netflix-streaming/` | 7 | P2 | `📚 Sources` sits mid-page before `Failures, Incidents and What They Changed`, `Evolution Timeline`, `Design It Yourself`, `High-Level Incident Architecture`, and `Deep Dive: Content Delivery Optimization`. | Move `📚 Sources` to the end of the page after all content sections. |
| P1-CASESTUDIES-02-F09 | `/case-studies/shopify-flash-sale/` | 1 | P1 | Under `15. Sources` (`case-studies/shopify-flash-sale/README.md` line 302), `<https://www.shopify.com/news/bfcm-data-2024>` renders as raw unlinked text (`&lt;https://www.shopify.com/news/bfcm-data-2024&gt;`) instead of a clickable link, even though the target URL returns HTTP 200 in Chromium (Check 1 raw Markdown autolink brackets and Check 3 non-clickable source). | Replace `<https://www.shopify.com/news/bfcm-data-2024>` with an explicit Markdown link `[Shopify News BFCM 2024](https://www.shopify.com/news/bfcm-data-2024)`. |
| P1-CASESTUDIES-02-F10 | `/case-studies/shopify-flash-sale/` | 2 | P2 | On a 6,221-word multi-tenant flash-sale architecture case study, 0 diagrams are rendered (`0` SVGs, `0` Mermaid blocks, `0` `diagrams/*.mmd` files). | Add Mermaid diagrams for pod-based tenant isolation and the load-balancer Lua admission-control queue ahead of checkout/inventory locking. |
| P1-CASESTUDIES-02-F11 | `/case-studies/snowflake-data-warehouse/` | 1 | P1 | In the right-hand `On This Page` table of contents sidebar, `&` in two headings renders as literal HTML entity `&#x26;`: `10. Key Design Decisions &#x26; Technologies` and `13. Staff Interview Questions &#x26; Scoring Rubrics` (matching `-x26-` in the generated anchor IDs). | Decode HTML entities when extracting heading labels for the TOC sidebar and slugify `&` cleanly in the portal Markdown pipeline. |
| P1-CASESTUDIES-02-F12 | `/case-studies/spotify-streaming/` | 7 | P2 | In `Evolution Timeline`, all 5 rows (`2006`, `2014`, `2016`, `2018`, `2021`) contain `N/A` in the `Scale` column, leaving the column empty across the table. | Populate verifiable user/catalog scale numbers per milestone or drop the `Scale` column from the timeline table. |
| P1-CASESTUDIES-02-F13 | `/case-studies/stripe-ledger-engine/` | 1 | P1 | In the right-hand `On This Page` table of contents sidebar, 5 entries render literal HTML entity `&#x26;` instead of `&`: `4. Idempotency &#x26; Concurrency`, `5. Event Sourcing &#x26; Balance Materialization`, `6. Reconciliation &#x26; Auditing`, `7. Key Design Decisions &#x26; Technologies`, and `10. Staff Interview Questions &#x26; Scoring Rubrics`. | Decode HTML entities when extracting heading labels for the TOC sidebar and slugify `&` cleanly in the portal Markdown pipeline. |
| P1-CASESTUDIES-02-F14 | `/case-studies/stripe-ledger-engine/` | 7 | P2 | Sections `11. Interview Relevance` through `18. Continuous Improvement` (~1,800 words) append a premature `Conclusion` inside section 11, generic boilerplate unrelated to Stripe's ledger internals (`15. Deep Dive: Testing the Ledger Engine` covering generic Unit/Integration/E2E testing, `18. Continuous Improvement`), and `16. Summary` placed before sections `17` and `18`. | Trim the generic textbook padding in sections `12`–`18` (merging any Stripe-specific failure/replay points before `Sources`) and remove the misplaced `Conclusion` and `16. Summary`. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/case-studies/instagram-feed/` | advanced | advanced | Assumes 5 site topics (`database-sharding`, `caching`, `cdn`, `message-queues`, `news-feed`) and covers 2B+ user scale, custom Postgres sharding, hybrid fan-out, Memcached invalidation races/leases, and BGP outage failure modes. |
| `/case-studies/linkedin-feed/` | advanced | advanced | Assumes 7 site topics (including `kafka-distributed-broker`, `social-graph-engine-tao`, `news-feed`) and covers 1T+ Kafka messages/day, Samza stream processing, custom derived storage, dark-read migrations, and GC tail-latency failures. |
| `/case-studies/meta-memcache-tao/` | advanced | advanced | Assumes 5 site topics (`caching`, `database-replication`, `read-scaling`, `social-graph-engine-tao`, `news-feed`) and covers 1B+ reads/sec, leases, `mcsqueal` cross-region invalidation, leader/follower write-through caches, and consistency trade-offs. |
| `/case-studies/netflix-streaming/` | advanced | advanced | Assumes 6 site topics (including `cdn`, `video-streaming`, `content-delivery-network`) and covers 15% global traffic, Open Connect ISP appliances, multi-region active-active failover, Cassandra split-brain, and chaos engineering. |
| `/case-studies/shopify-flash-sale/` | advanced | advanced | Assumes 9 site topics (`caching`, `cache-invalidation-patterns`, `contention-control`, `rate-limiting`, `resilience-patterns`, `write-scaling`, `ecommerce-backend`, `online-auction`) and covers 284M edge req/min, pod isolation, Lua admission queues, and inventory contention. |
| `/case-studies/snowflake-data-warehouse/` | advanced | advanced | Assumes 5 site topics (`distributed-cloud-storage-s3`, `distributed-object-storage`, `database-sharding`, `data-partitioning`, `caching`) and compares shared-disk, shared-nothing MPP, and separated storage/compute with micro-partition pruning and MVCC time travel. |
| `/case-studies/spotify-streaming/` | advanced | advanced | Assumes 5 site topics (`cdn`, `caching`, `message-queues`, `database-replication`, `video-streaming`) and covers 500M+ users, P2P-to-cloud and GCP migrations, event-driven royalty pipelines, DNS routing outages, and ML personalization. |
| `/case-studies/stripe-ledger-engine/` | advanced | advanced | Assumes financial HLD prerequisites (`payment-system`, `digital-wallet`, `stock-exchange-matching-engine`) and covers double-entry invariants, idempotency under retries, OCC hot-account contention, event-sourced replay, and staff-level rubrics. |

## Round B

Pending Round B verification by Copilot CLI.

| Round A ID | Verdict | Note |
|---|---|---|
| P1-CASESTUDIES-02-F01 | PENDING | |
| P1-CASESTUDIES-02-F02 | PENDING | |
| P1-CASESTUDIES-02-F03 | PENDING | |
| P1-CASESTUDIES-02-F04 | PENDING | |
| P1-CASESTUDIES-02-F05 | PENDING | |
| P1-CASESTUDIES-02-F06 | PENDING | |
| P1-CASESTUDIES-02-F07 | PENDING | |
| P1-CASESTUDIES-02-F08 | PENDING | |
| P1-CASESTUDIES-02-F09 | PENDING | |
| P1-CASESTUDIES-02-F10 | PENDING | |
| P1-CASESTUDIES-02-F11 | PENDING | |
| P1-CASESTUDIES-02-F12 | PENDING | |
| P1-CASESTUDIES-02-F13 | PENDING | |
| P1-CASESTUDIES-02-F14 | PENDING | |

### Findings missed by Round A

Pending Round B.

### Level-proposal disagreements

Pending Round B.

## Not checked

- Mobile and tablet responsive viewports (only desktop `1440x900` was inspected).
- Interactive UI controls not exercised: `Mark Complete` checkbox persistence, theme toggle, and header search dialog.
- Visual pixel-by-pixel inspection of every rendered Mermaid SVG diagram by a human eye (checked via DOM for non-zero SVG bounding boxes, `<g>` element counts, zero syntax/parse error messages, and zero horizontal overflow).
- Whether `https://instagram-engineering.com/` is permanently decommissioned versus experiencing a transient outage during the 2026-12-08/09 check.
