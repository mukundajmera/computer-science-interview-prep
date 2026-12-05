# P1-LLD-03 — Round A findings

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Live-page evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-LLD-03.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-LLD-03-F01 | All eight pages in this task | 1 | P1 | The evidence records `h1_count: 8` for each page. The route renders the project title as an `<h1>` (`apps/portal/src/components/content/ContentArticlePage.tsx:63-67`), while it separately renders Markdown HTML without heading-level adjustment (`apps/portal/src/components/content/ContentArticlePage.tsx:30-41`; `apps/portal/src/components/content/MarkdownRenderer.tsx:7-11`). For example, source docs begin with `#` (`02-lld-projects/event-bus-pubsub-broker/PROBLEM.md:1`, `02-lld-projects/file-system/PROBLEM.md:1`). | Normalize Markdown heading levels for article rendering so the project title remains the only page-level H1 and document headings are nested below it. |
| P1-LLD-03-F02 | Eight-page sequence: Event Bus Pubsub Broker, File System, Finite State Machine, Food Delivery Platform, Food Delivery System, Hotel Management System, Hotel Reservation, In Memory Event Bus | 5 | P1 | Evidence `prev_next_links` shows the order (e.g. Event Bus Pubsub Broker → File System → Finite State Machine → Food Delivery Platform; Hotel Reservation → In Memory Event Bus). Registry discovery preserves sorted directory order (`apps/portal/src/content/registry.ts:214-224`; `apps/portal/src/content/loader.ts:75-87`), and `PrevNext` uses that registry order (`apps/portal/src/components/content/PrevNext.tsx:22-26, 50-64`). The content itself identifies prerequisite relationships: event-bus-pubsub-broker distinguishes itself from in-memory-event-bus (`02-lld-projects/event-bus-pubsub-broker/CODE-WALKTHROUGH.md:5`), while FSM transition/state knowledge is used in food-delivery-platform (`02-lld-projects/food-delivery-platform/PROBLEM.md:17-21`). | Use an explicitly curated learner sequence rather than alphabetical neighbors: place foundational topics before dependent designs (at minimum, In Memory Event Bus before Event Bus Pubsub Broker and Finite State Machine before the food-delivery applications); keep advanced projects after intermediate practice. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/lld/event-bus-pubsub-broker/` | intermediate | advanced | Combines partitioning, consumer groups, concurrency and delivery guarantees; the rubric's senior-level signals include concurrency and failure handling. See `02-lld-projects/event-bus-pubsub-broker/DESIGN.md:34-48` and `FOLLOW-UPS.md:27-40`. |
| `/lld/file-system/` | advanced | advanced | The lesson covers thread safety, complexity, permissions, symbolic links and search trade-offs, beyond a standard warm-up. See `02-lld-projects/file-system/DESIGN.md:338-440` and `FOLLOW-UPS.md:5-29`. |
| `/lld/finite-state-machine/` | advanced | intermediate | A focused reusable state-machine design with a worked transition trace and failure/concurrency discussion, but no scale or production-depth treatment warranting advanced as the unit's baseline. See `02-lld-projects/finite-state-machine/DESIGN.md:3-31`. |
| `/lld/food-delivery-platform/` | intermediate | intermediate | A standard interview application combining state transitions, dispatch, pricing and concurrency trade-offs. See `02-lld-projects/food-delivery-platform/PROBLEM.md:17-21` and `DESIGN.md:80-103`. |
| `/lld/food-delivery-system/` | intermediate | intermediate | Combines familiar LLD patterns and concurrency, with concrete workflows and follow-up extensions; suitable for interview application after basics. See `02-lld-projects/food-delivery-system/APPROACH.md:22-43` and `DESIGN.md:170-186`. |
| `/lld/hotel-management-system/` | intermediate | intermediate | Combines room assignment, booking dates, folio/ledger integrity and concurrency, without making production scale the core exercise. See `02-lld-projects/hotel-management-system/DESIGN.md:90-116`. |
| `/lld/hotel-reservation/` | intermediate | intermediate | The design requires applying several patterns and reasoning about inventory races, overbooking and concurrency; this matches an intermediate interview problem. See `02-lld-projects/hotel-reservation/DESIGN.md:382-416, 484-515`. |
| `/lld/in-memory-event-bus/` | intermediate | intermediate | The core progresses through partitions, consumer groups, offsets, bounded queues and retries; deeper persistence/distribution are framed as follow-ups, not prerequisites to the baseline. See `02-lld-projects/in-memory-event-bus/PROBLEM.md:33-37` and `FOLLOW-UPS.md:30-71`. |

## Not checked

- Round B's independent repeat and comparison are pending; no Round B confirmations are claimed.
- I did not independently re-run the external-link requests or a browser crawl. Link and rendered-page observations above use the supplied 2026-12-05 evidence; it records no broken or blocked links, no console errors, no raw Markdown outside code, and no unrendered Mermaid for these pages.
- The evidence flags some headings as having no body, but I did not treat those as empty sections: source shows content under examples such as `Architectural Patterns Used` in `event-bus-pubsub-broker/DESIGN.md:14-31` and the L4/L5 follow-up headings in `in-memory-event-bus/FOLLOW-UPS.md:11-53`. The supplied heading signal alone is not proof of an empty rendered section.
