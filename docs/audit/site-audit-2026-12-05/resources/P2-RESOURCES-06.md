# P2-RESOURCES-06 Findings

- Task ID: P2-RESOURCES-06
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-06.md`
- Live site reachable: yes. Fetched `/resources/templates/practice-hld/` on 2026-12-06; the page loads with the browser title "System Design Prep", corroborating the generic-title half of F01. All other evidence is from `main` source (commit 055e8c8a). Crawl counters such as `h1_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 4 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 4 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-RESOURCES-06-F01 | CONFIRMED | Each of the eight source files has exactly 1 `# ` heading (fence-aware counts: lld-template, practice-genai-hld, practice-hld-core-concepts, practice-hld, practice-lld, practice-salary-negotiation, salary-negotiation-mock-scorecard, topic-review-rubric), and the route renders `entry.title` as an h1 (`[category]/[resource]/page.tsx:48`), giving 2 h1 per page. No resources route exports metadata (grep finds none), so the browser title falls back to the layout title (`app/layout.tsx:20-24`); the live fetch of practice-hld returned title "System Design Prep". |
| P1-RESOURCES-06-F02 | CONFIRMED | The resource detail route renders title and Markdown only (`[resource]/page.tsx:44-50`, verified) with no badge component, unlike ContentArticlePage which renders a DifficultyBadge (`ContentArticlePage.tsx:67`). Crawl badge counts not re-measured. |
| P1-RESOURCES-06-F03 | CONFIRMED | `resources.ts:82-99` builds entries from the sorted file listing, while `resources/templates/README.md:11-25` groups basic templates, interview practice templates and specialized drills (table content verified). P1 files this as P2 severity. |
| P1-RESOURCES-06-F04 | CONFIRMED | Resources are not among the sections PrevNext serves (`PrevNext.tsx:22-27` describes registry-section lists; the resource route renders no PrevNext at all, `[resource]/page.tsx:44-50`). Crawl `prev_next_links` not re-measured. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All eight pages | P1-RESOURCES-06-F01 | P1 | 2 h1 per page plus generic browser title. | Resource route / `MarkdownRenderer.tsx` / route metadata |
| All eight pages | P1-RESOURCES-06-F02 | P1 | No level badge; ResourceEntry has no difficulty field. | `resources.ts` / resource route |
| All eight pages | P1-RESOURCES-06-F04 | P1 | No previous/next navigation. | Resource route |

## Level comparison

The pages show no level badges. P1 proposes `/resources/templates/practice-hld-core-concepts/` as Advanced and the other seven as Intermediate. P1's level table gives no per-page evidence citations beyond the findings above. I have no evidence contradicting the proposals, so I agree with them while noting their basis was not re-derived.

## Not checked

- Live-site `h1_count`, `prev_next_links` and badge counts per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Interactive behavior of the resource pages on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
