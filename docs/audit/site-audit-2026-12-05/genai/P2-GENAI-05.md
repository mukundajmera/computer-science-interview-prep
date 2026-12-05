# P2-GENAI-05 Findings

- Task ID: P2-GENAI-05
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/genai/P1-GENAI-05.md`
- Live site reachable: yes. Fetched `/genai/hld/semantic-retrieval-platform/` on 2026-12-06; it corroborates F02 (both `## 8. Additional Deep Dives in System Architecture` and `## 8. Advanced Architecture and Deep Dives` render on the live page). All other evidence is from `main` source (commit a29b1595). Crawl counters such as `h1_count`, `words_in_main` and `prev_next_links` were not re-measured with a browser; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 4 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 4 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-GENAI-05-F01 | CONFIRMED | Mechanism confirmed in source: the HLD/LLD routes pass `problem`/`design`/`approach` sections to `ContentArticlePage` (`app/genai/hld/[project]/page.tsx:51-66`), which adds its own `<h1>` (`ContentArticlePage.tsx:66`), while each source document opens with its own `# ` heading. Spot check: `multi-tenant-enterprise-rag` docs open with `# Multi-Tenant Enterprise RAG`, `# System Design: Multi-Tenant Enterprise RAG`, `# Approach: Multi-Tenant Enterprise RAG`, matching the cited `h1` list (4 `<h1>`s with the wrapper). Crawl `h1_count` values not re-measured. |
| P1-GENAI-05-F02 | CONFIRMED | `semantic-retrieval-platform/DESIGN.md` has `## 8. Additional Deep Dives in System Architecture` at 215 (subsections 8.1-8.7 at 217-254) and `## 8. Advanced Architecture and Deep Dives` at 260 repeating 8.1-8.7 (262-299) before continuing with 8.8-8.12; `APPROACH.md` repeats `## 9. Handling Advanced Interview Scenarios` at 90 and 125 with the same six subsections. Both duplicate headings are visible in the live page fetch. `words_in_main: 15468` not re-measured. |
| P1-GENAI-05-F03 | CONFIRMED | `voice-assistant/PROBLEM.md:38` links `./COMPARISON.md`, and 106-108 link `./APPROACH.md`, `./PITFALLS.md`, `./RUBRIC.md`; `APPROACH.md:51` links `./COMPARISON.md` and `:56` links `./STRONG-ANSWER.md`. The HLD route renders only `problem`/`design`/`approach` (`page.tsx:51-66`), and `resource-links.ts` routes these 4-segment non-README doc links to GitHub via the `githubSourceHref` fallback (`resource-links.ts:400-403`), so readers leave the portal for comparison, pitfalls, rubric and model-answer material. |
| P1-GENAI-05-F04 | CONFIRMED | HLD discovery order is sorted directories (`registry.ts:334`, `loader.ts:86`): `multi-tenant-enterprise-rag` (12th) → `recommendation-feature-store` (13th) → `semantic-retrieval-platform` (14th) → `text-to-sql-assistant` (15th) → `voice-assistant` (16th), and LLD starts `ai-safety-guardrails` → `chunker-metadata-indexer` → `context-window-manager`. `PrevNext.tsx:22-27` preserves registry order. Difficulty is hardcoded `advanced` for all GenAI entries (`registry.ts:304,320,340`). Crawl `prev_next_links` not re-measured. |

## New findings

None beyond the Phase 1 list for these 8 pages.

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-GENAI-05-F01 | all 8 pages | P1 | `apps/portal/src/components/content/ContentArticlePage.tsx` (single `<h1>`) plus demoted document titles in the source docs |
| P1-GENAI-05-F02 | `/genai/hld/semantic-retrieval-platform/` | P2 | `06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/DESIGN.md` and `APPROACH.md` (merge repeated sections) |
| P1-GENAI-05-F03 | `/genai/hld/voice-assistant/` | P1 | `apps/portal/src/app/genai/hld/[project]/page.tsx` and `registry.ts` (render/link supplemental docs); `resource-links.ts` |
| P1-GENAI-05-F04 | GenAI HLD and LLD sequences | P1 | `apps/portal/src/content/registry.ts` / `loader.ts` (explicit learning order) |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/genai/hld/multi-tenant-enterprise-rag/` | advanced | advanced | advanced (tenant isolation/ACL retrieval, capacity assumptions, failure recovery) | Yes |
| `/genai/hld/recommendation-feature-store/` | advanced | intermediate | intermediate (compact single-design lesson; freshness and skew trade-offs without breadth of alternatives) | Yes |
| `/genai/hld/semantic-retrieval-platform/` | advanced | advanced | advanced (vector sizing, ACL correctness, migrations, sharding, ops failures) | Yes |
| `/genai/hld/text-to-sql-assistant/` | advanced | intermediate | intermediate (standard schema-retrieval/SQL-safety design; short lesson) | Yes |
| `/genai/hld/voice-assistant/` | advanced | advanced | advanced (streaming latency budgets, edge placement, interruption state, transport alternatives) | Yes |
| `/genai/lld/ai-safety-guardrails/` | advanced | intermediate | intermediate (single-component pipeline with injected interfaces) | Yes |
| `/genai/lld/chunker-metadata-indexer/` | advanced | intermediate | intermediate (single-component chunking/indexing exercise) | Yes |
| `/genai/lld/context-window-manager/` | advanced | intermediate | intermediate (single-component token/eviction design with explicit trade-offs) | Yes |

## Not checked

- Crawl counters (`h1_count`, `words_in_main`, `prev_next_links`, `github_link_samples` contents) were not re-measured with a browser; the live fetch returns Markdown. One live page (`semantic-retrieval-platform`) was fetched and corroborates F02.
- Interactive client-side behaviors (tabs, theme toggle, `MarkCompleteButton`, `PrevNext` clicks) were not exercised.
- Visual quality, contrast and dark-mode styling of rendered Mermaid diagrams were not inspected.
- The external targets of the GitHub links in F03 were not re-fetched; the finding is about where the links send readers, not link health.
- The other GenAI pages are covered by P2-GENAI-01 through P2-GENAI-04 and P2-GENAI-06 through P2-GENAI-07.
