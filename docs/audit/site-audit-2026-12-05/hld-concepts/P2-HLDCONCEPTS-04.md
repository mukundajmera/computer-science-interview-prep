# P2-HLDCONCEPTS-04 Findings

- Task ID: P2-HLDCONCEPTS-04
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-04.md`
- Live site reachable: yes. Fetched `/hld-concepts/kafka/` on 2026-12-06; the page loads with the title "Kafka". All other evidence is from `main` source (commit a29b1595). Crawl counters such as `h1_count`, `prev_next_links` and the 390px overflow measurement were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 16 CONFIRMED, 0 NOT SUPPORTED, 1 CANNOT TELL. 17 findings in all. The CANNOT TELL row is the 390px overflow count (F17), which needs a rendered mobile-width DOM; see that row.

| ID | Verdict | Evidence |
|---|---|---|
| P1-HLDCONCEPTS-04-F01 | CONFIRMED | `flink`: one fence-aware `# ` heading in `THEORY.md` and one in `INTERVIEW-QA.md`, both rendering under the wrapper `<h1>` (`ContentArticlePage.tsx:66`, concepts route) = 3 `<h1>`s. Crawl `h1_count` not re-measured. |
| P1-HLDCONCEPTS-04-F02 | CONFIRMED | `idempotency`: same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-04-F03 | CONFIRMED | `kafka`: same mechanism = 3 `<h1>`s. The fetched live page loads with the title "Kafka". |
| P1-HLDCONCEPTS-04-F04 | CONFIRMED | `large-blob-handling`: same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-04-F05 | CONFIRMED | `load-balancing`: same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-04-F06 | CONFIRMED | `logical-clocks-truetime`: same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-04-F07 | CONFIRMED | `long-running-tasks`: same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-04-F08 | CONFIRMED | `message-queue-evolution`: same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-04-F09 | CONFIRMED | `loader.ts:86` sorts directory names, `registry.ts:242-251` emits concepts in that order, and `PrevNext.tsx:22-27` inherits it. Sorted positions 23-25 are elasticsearch, flink, idempotency, so Flink sits between Elasticsearch and Idempotency. Live prev/next text not re-measured. |
| P1-HLDCONCEPTS-04-F10 | CONFIRMED | Sorted position: idempotency 25th, between flink and kafka. Same mechanism. |
| P1-HLDCONCEPTS-04-F11 | CONFIRMED | Sorted position: kafka 26th, between idempotency and large-blob-handling. Same mechanism. |
| P1-HLDCONCEPTS-04-F12 | CONFIRMED | Sorted position: large-blob-handling 27th, between kafka and load-balancing. Same mechanism. |
| P1-HLDCONCEPTS-04-F13 | CONFIRMED | Sorted position: load-balancing 28th, between large-blob-handling and logical-clocks-truetime. Same mechanism. |
| P1-HLDCONCEPTS-04-F14 | CONFIRMED | Sorted position: logical-clocks-truetime 29th, between load-balancing and long-running-tasks. Same mechanism. |
| P1-HLDCONCEPTS-04-F15 | CONFIRMED | Sorted position: long-running-tasks 30th, between logical-clocks-truetime and message-queue-evolution. Same mechanism. |
| P1-HLDCONCEPTS-04-F16 | CONFIRMED | Sorted position: message-queue-evolution 31st, followed by message-queues (32nd). Same mechanism. |
| P1-HLDCONCEPTS-04-F17 | CANNOT TELL | The 390px overflow count (`wide: 6` for kafka) is a crawl measurement at a mobile viewport. Three Mermaid diagrams render with horizontal-scroll containers (`MermaidBlock.tsx:62` uses overflow-x-auto), but which six elements overflow at 390px cannot be established from source. No mobile-width DOM is re-measured here. Kept as CANNOT TELL, not cleared. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/hld-concepts/flink/` | P1-HLDCONCEPTS-04-F01 | P1 | Three `<h1>`s: wrapper title plus both source-doc titles. | Demote document titles in `03-hld-concepts/flink/*.md`, or demote rendered titles in the concepts route / `ContentArticlePage.tsx`. |
| `/hld-concepts/idempotency/` | P1-HLDCONCEPTS-04-F02 | P1 | Same three-`<h1>` defect. | Same. |
| `/hld-concepts/kafka/` | P1-HLDCONCEPTS-04-F03 | P1 | Same three-`<h1>` defect. | Same. |
| `/hld-concepts/large-blob-handling/` | P1-HLDCONCEPTS-04-F04 | P1 | Same three-`<h1>` defect. | Same. |
| `/hld-concepts/load-balancing/` | P1-HLDCONCEPTS-04-F05 | P1 | Same three-`<h1>` defect. | Same. |
| `/hld-concepts/logical-clocks-truetime/` | P1-HLDCONCEPTS-04-F06 | P1 | Same three-`<h1>` defect. | Same. |
| `/hld-concepts/long-running-tasks/` | P1-HLDCONCEPTS-04-F07 | P1 | Same three-`<h1>` defect. | Same. |
| `/hld-concepts/message-queue-evolution/` | P1-HLDCONCEPTS-04-F08 | P1 | Same three-`<h1>` defect. | Same. |
| `/hld-concepts/flink/` | P1-HLDCONCEPTS-04-F09 | P1 | Alphabetical sequencing instead of a prerequisite-led path. | Curated concept order in `apps/portal/src/content/registry.ts`. |
| `/hld-concepts/idempotency/` | P1-HLDCONCEPTS-04-F10 | P1 | Same ordering defect. | Same. |
| `/hld-concepts/kafka/` | P1-HLDCONCEPTS-04-F11 | P1 | Same ordering defect. | Same. |
| `/hld-concepts/large-blob-handling/` | P1-HLDCONCEPTS-04-F12 | P1 | Same ordering defect. | Same. |
| `/hld-concepts/load-balancing/` | P1-HLDCONCEPTS-04-F13 | P1 | Same ordering defect. | Same. |
| `/hld-concepts/logical-clocks-truetime/` | P1-HLDCONCEPTS-04-F14 | P1 | Same ordering defect. | Same. |
| `/hld-concepts/long-running-tasks/` | P1-HLDCONCEPTS-04-F15 | P1 | Same ordering defect. | Same. |
| `/hld-concepts/message-queue-evolution/` | P1-HLDCONCEPTS-04-F16 | P1 | Same ordering defect. | Same. |

## Level comparison

All eight pages show `intermediate` (uniform assignment at `registry.ts:250`; badge rendering not re-measured). P1 proposes promoting flink, kafka, logical-clocks-truetime and message-queue-evolution to `advanced` and retaining `intermediate` for idempotency, large-blob-handling, load-balancing and long-running-tasks. The depth evidence quoted in F10-F16 (retry/redelivery semantics, Kafka ISR/KRaft internals, L4/L7 comparisons, vector-clock concurrency, broker-generation comparisons) exists in source. I agree with all eight proposals.

## Not checked

- The 390px overflow count (F17) was not re-measured (mobile-width DOM).
- Live-site badge text, crawl H1 lists and `prev_next_links` beyond the single fetched page: not re-measured.
- Reviewer-follow-up from prior rounds: none.
