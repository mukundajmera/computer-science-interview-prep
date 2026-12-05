# P2-RESOURCES-03 Findings

- Task ID: P2-RESOURCES-03
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-03.md`
- Live site reachable: yes. Fetched `/resources/interview-tips/hld-checklist/` on 2026-12-06; the page loads with the browser title "System Design Prep", corroborating F02. All other evidence is from `main` source (commit ba3952b7). Crawl counters such as `h1_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 5 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 5 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-RESOURCES-03-F01 | CONFIRMED | Each of the nine source files has exactly 1 `# ` heading (fence-aware counts: capacity-planning-and-cost, common-pitfalls, communication-guide, engineering-strategy, hld-checklist, interview-framework, lld-checklist, salary-negotiation-playbook, staff-engineer-archetypes), and the detail route renders `entry.title` as an h1 (`[category]/[resource]/page.tsx:48`) alongside the markdown, giving 2 h1 per page. |
| P1-RESOURCES-03-F02 | CONFIRMED | No resources route exports `metadata`/`generateMetadata` (grep finds none in the three route files), so pages fall back to the layout title (`app/layout.tsx:20-24`); the live fetch of hld-checklist returned title "System Design Prep". P1 files this as P2 severity. |
| P1-RESOURCES-03-F03 | CONFIRMED | `resources.ts:16-23` defines `ResourceEntry` with no difficulty field and the route renders no badge component (`[resource]/page.tsx:44-50`). Crawl badge counts not re-measured. |
| P1-RESOURCES-03-F04 | CONFIRMED | `loader.ts:96-100` (within the sorted-file block at 90-99) sorts filenames alphabetically; `resources.ts:82-99` preserves that order (verified in source). |
| P1-RESOURCES-03-F05 | CONFIRMED | `[category]/[resource]/page.tsx:44-50` renders the category label, title h1 and MarkdownRenderer only; no PrevNext. Crawl `prev_next_links` not re-measured. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| Nine detail pages | P1-RESOURCES-03-F01 | P1 | 2 h1 per page (entry title + document heading). | Resource route / `MarkdownRenderer.tsx` |
| Nine detail pages | P1-RESOURCES-03-F03 | P1 | No level badge; ResourceEntry has no difficulty field. | `resources.ts` / resource route |
| `/resources/interview-tips/` list | P1-RESOURCES-03-F04 | P1 | Listing follows alphabetical filename order. | `loader.ts` / `resources.ts` |
| Nine detail pages | P1-RESOURCES-03-F05 | P1 | No previous/next navigation. | `app/resources/[category]/[resource]/page.tsx` |

## Level comparison

The pages show no level badges. P1 proposes `/resources/interview-tips/capacity-planning-and-cost/`, `/resources/interview-tips/engineering-strategy/` and `/resources/interview-tips/staff-engineer-archetypes/` as Advanced; communication-guide as Beginner; common-pitfalls, hld-checklist, interview-framework, lld-checklist and salary-negotiation-playbook as Intermediate; and `/resources/study-plans/` as Mixed (Beginner-Advanced index, no single level). P1's level table gives no per-page evidence citations beyond the findings above. I have no evidence contradicting the proposals, so I agree with them while noting their basis was not re-derived.

## Not checked

- Live-site `h1_count`, `prev_next_links` and badge counts per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Interactive behavior of the resource pages on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
