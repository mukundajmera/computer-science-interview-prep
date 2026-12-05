# P2-PATTERNS-04 Findings

- Task ID: P2-PATTERNS-04
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/patterns/P1-PATTERNS-04.md`
- Live site reachable: yes. Fetched `/patterns/structural/flyweight/` on 2026-12-06; the page loads with the title "Flyweight". All other evidence is from `main` source (commit 9c370513). Crawl counters such as `h1_count` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 3 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 3 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-PATTERNS-04-F01 | CONFIRMED | `01-design-patterns/structural/facade/THEORY.md` has exactly 1 `# ` heading, `# Facade Pattern - Theory` at line 1 (verified); `ContentArticlePage.tsx:66` adds the page title h1 (P1 cited 65-66, which covers it) and `MarkdownRenderer.tsx:7-11` does not demote headings, giving 2 h1. |
| P1-PATTERNS-04-F02 | CONFIRMED | `01-design-patterns/structural/flyweight/THEORY.md` has exactly 1 `# ` heading, `# Flyweight Pattern - Theory` at line 1 (verified); same 2-h1 mechanism. |
| P1-PATTERNS-04-F03 | CONFIRMED | `01-design-patterns/structural/proxy/THEORY.md` has exactly 1 `# ` heading, `# Proxy Pattern - Theory` at line 1 (verified); same mechanism. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/patterns/structural/facade/` | P1-PATTERNS-04-F01 | P1 | 2 h1 (page title + THEORY.md heading). | `ContentArticlePage.tsx` / `MarkdownRenderer.tsx` |
| `/patterns/structural/flyweight/` | P1-PATTERNS-04-F02 | P1 | 2 h1. | Same renderer files |
| `/patterns/structural/proxy/` | P1-PATTERNS-04-F03 | P1 | 2 h1. | Same renderer files |

## Level comparison

P1 proposes one change: `/patterns/structural/flyweight/` from intermediate to beginner; facade and proxy stay intermediate. P1 filed no level finding for flyweight and its level table gives no per-page evidence citation. I have no evidence contradicting the proposal, so I agree with it while noting the level table's basis was not re-derived.

## Not checked

- Live-site `h1_count` per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Interactive behavior of the pattern pages (code tabs) on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
