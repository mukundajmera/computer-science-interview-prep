# P1-THEORY-10

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-10.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-THEORY-10-F01 | `/theory/system-design-fundamentals/back-of-envelope/`, `/theory/system-design-fundamentals/byzantine-fault-tolerance/`, `/theory/system-design-fundamentals/cap-theorem/`, `/theory/system-design-fundamentals/client-server-architecture/`, `/theory/system-design-fundamentals/concurrency-in-lld/`, `/theory/system-design-fundamentals/concurrency-paradigms/`, `/theory/system-design-fundamentals/distributed-snapshots-chandy-lamport/` | 1 | P1 | Evidence `h1_count`: back-of-envelope 3; each other article 2. The source begins with a Markdown `#` heading (e.g. `00-theory/system-design-fundamentals/cap-theorem.md:1`), rendered in addition to the template title. | Avoid rendering the source title as a second page-level H1; normalize source article titles/headings to hierarchy below the template H1. |
| P1-THEORY-10-F02 | `/theory/system-design-fundamentals/back-of-envelope/` | 1 | P1 | Evidence `headings_with_no_body`: `📦 Capacity Planning Cheats#`. | Add meaningful section content or remove the empty heading. |
| P1-THEORY-10-F03 | `/theory/system-design-fundamentals/cap-theorem/` | 1 | P1 | Evidence `headings_with_no_body`: `Mini Scenarios#`, `Real-world Case Studies#`, `Interview Q&A#`. | Add section introductions/content or remove headings that render empty. |
| P1-THEORY-10-F04 | `/theory/system-design-fundamentals/client-server-architecture/` | 1 | P1 | Evidence `headings_with_no_body`: `📖 Core Concept#`, `🏗️ Architecture Layers#`, `🔄 Communication Patterns#`, `🎯 Interview Questions#`. | Add section introductions/content or remove headings that render empty. |
| P1-THEORY-10-F05 | `/theory/system-design-fundamentals/concurrency-in-lld/` | 1 | P1 | Evidence `headings_with_no_body`: `Correctness vs Coordination vs Scarcity#`, `Requirements and constraints#`. | Add section introductions/content or remove headings that render empty. |
| P1-THEORY-10-F06 | `/theory/system-design-fundamentals/` | 4 | P1 | Evidence `level_badges_shown`: `beginner`; source `apps/portal/src/content/registry.ts:179` assigns every theory article `difficulty: "beginner"` without per-article evaluation. | Treat the section page as an orientation/index; ensure individual articles receive rubric-based levels rather than inherited defaults. |
| P1-THEORY-10-F07 | `/theory/system-design-fundamentals/byzantine-fault-tolerance/`, `/theory/system-design-fundamentals/cap-theorem/`, `/theory/system-design-fundamentals/client-server-architecture/`, `/theory/system-design-fundamentals/concurrency-in-lld/`, `/theory/system-design-fundamentals/concurrency-paradigms/`, `/theory/system-design-fundamentals/distributed-snapshots-chandy-lamport/` | 4 | P1 | Evidence `level_badges_shown`: `beginner` on each. Source examples: `byzantine-fault-tolerance.md:28-100` covers quorum bounds, PBFT and protocol comparisons; `cap-theorem.md:201-325` includes interview trade-offs, conflict resolution and senior/staff questions; `distributed-snapshots-chandy-lamport.md:12-27,115-125` covers formal consistent cuts and Flink checkpointing. | Reclassify these lessons using the rubric (proposals below); do not label advanced multi-concept material as beginner. |
| P1-THEORY-10-F08 | `/theory/system-design-fundamentals/` and article sequence | 5 | P2 | Evidence `prev_next_links`: section page has none; the article sequence is Back Of Envelope → Byzantine Fault Tolerance → Cap Theorem → Client Server Architecture → Concurrency In Lld → Concurrency Paradigms → Distributed Snapshots Chandy Lamport. Registry discovery appends `listMarkdownFiles` results in `apps/portal/src/content/registry.ts:170-185` appends the discovered list, and `apps/portal/src/content/loader.ts:96-99` sorts filenames lexically rather than defining a prerequisite-led sequence. | Keep the section index as a return path, but explicitly order lessons by prerequisites: estimation and client/server foundations before concurrency basics/paradigms; place distributed snapshots and Byzantine consensus after distributed-systems foundations, with CAP alongside the trade-off material. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/theory/system-design-fundamentals/` | beginner | beginner | This is a short navigational overview, not a lesson requiring topic prerequisites. |
| `/theory/system-design-fundamentals/back-of-envelope/` | beginner | beginner | It defines a simple estimation workflow and demonstrates arithmetic with examples; no site-topic prerequisites are needed. |
| `/theory/system-design-fundamentals/byzantine-fault-tolerance/` | beginner | advanced | Assumes distributed consensus concepts and compares failure models, quorum bounds, PBFT, Tendermint and HotStuff. |
| `/theory/system-design-fundamentals/cap-theorem/` | beginner | advanced | It combines consistency/availability trade-offs, conflict resolution, consensus extensions, and senior/staff interview scenarios. |
| `/theory/system-design-fundamentals/client-server-architecture/` | beginner | intermediate | Beyond the definition, it compares tiers and communication styles and includes implementation traces and failure-oriented interview questions. |
| `/theory/system-design-fundamentals/concurrency-in-lld/` | beginner | intermediate | It assumes LLD context and combines invariants, coordination, scarcity, synchronization primitives and failure trade-offs. |
| `/theory/system-design-fundamentals/concurrency-paradigms/` | beginner | intermediate | It compares four concurrency models and their fault-isolation, backpressure and scaling trade-offs. |
| `/theory/system-design-fundamentals/distributed-snapshots-chandy-lamport/` | beginner | advanced | It requires distributed-systems causality/channel concepts and covers formal cuts, protocol mechanics and production checkpointing trade-offs. |

## Not checked

- Round B independent re-check and Round C sample verification have not been performed; they are pending.
- The supplied live evidence reports all listed pages loaded with HTTP 200, no raw Markdown or unrendered Mermaid, no overflow or console errors, and no broken/blocked links. The external-link checker made no external requests for these pages (`link_counts.external: 0`), so external destinations were not tested. Source-to-GitHub links were also absent (`link_counts.github_repo: 0`); no GitHub destination checks were applicable.
