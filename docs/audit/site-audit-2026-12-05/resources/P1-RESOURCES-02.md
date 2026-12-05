# P1-RESOURCES-02 — Resources pages 2 of 6

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-RESOURCES-02.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-RESOURCES-02-F01 | All 10 pages listed below | 1 | P1 | Evidence JSON page records report `h1_count: 2` for every listed path. `apps/portal/src/app/resources/[category]/[resource]/page.tsx:48` renders an H1 from the slug-derived `entry.title`; the Markdown source also starts with an H1 (for example, `resources/interview-tips/ai-coding-interview-playbook.md:1`). | Avoid rendering both the slug title and Markdown H1 as page-level headings; retain one clear H1 and preserve the article's more descriptive title. |
| P1-RESOURCES-02-F02 | All 10 pages listed below | 1 | P1 | Every evidence JSON page record has `title_tag: "System Design Prep"`, despite differing resource titles in `h1`. | Generate a page-specific document title from the resource title, with the site name as a suffix. |
| P1-RESOURCES-02-F03 | All 10 pages listed below | 4 | P1 | Each evidence JSON page record has `level_badges_shown: []` and `level_badge_count: 0`; task table lists Level now as `-` for all ten. | Assign and display the level proposals below so readers can judge prerequisites and choose a suitable resource. |
| P1-RESOURCES-02-F04 | All 10 pages listed below | 5 | P1 | `apps/portal/src/content/loader.ts:96-99` sorts Markdown filenames alphabetically; `apps/portal/src/content/resources.ts:82-98` preserves that order. The task page list follows the resulting alphabetical sequence, not a prerequisite sequence. | Order these resources by learning progression. Suggested ordering within this batch: **Behavioral Big Three → Behavioral Interview Framework → Behavioral Pitfalls → Behavioral Practice Roadmap → Behavioral Special Interview Types → Behavioral Big-Tech Calibration**; **AI Coding Interview Playbook → AI Coding Practice Drills**; then advanced **Build vs Buy → Architecture Review Defense** (with the linked capacity-planning/HLD prerequisites before the latter two). |
| P1-RESOURCES-02-F05 | All 10 pages listed below | 6 | P1 | Each evidence JSON page record reports `breadcrumb: true`, but `prev_next_links: []`, `has_previous: false`, and `has_next: false`. `apps/portal/src/app/resources/[category]/[resource]/page.tsx:44-50` renders the Markdown directly and does not include section-neighbor navigation. | Keep the breadcrumb and add previous/next links within the interview-tips resource list so readers can traverse the sequence without browser-back navigation. |
| P1-RESOURCES-02-F06 | `/resources/interview-tips/ai-coding-interview-playbook/`; `/resources/interview-tips/ai-coding-practice-drills/`; `/resources/interview-tips/architecture-review-defense/`; `/resources/interview-tips/behavioral-interview-framework/`; `/resources/interview-tips/behavioral-pitfalls/`; `/resources/interview-tips/build-vs-buy/` | 1 | P2 | Evidence JSON `headings_with_no_body` lists, respectively: `Interview formats`; `45/60-minute drill formats`; `🧠 Steel-Manning Objections & What to Concede` and `🧮 Worked Example: Defending a Billing Service Extraction`; `Follow-up Questions`; `Common pitfalls`; `💰 Total Cost of Ownership (TCO) & Exit Cost` and `🧮 Worked Example: Managed vs. Self-Hosted Event Streaming`. Source review shows nested detail follows these section headings (for example, `resources/interview-tips/ai-coding-interview-playbook.md:29-41`), so this is a hierarchy/intro polish issue rather than missing lesson content. | Add a short framing sentence beneath these section headings or adjust heading hierarchy so section titles do not appear empty. |

Pages covered by findings F01–F05 (F06 applies to its six explicitly listed pages):

- `/resources/interview-tips/ai-coding-interview-playbook/`
- `/resources/interview-tips/ai-coding-practice-drills/`
- `/resources/interview-tips/architecture-review-defense/`
- `/resources/interview-tips/behavioral-big-tech-calibration/`
- `/resources/interview-tips/behavioral-big-three/`
- `/resources/interview-tips/behavioral-interview-framework/`
- `/resources/interview-tips/behavioral-pitfalls/`
- `/resources/interview-tips/behavioral-practice-roadmap/`
- `/resources/interview-tips/behavioral-special-interview-types/`
- `/resources/interview-tips/build-vs-buy/`

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/resources/interview-tips/ai-coding-interview-playbook/` | - | Intermediate | Combines interview constraints, staged AI-assisted implementation, verification, and communication into an applied interview workflow. |
| `/resources/interview-tips/ai-coding-practice-drills/` | - | Intermediate | Assumes familiarity with AI-enabled coding interviews and applies planning, verification, and time management in timed drills. |
| `/resources/interview-tips/architecture-review-defense/` | - | Advanced | Explicitly targets staff-level/ARB defense and uses distributed failure modes, scale assumptions, alternatives, and decision records. |
| `/resources/interview-tips/behavioral-big-tech-calibration/` | - | Intermediate | Applies behavioral-story evidence and level calibration to large-company interview loops; it is more than a basic definition. |
| `/resources/interview-tips/behavioral-big-three/` | - | Beginner | Covers three common foundational behavioral prompts with basic timing, ownership, and evidence guidance and few prerequisites. |
| `/resources/interview-tips/behavioral-interview-framework/` | - | Intermediate | Combines question decoding, story selection, CARL delivery, timeboxing, and follow-up handling for interview application. |
| `/resources/interview-tips/behavioral-pitfalls/` | - | Beginner | Names common answer failures and recovery habits without requiring technical or cross-section prerequisites. |
| `/resources/interview-tips/behavioral-practice-roadmap/` | - | Intermediate | Prescribes staged solo/AI/peer practice, scorecards, and re-drills, assuming readers already have stories to practice. |
| `/resources/interview-tips/behavioral-special-interview-types/` | - | Intermediate | Applies the same behavioral story to distinct audiences and interview formats, requiring adaptation rather than only a definition. |
| `/resources/interview-tips/build-vs-buy/` | - | Advanced | Uses staff-level TCO, exit-cost, scale and operational trade-offs, with a worked event-streaming comparison and revisit triggers. |

## Not checked

- No additional interactive session beyond the supplied 2026-12-05 live-site evidence crawl was performed. The report treats that crawl as the live-page observation, as instructed.
- The supplied external-link check made one polite attempt per link; it reported no broken or blocked links for these pages. No link was independently retried. The evidence method notes that external 403/429 responses may be bot blocking and should be treated as P2 “verify in browser,” not as dead links.
- Round B and Round C verification have not been performed in this Round A report.
