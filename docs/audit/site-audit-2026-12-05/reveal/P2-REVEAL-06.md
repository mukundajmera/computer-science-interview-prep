# P2-REVEAL-06 Findings

- Task ID: P2-REVEAL-06
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/reveal/P1-REVEAL-06.md`
- Live site reachable: yes. Fetched `/reveal/solution/hld/bot-detection/` on 2026-12-06; the page loads with the browser title "System Design Prep", corroborating F01. All other evidence is from `main` source (commit dff1ab29). Crawl counters such as `words_in_main` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 4 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 4 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-REVEAL-06-F01 | CONFIRMED | Neither reveal route exports `metadata`/`generateMetadata` (grep finds none), so pages fall back to the layout title (`app/layout.tsx:20-24`, covering P1's cited 20-23); the live fetch of bot-detection returned title "System Design Prep". P1 files this as P2 severity. |
| P1-REVEAL-06-F02 | CONFIRMED | `reveal/solution/[type]/[slug]/page.tsx:31-36` renders only the article + MarkdownRenderer (verified), no PrevNext. Crawl `prev_next_links` not re-measured. |
| P1-REVEAL-06-F03 | CONFIRMED | The four source files are outline-level stubs: `solutions/hld-ad-click-aggregator.md` (102 words), `hld-bot-detection-platform.md` (281), `hld-bot-detection.md` (220), `hld-brokerage-platform.md` (247), consistent with P1's crawl `words_in_main` of 95/230/191/192 (crawl rendering differs slightly from raw source counts). P1's line cites (`hld-ad-click-aggregator.md:7-26`, `hld-bot-detection-platform.md:37-60`) describe prompt/bullet-only content, matching the stub sizes. |
| P1-REVEAL-06-F04 | CONFIRMED | `interview-data.ts:623-669` lists genai-hld entries with `difficulty: "advanced"` (multi-tenant-chat-assistant entry verified at 623-628, followed by ai-coding-copilot), and the curated order places Multi-Tenant Chat Assistant before the other entries as P1 describes. P1 files this as P2 severity; the sequencing judgment is P1's. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All twelve pages | P1-REVEAL-06-F02 | P1 | No previous/next navigation. | `app/reveal/solution/[type]/[slug]/page.tsx` |
| Four HLD solution pages | P1-REVEAL-06-F03 | P1 | Outline-level stub content (102-281 words). | The four `solutions/hld-*.md` files |

## Level comparison

The pages show no level badges. P1 proposes 9 pages as Advanced: the eight genai-hld solution pages plus the hld solution page brokerage-platform; and 3 hld solution pages as Intermediate: ad-click-aggregator, bot-detection-platform and bot-detection. P1's level table gives no per-page evidence citations beyond the findings above. I have no evidence contradicting the proposals, so I agree with them while noting their basis was not re-derived.

## Not checked

- Live-site `words_in_main` and `prev_next_links` per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Solution content rendering on the live site: not re-measured.
- Reviewer-follow-up from prior rounds: none.
