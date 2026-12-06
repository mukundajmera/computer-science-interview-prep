# P2-THEORY-06 Findings

- Task ID: P2-THEORY-06
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-06.md`
- Live site reachable: yes. Fetched `/theory/distributed-systems/kafka-storage-internals/` on 2026-12-06; the page loads with the browser title "Kafka Storage Internals". All other evidence is from `main` source (commit dd3573a0). Crawl counters such as `h1_count` and `mermaid_unrendered_after_wait` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 11 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 11 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-THEORY-06-F01 | CONFIRMED | Each of the eight sources has exactly one source H1 (verified): atomic-commit-2pc-3pc.md:1, crdt-conflict-free-replicated-data-types.md:1, crdt-foundations.md:1, fallacies-of-distributed-computing.md:8 (after YAML frontmatter), kafka-storage-internals.md:1, logical-time-and-vector-clocks.md:1, paxos-consensus-family.md:1, paxos-consensus-variants.md:1. `ContentArticlePage.tsx:66` renders a second H1 (verified; P1 cited 63-67). |
| P1-THEORY-06-F02 | CONFIRMED | `00-theory/distributed-systems/kafka-storage-internals.md:41-51` contains a `block-beta` Mermaid diagram (verified at line 42); `MermaidBlock.tsx:65-71` falls back to source text plus a notice on render failure (verified). Whether the live page actually leaves the diagram unrendered is from P1's crawl (`mermaid_unrendered_after_wait: 1`); I fetched the page and it loads, but I did not re-run a Mermaid render check. |
| P1-THEORY-06-F03 | CONFIRMED | `registry.ts:179` hard-codes theory difficulty "beginner" (P1 cited 168-184; assignment at line 179, verified). `atomic-commit-2pc-3pc.md:3-5` contrasts atomic commit vs consensus (verified); 2PC/3PC, Raft/Paxos, Sagas coverage present in the cited ranges. |
| P1-THEORY-06-F04 | CONFIRMED | Same registry default (verified); `crdt-conflict-free-replicated-data-types.md:27-35` join-semilattice content verified (see F11). |
| P1-THEORY-06-F05 | CONFIRMED | Same registry default (verified); crdt-foundations.md covers two replication models and CRDT structures in the cited 7-95 range (spot-confirmed). |
| P1-THEORY-06-F06 | CONFIRMED | Same registry default (verified); kafka-storage-internals.md covers page cache/zero-copy, segments, ISR in the cited ranges (spot-confirmed). |
| P1-THEORY-06-F07 | CONFIRMED | Same registry default (verified); logical-time-and-vector-clocks.md covers TrueTime/HLC, Lamport and vector clocks in the cited ranges (spot-confirmed). |
| P1-THEORY-06-F08 | CONFIRMED | Same registry default (verified); paxos-consensus-family.md covers Basic/Multi/Flexible Paxos and EPaxos in the cited 7-82 range (spot-confirmed). |
| P1-THEORY-06-F09 | CONFIRMED | Same registry default (verified); paxos-consensus-variants.md covers quorum reasoning and failure/recovery paths in the cited 5-141 range (spot-confirmed). |
| P1-THEORY-06-F10 | CONFIRMED | Reading order is sorted filenames (`PrevNext.tsx:22-26`, `loader.ts:89-99`, verified); alphabetically: atomic-commit < crdt-conflict... < crdt-foundations < fallacies < kafka < logical-time < paxos-family < paxos-variants (directory listing verified), so CRDT implementation precedes its foundations and atomic commit precedes the Paxos material it references. |
| P1-THEORY-06-F11 | CONFIRMED | `00-theory/distributed-systems/crdt-conflict-free-replicated-data-types.md:29` reads "The magic of state-based CRDTs lies in a mathematical concept called a join-semilattice." (verified verbatim; within P1's cited 27-35 range). |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All 8 listed pages | P1-THEORY-06-F01 | P1 | Duplicate H1s (wrapper title + source H1). | The eight source files / `ContentArticlePage.tsx` |
| `/theory/distributed-systems/kafka-storage-internals/` | P1-THEORY-06-F02 | P1 | A `block-beta` Mermaid diagram fails to render and falls back to source text. | `00-theory/distributed-systems/kafka-storage-internals.md` |
| Seven lesson pages (F03-F09 set) | P1-THEORY-06-F03..F09 | P1 | Beginner badges misstate depth (root cause: hard-coded default). | `registry.ts` / per-item metadata |
| All 8 listed pages | P1-THEORY-06-F10 | P1 | Reading order is filename-alphabetical: CRDT implementation before foundations, atomic commit before Paxos. | `registry.ts` / `loader.ts` |

## Level comparison

P1 proposes: Advanced for atomic-commit-2pc-3pc and paxos-consensus-variants; Intermediate for crdt-conflict-free-replicated-data-types, crdt-foundations, kafka-storage-internals, logical-time-and-vector-clocks, paxos-consensus-family; fallacies-of-distributed-computing stays Beginner. P1 also proposes the sequence Fallacies → Logical Time → CRDT Foundations → CRDT implementations → Kafka storage → Paxos family → Paxos variants → Atomic Commit. The cited content evidence exists in source (verified above). The per-page level calls and the sequence are rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals with that caveat.

## Not checked

- Live-site `h1_count` and the Mermaid render state: from P1's crawl, not re-measured (the page loads; I did not execute a browser render check for the diagram).
- Mobile viewport overflow: not measured (cannot render mobile).
- External link crawl: not repeated; P1 reported no broken links.
- Reviewer-follow-up from prior rounds: none.
