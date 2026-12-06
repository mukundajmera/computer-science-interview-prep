# P2-RESOURCES-04 Findings

- Task ID: P2-RESOURCES-04
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-04.md`
- Live site reachable: yes. Fetched `/resources/study-plans/system-design-in-a-hurry/` on 2026-12-06; the page loads with the browser title "System Design Prep", corroborating F02. All other evidence is from `main` source (commit 02e885fb). Crawl counters such as `h1_count`, `words_in_main` and `overflow_390px` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 7 CONFIRMED, 0 NOT SUPPORTED, 1 CANNOT TELL. 8 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-RESOURCES-04-F01 | CONFIRMED | Each of the nine detail-page source files has exactly 1 `# ` heading (fence-aware counts: the eight study plans plus behavioral-story-template), and the detail route renders `entry.title` as an h1 (`[category]/[resource]/page.tsx:48`) alongside the markdown, giving 2 h1 per page. |
| P1-RESOURCES-04-F02 | CONFIRMED | No resources route exports `metadata`/`generateMetadata` (grep finds none), so pages fall back to the layout title (`app/layout.tsx:20-24`, the same lines P1 cites); the live fetch of system-design-in-a-hurry returned title "System Design Prep". |
| P1-RESOURCES-04-F03 | CONFIRMED | `resources/study-plans/system-design-in-a-hurry.md` is a 59-word stub whose line 12 links the Technology Selection Guide (`../../03-hld-concepts/TECHNOLOGY-SELECTION.md`, verified) — content lives behind a GitHub link, matching P1's `words_in_main: 69` crawl (source word counts differ slightly from crawl rendering). |
| P1-RESOURCES-04-F04 | CONFIRMED | `resources.ts:16-23` defines `ResourceEntry` with no difficulty field and the route renders no badge component (`[resource]/page.tsx:44-50`). Crawl badge counts not re-measured. |
| P1-RESOURCES-04-F05 | CONFIRMED | `resources.ts:82-99` maps `listMarkdownFiles` output directly and `loader.ts:90-100` sorts filenames alphabetically, so the portal order is 1-month, 1-week, 60-day, 90-day, ... (alphabetical) rather than the README's curated progression. |
| P1-RESOURCES-04-F06 | CONFIRMED | `resources/study-plans/README.md:9-17` enumerates seven plans (1-week, 1-month, 60-day, 90-day, topic-based, genai-crash-track, genai-deep-dive, verified) and omits system-design-in-a-hurry, which is nonetheless auto-discovered from its markdown file. |
| P1-RESOURCES-04-F07 | CONFIRMED | The detail route renders no PrevNext component (`[resource]/page.tsx:44-50`). Crawl `prev_next_links` not re-measured. |
| P1-RESOURCES-04-F08 | CANNOT TELL | `overflow_390px.wide: 17` on `/resources/study-plans/60-day-plan/` is a mobile-viewport rendering measurement I cannot reproduce with my tools (no live mobile rendering). The desktop-zero detail cannot be verified either way. P1 files this as P2 severity. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| Nine detail pages | P1-RESOURCES-04-F01 | P1 | 2 h1 per page (entry title + document heading). | Resource route / `MarkdownRenderer.tsx` |
| All ten pages | P1-RESOURCES-04-F02 | P1 | Browser title is the generic site title. | Resource route metadata |
| `/resources/study-plans/system-design-in-a-hurry/` | P1-RESOURCES-04-F03 | P1 | 59-word stub; the substance sits behind a GitHub link. | `resources/study-plans/system-design-in-a-hurry.md` |
| All ten pages | P1-RESOURCES-04-F04 | P1 | No level badge; ResourceEntry has no difficulty field. | `resources.ts` / resource route |
| Study plans list | P1-RESOURCES-04-F05 | P1 | Portal order is alphabetical, not the README's curated progression. | `loader.ts` / `resources.ts` |
| `/resources/study-plans/system-design-in-a-hurry/` | P1-RESOURCES-04-F06 | P1 | Auto-discovered page missing from the README's plan index. | `resources/study-plans/README.md` |
| All ten pages | P1-RESOURCES-04-F07 | P1 | No previous/next navigation. | Resource route |

## Level comparison

The pages show no level badges. P1 proposes `/resources/study-plans/90-day-plan/` and `/resources/study-plans/genai-deep-dive/` as Advanced, `/resources/templates/` as Beginner, and the other seven pages as Intermediate. P1's level table gives no per-page evidence citations beyond the findings above. I have no evidence contradicting the proposals, so I agree with them while noting their basis was not re-derived.

## Not checked

- Live-site `h1_count`, `words_in_main` and badge counts per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- `overflow_390px.wide: 17` on `/resources/study-plans/60-day-plan/` (F08): CANNOT TELL, needs a mobile viewport render.
- Interactive behavior of the resource pages on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
