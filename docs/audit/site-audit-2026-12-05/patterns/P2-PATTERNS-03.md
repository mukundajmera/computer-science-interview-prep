# P2-PATTERNS-03 Findings

- Task ID: P2-PATTERNS-03
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/patterns/P1-PATTERNS-03.md`
- Live site reachable: yes. Fetched `/patterns/structural/composite/` on 2026-12-06; the page loads with the title "Composite". All other evidence is from `main` source (commit 9bae9dce). Crawl counters such as `title_tag` and `h1_count` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 5 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 5 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-PATTERNS-03-F01 | CONFIRMED | Each of the seven THEORY.md files has exactly 1 `# ` heading (fence-aware counts: factory-method, prototype, singleton, adapter, bridge, composite, decorator; first lines verified, e.g. `# Factory Method Pattern - Theory & Interview Guide`, `# Adapter Pattern - Theory`). `ContentArticlePage.tsx:66` adds the page title h1 and `MarkdownRenderer.tsx:7-11` does not demote headings, giving 2 h1 per page. |
| P1-PATTERNS-03-F02 | CONFIRMED | `apps/portal/src/app/patterns/[category]/page.tsx` exports no `metadata`/`generateMetadata` (grep finds none), so `/patterns/structural/` falls back to the layout title "System Design Prep" (`app/layout.tsx:20-24`) while its visible h1 is "Structural Patterns". |
| P1-PATTERNS-03-F03 | CONFIRMED | Badge fact: `registry.ts:202` assigns every pattern `difficulty: "intermediate"` (verified in the 189-205 registry block). Content fact: the composite THEORY.md does go beyond a basic pattern treatment (e.g. the 77-96 performance analysis, verified under F05). Whether that lifts the page to advanced is P1's rubric judgment. |
| P1-PATTERNS-03-F04 | CONFIRMED | `registry.ts:189-205` iterates category and pattern directories in sorted order and `PrevNext.tsx:22-27` uses registry order, so the sequence across these lessons is alphabetical rather than learning-ordered. Crawl `prev_next_links` not re-measured. P1 files this as P2 severity. |
| P1-PATTERNS-03-F05 | CONFIRMED | `01-design-patterns/structural/composite/THEORY.md:77-96` contains exactly the claims P1 quotes: fixed nanosecond timings ("Type check takes ~2ns", "Virtual method call takes ~1ns") presented without any benchmark source, "complex conditional branching which ruins CPU branch prediction", and the claim that client cyclomatic complexity drops to `O(1)` (verified by reading the cited lines). |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/patterns/structural/` | P1-PATTERNS-03-F02 | P1 | Category page has no page-specific metadata; browser title is the generic site title. | `app/patterns/[category]/page.tsx` |
| `/patterns/structural/composite/` | P1-PATTERNS-03-F03 | P1 | Badged intermediate; lesson covers Visitor interaction, recursive traversal and concurrency at advanced depth (P1's rubric judgment). | `registry.ts` difficulty assignment |
| `/patterns/structural/composite/` | P1-PATTERNS-03-F05 | P1 | Unsupported performance claims (fixed nanosecond timings, branch-prediction and O(1) cyclomatic claims without a source). | `01-design-patterns/structural/composite/THEORY.md` |

## Level comparison

P1 proposes one change: `/patterns/structural/composite/` from intermediate to advanced (F03); `/patterns/structural/` is marked N/A as an index page, and the other six lessons keep intermediate. The cited content evidence exists in source (registry default and the THEORY.md passages verified above). The promotion rests on a rubric judgment I did not independently re-derive; I have no evidence contradicting it, so I agree with the proposals.

## Not checked

- Live-site `title_tag` and `h1_count` per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Interactive behavior of the pattern pages (code tabs) on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
