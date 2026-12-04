# P1-HLD-01 Findings

- Task ID: P1-HLD-01
- Round A: AGY CLI (Gemini 4 Hydrogen medium)
- Round B: Copilot CLI
- Date: 2026-12-04
- Evidence: orchestrator crawl of the live site on 2026-12-04 (static HTML); client-side rendering not observed.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-HLD-01-F01 | `/hld/` | 4 | P1 | Evidence pack `/hld/` line 9 reports `level badge shown: advanced` on the section index; `apps/portal/src/app/hld/page.tsx` does not set a page-level badge so the first project badge is picked up. | Ensure section index pages do not expose a page-level difficulty badge. |
| P1-HLD-01-F02 | `/hld/` | 5 | P1 | Evidence pack `/hld/` line 17 lists all 53 projects in strict alphabetical order (`Ad Click Aggregator`, `Api Gateway`, `Bot Detection`, ...); `apps/portal/src/content/registry.ts` line 263 iterates `listDirs("04-hld-projects")` alphabetically. | Order `/hld/` by prerequisites, then level (beginner to advanced), then interview frequency. |
| P1-HLD-01-F03 | `/hld/` | 7 | P2 | Evidence pack `/hld/` line 17 shows an empty placeholder `Coming Soon Tools Coming Soon` and `Api Gateway` casing from `slugToTitle` in `apps/portal/src/content/registry.ts` line 275. | Exclude non-project helper folders (`tools`) from `hldProjects` and add an acronym override for `API Gateway`. |
| P1-HLD-01-F04 | `/hld/ad-click-aggregator/` | 1 | P1 | Evidence pack `/hld/ad-click-aggregator/` line 22 shows 9 `h1` elements on the page because `apps/portal/src/app/hld/[project]/page.tsx` renders `PageHeader` plus 8 Markdown tabs each starting with `#`. | Render a single `h1` in `PageHeader` and demote tab Markdown `#` headings to `h2`. |
| P1-HLD-01-F05 | `/hld/ad-click-aggregator/` | 5 | P1 | Evidence pack `/hld/` line 17 places this `advanced` topic first in the section solely by alphabetical order. | Move to the `advanced` group after beginner and intermediate HLD projects (`url-shortener`, `pastebin`, `chat-service`, `api-gateway`). |
| P1-HLD-01-F06 | `/hld/api-gateway/` | 1 | P1 | Evidence pack `/hld/api-gateway/` lines 35-36 show 9 `h1` elements and `title tag: Api Gateway` instead of `API Gateway`. | Render a single `h1` and fix title casing to `API Gateway`. |
| P1-HLD-01-F07 | `/hld/api-gateway/` | 2 | P1 | Evidence pack `/hld/api-gateway/` lines 42-44 show 4 GitHub links (`Architecture Diagram Source`, `architecture.mmd`); `04-hld-projects/api-gateway/DESIGN.md` line 96 links to `./diagrams/architecture.mmd` on GitHub. | Remove raw `.mmd` GitHub links where the Mermaid diagram is already embedded on the page. |
| P1-HLD-01-F08 | `/hld/api-gateway/` | 4 | P2 | `api-gateway` is missing from `DIFFICULTY` in `apps/portal/src/content/registry.ts` lines 90-116, so it gets `intermediate` only via the fallback default on line 135. | Add `"api-gateway": "intermediate"` explicitly to `DIFFICULTY` in `registry.ts`. |
| P1-HLD-01-F09 | `/hld/api-gateway/` | 5 | P1 | Evidence pack `/hld/` line 17 places it second in the section by alphabetical order. | Place in the `intermediate` group after beginner HLD projects (`url-shortener`, `pastebin`). |
| P1-HLD-01-F10 | `/hld/bot-detection-platform/` | 1 | P1 | Evidence pack `/hld/bot-detection-platform/` line 50 shows 9 `h1` elements. | Render a single `h1` in `PageHeader` and demote tab Markdown `#` headings to `h2`. |
| P1-HLD-01-F11 | `/hld/bot-detection-platform/` | 2 | P1 | Evidence pack `/hld/bot-detection-platform/` lines 56-58 show 2 GitHub links (`Architecture Diagram`, `architecture.mmd`) from `04-hld-projects/bot-detection-platform/DESIGN.md` line 50. | Remove the `.mmd` GitHub link since the Mermaid diagram is already embedded on the page. |
| P1-HLD-01-F12 | `/hld/bot-detection-platform/` | 5 | P1 | Evidence pack `/hld/` line 17 places it fourth by alphabetical order and alongside near-duplicate `bot-detection`. | Order in the `advanced` group after `api-gateway` and `rate-limiter-hld`, and clarify or merge overlap with `bot-detection`. |
| P1-HLD-01-F13 | `/hld/bot-detection/` | 1 | P1 | Evidence pack `/hld/bot-detection/` line 64 shows 9 `h1` elements. | Render a single `h1` in `PageHeader` and demote tab Markdown `#` headings to `h2`. |
| P1-HLD-01-F14 | `/hld/bot-detection/` | 4 | P1 | Evidence pack `/hld/bot-detection/` line 65 shows `intermediate` (default fallback in `registry.ts`), but `04-hld-projects/bot-detection/PROBLEM.md` and `DESIGN.md` cover 500M+ DAU, 52K peak QPS, <5 ms fail-open inline scoring, async ML, adversarial drift, and 4 site prerequisites. | Set `"bot-detection": "advanced"` in `DIFFICULTY` in `registry.ts` (or consolidate with `bot-detection-platform`). |
| P1-HLD-01-F15 | `/hld/bot-detection/` | 5 | P1 | Evidence pack `/hld/` line 17 places it third by alphabetical order before `bot-detection-platform`. | Move to the `advanced` group after intermediate prerequisites (`rate-limiter-hld`, `api-gateway`). |
| P1-HLD-01-F16 | `/hld/brokerage-platform/` | 1 | P1 | Evidence pack `/hld/brokerage-platform/` line 78 shows 9 `h1` elements. | Render a single `h1` in `PageHeader` and demote tab Markdown `#` headings to `h2`. |
| P1-HLD-01-F17 | `/hld/brokerage-platform/` | 5 | P1 | Evidence pack `/hld/` line 17 places it fifth by alphabetical order. | Place in the `advanced` group after `payment-system-hld` and `digital-wallet`. |
| P1-HLD-01-F18 | `/hld/chat-service/` | 1 | P1 | Evidence pack `/hld/chat-service/` line 92 shows 9 `h1` elements. | Render a single `h1` in `PageHeader` and demote tab Markdown `#` headings to `h2`. |
| P1-HLD-01-F19 | `/hld/chat-service/` | 2 | P1 | Evidence pack `/hld/chat-service/` lines 98-100 show 1 GitHub link (`case study`); `04-hld-projects/chat-service/PROBLEM.md` line 7 links to `../../case-studies/whatsapp-messaging/README.md` instead of the portal page. | Point the `case study` link to the portal route `/case-studies/whatsapp-messaging/`. |
| P1-HLD-01-F20 | `/hld/chat-service/` | 5 | P1 | Evidence pack `/hld/` line 17 places it sixth by alphabetical order. | Place in the `intermediate` group after `url-shortener`, `pastebin`, and `notification-system`. |
| P1-HLD-01-F21 | `/hld/collaborative-doc-editor/` | 1 | P1 | Evidence pack `/hld/collaborative-doc-editor/` line 106 shows 9 `h1` elements. | Render a single `h1` in `PageHeader` and demote tab Markdown `#` headings to `h2`. |
| P1-HLD-01-F22 | `/hld/collaborative-doc-editor/` | 5 | P1 | Evidence pack `/hld/` line 17 places it seventh by alphabetical order. | Place in the `advanced` group after real-time intermediate projects such as `chat-service`. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/hld/` | advanced | none (section index) | Section index page listing beginner, intermediate, and advanced projects; it should not carry a single lesson level. |
| `/hld/ad-click-aggregator/` | advanced | advanced | Covers 2M events/s peak scale, event-time watermarks, late-event corrections, idempotent dedupe, and 3+ site prerequisites. |
| `/hld/api-gateway/` | intermediate | intermediate | Standard interview problem combining routing, token-bucket rate limiting, JWT/mTLS, and circuit breaking with clear trade-offs. |
| `/hld/bot-detection-platform/` | advanced | advanced | Covers 500M DAU, dual-lane supervised and anomaly scoring, confidence-aware remediation, investigator queues, and canary rollbacks. |
| `/hld/bot-detection/` | intermediate | advanced | Assumes 500M+ DAU, <5 ms fail-open inline path, async ML pipeline, adversarial drift, and 4 site prerequisites. |
| `/hld/brokerage-platform/` | advanced | advanced | Covers 2M ticks/s market data fanout, strong order-state consistency, exchange reconciliation, double-entry ledger, and regulatory constraints. |
| `/hld/chat-service/` | intermediate | intermediate | Standard interview problem combining WebSockets, queues, fan-out trade-offs, offline replay, and presence. |
| `/hld/collaborative-doc-editor/` | advanced | advanced | Covers 10M concurrent WebSockets, OT/CRDT convergence under concurrent edits, snapshot plus op-log replay, and session scaling. |

## Round B

### Round A findings

| Round A ID | Verdict | Note |
|---|---|---|
| P1-HLD-01-F01 | CONFIRMED | The supplied crawl shows an `advanced` badge on `/hld/`; the rubric says a section can contain mixed levels. The visible mismatch is confirmed; I did not inspect the cited portal implementation to verify its cause. |
| P1-HLD-01-F02 | CONFIRMED | The supplied catalog excerpt is alphabetical and mixes levels, contrary to the rubric's prerequisite-first ordering guidance. |
| P1-HLD-01-F03 | CONFIRMED | The crawl excerpt visibly includes `Coming Soon Tools Coming Soon` and `Api Gateway`. I did not independently verify the cited `slugToTitle` implementation detail. |
| P1-HLD-01-F04 | CONFIRMED | The crawl reports 9 H1 elements. I assess this as P2 polish rather than P1; the cited component implementation was not independently inspected. |
| P1-HLD-01-F05 | CONFIRMED | Ad Click Aggregator appears first in the alphabetical catalog despite its advanced level. |
| P1-HLD-01-F06 | CONFIRMED | The crawl reports the title tag `Api Gateway` and multiple H1s. I did not inspect the cited implementation detail. |
| P1-HLD-01-F07 | NOT REPRODUCIBLE | The crawl reports the source-diagram links and no dead/failing links. A link to a diagram source does not establish that the lesson sends readers to GitHub for half its material; client-side diagram rendering was not independently checked. |
| P1-HLD-01-F08 | NOT REPRODUCIBLE | The crawl confirms the visible `intermediate` badge, but does not support a need to add an explicit difficulty-map entry. The source content supports `advanced` instead; see the level disagreement and new finding below. |
| P1-HLD-01-F09 | CONFIRMED | API Gateway appears second in the alphabetical catalog. |
| P1-HLD-01-F10 | CONFIRMED | The crawl reports 9 H1 elements on the page. |
| P1-HLD-01-F11 | NOT REPRODUCIBLE | The crawl reports the architecture-source links and no dead/failing links. The evidence does not establish that the diagram source link makes the lesson incomplete or otherwise fails the stated checks; client-side diagram rendering was not independently checked. |
| P1-HLD-01-F12 | CONFIRMED | Bot Detection Platform appears fourth in the alphabetical catalog beside the baseline Bot Detection entry. |
| P1-HLD-01-F13 | CONFIRMED | The crawl reports 9 H1 elements on the page. |
| P1-HLD-01-F14 | CONFIRMED | The crawl shows the `intermediate` badge; the supplied source evidence describes 500M+ DAU, a sub-5ms inline path, async ML, adversarial drift, and several prerequisites, supporting the proposed advanced level. |
| P1-HLD-01-F15 | CONFIRMED | Bot Detection appears third in the alphabetical catalog, before Bot Detection Platform. |
| P1-HLD-01-F16 | CONFIRMED | The crawl reports 9 H1 elements on the page. |
| P1-HLD-01-F17 | CONFIRMED | Brokerage Platform appears fifth in the alphabetical catalog. |
| P1-HLD-01-F18 | CONFIRMED | The crawl reports 9 H1 elements on the page. |
| P1-HLD-01-F19 | NOT REPRODUCIBLE | The crawl shows one `case study` GitHub link and reports no dead/failing links. It does not establish that the target is wrong or that the reader must leave the page for half the lesson; I did not independently click or inspect the target. |
| P1-HLD-01-F20 | CONFIRMED | Chat Service appears sixth in the alphabetical catalog. |
| P1-HLD-01-F21 | CONFIRMED | The crawl reports 9 H1 elements on the page. |
| P1-HLD-01-F22 | CONFIRMED | Collaborative Doc Editor appears seventh in the alphabetical catalog. |

### Findings missed by Round A

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-HLD-01-B01 | `/hld/ad-click-aggregator/` | 2 | P1 | The task lists 8,946 source words while the crawl reports 469 article words (8,477 fewer). The page's reported article text does not contain the full source lesson. | Make the complete lesson readable on the page; identify any intentionally collapsed or client-loaded sections and ensure they are available without leaving for GitHub. |
| P1-HLD-01-B02 | `/hld/api-gateway/` | 2 | P1 | The task lists 6,275 source words while the crawl reports 436 article words (5,839 fewer). | Make the complete lesson readable on the page; identify any intentionally collapsed or client-loaded sections and ensure they are available without leaving for GitHub. |
| P1-HLD-01-B03 | `/hld/api-gateway/` | 4 | P1 | The visible badge is `intermediate`, while the source design and strong-answer outline cover 100k peak QPS, distributed rate limiting, auth, circuit breaking, outage behavior, and production trade-offs. | Set the level to advanced. |
| P1-HLD-01-B04 | `/hld/bot-detection-platform/` | 2 | P1 | The task lists 5,068 source words while the crawl reports 391 article words (4,677 fewer). | Make the complete lesson readable on the page; identify any intentionally collapsed or client-loaded sections and ensure they are available without leaving for GitHub. |
| P1-HLD-01-B05 | `/hld/bot-detection/` | 2 | P1 | The task lists 9,439 source words while the crawl reports 392 article words (9,047 fewer). | Make the complete lesson readable on the page; identify any intentionally collapsed or client-loaded sections and ensure they are available without leaving for GitHub. |
| P1-HLD-01-B06 | `/hld/bot-detection/` | 4 | P1 | The visible badge is `intermediate`, while the source describes 500M DAU, 52k peak QPS, a sub-5ms inline budget, fallback paths, adversarial drift, and false-positive trade-offs. | Keep the level advanced, as proposed in Round A. |
| P1-HLD-01-B07 | `/hld/brokerage-platform/` | 2 | P1 | The task lists 6,730 source words while the crawl reports 417 article words (6,313 fewer). | Make the complete lesson readable on the page; identify any intentionally collapsed or client-loaded sections and ensure they are available without leaving for GitHub. |
| P1-HLD-01-B08 | `/hld/chat-service/` | 2 | P1 | The task lists 7,936 source words while the crawl reports 392 article words (7,544 fewer). | Make the complete lesson readable on the page; identify any intentionally collapsed or client-loaded sections and ensure they are available without leaving for GitHub. |
| P1-HLD-01-B09 | `/hld/chat-service/` | 4 | P1 | The visible badge is `intermediate`, while the source describes 500M DAU, 100k+ messages/s, 10M+ concurrent sessions, ordering, durable replay, reconnects, and multi-device consistency. | Set the level to advanced. |
| P1-HLD-01-B10 | `/hld/collaborative-doc-editor/` | 2 | P1 | The task lists 7,301 source words while the crawl reports 395 article words (6,906 fewer). | Make the complete lesson readable on the page; identify any intentionally collapsed or client-loaded sections and ensure they are available without leaving for GitHub. |

### Level-proposal disagreements

| Page | Round A proposal | Round B proposal | Reason |
|---|---|---|---|
| `/hld/api-gateway/` | intermediate | advanced | The source pack has production-scale throughput, distributed state, multiple failure modes, and explicit trade-offs; the visible badge is addressed by B03. |
| `/hld/chat-service/` | intermediate | advanced | The source pack combines very large scale with ordering, durability, reconnect recovery, and multi-device consistency; the visible badge is addressed by B09. |

## Not checked

- Client-side Mermaid diagram rendering on all 7 project pages (static HTML crawl only; client-side JS not executed).
- Desktop-width visual layout, responsive CSS, and interactive tab switching across the 8 tabs on each project page.
- Client-side search dialog and live browser navigation of previous/next links.

## Round C

Orchestrator (Claude) re-check on 2026-12-05: live re-fetch of sampled pages compared with the crawl used by rounds A and B.

| Page | Status now | h1 count now / crawl | Words now / crawl | Result |
|---|---|---|---|---|
| `/hld/` | 200 | 1 / 1 | 203 / 203 | matches crawl |
| `/hld/api-gateway/` | 200 | 9 / 9 | 436 / 436 | matches crawl |
| `/hld/bot-detection/` | 200 | 9 / 9 | 392 / 392 | matches crawl |

P0 rows re-checked: 0.
- none
