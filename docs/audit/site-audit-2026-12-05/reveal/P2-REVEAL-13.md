# P2-REVEAL-13 Findings

- Task ID: P2-REVEAL-13
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-13.md`
- Live site reachable: yes. Fetched `/reveal/solution/lld/youtube-top-k/` on 2026-12-06; the page loads with the browser title "System Design Prep". All other evidence is from `main` source (commit 2df0930f). Crawl counters such as `words_in_main` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 4 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 4 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-REVEAL-13-F01 | CONFIRMED | `solutions/lld-youtube-top-k.md` is 64 words (P1 crawl: 73); lines 7-11 say the comprehensive step-by-step answer is in the project directory and link to the Strong Answer (verified verbatim). The fuller answer exists at `02-lld-projects/youtube-top-k/STRONG-ANSWER.md` (730 words, verified; P1 cited lines 5-55, content confirmed in that range). |
| P1-REVEAL-13-F02 | CONFIRMED | No level badge on the route (page.tsx:31-36, verified). Conflict verified: `solutions/lld-youtube-top-k.md:3-5` says `**Difficulty:** Intermediate`, while `apps/portal/src/components/interview/interview-data.ts:1127-1131` and `apps/portal/src/content/registry.ts:81-84` both mark youtube-top-k advanced (verified verbatim). The full answer's CMS/heap trade-offs, synchronization, distributed aggregation, and idempotency hooks are present at `02-lld-projects/youtube-top-k/STRONG-ANSWER.md:5-12` and following (verified). |
| P1-REVEAL-13-F03 | CONFIRMED | `content/interviews.ts:74-91` sorts by `a.title.localeCompare(b.title)` (verified); `LEVEL-RUBRIC.md:18` orders by prerequisites, then level, then interview frequency and says alphabetical order is never a reason (verified). |
| P1-REVEAL-13-F04 | CONFIRMED | `app/reveal/solution/[type]/[slug]/page.tsx:31-36` renders only the article, no PrevNext (verified); `components/layout/Breadcrumb.tsx:35-44` links only known route segments and the route manifest registers individual reveal pages, no Reveal section index (verified in prior P2-REVEAL tasks). |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/reveal/solution/lld/youtube-top-k/` | P1-REVEAL-13-F01 | P1 | Stub page; the full answer lives only on GitHub. | `solutions/lld-youtube-top-k.md` |
| `/reveal/solution/lld/youtube-top-k/` | P1-REVEAL-13-F02 | P1 | No level badge; source says Intermediate while curated metadata says Advanced. | `solutions/lld-youtube-top-k.md`, `interview-data.ts`, `registry.ts` |
| `/reveal/solution/lld/youtube-top-k/` | P1-REVEAL-13-F03 | P1 | Ordering is alphabetical, against the rubric. | `content/interviews.ts` |
| `/reveal/solution/lld/youtube-top-k/` | P1-REVEAL-13-F04 | P1 | No previous/next navigation and no LLD reveal index link. | `app/reveal/solution/[type]/[slug]/page.tsx` |

## Level comparison

The page shows no level badge. P1 proposes Advanced for youtube-top-k, against the source's own Intermediate label, on the strength of the full answer's concurrency, distributed-processing, and idempotency content. That content exists (verified above). The Intermediate-to-Advanced call is a rubric judgment I did not independently re-derive; I have no evidence contradicting it, so I agree with the proposal with that caveat.

## Not checked

- Live-site `words_in_main` and `prev_next_links`: not re-measured (mechanisms confirmed in source; the live page itself was fetched and loads).
- Mobile viewport overflow: not measured (cannot render mobile).
- Check 3 external link crawl: not repeated; P1 reported no broken links.
- Reviewer-follow-up from prior rounds: none.
