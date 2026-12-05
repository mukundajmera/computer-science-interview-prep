# P1-RESOURCES-06

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-RESOURCES-06.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-RESOURCES-06-F01 | All 8 listed pages | 1 | P1 | Evidence JSON: each page has `"title_tag": "System Design Prep"` and `"h1_count": 2`; e.g. `/resources/templates/lld-template/` has `"h1": ["Lld Template", "📝 LLD Practice Template"]`. The resource route adds an `<h1>` at `apps/portal/src/app/resources/[category]/[resource]/page.tsx:44-50`, then renders source Markdown whose first line is another `#` heading (e.g. `resources/templates/lld-template.md:1`). | Make the resource page heading the single H1 (or render the Markdown's first heading as a lower-level heading), and provide page-specific document metadata instead of the generic site title. |
| P1-RESOURCES-06-F02 | All 8 listed pages | 4 | P1 | Evidence JSON: every record has `"level_badges_shown": []` and `"level_badge_count": 0`. Resource detail renders title and Markdown only (`apps/portal/src/app/resources/[category]/[resource]/page.tsx:44-50`); unlike `ContentArticlePage`, these pages have no difficulty badge. | Add a level label where useful, or explicitly mark these resource worksheets as unlevelled; do not leave the task's requested level signal implicit. Proposed levels are below. |
| P1-RESOURCES-06-F03 | All 8 listed pages | 5 | P2 | `apps/portal/src/content/resources.ts:82-99` builds the resource list from the file listing; `resources/templates/README.md:11-25` separately groups basic templates, interview practice templates, and specialized drills. The task's pages mix those groups (including LLD/HLD/GenAI practice and salary negotiation) rather than forming a prerequisite-led sequence. | Organize the section's visible list into learner-use groups and a sensible path (foundational LLD/HLD practice, focused HLD/GenAI drills, then negotiation worksheet/scorecard; keep the topic-review rubric as a reference), rather than relying on filename order. |
| P1-RESOURCES-06-F04 | All 8 listed pages | 6 | P1 | Evidence JSON: every page has `"breadcrumb": true`, but `"prev_next_links": []`, `"has_previous": false`, and `"has_next": false`. Resource pages are not among the sections in `apps/portal/src/components/content/PrevNext.tsx:28-47`, and `resources/[category]/[resource]/page.tsx:44-50` does not render that component. | Keep the breadcrumb back to the Templates section and add previous/next links within the relevant learner-use group, or state that the standalone resource has no sequence and provide an equivalent return-to-list path. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/resources/templates/lld-template/` | None shown | Intermediate | Applies requirements, object relationships, patterns, class design, edge cases, and complexity to a standard LLD interview problem. |
| `/resources/templates/practice-genai-hld/` | None shown | Intermediate | Assumes GenAI system-design familiarity and combines architecture, cost/latency, safety, and evaluation in a standard interview drill. |
| `/resources/templates/practice-hld-core-concepts/` | None shown | Advanced | Combines CAP-by-endpoint, sharding triggers, hotspots, rebalance, and migration/failure reasoning. |
| `/resources/templates/practice-hld/` | None shown | Intermediate | Applies requirements, estimation, APIs, data modeling, architecture, and trade-offs to a standard HLD interview. |
| `/resources/templates/practice-lld/` | None shown | Intermediate | Combines requirements, OOP design, patterns, edge cases, testing, and complexity for interview application. |
| `/resources/templates/practice-salary-negotiation/` | None shown | Intermediate | Requires applying a structured offer negotiation strategy, stakeholder routing, alternatives, risk checks, and closing discipline. |
| `/resources/templates/salary-negotiation-mock-scorecard/` | None shown | Intermediate | A reusable scorecard for evaluating a complete negotiation simulation, risk handling, and follow-up actions. |
| `/resources/templates/topic-review-rubric/` | None shown | Intermediate | Applies a multi-dimension review process including validation and provenance; it is more than a single beginner concept, but lacks advanced production-depth material. |

## Not checked

- No additional live-browser session was run in this round; the supplied 2026-12-05 rendered crawl is treated as the live-page observation as instructed. It covers all eight task pages at desktop and mobile widths and includes the polite link-check results. No external 403/429 was recorded for these pages.
- Check 3: the supplied crawl reports `"broken_or_blocked_links": []` for every page; no link was found to require a dead/wrong-link finding. Internal destinations were not independently re-requested outside that evidence.
