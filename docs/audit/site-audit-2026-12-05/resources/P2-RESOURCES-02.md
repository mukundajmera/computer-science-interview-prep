# P2-RESOURCES-02 Findings

- Task ID: P2-RESOURCES-02
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/resources/P1-RESOURCES-02.md`
- Live site reachable: yes. Fetched `/resources/interview-tips/build-vs-buy/` on 2026-12-06; the page loads with the browser title "System Design Prep", corroborating F02. All other evidence is from `main` source (commit 9c370513). Crawl counters such as `h1_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 6 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 6 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-RESOURCES-02-F01 | CONFIRMED | Each of the ten source files has exactly 1 `# ` heading (fence-aware counts: ai-coding-interview-playbook, ai-coding-practice-drills, architecture-review-defense, behavioral-big-tech-calibration, behavioral-big-three, behavioral-interview-framework, behavioral-pitfalls, behavioral-practice-roadmap, behavioral-special-interview-types, build-vs-buy), and the detail route renders `entry.title` as an h1 (`[category]/[resource]/page.tsx:48`) alongside the markdown, giving 2 h1 per page. |
| P1-RESOURCES-02-F02 | CONFIRMED | No resources route exports `metadata`/`generateMetadata` (grep finds none in the three route files), so detail pages fall back to the layout title (`app/layout.tsx:20-24`); the live fetch of build-vs-buy returned title "System Design Prep". |
| P1-RESOURCES-02-F03 | CONFIRMED | `resources.ts:16-23` defines `ResourceEntry` with no difficulty field and the route renders no badge component (`[resource]/page.tsx:44-50`). Crawl badge counts not re-measured. |
| P1-RESOURCES-02-F04 | CONFIRMED | `loader.ts:96-99` (within the sorted-file block at 90-99) sorts filenames alphabetically; `resources.ts:82-98` preserves that order (verified in source). |
| P1-RESOURCES-02-F05 | CONFIRMED | `[category]/[resource]/page.tsx:44-50` renders the category label, title h1 and MarkdownRenderer only; no PrevNext (verified by reading the lines). Crawl `prev_next_links` not re-measured. |
| P1-RESOURCES-02-F06 | CONFIRMED | Spot-verified four of the six files: `ai-coding-interview-playbook.md:29` (`## Interview formats` followed directly by `### Structured (platform-based)` at line 31), `ai-coding-practice-drills.md:7` (`## 45/60-minute drill formats` → `### 45-minute drill` at line 9), `architecture-review-defense.md:20` (`## 🧠 Steel-Manning Objections...` → `### How to Steel-Man an Objection` at line 22), `behavioral-interview-framework.md:139` (`## Follow-up Questions` → `### Actions` at line 141). Each heading has no body text before its first subheading. P1 files this as P2 severity. |

## New findings

None. (The generic-title issue is P1's own F02 in this set.)

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All ten pages | P1-RESOURCES-02-F01 | P1 | 2 h1 per page (entry title + document heading). | Resource route / `MarkdownRenderer.tsx` |
| All ten pages | P1-RESOURCES-02-F02 | P1 | Browser title is the generic site title on every detail page. | `app/resources/[category]/[resource]/page.tsx` metadata |
| All ten pages | P1-RESOURCES-02-F03 | P1 | No level badge; ResourceEntry has no difficulty field. | `resources.ts` / resource route |
| All ten pages | P1-RESOURCES-02-F04 | P1 | Listing follows alphabetical filename order. | `loader.ts` / `resources.ts` |
| All ten pages | P1-RESOURCES-02-F05 | P1 | No previous/next navigation. | `app/resources/[category]/[resource]/page.tsx` |

## Level comparison

The pages show no level badges. P1 proposes `/resources/interview-tips/behavioral-big-three/` and `/resources/interview-tips/behavioral-pitfalls/` as Beginner; ai-coding-interview-playbook, ai-coding-practice-drills, behavioral-big-tech-calibration, behavioral-interview-framework, behavioral-practice-roadmap and behavioral-special-interview-types as Intermediate; and architecture-review-defense and build-vs-buy as Advanced. P1's level table gives no per-page evidence citations beyond the findings above. I have no evidence contradicting the proposals, so I agree with them while noting their basis was not re-derived.

## Not checked

- Live-site `h1_count`, `prev_next_links` and badge counts per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- `headings_with_no_body` in behavioral-pitfalls and build-vs-buy: not individually spot-checked (four of six files verified; same pattern).
- Interactive behavior of the resource pages on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
