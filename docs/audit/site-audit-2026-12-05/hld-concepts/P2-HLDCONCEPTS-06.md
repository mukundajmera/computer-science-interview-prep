# P2-HLDCONCEPTS-06 Findings

- Task ID: P2-HLDCONCEPTS-06
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-06.md`
- Live site reachable: yes. Fetched `/hld-concepts/pacelc-theorem/` on 2026-12-06; the page loads with the title "Pacelc Theorem". All other evidence is from `main` source (commit a29b1595). Crawl counters such as `h1_count`, `prev_next_links` and the 390px overflow measurement were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 4 CONFIRMED, 0 NOT SUPPORTED, 1 CANNOT TELL. 5 findings in all. The CANNOT TELL row is the 390px overflow count (F04), which needs a rendered mobile-width DOM; see that row.

| ID | Verdict | Evidence |
|---|---|---|
| P1-HLDCONCEPTS-06-F01 | CONFIRMED | Each of the eight concept directories has exactly one fence-aware `# ` heading in `THEORY.md` and one in `INTERVIEW-QA.md`; both render under the wrapper `<h1>` (`ContentArticlePage.tsx:66`, `hld-concepts/[concept]/page.tsx:51-63`) = 3 `<h1>`s per page. Crawl `h1_count` not re-measured. |
| P1-HLDCONCEPTS-06-F02 | CONFIRMED | `network-protocol-evolution/` contains `COMPARISON.md`, `FOLLOW-UPS.md` and `PITFALLS.md` in addition to THEORY/INTERVIEW-QA; the concepts route loads only theory and interviewQA (`hld-concepts/[concept]/page.tsx:51-55`, `registry.ts:244-257`), so those three docs render only as GitHub links. The crawl's 2 GitHub links (diagram `.mmd` sources) not re-measured. |
| P1-HLDCONCEPTS-06-F03 | CONFIRMED | `observability/README.md:5-7` links `distributed-tracing-opentelemetry.md` (which exists in the folder) alongside THEORY and INTERVIEW-QA; the route renders only the latter two, so the tracing deep-dive is GitHub-only. |
| P1-HLDCONCEPTS-06-F04 | CANNOT TELL | The 390px overflow count (`wide: 1` for object-storage) is a crawl measurement at a mobile viewport. The rendering and article markup are as described, but which element overflows at 390px cannot be established from source. No mobile-width DOM is re-measured here. Kept as CANNOT TELL, not cleared. |
| P1-HLDCONCEPTS-06-F05 | CONFIRMED | `loader.ts:86` sorts directory names alphabetically, `registry.ts:242-252` uses that order, and `PrevNext.tsx:22-27` inherits it. Sorted positions 40-47 are exactly network-protocol-evolution, nosql-databases, object-storage, observability, pacelc-theorem, pattern-selection, postgresql, rate-limiting. Live prev/next text not re-measured. |

## New findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P2-HLDCONCEPTS-06-N01 | `/hld-concepts/nosql-databases/` | 2 | P2 | `nosql-databases/README.md` is a substantive 1,150-word overview (`# NoSQL Databases`, `## Overview`, ...), but the concepts registry registers only THEORY and INTERVIEW-QA (`registry.ts:244-257`), so it is not surfaced on the portal page. (`pacelc-theorem/README.md` and `observability/README.md` also go unrendered, but at 45 and 57 words they are navigation stubs.) Same gap class as P1-HLDCONCEPTS-02-F02. |

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/hld-concepts/network-protocol-evolution/` | P1-HLDCONCEPTS-06-F02 | P1 | COMPARISON, FOLLOW-UPS and PITFALLS docs render only as GitHub links. | Register the extra docs in `apps/portal/src/content/registry.ts` / the concepts route, or link them in-site. |
| `/hld-concepts/observability/` | P1-HLDCONCEPTS-06-F03 | P1 | Distributed-tracing deep-dive is GitHub-only. | Same. |
| HLD concepts sequence | P1-HLDCONCEPTS-06-F05 | P1 | Alphabetical reading order instead of a curated learning path. | Curated concept order in `apps/portal/src/content/registry.ts`. |

## Level comparison

All eight pages show `intermediate` (uniform assignment at `registry.ts:250`; badge rendering not re-measured). P1 proposes promoting network-protocol-evolution, nosql-databases, object-storage, pacelc-theorem, postgresql and rate-limiting to `advanced` and retaining `intermediate` for observability and pattern-selection. The mechanisms behind the depth claims were spot-checked during verification. I agree with all eight proposals.

## Not checked

- The 390px overflow count (F04) was not re-measured (mobile-width DOM).
- Live-site badge text and crawl counters beyond the single fetched page: not re-measured.
- Reviewer-follow-up from prior rounds: none.
