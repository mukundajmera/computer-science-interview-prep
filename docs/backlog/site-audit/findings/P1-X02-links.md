# P1-X02 Live-site link crawl

Task id: P1-X02

Round A: Copilot CLI

Round B: AGY CLI (Gemini 4 Hydrogen medium)

Date: 2026-12-04

Evidence: orchestrator crawl of the live site on 2026-12-04 (static HTML); client-side rendering not observed.

## Findings

| ID | Page or unit | Severity | Evidence | Recommended fix |
|---|---|---|---|---|
| P1-X02-F01 | `/case-studies/amazon-orders/` | P1 | Extra evidence reports 404 for `https://aws.amazon.com/solutions/case-studies/amazon-retail/`; source: `case-studies/amazon-orders/README.md:424` and `:482`. | Replace the dead source link or remove it if no replacement exists. |
| P1-X02-F02 | `/case-studies/twitter-timeline/` | P2 | Extra evidence reports 403 for `https://blog.twitter.com/engineering`; source: `case-studies/twitter-timeline/README.md:413`. The extra evidence says 403 may be an automated-client block. | Verify in a browser, then replace or remove the link if it is unavailable. |
| P1-X02-F03 | `/case-studies/twitter-timeline/` | P2 | Extra evidence reports 403 for `https://blog.twitter.com/engineering/en_us/a/2014/building-a-distributed-log-for-twitter`; source: `case-studies/twitter-timeline/README.md:434`. The extra evidence says 403 may be an automated-client block. | Verify in a browser, then replace or remove the link if it is unavailable. |
| P1-X02-F04 | `/case-studies/twitter-timeline/` | P1 | Extra evidence reports 404 for `https://techcrunch.com/2010/09/07/justin-bieber-twitter/`; source: `case-studies/twitter-timeline/README.md:426`. | Replace the dead source link or remove it if no replacement exists. |
| P1-X02-F05 | `/case-studies/twitter-timeline/` | P1 | Extra evidence reports 404 for `https://www.infoq.com/articles/twitter-heron/`; source: `case-studies/twitter-timeline/README.md:416`. | Replace the dead source link or remove it if no replacement exists. |
| P1-X02-F06 | `/hld-concepts/mysql/` | P2 | Extra evidence reports 403 for five MySQL links; sources: `03-hld-concepts/mysql/THEORY.md:207-211` and `03-hld-concepts/mysql/INTERVIEW-QA.md:149-153`. The extra evidence says 403 may be an automated-client block. | Verify all five URLs in a browser, then replace or remove URLs that are unavailable. |
| P1-X02-F07 | `/case-studies/snowflake-data-warehouse/` | P2 | Extra evidence reports 403 for `https://dl.acm.org/doi/10.1145/2882903.2903741`; source: `case-studies/snowflake-data-warehouse/README.md:303`. The source also cites an author-hosted Snowflake copy. | Verify ACM access in a browser; retain or prefer the author-hosted copy if ACM remains blocked to automated clients. |
| P1-X02-F08 | `/case-studies/uber-realtime/` | P1 | Extra evidence reports 404 for `https://eng.uber.com/h3/`; source: `case-studies/uber-realtime/README.md:435`. | Replace or remove the dead source link. |
| P1-X02-F09 | `/case-studies/uber-realtime/` | P1 | Extra evidence reports 404 for `https://eng.uber.com/intro-to-ringpop/`; source: `case-studies/uber-realtime/README.md:438`. | Replace or remove the dead source link. |
| P1-X02-F10 | `/case-studies/uber-realtime/` | P1 | Extra evidence reports 404 for `https://eng.uber.com/schemaless-part-one/`; source: `case-studies/uber-realtime/README.md:436`. | Replace or remove the dead source link. |
| P1-X02-F11 | `/case-studies/uber-realtime/` | P1 | Extra evidence reports 404 for `https://eng.uber.com/tech-talks-uber-dispatch-system/`; source: `case-studies/uber-realtime/README.md:437`. | Replace or remove the dead source link. |
| P1-X02-F12 | `/case-studies/uber-realtime/` | P1 | Extra evidence reports 404 for `https://www.infoq.com/presentations/uber-real-time-market-platform/`; source: `case-studies/uber-realtime/README.md:439`. | Replace or remove the dead source link. |
| P1-X02-F13 | `/case-studies/uber-realtime/` | P2 | Extra evidence reports 406 for `https://www.uber.com/en-AU/blog/schemaless-part-one-design/`; source: `case-studies/uber-realtime/README.md:449`. The extra evidence says 406 may be an automated-client block. | Verify in a browser, then replace or remove the link if it is unavailable. |
| P1-X02-F14 | `/case-studies/spotify-streaming/` | P1 | Extra evidence reports 404 for four Spotify engineering links; sources: `case-studies/spotify-streaming/README.md:472-477`. | Replace or remove each dead source link. |
| P1-X02-F15 | `/case-studies/spotify-streaming/` | P1 | Extra evidence reports 404 for `https://www.infoq.com/presentations/spotify-backend/`; source: `case-studies/spotify-streaming/README.md:474`. | Replace or remove the dead source link. |
| P1-X02-F16 | `/case-studies/linkedin-feed/` | P1 | Extra evidence reports 404 for three LinkedIn engineering links; sources: `case-studies/linkedin-feed/README.md:436` and `:480-482`. | Replace or remove each dead source link. |
| P1-X02-F17 | `/case-studies/instagram-feed/` | P2 | Extra evidence reports DNS/TLS/timeout for `https://instagram-engineering.com/`; source: `case-studies/instagram-feed/README.md:434`. | Verify reachability in a browser, then replace or remove the link if it remains unavailable. |
| P1-X02-F18 | `/case-studies/instagram-feed/` | P1 | Extra evidence reports 404 for `https://www.infoq.com/presentations/instagram-scale/`; source: `case-studies/instagram-feed/README.md:438`. | Replace or remove the dead source link. |
| P1-X02-F19 | `/case-studies/instagram-feed/` | P2 | Extra evidence reports DNS/TLS/timeout for `https://www.wired.com/`; source: `case-studies/instagram-feed/README.md:436`. | Verify reachability in a browser, then replace or remove the link if it remains unavailable. |
| P1-X02-F20 | `/case-studies/airbnb-search/` | P2 | Extra evidence reports 403 for six Airbnb Engineering links; source: `case-studies/airbnb-search/README.md:416`, `:424`, and `:466-471`. The extra evidence says 403 may be an automated-client block. | Verify all six URLs in a browser, then replace or remove URLs that are unavailable. |
| P1-X02-F21 | `/case-studies/netflix-streaming/` | P2 | Extra evidence reports 403 for `https://netflixtechblog.com/`; source: `case-studies/netflix-streaming/README.md:420`. The extra evidence says 403 may be an automated-client block. | Verify in a browser, then replace or remove the link if it is unavailable. |
| P1-X02-F22 | `/case-studies/netflix-streaming/` | P2 | Extra evidence reports 403 for `https://netflixtechblog.com/fault-tolerance-in-a-high-volume-distributed-system-91ab4faae74a`; source: `case-studies/netflix-streaming/README.md:450`. The extra evidence says 403 may be an automated-client block. | Verify in a browser, then replace or remove the link if it is unavailable. |
| P1-X02-F23 | `/case-studies/youtube-video/` | P2 | Extra evidence reports DNS/TLS/timeout for `https://vitess.io/docs/19.0/overview/`; source: `case-studies/youtube-video/README.md:413` and `:462`. | Verify reachability in a browser, then replace or remove the link if it remains unavailable. |
| P1-X02-F24 | `/case-studies/youtube-video/` | P1 | Extra evidence reports 404 for `https://youtube-eng.googleblog.com/2015/01/youtube-now-defaults-to-html5-video.html`; source: `case-studies/youtube-video/README.md:464`. | Replace or remove the dead source link. |
| P1-X02-F25 | `/genai/concepts/rag-architecture/` | P2 | Extra evidence reports DNS/TLS/timeout for `https://www.nist.gov/itl/ai-risk-management-framework`; source: `06-genai-systems/00-concepts/rag-architecture/README.md:363`. | Verify reachability in a browser, then replace or remove the link if it remains unavailable. |
| P1-X02-F26 | `/hld-concepts/distributed-coordination/` | P1 | Extra evidence reports 404 for `https://zookeeper.apache.org/doc/current/zookeeperProgrammers.html`; source: `03-hld-concepts/distributed-coordination/THEORY.md:79`. | Replace or remove the dead source link. |
| P1-X02-F27 | `/case-studies/whatsapp-messaging/` | P2 | Extra evidence reports DNS/TLS/timeout for `https://www.wired.com/`; source: `case-studies/whatsapp-messaging/README.md:408`. | Verify reachability in a browser, then replace or remove the link if it remains unavailable. |
| P1-X02-F28 | Live sitemap | P1 | Extra evidence states that 29 flashcard deck pages and `/start-here/` return HTTP 200 but are missing from `sitemap.xml`. | Add the omitted live pages to the sitemap; verify the 29 deck page names and `/start-here/` explicitly. |

