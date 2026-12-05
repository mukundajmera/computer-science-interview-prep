# P1-RESOURCES-03 — Resources pages 3 of 6

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-RESOURCES-03.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-RESOURCES-03-F01 | All nine `/resources/interview-tips/*/` detail pages | 1 | P1 | Evidence JSON reports `h1_count: 2` for each detail page (for example, Capacity Planning has `h1: ["Capacity Planning And Cost", "💰 Capacity Planning & Cost Estimation Guide"]`). `apps/portal/src/app/resources/[category]/[resource]/page.tsx:46-50` renders a title `<h1>` and then the Markdown renderer; each source Markdown file starts with its own `#` heading (e.g. `resources/interview-tips/capacity-planning-and-cost.md:1`). | Avoid duplicate visible H1s: use the Markdown H1 as the page title or render it as a lower-level heading; keep a page-specific document title as well. |
| P1-RESOURCES-03-F02 | All ten listed pages | 1 | P2 | Evidence JSON reports `title_tag: "System Design Prep"` on all ten page records, rather than a title identifying the current page. | Set a page-specific document title, ideally combining the page title with the site name. |
| P1-RESOURCES-03-F03 | All nine `/resources/interview-tips/*/` detail pages | 4 | P1 | Evidence JSON has `level_badges_shown: []` for each listed detail page; the task table lists `Level now` as `-`. | Add a visible level label to each page, using the proposals below. |
| P1-RESOURCES-03-F04 | `/resources/interview-tips/` list (all nine listed pages) | 5 | P1 | `apps/portal/src/content/loader.ts:96-100` sorts Markdown filenames alphabetically; `apps/portal/src/content/resources.ts:82-99` preserves that order when creating entries. The interview-tips source index instead groups its guides by use (`resources/interview-tips/README.md:9-27`). | Replace filename ordering with an intentional learner sequence or named groups. Suggested sequence: Interview Framework; LLD Checklist; HLD Checklist; Communication Guide; Common Pitfalls; Capacity Planning & Cost; Engineering Strategy; Staff Engineer Archetypes. Keep Salary Negotiation Playbook in an optional offer-stage group rather than in the technical interview progression. |
| P1-RESOURCES-03-F05 | All nine `/resources/interview-tips/*/` detail pages | 6 | P1 | Evidence JSON reports `prev_next_links: []`, `has_previous: false`, and `has_next: false` on every detail page. It reports `breadcrumb: true`; `apps/portal/src/components/layout/Breadcrumb.tsx:17-24,35-40` links recognized parent routes, but does not provide adjacent-page navigation. | Add visible previous/next links following the intentional sequence, retaining the section breadcrumb. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/resources/interview-tips/capacity-planning-and-cost/` | - | Advanced | Staff-level sizing combines traffic, storage, bandwidth, failover headroom, and cost trade-offs; source includes a worked multi-tier scale example (`resources/interview-tips/capacity-planning-and-cost.md:3-5,24-58`). |
| `/resources/interview-tips/common-pitfalls/` | - | Intermediate | Applies foundational LLD/HLD and communication knowledge to standard interview mistakes and remedies (`resources/interview-tips/common-pitfalls.md:18-45`). |
| `/resources/interview-tips/communication-guide/` | - | Beginner | Gives foundational communication practices and concrete example phrases without requiring named site prerequisites (`resources/interview-tips/communication-guide.md:17-45`). |
| `/resources/interview-tips/engineering-strategy/` | - | Advanced | Explicitly targets staff-level strategy, organizational constraints, and durable technical direction (`resources/interview-tips/engineering-strategy.md:1-9`). |
| `/resources/interview-tips/hld-checklist/` | - | Intermediate | Assumes a standard system-design interview and combines estimation, APIs, data modeling, architecture, and trade-offs (`resources/interview-tips/hld-checklist.md:7-17`). |
| `/resources/interview-tips/interview-framework/` | - | Intermediate | Provides a complete timed HLD delivery flow, assuming familiarity with the standard interview topics (`resources/interview-tips/interview-framework.md:1-19`). |
| `/resources/interview-tips/lld-checklist/` | - | Intermediate | Combines requirements, entities, relationships, patterns, class design, edge cases, and complexity in a standard LLD round (`resources/interview-tips/lld-checklist.md:7-17`). |
| `/resources/interview-tips/salary-negotiation-playbook/` | - | Intermediate | Applies component trade-offs, stakeholder routing, and market/context constraints to an offer-stage negotiation (`resources/interview-tips/salary-negotiation-playbook.md:33-38,66-87`). |
| `/resources/interview-tips/staff-engineer-archetypes/` | - | Advanced | Requires staff-level scope and cross-team impact concepts, and frames evidence for senior-role behavioral interviews (`resources/interview-tips/staff-engineer-archetypes.md:13-22,50-66`). |
| `/resources/study-plans/` | - | Mixed (Beginner–Advanced index; no single level) | This is a navigation hub, not one lesson; its plans range from a one-week crash course to a 90-day Staff/Principal/Architect plan (`resources/study-plans/README.md:7-17`). |

## Not checked

- I used the supplied rendered-crawl and link-check JSON as the live-page observation; I did not independently reopen the live site or repeat the Playwright crawl/link requests.
- The supplied evidence reports every page as HTTP 200 with no load errors, raw Markdown, unrendered Mermaid, overflow, console errors, or `broken_or_blocked_links`. Thus checks 1, 3, and 7 were assessed from the recorded observations plus source review; external URLs were not independently revisited. No 403/429 host was listed in this task's evidence.
- Check 2 was assessed from the source pages and recorded GitHub-link samples. The capacity-plan links and salary flashcards/coach-answer links are supplemental references; the supplied evidence does not indicate that the lessons themselves are cut off or depend on those links for half their material.
- The evidence flags some headings as `headings_with_no_body`, but source inspection shows substantive content follows those headings (often via nested headings, lists, or tables); I did not treat that detector output alone as proof of empty sections.
- I did not perform Round B verification.
