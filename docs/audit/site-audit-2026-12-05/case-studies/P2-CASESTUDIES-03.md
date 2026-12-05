# P2-CASESTUDIES-03 Findings

- Task ID: P2-CASESTUDIES-03
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/case-studies/P1-CASESTUDIES-03.md`
- Live site reachable: not checked. Phase 2 is a repo-only pass; all evidence below is from `main` source (commit 05a9be00). Eleven flagged external URLs were fetched once each from outside the repo on 2026-12-06 (results noted per finding); no interactive browser or viewport measurement was used.

## Finding check

Verdict tally: 10 CONFIRMED, 1 CONFIRMED on cause with exact counts CANNOT TELL (F03), 2 CANNOT TELL (F05, F07). 13 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-CASESTUDIES-03-F01 | CONFIRMED | All 4 READMEs open with a `# ...` h1 (`twitter-timeline` line 1, `uber-realtime` line 10, `whatsapp-messaging` line 10, `youtube-video` line 1); `apps/portal/src/components/content/ContentArticlePage.tsx` line 66 renders a second `<h1>{title}</h1>`. |
| P1-CASESTUDIES-03-F02 | CONFIRMED | `apps/portal/src/lib/utils.ts` lines 2-7 capitalizes only the first letter per token, producing `Whatsapp Messaging` and `Youtube Video` (README h1s read `WhatsApp Messaging Architecture` and `YouTube Video Platform Architecture`). |
| P1-CASESTUDIES-03-F03 | CONFIRMED (cause); exact element counts CANNOT TELL | `apps/portal/src/app/globals.css` lines 25-28 set `overflow-x: clip` and the file has no `overflow-wrap`/`break-words` rule (grep finds none); long raw URLs used as link text sit at `case-studies/twitter-timeline/README.md` lines 426 and 434 and `case-studies/whatsapp-messaging/README.md` lines 472 and 480. The `wide` counts were not re-measured. |
| P1-CASESTUDIES-03-F04 | CONFIRMED | Fetched 2026-12-06: `https://www.infoq.com/articles/twitter-heron/` (line 416) and `https://techcrunch.com/2010/09/07/justin-bieber-twitter/` (line 426) were both not found. |
| P1-CASESTUDIES-03-F05 | CANNOT TELL | `https://blog.twitter.com/engineering` (line 413) and `https://blog.twitter.com/engineering/en_us/a/2014/building-a-distributed-log-for-twitter` (line 434) were not retrievable by the fetcher on 2026-12-06 (source unavailable, distinct from a plain not-found). Whether they load in an interactive browser or have moved to `blog.x.com` was not checked. |
| P1-CASESTUDIES-03-F06 | CONFIRMED | Fetched 2026-12-06, all 5 not found: `eng.uber.com/h3/` (line 435), `eng.uber.com/schemaless-part-one/` (436), `eng.uber.com/tech-talks-uber-dispatch-system/` (437), `eng.uber.com/intro-to-ringpop/` (438), `infoq.com/presentations/uber-real-time-market-platform/` (439). |
| P1-CASESTUDIES-03-F07 | CANNOT TELL | `https://www.uber.com/en-AU/blog/schemaless-part-one-design/` (line 449): Phase 1 recorded HTTP 406 (which can come from automated-client blocking) and this pass's fetcher reported not found. The two results differ and neither is a human-browser check, so the link is not shown to be dead. |
| P1-CASESTUDIES-03-F08 | CONFIRMED | `case-studies/twitter-timeline/README.md` line 415 and `case-studies/whatsapp-messaging/README.md` lines 407-410 link article/talk citations to publisher homepages only (`highscalability.com`, `wired.com`, `erlang-factory.com`, `engineering.fb.com`). |
| P1-CASESTUDIES-03-F09 | CONFIRMED | `https://youtube-eng.googleblog.com/2015/01/youtube-now-defaults-to-html5-video.html` (`case-studies/youtube-video/README.md` line 464) was not found when fetched on 2026-12-06. |
| P1-CASESTUDIES-03-F10 | CONFIRMED | `case-studies/youtube-video/README.md` line 473 references `` `04-hld-projects/realtime-metrics-platform/` `` and `` `02-lld-projects/youtube-top-k/` `` as unlinked inline code; both directories exist in the repo. |
| P1-CASESTUDIES-03-F11 | CONFIRMED | `apps/portal/src/content/registry.ts` line 382 hardcodes `difficulty: "advanced"`; `uber-realtime/README.md` line 3 and `whatsapp-messaging/README.md` line 3 carry `difficulty: 3` frontmatter while `twitter-timeline` and `youtube-video` have none; `case-studies/README.md` lines 88-109 list `twitter-timeline` under Beginner and `whatsapp-messaging`/`youtube-video` under Intermediate. |
| P1-CASESTUDIES-03-F12 | CONFIRMED | `apps/portal/src/content/loader.ts` line 86 sorts directory names alphabetically; the four pages sit at the end of the section in alphabetical order. |
| P1-CASESTUDIES-03-F13 | CONFIRMED | Verified each cited defect: `## 📚 Sources` mid-article at `twitter-timeline:411`, `uber-realtime:432`, `whatsapp-messaging:405`; the `Interview Mapping Update (March 2026)` addendum below Sources at `youtube-video:471-473`; `Source: [not public]` at `twitter-timeline:442`, `uber-realtime:457` and `:465`, `whatsapp-messaging:464`, `youtube-video:405`; all-`N/A` Scale cells at `youtube-video:425-431`; contradictions `uber-realtime:367` (H3 2017) vs `:473` (H3 2016), `youtube-video:332` (Vitess 2012) vs `:429` (2011), `whatsapp-messaging:35` (`~50` engineers) vs `:369` (`55` engineers); the typo `unreachabe` exists once at `whatsapp-messaging:479`. |

