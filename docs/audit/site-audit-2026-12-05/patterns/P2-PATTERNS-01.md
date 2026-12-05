# P2-PATTERNS-01 Findings

- Task ID: P2-PATTERNS-01
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/patterns/P1-PATTERNS-01.md`
- Live site reachable: yes. Fetched `/patterns/behavioral/chain-of-responsibility/` on 2026-12-06; the page loads with the title "Chain Of Responsibility". All other evidence is from `main` source (commit 9c370513). Crawl counters such as `title_tag` and `h1_count` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 3 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 3 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-PATTERNS-01-F01 | CONFIRMED | Neither `apps/portal/src/app/patterns/page.tsx` nor `apps/portal/src/app/patterns/[category]/page.tsx` exports `metadata`/`generateMetadata` (grep finds none in either file), so both listing pages fall back to the layout title `SITE_TITLE` ("System Design Prep", `app/layout.tsx:20-24`). The visible PageHeader headings P1 cites are present (`patterns/page.tsx:23-25` renders "🎨 Design Patterns"; `[category]/page.tsx:27-30` renders "`${slugToTitle(params.category)} Patterns`"). |
| P1-PATTERNS-01-F02 | CONFIRMED | `ContentArticlePage.tsx:66` emits the title `<h1>`; `MarkdownRenderer.tsx:7-11` injects doc HTML without demoting headings. The route prefers each pattern's THEORY.md (`patterns/[category]/[pattern]/page.tsx:26` comment), and each of the six patterns' THEORY.md has exactly 1 `# ` heading (fence-aware counts: chain-of-responsibility, command, interpreter, iterator, mediator, memento), giving 2 h1 per page. The live Chain Of Responsibility page title matches P1's first h1 entry. |
| P1-PATTERNS-01-F03 | CONFIRMED | `registry.ts:189-205` iterates `listDirs("01-design-patterns")` then per-category pattern directories in sorted order (verified in source), and `PrevNext.tsx:22-27` treats patterns as a flat registry-order list, so the behavioral sequence runs alphabetically (Chain of Responsibility → Command → Interpreter → Iterator → Mediator → Memento). Crawl `prev_next_links` not re-measured. |

## New findings

None. Each pattern directory contains only THEORY.md (rendered), README.md (fallback, not rendered when THEORY exists, per the route comment at `page.tsx:26`) and java/python code directories (repo-only by design). No raw `$$` LaTeX or literal `\n` escapes found in the six THEORY.md files.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| Six behavioral lessons | P1-PATTERNS-01-F02 | P1 | 2 h1 per page (article title + THEORY.md heading). | `ContentArticlePage.tsx` / `MarkdownRenderer.tsx` |
| `/patterns/behavioral/` and lessons | P1-PATTERNS-01-F03 | P1 | Listing and PrevNext follow alphabetical directory order. | `PrevNext.tsx` / registry ordering |

## Level comparison

P1 proposes two changes: `/patterns/` and `/patterns/behavioral/` from intermediate to beginner (listing pages); the six lessons stay intermediate. P1 filed no level findings for this set and its level table gives no per-page evidence citations. I have no evidence contradicting the proposals, so I agree with them while noting the level table's basis was not re-derived.

## Not checked

- Live-site `title_tag` and `h1_count` per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Interactive behavior of the pattern pages (code tabs) on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
