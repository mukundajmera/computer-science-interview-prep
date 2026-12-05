# P1-PATTERNS-04

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Live evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-PATTERNS-04.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-PATTERNS-04-F01 | `/patterns/structural/facade/` | 1 | P1 | Evidence JSON `pages[0].h1`: `["Facade", "Facade Pattern - Theory#"]`; the page route also renders its title and Markdown document (`apps/portal/src/components/content/ContentArticlePage.tsx:65-66`), whose source starts with `# Facade Pattern - Theory` (`01-design-patterns/structural/facade/THEORY.md:1`). | Render the document title as a lower-level heading or omit it when the portal already supplies the page H1. |
| P1-PATTERNS-04-F02 | `/patterns/structural/flyweight/` | 1 | P1 | Evidence JSON `pages[1].h1`: `["Flyweight", "Flyweight Pattern - Theory#"]`; the page route renders both the portal title and Markdown (`apps/portal/src/components/content/ContentArticlePage.tsx:65-66`), and the source begins with an H1 (`01-design-patterns/structural/flyweight/THEORY.md:1`). | Render the document title as a lower-level heading or omit it when the portal already supplies the page H1. |
| P1-PATTERNS-04-F03 | `/patterns/structural/proxy/` | 1 | P1 | Evidence JSON `pages[2].h1`: `["Proxy", "Proxy Pattern - Theory#"]`; the page route renders both the portal title and Markdown (`apps/portal/src/components/content/ContentArticlePage.tsx:65-66`), and the source begins with an H1 (`01-design-patterns/structural/proxy/THEORY.md:1`). | Render the document title as a lower-level heading or omit it when the portal already supplies the page H1. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/patterns/structural/facade/` | intermediate | intermediate | The lesson combines the pattern definition with trade-offs and a worked orchestration example, and includes senior-level follow-ups; this fits the rubric's application/interview depth. |
| `/patterns/structural/flyweight/` | intermediate | beginner | It introduces intrinsic versus extrinsic state with a small example and basic interview questions; it assumes no substantial site prerequisite. |
| `/patterns/structural/proxy/` | intermediate | intermediate | It covers several proxy types and compares Proxy with Adapter and Decorator, assuming familiarity with related patterns. |

## Not checked

- Round B's independent repeat and comparison are pending; this Round A report does not mark any finding confirmed by Round B.
- Round C spot-check is pending.
- I relied on the supplied 2026-12-05 rendered crawl as the live-page observation rather than rerunning a browser session. Its records show all three pages loaded with HTTP 200, no raw Markdown or unrendered Mermaid, no overflow or console errors, and no broken or blocked links. No separate live link traversal was performed in this round.
