# P1-CASESTUDIES-03 Findings

- Task ID: P1-CASESTUDIES-03
- Round A: AGY CLI (Gemini 4 Hydrogen High)
- Round B: Pending (Copilot CLI)
- Date: 2026-12-09
- Evidence: Live site opened in headless Chromium at desktop width (`1440x900`) on 2026-12-09, link checks across all 49 unique internal and external URLs via `urllib` and headless Chromium (plus in-page anchor validation), and comparison with `case-studies/*/README.md` sources.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-CASESTUDIES-03-F01 | `/case-studies/twitter-timeline/` | 3 | P1 | Under `📚 Sources`, `[Twitter Engineering Blog: "The Infrastructure Behind Twitter Scale"]` -> `https://blog.twitter.com/engineering` redirects to `https://blog.x.com/engineering` and returned HTTP 403 in both `urllib` and headless Chromium (`Just a moment...` Cloudflare challenge), while targeting the generic blog root. Also, `[High Scalability: "How Twitter Handles 3,000 Images Per Second"]` -> `http://highscalability.com/` resolves to the generic `https://highscalability.com/` homepage rather than the cited article. | Replace both links with reachable, article-specific permalinks (or archived primary engineering sources) for the cited Twitter scale and image-handling posts. |
| P1-CASESTUDIES-03-F02 | `/case-studies/twitter-timeline/` | 7 | P2 | In `Failures, Incidents and What They Changed`, items 1 (`Justin Bieber Effect (2010)`) and 2 (`World Cup 2014 Outages`) display raw maintenance notes `Source: none verified (the original link is dead and was removed)`. In addition, `📚 Sources` sits mid-page before 5 trailing sections (`Failures, Incidents and What They Changed`, `Evolution Timeline`, `Design It Yourself`, `High-Level Incident Architecture`, and `Deep Dive: Evolution of Caching Strategies`). | Cite verified primary or archived sources for the 2010 and 2014 incidents (removing the editorial note) and move `📚 Sources` to the end of the page. |
| P1-CASESTUDIES-03-F03 | `/case-studies/uber-realtime/` | 7 | P2 | `📚 Sources` sits mid-page before 5 content sections (`Failures, Incidents and What They Changed`, `Evolution Timeline`, `Design It Yourself`, `High-Level Incident Architecture`, and `Deep Dive: H3 Hexagonal Grid System`), and two incidents (`Ringpop Split-Brain Issue`, `New Year's Eve Surge Pricing Bug`) list `Source: [not public]`. | Move `📚 Sources` to the bottom of the page after `Deep Dive: H3 Hexagonal Grid System` and attribute public engineering postmortems or news reports where available. |
| P1-CASESTUDIES-03-F04 | `/case-studies/whatsapp-messaging/` | 3 | P1 | Under `📚 Sources`, all 4 cited article or talk links resolve to generic homepages rather than the cited sources: `[High Scalability: "The WhatsApp Architecture Facebook Bought For $19 Billion"]` -> `http://highscalability.com/` (`https://highscalability.com/`), `[Wired: "How WhatsApp Grew to Nearly Half a Billion Users"]` -> `https://www.wired.com/`, `[Rick Reed's Erlang Factory Talk: "Scaling to Millions of Simultaneous Connections"]` -> `https://www.erlang-factory.com/`, and `[Facebook Engineering: "Building for a Billion Users"]` -> `https://engineering.fb.com/`. | Update each link to the specific article or talk permalink (or an archived copy if the original URL is retired) instead of the domain root. |
| P1-CASESTUDIES-03-F05 | `/case-studies/whatsapp-messaging/` | 3 | P2 | Under `9. Interview Variant Transfer (WhatsApp Question Set)` -> `Interview-ready cross-links` (`case-studies/whatsapp-messaging/README.md` lines 450-452), `Chat pitfalls` (`../../04-hld-projects/chat-service/PITFALLS.md`) and `Chat follow-ups` (`../../04-hld-projects/chat-service/FOLLOW-UPS.md`) both resolve on the live site to `/computer-science-interview-prep/hld/chat-service/` without anchor fragments, even though `/hld/chat-service/` renders those sections inline at `#chat-messaging-service-common-interview-pitfalls` and `#chat-messaging-service-follow-up-questions`. | Update the portal link rewriter to map `PITFALLS.md` and `FOLLOW-UPS.md` cross-links to their matching inline section anchors on `/hld/chat-service/`. |
| P1-CASESTUDIES-03-F06 | `/case-studies/whatsapp-messaging/` | 7 | P2 | `📚 Sources` sits mid-page between `8. Related Repo Content` and `9. Interview Variant Transfer (WhatsApp Question Set)` (ahead of 6 remaining sections), and `Failures, Incidents and What They Changed` item 3 (`BGP Routing Outage (2021)`) contains the typo `"unreachabe"` (`if the physical layer is unreachabe`). | Move `📚 Sources` to the end of the page after `Deep Dive: Scaling the Erlang VM` and fix `"unreachabe"` to `"unreachable"`. |
| P1-CASESTUDIES-03-F07 | `/case-studies/youtube-video/` | 7 | P2 | In `Evolution Timeline`, all 5 rows (`2005`, `2006`, `2011`, `2016`, `2020`) contain `N/A` in the `Scale` column. In addition, the page ends below `📚 Sources` with an internal changelog heading `Interview Mapping Update (March 2026)` referencing unlinked repo paths (`04-hld-projects/realtime-metrics-platform/` and `02-lld-projects/youtube-top-k/`) as inline code. | Populate verifiable scale milestones in `Evolution Timeline` (or remove the `Scale` column), and replace `Interview Mapping Update (March 2026)` by adding clickable links to those two projects under `8. Related Repo Content`. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/case-studies/twitter-timeline/` | advanced | advanced | Assumes 6+ cross-section prerequisites (`load-balancing`, `caching`, `message-queues`, `database-sharding`, `news-feed`, `social-post-search`) and covers 500M+ user / 143K peak TPS scale, hybrid fan-out write-amplification trade-offs, custom Manhattan/FlockDB internals, and 3 production failure modes. |
| `/case-studies/uber-realtime/` | advanced | advanced | Assumes 8+ cross-section prerequisites (`consistent-hashing`, `database-sharding`, `ride-sharing`, `nearby-friends`, `proximity-service-yelp`, `fallacies-of-distributed-computing`) and covers 10M location updates/sec, H3 hexagonal indexing vs S2/geohash, SWIM gossip via RingPop, Schemaless over MySQL, and split-brain/pricing failure modes. |
| `/case-studies/whatsapp-messaging/` | advanced | advanced | Assumes 8+ cross-section prerequisites (`message-queues`, `database-replication`, `service-discovery`, `real-time-updates`, `chat-service`, `fallacies-of-distributed-computing`) and covers 2B+ users, 2M connections/server via Erlang/BEAM and FreeBSD kernel tuning, Signal E2E encryption, multi-device replay/ordering, and BGP/GC failure modes. |
| `/case-studies/youtube-video/` | advanced | advanced | Assumes 7+ cross-section prerequisites (`cdn`, `database-sharding`, `caching`, `message-queues`, `video-recommendations`, `live-video-streaming-pipeline`, `video-streaming`) and covers 500 upload hours/min, Vitess 1000+ shard management with 2PC reconciliation, Bigtable/Colossus storage, VCUs, Content ID, and BGP hijack recovery. |

## Round B

Pending Round B verification by Copilot CLI.

| Round A ID | Verdict | Note |
|---|---|---|
| P1-CASESTUDIES-03-F01 | PENDING | |
| P1-CASESTUDIES-03-F02 | PENDING | |
| P1-CASESTUDIES-03-F03 | PENDING | |
| P1-CASESTUDIES-03-F04 | PENDING | |
| P1-CASESTUDIES-03-F05 | PENDING | |
| P1-CASESTUDIES-03-F06 | PENDING | |
| P1-CASESTUDIES-03-F07 | PENDING | |

### Findings missed by Round A

Pending Round B.

### Level-proposal disagreements

Pending Round B.

## Not checked

- Mobile and tablet responsive viewports (only desktop `1440x900` was inspected).
- Interactive UI controls not exercised: `Mark Complete` checkbox persistence, theme toggle, and header search dialog.
- Visual pixel-by-pixel inspection of the 16 rendered Mermaid SVG diagrams (4 per page) by a human eye (checked via DOM for non-zero SVG bounding boxes, `<g>` element counts, zero syntax/parse error messages, and zero parent-container overflow).
- Whether `https://blog.twitter.com/engineering` (`https://blog.x.com/engineering`) loads after solving an interactive Cloudflare browser challenge (`HTTP 403` in both `urllib` and headless Chromium).
