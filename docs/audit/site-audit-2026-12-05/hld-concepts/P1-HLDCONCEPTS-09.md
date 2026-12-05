# P1-HLDCONCEPTS-09

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-09.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-HLDCONCEPTS-09-F01 | `/hld-concepts/zookeeper/` | 1 | P1 | Evidence JSON: `h1_count: 3`, with `h1: ["ZooKeeper", "ZooKeeper: Deep Dive and Architecture#", "Interview Questions: ZooKeeper#"]`. The portal renders the page title as an H1 (`apps/portal/src/components/content/ContentArticlePage.tsx:63-67`) and loads both Markdown documents (`apps/portal/src/app/hld-concepts/[concept]/page.tsx:51-63`), whose source titles are H1s (`03-hld-concepts/zookeeper/THEORY.md:1`, `03-hld-concepts/zookeeper/INTERVIEW-QA.md:1`). | Keep the portal title as the sole H1; render document titles as H2 or omit redundant document-level H1s. |
| P1-HLDCONCEPTS-09-F02 | `/hld-concepts/zookeeper/` | 2 | P1 | `03-hld-concepts/zookeeper/README.md:3` describes the unit as pairing theory with Java and Python models; lines 11-23 describe three code versions and how to run them. The article route loads only Theory and Interview Q&A (`apps/portal/src/app/hld-concepts/[concept]/page.tsx:51-55`), and the registry includes only those documents (`apps/portal/src/content/registry.ts:254-257`). The live evidence records one GitHub link sample, for the diagram, and 60 internal links: `github_link_samples` and `link_counts`. | Add clear, direct links from the lesson to the Java/Python examples and tests (or surface the essential example content on-page), so readers can reach the code promised by the unit without finding the repository directory themselves. |
| P1-HLDCONCEPTS-09-F03 | `/hld-concepts/zookeeper/` | 5 | P2 | `apps/portal/src/content/loader.ts:75-86` sorts directory names alphabetically; `apps/portal/src/components/content/PrevNext.tsx:22-26` says this registry order determines reading order. The page's visible previous item is “Write Scaling” (evidence JSON: `prev_next_links`), while the ZooKeeper theory names Distributed Coordination as its canonical deep dive (`03-hld-concepts/zookeeper/THEORY.md:3`). | Use a prerequisite/learning sequence rather than alphabetical order for this section: put Distributed Coordination (and consensus fundamentals, if needed) before ZooKeeper, and place ZooKeeper after those foundations. Retain its current intermediate classification. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/hld-concepts/zookeeper/` | intermediate | intermediate | The lesson assumes coordination and quorum concepts, and treats consistency, failure modes, trade-offs, sizing, and standard interview recipes. This is application-oriented depth rather than a beginner introduction or a senior/production-scale design treatment (`03-hld-concepts/zookeeper/THEORY.md:20-65`). |

## Not checked

- Round B independent verification and Round C spot check are pending; this report contains Round A only.
- No destination returned a failed or blocked result in the supplied crawl evidence (`broken_or_blocked_links: []`). The only GitHub target listed is the diagram source. The evidence reports no external links (`link_counts.external: 0`), so external-host blocking was not encountered.
- Mobile width was included in the supplied evidence (`overflow_390px`); no overflow was reported. No separate manual browser session was performed by this CLI.
