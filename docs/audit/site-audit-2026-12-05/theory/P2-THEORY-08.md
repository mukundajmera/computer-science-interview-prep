# P2-THEORY-08 Findings

- Task ID: P2-THEORY-08
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-08.md`
- Live site reachable: yes. Fetched `/theory/oop-principles/` on 2026-12-06; the page loads with the browser title "System Design Prep" (matching P1's F02 title_tag finding). All other evidence is from `main` source (commit 5cb1c550). Crawl counters such as `h1_count` and `level_badges_shown` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 5 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 5 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-THEORY-08-F01 | CONFIRMED | All seven sources begin with their own H1 at line 1 (verified): http-https.md `# HTTP & HTTPS Protocols`, networking-essentials.md `# Networking Essentials`, rest-api-design.md `# REST API Design`, tcp-udp-and-congestion-control.md `# TCP, UDP & Congestion Control`, websockets.md `# WebSockets`, composition-vs-inheritance.md `# Composition vs Inheritance`, dry-kiss-yagni.md `# DRY, KISS, and YAGNI Principles`. `ContentArticlePage.tsx:66` renders a second H1 for the registry title (verified; P1 cited 65-67). |
| P1-THEORY-08-F02 | CONFIRMED | `app/theory/[topicArea]/page.tsx` has no metadata export (verified in P2-THEORY-02); `app/layout.tsx:15-24` sets the site default title (verified). The live `/theory/oop-principles/` page loads on 2026-12-06 with title "System Design Prep" (fetched). |
| P1-THEORY-08-F03 | CONFIRMED | Reading order is sorted filenames (`loader.ts:89-99` `.sort()`, `PrevNext.tsx:22-26`, verified); `http-https.md` sorts before `networking-essentials.md` (directory listing verified). `http-https.md:65-69` covers TLS 1.3 (verified) and `networking-essentials.md:7-13` introduces the layered IP/TCP/UDP/QUIC model (verified), so the overview comes after the protocol lesson. |
| P1-THEORY-08-F04 | CONFIRMED | OOP directory sorts composition-vs-inheritance < dry-kiss-yagni < encapsulation-abstraction < solid-principles (listing verified), so composition is first and encapsulation-abstraction, the more foundational topic, comes third. `composition-vs-inheritance.md:380-382` covers the Liskov Fly example (verified). |
| P1-THEORY-08-F05 | CONFIRMED | `registry.ts:180` hard-codes theory difficulty "beginner" (P1 cited 175-184; assignment at line 180, verified). Depth verified: `networking-essentials.md:29-31` latency and throughput section, `tcp-udp-and-congestion-control.md:7-9` protocol guarantees, `composition-vs-inheritance.md:380-382` LSP violation example. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| Seven article pages (five networking-basics, two oop-principles) | P1-THEORY-08-F01 | P1 | Duplicate H1s (wrapper title + source H1). | The seven source files / `ContentArticlePage.tsx` |
| `/theory/oop-principles/` | P1-THEORY-08-F02 | P1 | Section page has the generic browser title "System Design Prep". | `app/theory/[topicArea]/page.tsx` |
| `/theory/networking-basics/networking-essentials/` | P1-THEORY-08-F03 | P1 | Reading order is filename-alphabetical: HTTP/HTTPS before the Networking Essentials overview. | `registry.ts` / `loader.ts` |
| Seven article pages | P1-THEORY-08-F05 | P1 | Beginner badges misstate depth (root cause: hard-coded default). | `registry.ts` / per-item metadata |

F04 is P2 in P1 and is not listed here.

## Level comparison

P1 proposes Intermediate for all seven articles (http-https, networking-essentials, rest-api-design, tcp-udp-and-congestion-control, websockets, composition-vs-inheritance, dry-kiss-yagni); the `/theory/oop-principles/` index is N/A. The cited content evidence exists in source (verified above). The per-page calls are rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals with that caveat. P1 gave no Beginner pick in this set, so the Intermediate call for dry-kiss-yagni (three short heuristics) is the one most worth a human look.

## Not checked

- Live-site `h1_count`, `level_badges_shown`, `prev_next_links`: from P1's crawl, not re-measured; mechanisms confirmed in source.
- Mobile viewport overflow: not measured (cannot render mobile).
- External link crawl: not repeated; P1 reported no external links on these pages.
- Reviewer-follow-up from prior rounds: none.
