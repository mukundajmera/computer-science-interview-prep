# P1-THEORY-08

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Live-page evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-08.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-THEORY-08-F01 | `/theory/networking-basics/http-https/`, `/theory/networking-basics/networking-essentials/`, `/theory/networking-basics/rest-api-design/`, `/theory/networking-basics/tcp-udp-and-congestion-control/`, `/theory/networking-basics/websockets/`, `/theory/oop-principles/composition-vs-inheritance/`, `/theory/oop-principles/dry-kiss-yagni/` | 1 | P1 | Evidence JSON `pages[].h1_count` is `2` and `pages[].h1` contains both the portal title and the Markdown lesson title on each listed article. `apps/portal/src/components/content/ContentArticlePage.tsx:65-67` emits an `<h1>` for the registry title, while `apps/portal/src/app/theory/[topicArea]/[article]/page.tsx:54-61` renders the Markdown unchanged; each source begins with its own H1 (e.g. `00-theory/networking-basics/http-https.md:1`). | Ensure each article has one H1: suppress/convert the source H1 in rendered Markdown or avoid emitting a second H1 in the article shell. Keep the visible title and heading hierarchy clear. |
| P1-THEORY-08-F02 | `/theory/oop-principles/` | 1 | P1 | Evidence JSON `pages[]` for this path has `title_tag: "System Design Prep"` and `h1: ["Oop Principles"]`. `apps/portal/src/app/layout.tsx:15-23` sets the site-wide title default; `apps/portal/src/app/theory/[topicArea]/page.tsx:17-27` renders the section heading but does not define page metadata. | Add section-page metadata so the browser/document title names “OOP Principles” (optionally followed by the site name), matching its visible H1. |
| P1-THEORY-08-F03 | `/theory/networking-basics/networking-essentials/` | 5 | P1 | Evidence JSON `pages[].prev_next_links` shows Networking Essentials follows HTTP & HTTPS. The registry sorts Markdown filenames (`apps/portal/src/content/loader.ts:89-100`) and builds the theory list in that order (`apps/portal/src/content/registry.ts:170-184`); meanwhile `00-theory/networking-basics/http-https.md:65-69,112-125,168-175` assumes TLS, TCP, and QUIC concepts that Networking Essentials introduces at `00-theory/networking-basics/networking-essentials.md:7-13`. | Put Networking Essentials before the protocol-specific lessons, then order transport/application lessons by prerequisite (at minimum, introduce the networking overview before HTTP/HTTPS). Replace filename sorting as the reading-order policy if needed. |
| P1-THEORY-08-F04 | `/theory/oop-principles/composition-vs-inheritance/` | 5 | P2 | Evidence JSON `pages[].prev_next_links` shows this is the first OOP article and its next article is DRY/KISS/YAGNI. The theory registry follows sorted file order (`apps/portal/src/content/registry.ts:170-184`; `apps/portal/src/content/loader.ts:89-100`). The composition lesson invokes LSP and Strategy concepts (`00-theory/oop-principles/composition-vs-inheritance.md:380-400,458-481`), while the section also contains Encapsulation & Abstraction, a more foundational OOP topic. | Order the OOP reading list by prerequisites rather than filename; place Encapsulation & Abstraction before Composition vs Inheritance, then continue to the more applied design heuristics/principles. |
| P1-THEORY-08-F05 | `/theory/networking-basics/http-https/`, `/theory/networking-basics/networking-essentials/`, `/theory/networking-basics/rest-api-design/`, `/theory/networking-basics/tcp-udp-and-congestion-control/`, `/theory/networking-basics/websockets/`, `/theory/oop-principles/composition-vs-inheritance/`, `/theory/oop-principles/dry-kiss-yagni/` | 4 | P1 | Evidence JSON `pages[].level_badges_shown` is `beginner` on each article. `apps/portal/src/content/registry.ts:175-184` hardcodes every theory article to `difficulty: "beginner"`. The pages combine concepts and interview trade-offs: e.g. Networking Essentials discusses latency, failure handling, and SLOs (`00-theory/networking-basics/networking-essentials.md:29-45`); TCP/UDP covers transport, congestion, and QUIC (`00-theory/networking-basics/tcp-udp-and-congestion-control.md:7-16,52-77`); Composition vs Inheritance discusses LSP and Strategy (`00-theory/oop-principles/composition-vs-inheritance.md:380-400,458-474`). | Assign per-lesson levels rather than a uniform beginner default; use the proposed levels below, with a short prerequisite cue where appropriate. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/theory/networking-basics/http-https/` | beginner | intermediate | Combines HTTP semantics, TLS 1.3, HTTP/1.1–3 trade-offs, interview scenarios, and client implementations; this is beyond a one-idea introductory page. |
| `/theory/networking-basics/networking-essentials/` | beginner | intermediate | Requires applying latency, protocol selection, regional routing, and failure-handling trade-offs in interview scenarios. |
| `/theory/networking-basics/rest-api-design/` | beginner | intermediate | Compares API styles and combines resource modeling, idempotency, pagination, versioning, and security decisions. |
| `/theory/networking-basics/tcp-udp-and-congestion-control/` | beginner | intermediate | Combines multiple transport protocols with reliability, flow/congestion control, QUIC, and interview trade-offs. |
| `/theory/networking-basics/websockets/` | beginner | intermediate | Moves from handshake/framing to transport alternatives, security, and horizontally scaled stateful connections with a pub/sub tier. |
| `/theory/oop-principles/` | section index (four child badges show beginner) | N/A — not a lesson unit | This page is a navigation list, not a standalone lesson to which the unit-level rubric applies. |
| `/theory/oop-principles/composition-vs-inheritance/` | beginner | intermediate | Compares design alternatives and applies LSP, delegation, Strategy, and an interview decision framework. |
| `/theory/oop-principles/dry-kiss-yagni/` | beginner | intermediate | Combines three heuristics and their trade-offs, including the distinction between useful DRY and premature abstraction. |

## Not checked

- Round A used the supplied rendered Playwright crawl as the live-page observation; I did not perform a separate browser crawl. All eight supplied page records report HTTP 200 and no load errors.
- No Round B or Round C verification was performed in this round. Those rounds remain pending.
- The supplied link-check evidence reports no broken/blocked links for these pages and no external links (`link_counts.external: 0`); no 403/429 links were reported. I did not independently re-request targets.