## New findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P2-CASESTUDIES-03-N01 | `/case-studies/twitter-timeline/`, `/case-studies/whatsapp-messaging/`, `/case-studies/uber-realtime/` | 7 | P2 | Raw URLs used as their own link text at `twitter-timeline/README.md` lines 426 and 434, `whatsapp-messaging/README.md` lines 472 and 480, and `uber-realtime/README.md` line 449. Lines 426, 434, 472 and 480 repeat the F03 pattern; only `uber-realtime/README.md` line 449 is new here. Reads as filler and may worsen mobile overflow. | Give each link descriptive text, matching the Sources list style. |

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-CASESTUDIES-03-F01 | All 4 pages | P1 | `apps/portal/src/components/content/ContentArticlePage.tsx` (or strip the Markdown h1) |
| P1-CASESTUDIES-03-F04 | `/case-studies/twitter-timeline/` | P1 | `case-studies/twitter-timeline/README.md` lines 416 and 426 (dead links) |
| P1-CASESTUDIES-03-F06 | `/case-studies/uber-realtime/` | P1 | `case-studies/uber-realtime/README.md` lines 435-439 (5 dead links) |
| P1-CASESTUDIES-03-F09 | `/case-studies/youtube-video/` | P1 | `case-studies/youtube-video/README.md` line 464 (dead link) |
| P1-CASESTUDIES-03-F12 | All 4 pages | P1 | `apps/portal/src/content/registry.ts` (explicit prerequisite order) |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/case-studies/twitter-timeline/` | advanced | advanced | advanced (4+ HLD prerequisites, 143K peak TPS, hybrid fan-out trade-offs) | Yes |
| `/case-studies/uber-realtime/` | advanced | advanced | advanced (H3 vs S2 indexing, SWIM gossip, 10M updates/sec) | Yes |
| `/case-studies/whatsapp-messaging/` | advanced | advanced | advanced (Erlang/BEAM tuning, Signal E2E, multi-device ordering) | Yes |
| `/case-studies/youtube-video/` | advanced | advanced | advanced (Vitess sharding, Colossus, DASH transcoding) | Yes |

## Not checked

- Live site rendering (no browser crawl in this pass): h1 counts, overflow counts and prev/next link text are confirmed from source code paths, not re-measured on the rendered site.
- Interactive browser check of the two `blog.twitter.com` URLs (F05) and the `uber.com/en-AU` URL (F07); bot/WAF blocking cannot be distinguished from dead links by a fetcher.
- Mobile 390 px `wide` element counts for F03 (CSS cause confirmed; counts come from the Phase 1 crawl).
- Dark mode, Mermaid dark-theme rendering, and interactive UI.
- Whether the confirmed-dead external links have live replacements (finding replacements is fix work, not audit work).
- Pages assigned to P1-CASESTUDIES-01 and P1-CASESTUDIES-02.
