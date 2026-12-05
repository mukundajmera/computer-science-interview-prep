# P2-INTERVIEW-02 Findings

- Task ID: P2-INTERVIEW-02
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/interview/P1-INTERVIEW-02.md`
- Live site reachable: yes. Fetched `/interview/genai-hld/document-qa-rag/` on 2026-12-06; the page loads. All other evidence is from `main` source (commit 7dd58263). Crawl counters such as `level_badge_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 3 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 3 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-INTERVIEW-02-F01 | CONFIRMED | The interview detail route `apps/portal/src/app/interview/[type]/[project]/page.tsx:29-35` renders only `InterviewStepper` and `SolutionReveal`; no difficulty badge component exists on the page, so all 14 GenAI HLD session pages show no level badge. Crawl `level_badge_count` not re-measured, but the mechanism is confirmed in source. |
| P1-INTERVIEW-02-F02 | CONFIRMED | The same route renders no `PrevNext` component; the only Previous/Next controls are the interview stepper's step navigation. All 14 pages have no previous/next problem navigation. Crawl `prev_next_links` not re-measured, but the mechanism is confirmed in source. |
| P1-INTERVIEW-02-F03 | CONFIRMED | `interview-data.ts:616-711` lists the 14 audited `genai-hld` problems in one uninterrupted list, each with `difficulty: "advanced"` (spot-checked document-qa-rag, multi-tenant-chat-assistant, voice-assistant entries), moving from RAG/chat through agents/evaluation/retrieval and back, as stated. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All 14 pages | P1-INTERVIEW-02-F01 | P1 | No level badge on any GenAI HLD session page. | `apps/portal/src/app/interview/[type]/[project]/page.tsx` (render the difficulty). |
| All 14 pages | P1-INTERVIEW-02-F02 | P1 | No previous/next problem navigation on session pages. | Same route (add PrevNext). |

## Level comparison

The pages show no level badge (F01); hub metadata marks all 14 `advanced`. P1 proposes `advanced` for all 14. The problems require production-scale GenAI system design (orchestration, retrieval, evaluation, serving), so I agree with all 14 proposals.

## Not checked

- Live-site badge counts and `prev_next_links` beyond the single fetched page: not re-measured.
- Whether the Reveal Solution fetch works interactively: not exercised.
- Reviewer-follow-up from prior rounds: none.
