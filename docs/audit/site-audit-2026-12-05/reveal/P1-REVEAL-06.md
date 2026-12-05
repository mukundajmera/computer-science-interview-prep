# P1-REVEAL-06

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-06.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-REVEAL-06-F01 | All 12 listed pages | 1 | P2 | Evidence JSON: every record has `"title_tag": "System Design Prep"` despite a page-specific `h1`; `apps/portal/src/app/layout.tsx:20-23` supplies only the site-wide title, and the reveal route has no page metadata override. | Generate a page-specific document title from the matching interview problem, e.g. `Coach Answer: … | System Design Prep`. |
| P1-REVEAL-06-F02 | All 12 listed pages | 6 | P1 | Evidence JSON: each record has `"breadcrumb": true`, `"prev_next_links": []`, `"has_previous": false`, and `"has_next": false`. `apps/portal/src/app/reveal/solution/[type]/[slug]/page.tsx:31-36` renders only the article; unlike `ContentArticlePage`, it does not render `PrevNext` (`apps/portal/src/components/content/ContentArticlePage.tsx:8-11, 87-90`). | Add return-to-problem/section navigation and useful previous/next links for the corresponding interview-problem sequence (or provide an explicit adjacent-problem list). |
| P1-REVEAL-06-F03 | `/reveal/solution/hld/ad-click-aggregator/`, `/reveal/solution/hld/bot-detection-platform/`, `/reveal/solution/hld/bot-detection/`, `/reveal/solution/hld/brokerage-platform/` | 2 | P1 | Evidence JSON `words_in_main`: 95, 230, 191, and 192 respectively. Their source Markdown is outline-level: `solutions/hld-ad-click-aggregator.md:7-26` lists prompts and design bullets only; `solutions/hld-bot-detection-platform.md:37-60` names the API/data model/architecture/deep dives without worked details; `solutions/hld-bot-detection.md:20-44` similarly lists APIs and topics only; `solutions/hld-brokerage-platform.md:48-67` names entities and deep-dive topics without explaining behavior or failure handling. | Expand these coach answers into complete interview walkthroughs with concrete decisions, data flow, failure behavior, and trade-offs—or label these pages as short outlines and link the complete answer if one exists. |
| P1-REVEAL-06-F04 | GenAI HLD pages in this task | 5 | P2 | `apps/portal/src/components/interview/interview-data.ts:623-669` places Multi-Tenant Chat Assistant before LLM Evaluation, Semantic Retrieval, LLM Inference, and Enterprise RAG; these pages are all marked `difficulty: "advanced"` (e.g. lines 623-669). The rubric says order by prerequisites, then level, not alphabetically. | Reorder the GenAI sequence around prerequisites: semantic retrieval before enterprise RAG; inference/serving concepts before chat and real-time voice applications; evaluation after the systems being evaluated. Keep this set clearly within the advanced track. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/reveal/solution/genai-hld/llm-eval-benchmark-platform/` | Not shown (source says Advanced) | Advanced | Assumes GenAI/ML evaluation concepts and combines scaled asynchronous processing, judge bias, caching, and human-vs-LLM trade-offs. |
| `/reveal/solution/genai-hld/llm-inference-serving-engine/` | Not shown (source says Advanced) | Advanced | GPU memory/KV-cache constraints, continuous batching, parallelism, and OOM recovery are senior-level production concerns. |
| `/reveal/solution/genai-hld/multi-tenant-chat-assistant/` | Not shown (source says Advanced) | Advanced | Combines multi-tenant isolation, sharding, context budgets, model routing, and noisy-neighbor controls. |
| `/reveal/solution/genai-hld/multi-tenant-enterprise-rag/` | Not shown (source says Advanced) | Advanced | Assumes vector retrieval/RAG and combines 100M-document scale, hybrid ranking, and retrieval-time ACL enforcement. |
| `/reveal/solution/genai-hld/recommendation-feature-store/` | Not shown (source says Advanced) | Advanced | Combines online/offline feature stores, point-in-time joins, retrieval/ranking, high-scale latency budgets, and failure fallbacks. |
| `/reveal/solution/genai-hld/semantic-retrieval-platform/` | Not shown (source says Advanced) | Advanced | One-billion-vector scale, sharding, index trade-offs, and memory/cost constraints go beyond a basic retrieval introduction. |
| `/reveal/solution/genai-hld/text-to-sql-assistant/` | Not shown (source says Advanced) | Advanced | Requires schema retrieval, model routing, AST validation, RLS, sandboxing, bounded repair, and evaluation design. |
| `/reveal/solution/genai-hld/voice-assistant/` | Not shown (source says Advanced) | Advanced | Requires streaming systems, edge placement, latency budgets, interruption concurrency, failure paths, and safety controls. |
| `/reveal/solution/hld/ad-click-aggregator/` | Not shown (source says Advanced) | Intermediate | The page is an outline of standard HLD ideas (idempotency, durable log, worker pipeline, retention); it lacks the scale/failure/alternative depth expected for Advanced. |
| `/reveal/solution/hld/bot-detection-platform/` | Not shown (source says Advanced) | Intermediate | It names large-scale signals, dual-path scoring, remediation, and queue trade-offs, but gives little detail on alternatives or production failure modes. |
| `/reveal/solution/hld/bot-detection/` | Not shown (source says Advanced) | Intermediate | It sketches a conventional risk pipeline and several choices, but the short answer lacks detailed scale, consistency, and failure analysis. |
| `/reveal/solution/hld/brokerage-platform/` | Not shown (source says Advanced) | Advanced | Financial order correctness, idempotency, ambiguous external acknowledgments, and reconciliation are senior-level failure and consistency concerns, even though the answer needs expansion (F03). |

## Not checked

- Round B independent verification and Round C spot-check are pending; no findings are marked confirmed or closed in this Round A report.
- I used the supplied 2026-12-05 rendered Playwright/external-link evidence as the live-page observation and inspected the corresponding source. I did not independently repeat the browser crawl or external requests.
- The evidence reports no broken/blocked links for these pages. The only GitHub targets observed were the three Text-to-SQL diagram links, also reported with an empty `broken_or_blocked_links` list; no external 403/429 case required a bot-blocking qualification.
