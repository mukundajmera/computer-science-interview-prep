# P2-HLDCONCEPTS-01 Findings

- Task ID: P2-HLDCONCEPTS-01
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/hld-concepts/P1-HLDCONCEPTS-01.md`
- Live site reachable: yes. Fetched `/hld-concepts/cap-theorem/` on 2026-12-06; the page loads with the title "Cap Theorem". All other evidence is from `main` source (commit 6fd19776). Crawl counters such as `h1_count`, `level_badge_count` and `level_badges_shown` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 15 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 15 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-HLDCONCEPTS-01-F01 | CONFIRMED | `registry.ts:242-251` builds HLD concepts from `listDirs("03-hld-concepts")`, which sorts directory names (`loader.ts:86`); `PrevNext.tsx:22-27` inherits that order. `03-hld-concepts/README.md:183-200` recommends CAP Theorem, then Relational vs NoSQL Databases, then Caching as the foundation order, which the alphabetical listing does not follow. |
| P1-HLDCONCEPTS-01-F02 | CONFIRMED | `registry.ts:250` assigns every HLD concept `difficulty: "intermediate"` unconditionally. The uniform badge mechanism is confirmed in source; the crawl's `level_badge_count: 64` was not re-measured. |
| P1-HLDCONCEPTS-01-F03 | CONFIRMED | The concepts page renders the wrapper `<h1>` (`ContentArticlePage.tsx:66`) plus both source docs; `api-design/THEORY.md:1` is `# API Design` and `api-design/INTERVIEW-QA.md:1` is `# Interview Questions: API Design` = 3 `<h1>`s. Crawl `h1_count` not re-measured. |
| P1-HLDCONCEPTS-01-F04 | CONFIRMED | `api-gateway/THEORY.md:1` is `# API Gateway`, `INTERVIEW-QA.md:1` is `# Interview Questions: API Gateway`; same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-01-F05 | CONFIRMED | `cache-invalidation-patterns/THEORY.md:1` is `# Cache Invalidation Disasters & Mitigations`, `INTERVIEW-QA.md:1` is `# Cache Invalidation Patterns - Interview Q&A`; same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-01-F06 | CONFIRMED | `caching/THEORY.md` has frontmatter on lines 1-7; its sole fence-aware `# ` heading is `# Caching` at line 8 (P1 cited line 1; a second `# Check cache first` at line 103 sits inside a code fence). `INTERVIEW-QA.md:1` is `# Interview Questions: Caching`; same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-01-F07 | CONFIRMED | `cap-theorem/THEORY.md:1` is `# CAP Theorem`, `INTERVIEW-QA.md:1` is `# Interview Questions: CAP Theorem`; same mechanism = 3 `<h1>`s. The fetched live page loads with the title "Cap Theorem". |
| P1-HLDCONCEPTS-01-F08 | CONFIRMED | `cassandra/THEORY.md:1` is `# Cassandra: Deep Dive and Architecture`, `INTERVIEW-QA.md:1` is `# Interview Questions: Cassandra`; same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-01-F09 | CONFIRMED | `cdn/THEORY.md:1` is `# Content Delivery Network (CDN)`, `INTERVIEW-QA.md:1` is `# Interview Questions: CDN (Content Delivery Network)`; same mechanism = 3 `<h1>`s. |
| P1-HLDCONCEPTS-01-F10 | CONFIRMED | `api-gateway/THEORY.md:256` begins with the literal characters `\n## Conclusion\n\n` followed by prose, verbatim. The portal consumes the file as Markdown, so the escapes are not line breaks or a heading. |
| P1-HLDCONCEPTS-01-F11 | CONFIRMED | `cache-invalidation-patterns/THEORY.md:131-139` uses `$...$` and `\frac` math (Bloom-filter sizing: `$m = -\frac{n \ln p}{(\ln 2)^2}$` and related lines, verbatim). The portal loader has no math plugin, so these render as raw text. |
| P1-HLDCONCEPTS-01-F12 | CONFIRMED | `api-gateway/THEORY.md:19-22` compares Gateway vs Service Mesh; lines 68-70 introduce the Control Plane vs Data Plane split. Advanced material under the uniform intermediate badge. |
| P1-HLDCONCEPTS-01-F13 | CONFIRMED | `cache-invalidation-patterns/THEORY.md:60-62` covers the update-DB-then-delete-cache race condition; the Bloom-filter sizing at lines 131-139 (see F11) confirms the depth claim. |
| P1-HLDCONCEPTS-01-F14 | CONFIRMED | `cassandra/THEORY.md:12-14` covers partition-key hashing and clustering columns; lines 35-37 cover replication factor, consistency levels and the `W + R > RF` quorum rule. As stated. |
| P1-HLDCONCEPTS-01-F15 | CONFIRMED | `cdn/THEORY.md:98-100` introduces Anycast vs GeoDNS routing; lines 140-142 tabulate cost, complexity and control trade-offs. As stated. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| /hld-concepts/ | P1-HLDCONCEPTS-01-F01 | P1 | Alphabetical reading order contradicts the repo's recommended learning order. | Curate concept order in `apps/portal/src/content/registry.ts` (the README's recommended order is the reference). |
| /hld-concepts/ | P1-HLDCONCEPTS-01-F02 | P1 | Every concept gets an unconditional intermediate badge. | Per-concept difficulty in `apps/portal/src/content/registry.ts`. |
| /hld-concepts/api-design/ | P1-HLDCONCEPTS-01-F03 | P1 | Three `<h1>`s: wrapper plus both source-doc titles. | Demote document titles in `03-hld-concepts/api-design/*.md`, or demote rendered titles in the concepts route / `ContentArticlePage.tsx`. |
| /hld-concepts/api-gateway/ | P1-HLDCONCEPTS-01-F04 | P1 | Same three-`<h1>` defect. | Same. |
| /hld-concepts/cache-invalidation-patterns/ | P1-HLDCONCEPTS-01-F05 | P1 | Same three-`<h1>` defect. | Same. |
| /hld-concepts/caching/ | P1-HLDCONCEPTS-01-F06 | P1 | Same three-`<h1>` defect. | Same. |
| /hld-concepts/cap-theorem/ | P1-HLDCONCEPTS-01-F07 | P1 | Same three-`<h1>` defect. | Same. |
| /hld-concepts/cassandra/ | P1-HLDCONCEPTS-01-F08 | P1 | Same three-`<h1>` defect. | Same. |
| /hld-concepts/cdn/ | P1-HLDCONCEPTS-01-F09 | P1 | Same three-`<h1>` defect. | Same. |
| /hld-concepts/api-gateway/ | P1-HLDCONCEPTS-01-F12 | P1 | Level badge mismatch: advanced material under intermediate badge. | Difficulty assignment in `apps/portal/src/content/registry.ts`. |
| /hld-concepts/cache-invalidation-patterns/ | P1-HLDCONCEPTS-01-F13 | P1 | Level badge mismatch. | Same. |
| /hld-concepts/cassandra/ | P1-HLDCONCEPTS-01-F14 | P1 | Level badge mismatch. | Same. |
| /hld-concepts/cdn/ | P1-HLDCONCEPTS-01-F15 | P1 | Level badge mismatch. | Same. |

## Level comparison

All eight pages show `intermediate` (uniform assignment at `registry.ts:250`; badge rendering not re-measured). P1 proposes: `/hld-concepts/` to beginner, api-gateway / cache-invalidation-patterns / cassandra / cdn to advanced, and retain intermediate for api-design, caching and cap-theorem. The cited content evidence exists in source (verified above). I agree with all eight proposals.

## Not checked

- Live-site badge text and crawl counters (`h1_count`, `level_badge_count`) beyond the single fetched page: not re-measured.
- Reviewer-follow-up from prior rounds: none.