No internal or GitHub target failures were reported: extra evidence counts 638 internal targets and 442 GitHub targets as OK. The extra evidence has no failing internal or GitHub rows.

## Not checked

- External browser verification is not included in this static evidence; 403/406 and unreachable targets remain blocked, unreachable or unverified rather than confirmed dead.
- External redirects and slow responses were not provided in the extra evidence pack.
- Client-side rendering, including Mermaid diagrams and search dialog behavior, was not observed.
- The names and source files of the 29 flashcard deck pages omitted from the sitemap were not individually listed by the evidence pack.
- The live sitemap fetch and per-page HEAD/GET crawl described in the task were not performed by this round; the orchestrator evidence and extra evidence were used.

## Round B

| Round A ID | Verdict | Note |
|---|---|---|
| P1-X02-F01 | CONFIRMED | Matches `P1-X02.extra.md` (`404`, `external dead`) and `case-studies/amazon-orders/README.md` L424, L482. |
| P1-X02-F02 | CONFIRMED | Matches `P1-X02.extra.md` (`403`, `external blocked`) and `case-studies/twitter-timeline/README.md` L413. |
| P1-X02-F03 | CONFIRMED | Matches `P1-X02.extra.md` (`403`, `external blocked`) and `case-studies/twitter-timeline/README.md` L434. |
| P1-X02-F04 | CONFIRMED | Matches `P1-X02.extra.md` (`404`, `external dead`) and `case-studies/twitter-timeline/README.md` L426. |
| P1-X02-F05 | CONFIRMED | Matches `P1-X02.extra.md` (`404`, `external dead`) and `case-studies/twitter-timeline/README.md` L416. |
| P1-X02-F06 | CONFIRMED | Matches `P1-X02.extra.md` (`403`, `external blocked` for all 5 MySQL 8.4 doc URLs) and `03-hld-concepts/mysql/THEORY.md` L207-211, `INTERVIEW-QA.md` L149-153. |
| P1-X02-F07 | CONFIRMED | Matches `P1-X02.extra.md` (`403`, `external blocked`) and `case-studies/snowflake-data-warehouse/README.md` L303 (which also lists the author-hosted Snowflake copy). |
| P1-X02-F08 | CONFIRMED | Matches `P1-X02.extra.md` (`404`, `external dead`) and `case-studies/uber-realtime/README.md` L435. |
| P1-X02-F09 | CONFIRMED | Matches `P1-X02.extra.md` (`404`, `external dead`) and `case-studies/uber-realtime/README.md` L438. |
| P1-X02-F10 | CONFIRMED | Matches `P1-X02.extra.md` (`404`, `external dead`) and `case-studies/uber-realtime/README.md` L436. |
| P1-X02-F11 | CONFIRMED | Matches `P1-X02.extra.md` (`404`, `external dead`) and `case-studies/uber-realtime/README.md` L437. |
| P1-X02-F12 | CONFIRMED | Matches `P1-X02.extra.md` (`404`, `external dead`) and `case-studies/uber-realtime/README.md` L439. |
| P1-X02-F13 | CONFIRMED | Matches `P1-X02.extra.md` (`406`, `external blocked`) and `case-studies/uber-realtime/README.md` L449. |
| P1-X02-F14 | CONFIRMED | Matches `P1-X02.extra.md` (`404`, `external dead` for 4 Spotify Engineering URLs) and `case-studies/spotify-streaming/README.md` L472-473, L476-477. |
| P1-X02-F15 | CONFIRMED | Matches `P1-X02.extra.md` (`404`, `external dead`) and `case-studies/spotify-streaming/README.md` L474. |
| P1-X02-F16 | CONFIRMED | Matches `P1-X02.extra.md` (`404`, `external dead` for 3 distinct LinkedIn Engineering URLs) and `case-studies/linkedin-feed/README.md` L436, L480-482. |
| P1-X02-F17 | CONFIRMED | Matches `P1-X02.extra.md` (`ERR:URLError`, `external unreachable`) and `case-studies/instagram-feed/README.md` L434. |
| P1-X02-F18 | CONFIRMED | Matches `P1-X02.extra.md` (`404`, `external dead`) and `case-studies/instagram-feed/README.md` L438. |
| P1-X02-F19 | CONFIRMED | Matches `P1-X02.extra.md` (`ERR:URLError`, `external unreachable`) and `case-studies/instagram-feed/README.md` L436. |
| P1-X02-F20 | CONFIRMED | Matches `P1-X02.extra.md` (`403`, `external blocked`) for 5 distinct Airbnb Engineering URLs (`case-studies/airbnb-search/README.md` L416, L424, L467-471); note that L466 (`building-services-at-airbnb-part-1-c4c1d8fa811b`) is not listed in `P1-X02.extra.md`. |
| P1-X02-F21 | CONFIRMED | Matches `P1-X02.extra.md` (`403`, `external blocked`) and `case-studies/netflix-streaming/README.md` L420. |
| P1-X02-F22 | CONFIRMED | Matches `P1-X02.extra.md` (`403`, `external blocked`) and `case-studies/netflix-streaming/README.md` L450. |
| P1-X02-F23 | CONFIRMED | Matches `P1-X02.extra.md` (`ERR:URLError`, `external unreachable`) and `case-studies/youtube-video/README.md` L413, L462. |
| P1-X02-F24 | CONFIRMED | Matches `P1-X02.extra.md` (`404`, `external dead`) and `case-studies/youtube-video/README.md` L464. |
| P1-X02-F25 | CONFIRMED | Matches `P1-X02.extra.md` (`ERR:URLError`, `external unreachable`) and `06-genai-systems/00-concepts/rag-architecture/README.md` L363. |
| P1-X02-F26 | CONFIRMED | Matches `P1-X02.extra.md` (`404`, `external dead`) and `03-hld-concepts/distributed-coordination/THEORY.md` L79 (full href includes `#ch_zkGuarantees`). |
| P1-X02-F27 | CONFIRMED | Matches `P1-X02.extra.md` (`ERR:URLError`, `external unreachable`) and `case-studies/whatsapp-messaging/README.md` L408. |
| P1-X02-F28 | CONFIRMED | Matches `P1-X02.extra.md` (29 flashcard deck pages and `/start-here/` return 200 but are missing from `sitemap.xml`), consistent with `apps/portal/src/app/sitemap.ts` L16-31 and `apps/portal/src/content/route-manifest.ts` L48-67, L203-282. |

### Missed findings

| ID | Page or unit | Severity | Evidence | Recommended fix |
|---|---|---|---|---|
| — | — | — | No additional failing links or sitemap gaps were found in `P1-X02.extra.md` beyond `P1-X02-F01`–`P1-X02-F28`. | — |

### Level-proposal disagreements

None (no level proposals apply to `P1-X02`).

## Round C

Orchestrator (Claude) re-check on 2026-12-05: live re-fetch of sampled pages compared with the crawl used by rounds A and B.

| Page | Status now | h1 count now / crawl | Words now / crawl | Result |
|---|---|---|---|---|

P0 rows re-checked: 0.
- none
