# P1-CASESTUDIES-01 Findings

- Task ID: P1-CASESTUDIES-01
- Round A: AGY CLI (Gemini 4 Hydrogen medium)
- Round B: Copilot CLI
- Date: 2026-12-04
- Evidence: orchestrator crawl of the live site on 2026-12-04 (static HTML); client-side rendering not observed.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-CASESTUDIES-01-F01 | `/case-studies/` | 1 | P2 | Evidence pack line 7: title tag is generic `System Design Prep`. | Set a page-specific `<title>` such as `Case Studies - System Design Prep`. |
| P1-CASESTUDIES-01-F02 | `/case-studies/` | 2 | P2 | Evidence pack line 10: `article words: 73`. Source `case-studies/README.md` lines 6-148 has the Pack-to-Case-Study Matrix, Learning Path, and Case Study Structure, which are omitted on the portal index. | Surface the learning path and study guide summary on `/case-studies/` instead of only a flat card grid. |
| P1-CASESTUDIES-01-F03 | `/case-studies/` | 4 | P1 | Evidence pack line 9: `level badge shown: advanced` on the section index, while `case-studies/README.md` lines 88-109 group case studies into beginner, intermediate, and advanced tiers. | Remove the single `advanced` badge from the section index or label it as mixed levels. |
| P1-CASESTUDIES-01-F04 | `/case-studies/` | 5 | P1 | Evidence pack line 17 and `apps/portal/src/content/registry.ts` line 374: all 19 items are sorted alphabetically (`Airbnb Search`, `Amazon Orders`, `Chatgpt Inference`, `Diagrams`, ...), ignoring `case-studies/README.md` lines 86-110 learning order. | Order case studies by prerequisites, level, and interview frequency; put foundational feed/messaging/streaming studies before distributed transactions and GenAI agents. |
| P1-CASESTUDIES-01-F05 | `/case-studies/` | 7 | P1 | Evidence pack line 17: lists `Diagrams advanced` as a case study card even though `case-studies/diagrams/` is an asset folder with no `README.md`. | Exclude `case-studies/diagrams/` from the case-studies registry in `apps/portal/src/content/registry.ts`. |
| P1-CASESTUDIES-01-F06 | `/case-studies/airbnb-search/` | 1 | P1 | Evidence pack line 22: two `h1` elements: `['Airbnb Search', 'Airbnb Search & Booking Architecture']`. | Render only one `h1` per page (suppress the duplicate Markdown `#` heading or demote `PageHeader`). |
| P1-CASESTUDIES-01-F07 | `/case-studies/airbnb-search/` | 3 | P1 | Evidence pack line 29: 7 external Medium links returned HTTP 403 (`Chronon: Airbnb's ML Feature Platform`, `Elasticsearch at Airbnb`, `Dynamic Pricing at Airbnb`, `Scaling Airbnb's Microservices`, `Data Infrastructure at Airbnb`). | Verify whether these URLs work in a real browser or replace blocked Medium links with archived/official engineering sources. |
| P1-CASESTUDIES-01-F08 | `/case-studies/airbnb-search/` | 5 | P1 | Evidence pack line 17: sits first (index 1 of 19) due to alphabetical sorting. | Move after `uber-realtime` (geospatial matching prerequisite) and before `amazon-orders`. |
| P1-CASESTUDIES-01-F09 | `/case-studies/amazon-orders/` | 1 | P1 | Evidence pack line 36: two `h1` elements: `['Amazon Orders', 'Amazon Order Processing Architecture']`. | Render only one `h1` per page. |
| P1-CASESTUDIES-01-F10 | `/case-studies/amazon-orders/` | 3 | P1 | Evidence pack line 43 and `case-studies/amazon-orders/README.md` line 482: `How Amazon Handles Peak Traffic` -> `https://aws.amazon.com/solutions/case-studies/amazon-retail/` returned HTTP 404. | Replace or remove the dead `aws.amazon.com/solutions/case-studies/amazon-retail/` link. |
| P1-CASESTUDIES-01-F11 | `/case-studies/amazon-orders/` | 5 | P1 | Evidence pack line 17: sits second (index 2 of 19) due to alphabetical sorting. | Move after `airbnb-search` and before `stripe-ledger-engine` in the advanced tier. |
| P1-CASESTUDIES-01-F12 | `/case-studies/chatgpt-inference/` | 1 | P1 | Evidence pack lines 49-50: two `h1` elements (`['Chatgpt Inference', 'ChatGPT Inference And Enterprise Agent Architecture']`), and title/first `h1` use wrong casing `Chatgpt`. | Render only one `h1` per page and fix acronym casing to `ChatGPT`. |
| P1-CASESTUDIES-01-F13 | `/case-studies/chatgpt-inference/` | 5 | P1 | Evidence pack line 17: sits third (index 3 of 19) due to alphabetical sorting. | Move to the advanced GenAI track near the end of the section, after core HLD/GenAI prerequisites and before `github-copilot`. |
| P1-CASESTUDIES-01-F14 | `/case-studies/diagrams/` | 1 | P1 | Evidence pack lines 66 and 73: `article words: 11`, body is `Content coming soon.`; `case-studies/diagrams/` has no `README.md`. | Remove `/case-studies/diagrams/` as a case study route by filtering non-lesson asset directories in `registry.ts`. |
| P1-CASESTUDIES-01-F15 | `/case-studies/diagrams/` | 2 | P1 | Evidence pack line 73: `Content coming soon.` with no lesson content. | Same as P1-CASESTUDIES-01-F14: remove this stub route from case studies. |
| P1-CASESTUDIES-01-F16 | `/case-studies/diagrams/` | 4 | P1 | Evidence pack line 65: `level badge shown: advanced` on an 11-word stub page. | Remove the route or do not assign a difficulty level to a non-lesson directory. |
| P1-CASESTUDIES-01-F17 | `/case-studies/diagrams/` | 6 | P1 | Evidence pack line 69: `previous/next nav: False`; reader cannot move to adjacent pages without going back to the index. | Remove the stub route; if kept, add previous/next navigation. |
| P1-CASESTUDIES-01-F18 | `/case-studies/diagrams/` | 7 | P1 | Evidence pack line 73: empty placeholder page (`Content coming soon.`) in the live curriculum. | Remove the stub page from the published site. |
| P1-CASESTUDIES-01-F19 | `/case-studies/discord-messaging-storage/` | 1 | P1 | Evidence pack line 78: two `h1` elements: `['Discord Messaging Storage', 'Discord Message Storage Case Study']`. | Render only one `h1` per page. |
| P1-CASESTUDIES-01-F20 | `/case-studies/discord-messaging-storage/` | 5 | P1 | Evidence pack line 17: sits fifth (index 5 of 19) due to alphabetical sorting. | Place after `whatsapp-messaging` (contrasting persistent vs ephemeral chat storage) and before `google-spanner-truetime`. |
| P1-CASESTUDIES-01-F21 | `/case-studies/github-copilot/` | 1 | P1 | Evidence pack lines 91-92: two `h1` elements (`['Github Copilot', 'GitHub Copilot Code-Assist And Coding-Agent Architecture']`), and title/first `h1` use wrong casing `Github`. | Render only one `h1` per page and fix brand casing to `GitHub`. |
| P1-CASESTUDIES-01-F22 | `/case-studies/github-copilot/` | 5 | P1 | Evidence pack line 17: sits sixth (index 6 of 19) due to alphabetical sorting. | Place at the end of the advanced GenAI track, after `chatgpt-inference`. |
| P1-CASESTUDIES-01-F23 | `/case-studies/google-spanner-truetime/` | 1 | P1 | Evidence pack lines 105-106: two `h1` elements (`['Google Spanner Truetime', 'Google Spanner & TrueTime Case Study']`), and title/first `h1` use wrong casing `Truetime`. | Render only one `h1` per page and fix casing to `TrueTime`. |
| P1-CASESTUDIES-01-F24 | `/case-studies/google-spanner-truetime/` | 2 | P1 | `case-studies/google-spanner-truetime/README.md` line 115 has plain text `(See architecture diagram in diagrams/architecture.mmd)` and evidence line 110 shows `mermaid code blocks: 0`. The architecture diagram is missing from the page. | Inline the Mermaid diagram from `diagrams/architecture.mmd` into `case-studies/google-spanner-truetime/README.md`. |
| P1-CASESTUDIES-01-F25 | `/case-studies/google-spanner-truetime/` | 5 | P1 | Evidence pack line 17: sits seventh (index 7 of 19) due to alphabetical sorting. | Place late in the advanced distributed-systems track, after `amazon-orders` and `discord-messaging-storage`. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/case-studies/` | advanced | none (section index) | Section index lists beginner, intermediate, and advanced case studies (`case-studies/README.md` lines 88-109); a single `advanced` badge is misleading. |
| `/case-studies/airbnb-search/` | advanced | advanced | Covers 7M+ listing scale, S2 geospatial search, Chronon ML feature serving, concurrent booking locks, and production incidents. |
| `/case-studies/amazon-orders/` | advanced | advanced | Covers 12M+ daily orders, distributed inventory transactions, Dynamo eventual consistency, and Prime Day failure modes. |
| `/case-studies/chatgpt-inference/` | advanced | advanced | Covers multi-tenant isolation, prefill/decode disaggregation, KV-cache preemption, continuous batching, and agent tool orchestration. |
| `/case-studies/diagrams/` | advanced | remove (not a lesson) | Empty 11-word stub for an asset directory (`Content coming soon.`); not a case study. |
| `/case-studies/discord-messaging-storage/` | advanced | advanced | Covers trillion-message scale, hot-partition skew, JVM GC tail latency, Rust request coalescing, and live Cassandra-to-ScyllaDB migration. |
| `/case-studies/github-copilot/` | advanced | advanced | Covers strict completion latency budgets, request cancellation, prompt packing, multi-model routing, and sandboxed cloud coding agents. |
| `/case-studies/google-spanner-truetime/` | advanced | advanced | Covers external consistency, TrueTime bounded clock uncertainty, Commit Wait, 2PC over Paxos groups, and lock-free MVCC reads. |

## Round B

| Round A ID | Verdict | Note |
|---|---|---|
| P1-CASESTUDIES-01-F01 | NOT REPRODUCIBLE | The generic title tag is shown in the crawl, but the page has one clear H1, `📊 Case Studies`; a generic browser-tab title alone does not establish a RENDERS failure. |
| P1-CASESTUDIES-01-F02 | NOT REPRODUCIBLE | The supplied crawl shows a case-study index with linked cards, not a truncated lesson. The omitted README learning path/matrix is navigation guidance, not evidence that half of a lesson is missing. |
| P1-CASESTUDIES-01-F03 | CONFIRMED | The index itself is a mixed-level directory, while the crawl labels the section `advanced`; the README explicitly classifies studies across three levels. |
| P1-CASESTUDIES-01-F04 | CONFIRMED | The crawl lists the studies alphabetically, while the README's learning path orders foundational studies before advanced studies. |
| P1-CASESTUDIES-01-F05 | CONFIRMED | The crawl lists a `Diagrams` card as an advanced study; the route contains only `Content coming soon.` |
| P1-CASESTUDIES-01-F06 | CONFIRMED | The crawl reports two H1s on Airbnb Search. |
| P1-CASESTUDIES-01-F07 | NOT REPRODUCIBLE | The crawler's 403 responses do not establish that the Medium links are dead; I could not verify them in a browser. |
| P1-CASESTUDIES-01-F08 | CONFIRMED | The index places Airbnb first alphabetically; the README learning path places it after Uber and before Amazon. |
| P1-CASESTUDIES-01-F09 | CONFIRMED | The crawl reports two H1s on Amazon Orders. |
| P1-CASESTUDIES-01-F10 | CONFIRMED | The crawl reports the `How Amazon Handles Peak Traffic` target returning 404. |
| P1-CASESTUDIES-01-F11 | CONFIRMED | The index places Amazon second alphabetically; the README learning path puts it in the advanced sequence after Airbnb and before Stripe. |
| P1-CASESTUDIES-01-F12 | CONFIRMED | The crawl reports two H1s and the displayed `Chatgpt` casing. |
| P1-CASESTUDIES-01-F13 | CONFIRMED | The index places ChatGPT third alphabetically, ahead of the foundational studies; the README learning path places it near the end of the advanced sequence. |
| P1-CASESTUDIES-01-F14 | NOT REPRODUCIBLE | The crawl reports HTTP 200, one H1 (`Diagrams`), and no raw Markdown. The placeholder is a completeness/tone issue, not a rendering failure. |
| P1-CASESTUDIES-01-F15 | CONFIRMED | The page's only article content is `Content coming soon.` |
| P1-CASESTUDIES-01-F16 | CONFIRMED | The placeholder page is labeled `advanced` despite having no lesson content. |
| P1-CASESTUDIES-01-F17 | CONFIRMED | The crawl reports no previous/next navigation on the placeholder page. |
| P1-CASESTUDIES-01-F18 | CONFIRMED | The page consists only of a placeholder, not interview-prep material. |
| P1-CASESTUDIES-01-F19 | CONFIRMED | The crawl reports two H1s on Discord Messaging Storage. |
| P1-CASESTUDIES-01-F20 | CONFIRMED | The index places Discord fifth alphabetically; the README's learning path does not use this alphabetical order and puts foundational messaging studies before advanced material. |
| P1-CASESTUDIES-01-F21 | CONFIRMED | The crawl reports two H1s and the displayed `Github` casing. |
| P1-CASESTUDIES-01-F22 | CONFIRMED | The index places GitHub Copilot sixth alphabetically; the README learning path puts it at the end of the advanced sequence. |
| P1-CASESTUDIES-01-F23 | CONFIRMED | The crawl reports two H1s and the displayed `Truetime` casing. |
| P1-CASESTUDIES-01-F24 | CONFIRMED | The page source refers to the architecture diagram as plain text; the diagram source exists, but the crawl reports no Mermaid block on the page. |
| P1-CASESTUDIES-01-F25 | CONFIRMED | The index places Spanner seventh alphabetically; the README learning path places it late in the advanced distributed-systems sequence. |

### Findings missed by Round A

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-CASESTUDIES-01-B01 | `/case-studies/` | 4 | P1 | The supplied crawl shows all case-study cards labeled `advanced`, including studies categorized as beginner/intermediate in `case-studies/README.md`. F03 identifies the section-level badge, but not the inaccurate level badges on every card. | Show each study's actual level, or omit the card-level badge where no level is assigned. |

### Level-proposal disagreements

None. The audited lesson pages fit `advanced`; the index is mixed-level and the `Diagrams` route is not a lesson.

## Not checked

- Client-side rendering of Mermaid diagrams (8 blocks each on `airbnb-search`, `amazon-orders`, `chatgpt-inference`, `github-copilot`): not visible in static HTML crawl.
- Client-side rendering of LaTeX math expressions on `google-spanner-truetime` (such as `$T1$`, `$earliest \le t_{abs} \le latest$`): not verifiable from static HTML text excerpt.
- Desktop layout, responsive styling, and interactive search dialog: not checked because only static HTML crawl data was provided.
- Whether the 7 Medium links on `airbnb-search` (HTTP 403 in the crawler) load in an interactive browser session.

## Round C

Orchestrator (Claude) re-check on 2026-12-05: live re-fetch of sampled pages compared with the crawl used by rounds A and B.

| Page | Status now | h1 count now / crawl | Words now / crawl | Result |
|---|---|---|---|---|
| `/case-studies/` | 200 | 1 / 1 | 73 / 73 | matches crawl |
| `/case-studies/amazon-orders/` | 200 | 2 / 2 | 2064 / 2064 | matches crawl |
| `/case-studies/diagrams/` | 200 | 1 / 1 | 11 / 11 | matches crawl |

P0 rows re-checked: 0.
- none
