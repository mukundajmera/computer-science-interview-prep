# P2-THEORY-07 Findings

- Task ID: P2-THEORY-07
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-07.md`
- Live site reachable: yes. Fetched `/theory/distributed-systems/wal-and-lsm-trees/` on 2026-12-06; the page loads (browser title "Wal And Lsm Trees", the site-wide slugToTitle acronym-miscasing convention already recorded elsewhere). All other evidence is from `main` source (commit 3a9bf020). Crawl counters such as `h1_count` and `mermaid_unrendered_after_wait` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 10 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 10 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-THEORY-07-F01 | CONFIRMED | All seven sources begin with their own H1 (verified): quorum-consistency-and-anti-entropy.md:1, raft-consensus-protocol.md:1, swim-gossip-protocol.md:1, time-clocks-and-ordering.md:1, two-phase-and-three-phase-commit.md:1, wal-and-lsm-trees.md:1, networking-basics/grpc.md:1 (`# gRPC`). `ContentArticlePage.tsx:66` renders a second H1 (verified; P1 cited 63-67). |
| P1-THEORY-07-F02 | CONFIRMED | `00-theory/distributed-systems/wal-and-lsm-trees.md:71-84` contains a `block-beta` Mermaid diagram (verified at line 72); `MermaidBlock.tsx:65-71` falls back to a `<pre>` with the source on render failure (verified). The live render state (`mermaid_unrendered_after_wait: 1`) is from P1's crawl; I fetched the page and it loads, but did not re-run a browser render check. |
| P1-THEORY-07-F03 | CONFIRMED | Reading order is sorted filenames (`PrevNext.tsx:23-26` and `:50-64`, `loader.ts:89-99`, all verified). The distributed-systems sequence is alphabetical (quorum < raft < swim < time < two-phase < wal, directory listing verified). In networking-basics, `grpc.md` sorts before `networking-essentials.md` (directory listing verified), so gRPC precedes its essentials prerequisite; its next neighbor is http-https (h < n, verified). |
| P1-THEORY-07-F04 | CONFIRMED | `registry.ts:179` hard-codes theory difficulty "beginner" (P1 cited 170-180; assignment at line 179, verified). `quorum-consistency-and-anti-entropy.md:45-47` covers the quorum pigeonhole principle R + W > N (verified). |
| P1-THEORY-07-F05 | CONFIRMED | Same registry default (verified); `raft-consensus-protocol.md:39-41` covers formal Raft safety invariants and proofs (verified). |
| P1-THEORY-07-F06 | CONFIRMED | Same registry default (verified); `swim-gossip-protocol.md:16-18` covers the SWIM failure detector (verified). |
| P1-THEORY-07-F07 | CONFIRMED | Same registry default (verified); `time-clocks-and-ordering.md:5-7` covers physical clock drift (verified). |
| P1-THEORY-07-F08 | CONFIRMED | Same registry default (verified); `two-phase-and-three-phase-commit.md:17-19` covers 2PC (verified). |
| P1-THEORY-07-F09 | CONFIRMED | Same registry default (verified); `wal-and-lsm-trees.md:5-7` covers WAL (verified). |
| P1-THEORY-07-F10 | CONFIRMED | Same registry default (verified); `networking-basics/grpc.md:7-9` covers gRPC/Protobuf (verified). |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| Seven lesson pages (six distributed-systems + grpc) | P1-THEORY-07-F01 | P1 | Duplicate H1s (wrapper title + source H1). | The seven source files / `ContentArticlePage.tsx` |
| `/theory/distributed-systems/wal-and-lsm-trees/` | P1-THEORY-07-F02 | P1 | A `block-beta` Mermaid diagram fails to render and falls back to source text. | `00-theory/distributed-systems/wal-and-lsm-trees.md` |
| Distributed-systems list + `/theory/networking-basics/grpc/` | P1-THEORY-07-F03 | P1 | Reading order is filename-alphabetical: gRPC before Networking Essentials; specialized consensus before foundations. | `registry.ts` / `loader.ts` |
| Seven lesson pages (F04-F10 set) | P1-THEORY-07-F04..F10 | P1 | Beginner badges misstate depth (root cause: hard-coded default). | `registry.ts` / per-item metadata |

## Level comparison

P1 proposes: Advanced for quorum-consistency-and-anti-entropy, raft-consensus-protocol, time-clocks-and-ordering, two-phase-and-three-phase-commit, wal-and-lsm-trees; Intermediate for swim-gossip-protocol and grpc; the networking-basics index is N/A. P1 also proposes Networking Essentials before gRPC and a foundations-first distributed-systems order. The cited content evidence exists in source (verified above). The per-page level calls and sequences are rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals with that caveat.

## Not checked

- Live-site `h1_count`, `prev_next_links`, Mermaid render state: from P1's crawl, not re-measured; mechanisms confirmed in source.
- Mobile viewport overflow: not measured (cannot render mobile).
- External link crawl: not repeated; P1 reported no broken links.
- Reviewer-follow-up from prior rounds: none.
