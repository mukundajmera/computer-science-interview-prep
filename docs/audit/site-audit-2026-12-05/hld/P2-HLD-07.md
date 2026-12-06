# P2-HLD-07 Findings

- Task ID: P2-HLD-07
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/hld/P1-HLD-07.md`
- Live site reachable: yes. Fetched `/hld/tools/` on 2026-12-06; the fetch returned no extractable content (CRAWL_EMPTY_CONTENT), consistent with P1's `words_in_main: 20` for a nearly empty page. All other evidence is from `main` source (commit 250b3ed4). Crawl counters such as `h1_count`, `prev_next_links` and `level_badges_shown` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 13 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 13 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-HLD-07-F01 | CONFIRMED | `04-hld-projects/tools/` contains only `lint_pack.py` (no `PROBLEM.md`, no `DESIGN.md`). The registry marks a project `complete` only when both problem and design exist (`registry.ts:278`: `status: problem && design ? "complete" : "coming-soon"`), so `tools` is coming-soon, yet the HLD route still serves `/hld/tools/`; a live fetch on 2026-12-06 returned no extractable content, consistent with the 20-word crawl. |
| P1-HLD-07-F02 | CONFIRMED | `typeahead-autocomplete` has 8 Markdown files, each with one fence-aware `# ` heading; the 8 mapped docs render under the wrapper `<h1>` (`ContentArticlePage.tsx:66`, `app/hld/[project]/page.tsx:51-69`) = 9 `<h1>`s. `PROBLEM.md:1` is `# Problem Statement: Typeahead Autocomplete`. Crawl H1 list not re-measured. |
| P1-HLD-07-F03 | CONFIRMED | `unique-id-generator`: same mechanism = 9 `<h1>`s. `PROBLEM.md:1` is `# Unique ID Generator Problem`. |
| P1-HLD-07-F04 | CONFIRMED | `url-shortener`: same mechanism = 9 `<h1>`s. `PROBLEM.md` has YAML frontmatter on lines 1-6 and its H1 `# URL Shortener System` at line 11, as cited. |
| P1-HLD-07-F05 | CONFIRMED | `video-recommendations`: same mechanism = 9 `<h1>`s. `PROBLEM.md:1` is `# Video Recommendations`. |
| P1-HLD-07-F06 | CONFIRMED | `video-streaming`: same mechanism = 9 `<h1>`s. `PROBLEM.md:1` is `# Video Streaming Platform`. |
| P1-HLD-07-F07 | CONFIRMED | `web-crawler`: same mechanism = 9 `<h1>`s. `PROBLEM.md:1` is `# Web Crawler`. |
| P1-HLD-07-F08 | CONFIRMED | Unlisted IDs default to `intermediate` (`registry.ts:28-29`: "items not listed default to intermediate"). `typeahead-autocomplete/PROBLEM.md:51` states 10M DAU, line 32 states a 100K QPS design headroom, and line 31 describes Kafka/offline snapshot updates. Advanced-scale material under the default badge. |
| P1-HLD-07-F09 | CONFIRMED | Same default (`registry.ts:28-29`). `unique-id-generator/PROBLEM.md:33` requires 100,000 avg and 500,000+ peak IDs/sec globally (P1's "500K+ peak IDs/sec"), line 25 requires multi-datacenter operation, and line 36 specifies a 69+ year lifespan from a custom epoch. |
| P1-HLD-07-F10 | CONFIRMED | `registry.ts:91` maps `url-shortener` to `beginner` (P1 cited lines 90-92; the entry is on line 91). `url-shortener/PROBLEM.md:5-6` frontmatter names caching and consistent-hashing theory docs as prerequisites. |
| P1-HLD-07-F11 | CONFIRMED | Same default (`registry.ts:28-29`). `video-recommendations/PROBLEM.md:25` states a 1B-DAU / 1B+ catalog class, line 32 requires multi-stage retrieval/ranking, and line 47 derives ~231K average / ~700K peak QPS. |
| P1-HLD-07-F12 | CONFIRMED | `04-hld-projects/tools/` has no lesson (only `lint_pack.py`), and the default at `registry.ts:28-29` assigns it `intermediate`. Live fetch corroborates a nearly empty page (see F01). |
| P1-HLD-07-F13 | CONFIRMED | `loader.ts:86` sorts directory names alphabetically and `PrevNext.tsx:22-27` inherits registry order. Sorted positions 50-52 are exactly unique-id-generator, url-shortener, video-recommendations, so the beginner URL Shortener follows an intermediate page and precedes another. Live prev/next text not re-measured. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/hld/tools/` | P1-HLD-07-F01 | P1 | A directory with no lesson content serves a nearly empty `/hld/tools/` page. | Remove the directory, add the lesson, or hide unrated projects in `apps/portal/src/content/registry.ts` / the HLD route. |
| `/hld/typeahead-autocomplete/` | P1-HLD-07-F02 | P1 | Nine `<h1>`s: wrapper title plus 8 bundled-document titles. | Demote document titles in `04-hld-projects/typeahead-autocomplete/*.md`, or demote rendered titles in `apps/portal/src/components/ContentArticlePage.tsx` / the HLD route. |
| `/hld/unique-id-generator/` | P1-HLD-07-F03 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/url-shortener/` | P1-HLD-07-F04 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/video-recommendations/` | P1-HLD-07-F05 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/video-streaming/` | P1-HLD-07-F06 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/web-crawler/` | P1-HLD-07-F07 | P1 | Same nine-`<h1>` defect. | Same. |
| `/hld/typeahead-autocomplete/` | P1-HLD-07-F08 | P1 | Level badge mismatch: advanced-scale material under the default intermediate badge. | Difficulty map in `apps/portal/src/content/registry.ts`. |
| `/hld/unique-id-generator/` | P1-HLD-07-F09 | P1 | Level badge mismatch. | Same. |
| `/hld/url-shortener/` | P1-HLD-07-F10 | P1 | Level badge mismatch: beginner badge despite named HLD prerequisites and scale content. | Same. |
| `/hld/video-recommendations/` | P1-HLD-07-F11 | P1 | Level badge mismatch. | Same. |
| `/hld/tools/` | P1-HLD-07-F12 | P1 | Empty project still carries an intermediate badge. | Same registry/routing change as F01. |
| HLD project sequence | P1-HLD-07-F13 | P1 | Alphabetical sequencing places beginner URL Shortener between intermediate pages. | `apps/portal/src/content/registry.ts` / `apps/portal/src/content/loader.ts` (curated HLD order). |

## Level comparison

P1 proposes: `/hld/tools/` unrated (hide the badge), typeahead-autocomplete and unique-id-generator and video-recommendations to `advanced`, url-shortener to `intermediate`, and retain `advanced` for video-streaming and web-crawler. The cited content evidence exists in each project's source (verified above). I agree with all seven proposals.

## Not checked

- Live-site badge text, crawl H1 lists, `prev_next_links` and `words_in_main` were not re-measured beyond the single fetched page (which returned no extractable content for `/hld/tools/`).
- Reviewer-follow-up from prior rounds: none.
