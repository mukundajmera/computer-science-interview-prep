# P2-REVEAL-07 Findings

- Task ID: P2-REVEAL-07
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-07.md`
- Live site reachable: yes. Fetched `/reveal/solution/hld/news-feed/` on 2026-12-06; the page loads. All other evidence is from `main` source (commit eddc2cac). Crawl counters such as `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 3 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 3 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-REVEAL-07-F01 | CONFIRMED | `solutions/hld-job-scheduler.md:15-23` and `solutions/hld-metrics-monitoring.md:15-23` repeat the identical generic outline verbatim: "API + idempotency contract first. / Metadata store + durable log + worker pipeline. / Query-optimized serving path..." followed by "Correctness under retries and replay. / Hotspot/cardinality controls. / Cost-aware retention strategy." (both verified). P1's claim that payment-system, live-comments, online-auction and price-tracking-service follow the same template is consistent with these two spot checks; I verified two of the six files directly. |
| P1-REVEAL-07-F02 | CONFIRMED | `solutions/hld-content-moderation.md:3` labels the page "**Difficulty:** Advanced" (the label is at line 3; P1 cited the 9-51 range for the content), and the body at 9-12 onward is brief phase/bullet content with no scale targets (verified). The rubric-fit assessment is P1's judgment. |
| P1-REVEAL-07-F03 | CONFIRMED | `reveal/solution/[type]/[slug]/page.tsx:31-36` renders only the article + MarkdownRenderer, no PrevNext; `Breadcrumb.tsx:35-44` links only crumbs flagged `isRoute` (verified). Crawl `prev_next_links` not re-measured. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| Six HLD solution pages | P1-REVEAL-07-F01 | P1 | Same generic metadata-store/log/worker outline repeated across solutions. | The six `solutions/hld-*.md` files |
| `/reveal/solution/hld/content-moderation/` | P1-REVEAL-07-F02 | P1 | Labeled Advanced with no scale targets or deep design content (P1's rubric judgment). | `solutions/hld-content-moderation.md` |
| All twelve pages | P1-REVEAL-07-F03 | P1 | No previous/next navigation. | `app/reveal/solution/[type]/[slug]/page.tsx` |

## Level comparison

The pages show no level badges. P1 proposes 5 pages as Advanced: `/reveal/solution/hld/collaborative-doc-editor/`, `/reveal/solution/hld/content-moderation-platform/`, `/reveal/solution/hld/distributed-cache/`, `/reveal/solution/hld/news-feed/` and `/reveal/solution/hld/quick-commerce-delivery/`; and the other seven as Intermediate, including demoting content-moderation from its source's Advanced label (F02). The cited content evidence exists in source (verified above). The proposals rest on rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals.

## Not checked

- Live-site `prev_next_links` per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- The remaining four files under F01 (payment-system, live-comments, online-auction, price-tracking-service): not individually spot-checked (two of six verified with identical text).
- Solution content rendering on the live site: not re-measured.
- Reviewer-follow-up from prior rounds: none.
