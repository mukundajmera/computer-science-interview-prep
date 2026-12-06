# P2-RESOURCES-05 Findings

- Task ID: P2-RESOURCES-05
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-05.md`
- Live site reachable: yes. Fetched `/resources/templates/hld-template/` on 2026-12-06; the page loads with the browser title "System Design Prep", corroborating F02. All other evidence is from `main` source (commit 21d1e0da). Crawl counters such as `h1_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 14 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 14 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-RESOURCES-05-F01 | CONFIRMED | Each of the ten template source files has exactly 1 `# ` heading (fence-aware counts: coding-pattern-pack-template, curriculum-evidence-contract, distributed-systems-architecture-rubric, genai-concept-template, genai-hld-project-template, genai-lld-project-template, hld-concept-template, hld-project-pack-template, hld-template, lld-project-pack-template), and the detail route renders `entry.title` as an h1 (`[category]/[resource]/page.tsx:48`), giving 2 h1 per page. |
| P1-RESOURCES-05-F02 | CONFIRMED | No resources route exports `metadata`/`generateMetadata` (grep finds none), so pages fall back to the layout title (`app/layout.tsx:20-24`, covering P1's cited 20-23); the live fetch of hld-template returned title "System Design Prep". P1 files this as P2 severity. |
| P1-RESOURCES-05-F03 | CONFIRMED | `resources.ts:16-23` defines `ResourceEntry` with no difficulty field and the route renders no badge (`[resource]/page.tsx:44-50`). Crawl badge counts not re-measured. P1 files this as P2 severity. |
| P1-RESOURCES-05-F04 | CONFIRMED | `resources/templates/README.md:50-66` groups templates by unit type in "Which Template Applies to Which Unit Type" (table content verified at 50-56), while `resources.ts:82-97` consumes the alphabetically sorted file list (`loader.ts:90-99`). P1 files this as P2 severity. |
| P1-RESOURCES-05-F05 | CONFIRMED | The detail route renders category label, title h1 and MarkdownRenderer only, no PrevNext (`[resource]/page.tsx:44-51`, verified range covers 44-50). Crawl `prev_next_links` not re-measured. |
| P1-RESOURCES-05-F06 | CONFIRMED | Same route evidence as F05 (curriculum-evidence-contract). |
| P1-RESOURCES-05-F07 | CONFIRMED | Same route evidence (distributed-systems-architecture-rubric). |
| P1-RESOURCES-05-F08 | CONFIRMED | Same route evidence (genai-concept-template). |
| P1-RESOURCES-05-F09 | CONFIRMED | Same route evidence (genai-hld-project-template). |
| P1-RESOURCES-05-F10 | CONFIRMED | Same route evidence (genai-lld-project-template). |
| P1-RESOURCES-05-F11 | CONFIRMED | Same route evidence (hld-concept-template). |
| P1-RESOURCES-05-F12 | CONFIRMED | Same route evidence (hld-project-pack-template). |
| P1-RESOURCES-05-F13 | CONFIRMED | Same route evidence (hld-template). |
| P1-RESOURCES-05-F14 | CONFIRMED | Same route evidence (lld-project-pack-template). |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All ten pages | P1-RESOURCES-05-F01 | P1 | 2 h1 per page (entry title + document heading). | Resource route / `MarkdownRenderer.tsx` |
| All ten pages | P1-RESOURCES-05-F05..F14 | P1 | No previous/next navigation. | Resource route |

## Level comparison

The pages show no level badges. P1 proposes `/resources/templates/curriculum-evidence-contract/`, `/resources/templates/distributed-systems-architecture-rubric/`, `/resources/templates/genai-hld-project-template/` and `/resources/templates/hld-project-pack-template/` as Advanced, and the other six as Intermediate. P1's level table gives no per-page evidence citations beyond the findings above, and F03 suggests these may be better identified as authoring aids than learner lessons. I have no evidence contradicting the proposals, so I agree with them while noting their basis was not re-derived.

## Not checked

- Live-site `h1_count`, `prev_next_links` and badge counts per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Interactive behavior of the resource pages on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
