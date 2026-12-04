task id: P1-HLDCONCEPTS-01
Round A: Copilot CLI
Round B: AGY CLI (Gemini 4 Hydrogen medium)
date: 2026-12-04

Evidence: orchestrator crawl of the live site on 2026-12-04 (static HTML); client-side rendering not observed.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-HLDCONCEPTS-01-F01 | /hld-concepts/ | 1 Renders | P2 | Evidence pack: the section page has 206 article words and 65 site links, but no substantive lesson body is present beyond a catalog; source `03-hld-concepts/README.md` is a topic list and dependency map. | Add a short section purpose and prerequisite path, or keep this as a navigation index with a clear index introduction. |
| P1-HLDCONCEPTS-01-F02 | /hld-concepts/ | 5 Order | P1 | Evidence pack: the live list is ordered Api Design through Zookeeper alphabetically. Source `03-hld-concepts/README.md` has a separate recommended learning order beginning CAP Theorem, then relational versus NoSQL databases, then caching. | Replace alphabetical presentation with prerequisite-based grouping and a named beginner-to-advanced path. |
| P1-HLDCONCEPTS-01-F03 | /hld-concepts/ | 6 Navigation | P1 | Evidence pack: `/hld-concepts/` has a breadcrumb but `previous/next nav: False`. | Add previous/next links only if a reading sequence is defined; at minimum add a clear link back to the section root and a start-page link. |
| P1-HLDCONCEPTS-01-F04 | /hld-concepts/api-design/ | 1 Renders | P1 | Evidence pack: `/hld-concepts/api-design/` contains three h1 elements: `Api Design`, `API Design`, and `Interview Questions: API Design`. | Render one page h1 and demote embedded lesson and interview headings to h2. |
| P1-HLDCONCEPTS-01-F05 | /hld-concepts/api-design/ | 3 Links | P1 | Evidence pack: 2 GitHub links, named `Pagination selection` and `Versioning evolution flow`; no dead links were reported. Source `03-hld-concepts/api-design/README.md` identifies diagram files and code versions that are not part of the portal route. | Keep the core diagrams and code-version summary on the page; retain GitHub only as an optional source link. |
| P1-HLDCONCEPTS-01-F06 | /hld-concepts/api-design/ | 5 Order | P1 | Evidence pack: article navigation follows the registry's alphabetical order. Source `apps/portal/src/components/content/PrevNext.tsx` says registry order is reading order, and `apps/portal/src/content/registry.ts` discovers HLD concept directories before using that order. | Add API Design after basic HTTP/API contract prerequisites and before API Gateway or more advanced service topics. |
| P1-HLDCONCEPTS-01-F07 | /hld-concepts/api-gateway/ | 1 Renders | P1 | Evidence pack: `/hld-concepts/api-gateway/` contains three h1 elements: `Api Gateway`, `API Gateway`, and `Interview Questions: API Gateway`. | Render one page h1 and demote the Markdown lesson and interview headings to h2. |
| P1-HLDCONCEPTS-01-F08 | /hld-concepts/api-gateway/ | 3 Links | P1 | Evidence pack: 3 GitHub links, named `API Gateway components`, `API Gateway components diagram (Mermaid source)`, and `HLD Concepts Flashcards`; no dead links were reported. | Keep the gateway architecture explanation and diagram on the page; make GitHub links optional rather than the source of lesson material. |
| P1-HLDCONCEPTS-01-F09 | /hld-concepts/api-gateway/ | 5 Order | P1 | Evidence pack: the previous/next sequence follows alphabetical registry order. Source `03-hld-concepts/README.md` does not place API Gateway in a prerequisite sequence with API Design or caching. | Place API Gateway after API Design and HTTP/networking basics, before cache and microservice resiliency topics. |
| P1-HLDCONCEPTS-01-F10 | /hld-concepts/cache-invalidation-patterns/ | 1 Renders | P1 | Evidence pack: `/hld-concepts/cache-invalidation-patterns/` contains three h1 elements: `Cache Invalidation Patterns`, `Cache Invalidation Disasters & Mitigations`, and `Cache Invalidation Patterns - Interview Q&A`. | Render one page h1 and demote the Markdown lesson and interview headings to h2. |
| P1-HLDCONCEPTS-01-F11 | /hld-concepts/cache-invalidation-patterns/ | 3 Links | P1 | Evidence pack: 3 GitHub links, named `Cache avalanche with TTL jitter`, `Cache breakdown (thundering herd)`, and `Cache penetration`; no dead links were reported. | Keep mitigation definitions and examples inline; treat GitHub artifacts as optional implementations or supporting diagrams. |
| P1-HLDCONCEPTS-01-F12 | /hld-concepts/cache-invalidation-patterns/ | 5 Order | P1 | Evidence pack: in the live previous/next sequence, Cache Invalidation Patterns precedes Caching. Source `03-hld-concepts/caching/THEORY.md` defines cache patterns and invalidation boundaries, while `03-hld-concepts/cache-invalidation-patterns/THEORY.md` covers their failure modes and mitigations. | Put Caching before Cache Invalidation Patterns. |
| P1-HLDCONCEPTS-01-F13 | /hld-concepts/cache-invalidation-patterns/ | 4 Level | P1 | Evidence pack: the page is labeled intermediate and covers race conditions, CDC, Redis failover, pub/sub invalidation, and write-through versus write-behind. Source `03-hld-concepts/cache-invalidation-patterns/THEORY.md` covers failure modes and alternatives. | Change the label to advanced; the rubric's scale, failure, and concurrency signals apply. |
| P1-HLDCONCEPTS-01-F14 | /hld-concepts/caching/ | 1 Renders | P1 | Evidence pack: `/hld-concepts/caching/` contains three h1 elements: `Caching`, `Caching`, and `Interview Questions: Caching`. | Render one page h1 and demote embedded Markdown headings to h2. |
| P1-HLDCONCEPTS-01-F15 | /hld-concepts/caching/ | 3 Links | P1 | Evidence pack: 2 GitHub links, named `Cache-aside read path` and `Write-through vs write-behind`; no dead links were reported. | Keep the cache pattern explanations and key diagram content on the page. |
| P1-HLDCONCEPTS-01-F16 | /hld-concepts/caching/ | 5 Order | P1 | Evidence pack: Cache Invalidation Patterns appears before Caching in the live sequence. Source `03-hld-concepts/README.md` presents Caching as the foundational cache concept, and its learning dependency table requires database concepts and latency. | Put Caching before Cache Invalidation Patterns and advanced cache failure topics. |
| P1-HLDCONCEPTS-01-F17 | /hld-concepts/cap-theorem/ | 1 Renders | P1 | Evidence pack: `/hld-concepts/cap-theorem/` contains three h1 elements: `Cap Theorem`, `CAP Theorem`, and `Interview Questions: CAP Theorem`. | Render one page h1 and demote embedded Markdown headings to h2. |
| P1-HLDCONCEPTS-01-F18 | /hld-concepts/cap-theorem/ | 3 Links | P1 | Evidence pack: 1 GitHub link, named `Partition decision`; no dead links were reported. | Keep the partition decision explanation on the page and make the Mermaid source optional. |
| P1-HLDCONCEPTS-01-F19 | /hld-concepts/cap-theorem/ | 5 Order | P1 | Evidence pack: the live previous page is Caching and the live next page is Cassandra. Source `03-hld-concepts/README.md` recommended learning order starts with CAP Theorem before relational versus NoSQL databases and Caching. | Move CAP Theorem near the start of the HLD concepts sequence, before databases and Caching. |
| P1-HLDCONCEPTS-01-F20 | /hld-concepts/cassandra/ | 1 Renders | P1 | Evidence pack: `/hld-concepts/cassandra/` contains three h1 elements: `Cassandra`, `Cassandra: Deep Dive and Architecture`, and `Interview Questions: Cassandra`. | Render one page h1 and demote embedded Markdown headings to h2. |
| P1-HLDCONCEPTS-01-F21 | /hld-concepts/cassandra/ | 3 Links | P1 | Evidence pack: 2 GitHub links, named `Write path and compaction` and `write-path and compaction diagram`; no dead links were reported. Source `03-hld-concepts/cassandra/README.md` lists implementation code versions that are not rendered by the concept route. | Include the essential write/compaction summary inline and offer code versions as optional supplementary material. |
| P1-HLDCONCEPTS-01-F22 | /hld-concepts/cassandra/ | 4 Level | P1 | Evidence pack: the page is labeled intermediate and includes quorum math, clock skew, repair, tombstones, compaction, and sizing estimates. Source `03-hld-concepts/cassandra/THEORY.md` covers failure modes and trade-offs. | Change the label to advanced. |
| P1-HLDCONCEPTS-01-F23 | /hld-concepts/cassandra/ | 5 Order | P1 | Evidence pack: the live sequence places Cassandra immediately after CAP Theorem and before CDN. Source `03-hld-concepts/README.md` lists Cassandra after NoSQL Databases and says Cassandra/DynamoDB require NoSQL basics, partition keys, and consistency choices. | Place Cassandra after NoSQL Databases and CAP Theorem. |
| P1-HLDCONCEPTS-01-F24 | /hld-concepts/cdn/ | 1 Renders | P1 | Evidence pack: `/hld-concepts/cdn/` contains three h1 elements: `Cdn`, `Content Delivery Network (CDN)`, and `Interview Questions: CDN (Content Delivery Network)`. | Render one page h1 and demote embedded Markdown headings to h2. |
| P1-HLDCONCEPTS-01-F25 | /hld-concepts/cdn/ | 3 Links | P1 | Evidence pack: 1 GitHub link, named `Cache purge and invalidation propagation`; no dead links were reported. | Keep the purge and propagation explanation inline and keep the diagram source optional. |
| P1-HLDCONCEPTS-01-F26 | /hld-concepts/cdn/ | 4 Level | P1 | Evidence pack: the page is labeled intermediate and includes GeoDNS versus Anycast, origin shields, signed URLs, multi-CDN failover, purge behavior, cache poisoning, and arithmetic. Source `03-hld-concepts/cdn/THEORY.md` gives scale and failure trade-offs. | Change the label to advanced. |
| P1-HLDCONCEPTS-01-F27 | /hld-concepts/cdn/ | 5 Order | P1 | Evidence pack: the live sequence places CDN after Cassandra. Source `03-hld-concepts/README.md` lists CDN in Core Infrastructure beside caching, DNS, and load balancing, and the learning dependency table lists Caching before CDN. | Place CDN after DNS/load-balancing foundations and Caching, before CDN-adjacent read-scaling topics. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| /hld-concepts/ | intermediate | beginner | It is a catalog and concept index, with a short overview rather than a distributed-systems lesson that combines prerequisites or senior-level trade-offs. |
| /hld-concepts/api-design/ | intermediate | intermediate | It combines REST, GraphQL, RPC, pagination, idempotency, auth, and evolution, matching interview-level trade-offs. |
| /hld-concepts/api-gateway/ | intermediate | intermediate | It combines routing, auth, rate limiting, HA, and failure behavior, but remains usable as a standard interview concept. |
| /hld-concepts/cache-invalidation-patterns/ | intermediate | advanced | CDC, distributed races, cluster failover, multi-tier consistency, and cascade prevention require concurrency and distributed-failure reasoning. |
| /hld-concepts/caching/ | intermediate | intermediate | It combines workload recognition, cache patterns, freshness, failure modes, and capacity discussion at interview depth. |
| /hld-concepts/cap-theorem/ | intermediate | intermediate | It defines formal trade-offs and applies them per operation, with recovery and freshness contracts, but no scale or production sizing is required. |
| /hld-concepts/cassandra/ | intermediate | advanced | It requires NoSQL, partitioning, replication, compaction, quorum, repair, clock, and failure prerequisites, plus operational sizing. |
| /hld-concepts/cdn/ | intermediate | advanced | It compares routing and cache models, then applies scale arithmetic, invalidation, security, multi-CDN failover, and failure mitigation. |

## Round B

### Verification of Round A Findings

| Round A ID | Verdict | Note |
|---|---|---|
| P1-HLDCONCEPTS-01-F01 | CONFIRMED | Evidence pack shows 206 article words and 65 links; `03-hld-concepts/README.md` (425 lines) has category groupings, dependency map, and scaling dependencies omitted on `/hld-concepts/`. |
| P1-HLDCONCEPTS-01-F02 | CONFIRMED | Evidence pack excerpt confirms strictly alphabetical order from `Api Design` to `Zookeeper`. |
| P1-HLDCONCEPTS-01-F03 | CONFIRMED | Evidence pack shows `breadcrumb: True; previous/next nav: False` on `/hld-concepts/`. |
| P1-HLDCONCEPTS-01-F04 | CONFIRMED | Evidence pack `h1 elements` lists `['Api Design', 'API Design', 'Interview Questions: API Design']`. |
| P1-HLDCONCEPTS-01-F05 | CONFIRMED | Evidence pack lists 2 GitHub links (`Pagination selection`, `Versioning evolution flow`); `03-hld-concepts/api-design/README.md` references `.mmd` diagrams and `v1-simple`/`v2-extended`/`v3-optimized` code not shown on-page. |
| P1-HLDCONCEPTS-01-F06 | CONFIRMED | Evidence pack confirms alphabetical ordering across `/hld-concepts/` and prev/next navigation. |
| P1-HLDCONCEPTS-01-F07 | CONFIRMED | Evidence pack `h1 elements` lists `['Api Gateway', 'API Gateway', 'Interview Questions: API Gateway']`. |
| P1-HLDCONCEPTS-01-F08 | CONFIRMED | Evidence pack lists 3 GitHub links (`API Gateway components`, `API Gateway components diagram (Mermaid source)`, `HLD Concepts Flashcards`). |
| P1-HLDCONCEPTS-01-F09 | CONFIRMED | Evidence pack confirms alphabetical sequence places `Api Gateway` before `Load Balancing` and `Rate Limiting`. |
| P1-HLDCONCEPTS-01-F10 | CONFIRMED | Evidence pack `h1 elements` lists `['Cache Invalidation Patterns', 'Cache Invalidation Disasters & Mitigations', 'Cache Invalidation Patterns - Interview Q&A']`. |
| P1-HLDCONCEPTS-01-F11 | CONFIRMED | Evidence pack lists 3 GitHub links (`Cache avalanche with TTL jitter`, `Cache breakdown (thundering herd)`, `Cache penetration`). |
| P1-HLDCONCEPTS-01-F12 | CONFIRMED | Evidence pack confirms `Cache Invalidation Patterns` precedes `Caching` alphabetically. |
| P1-HLDCONCEPTS-01-F13 | CONFIRMED | `03-hld-concepts/cache-invalidation-patterns/THEORY.md` covers Bloom filter & XFetch math, Singleflight deadlocks, L1/L2 invalidation bus, and CDC (Debezium + Kafka), matching `advanced`. |
| P1-HLDCONCEPTS-01-F14 | CONFIRMED | Evidence pack `h1 elements` lists `['Caching', 'Caching', 'Interview Questions: Caching']`. |
| P1-HLDCONCEPTS-01-F15 | CONFIRMED | Evidence pack lists 2 GitHub links (`Cache-aside read path`, `Write-through vs write-behind`). |
| P1-HLDCONCEPTS-01-F16 | CONFIRMED | Evidence pack confirms `Cache Invalidation Patterns` precedes `Caching` in alphabetical order. |
| P1-HLDCONCEPTS-01-F17 | CONFIRMED | Evidence pack `h1 elements` lists `['Cap Theorem', 'CAP Theorem', 'Interview Questions: CAP Theorem']`. |
| P1-HLDCONCEPTS-01-F18 | CONFIRMED | Evidence pack lists 1 GitHub link (`Partition decision`). |
| P1-HLDCONCEPTS-01-F19 | CONFIRMED | Evidence pack confirms alphabetical order places `Cap Theorem` between `Caching` and `Cassandra`. |
| P1-HLDCONCEPTS-01-F20 | CONFIRMED | Evidence pack `h1 elements` lists `['Cassandra', 'Cassandra: Deep Dive and Architecture', 'Interview Questions: Cassandra']`. |
| P1-HLDCONCEPTS-01-F21 | CONFIRMED | Evidence pack lists 2 GitHub links (`Write path and compaction`, `write-path and compaction diagram`); `03-hld-concepts/cassandra/README.md` lists Java/Python code versions not rendered on-page. |
| P1-HLDCONCEPTS-01-F22 | CONFIRMED | `03-hld-concepts/cassandra/THEORY.md` covers tombstones, compaction strategies, LWW clock skew, `W + R > RF` quorums, Merkle tree repair, and sizing estimates, matching `advanced`. |
| P1-HLDCONCEPTS-01-F23 | CONFIRMED | Evidence pack confirms alphabetical order places `Cassandra` before `NoSQL Databases` and `Consistent Hashing`. |
| P1-HLDCONCEPTS-01-F24 | CONFIRMED | Evidence pack `h1 elements` lists `['Cdn', 'Content Delivery Network (CDN)', 'Interview Questions: CDN (Content Delivery Network)']`. |
| P1-HLDCONCEPTS-01-F25 | CONFIRMED | Evidence pack lists 1 GitHub link (`Cache purge and invalidation propagation`). |
| P1-HLDCONCEPTS-01-F26 | CONFIRMED | `03-hld-concepts/cdn/THEORY.md` covers GeoDNS vs Anycast, BGP route leaks, origin shields, multi-CDN failover, cache poisoning, and egress math; per rubric rule 4 (pick higher when two fit), `advanced` is justified. |
| P1-HLDCONCEPTS-01-F27 | CONFIRMED | Evidence pack confirms alphabetical order places `Cdn` before `Dns` and `Load Balancing`. |

### Findings Missed by Round A

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-HLDCONCEPTS-01-B01 | /hld-concepts/ | 1 Renders | P2 | Evidence pack `h1 elements` and index excerpt show acronyms mis-capitalized as `Api Design`, `Api Gateway`, `Cap Theorem`, `Cdn`. | Preserve uppercase acronyms (`API Design`, `API Gateway`, `CAP Theorem`, `CDN`) in portal title generation. |
| P1-HLDCONCEPTS-01-B02 | /hld-concepts/ | 4 Level | P1 | Evidence pack excerpt shows all 64 concept badges on `/hld-concepts/` are uniformly `intermediate` regardless of topic depth. | Populate per-topic difficulty badges from content complexity rather than defaulting all entries to `intermediate`. |
| P1-HLDCONCEPTS-01-B03 | /hld-concepts/api-gateway/ | 1 Renders | P1 | Source `03-hld-concepts/api-gateway/THEORY.md` line 256 contains literal `\n## Conclusion\n\n` escape sequences instead of newlines, and `Conclusion` duplicates `Summary` (line 242). | Remove the malformed `\n## Conclusion\n\n` block or replace literal `\n` with actual newlines and merge with `Summary`. |
| P1-HLDCONCEPTS-01-B04 | /hld-concepts/cache-invalidation-patterns/ | 1 Renders | P1 | Evidence pack excerpt shows raw LaTeX delimiters (`$n$`, `$p$`, `$m = -n \ln p / (\ln 2)^2$`) in static HTML from `03-hld-concepts/cache-invalidation-patterns/THEORY.md` lines 12, 23-25, 126-139, 189. | Render math expressions properly in the portal or replace raw `$...$` LaTeX with readable Unicode/HTML formatting. |
| P1-HLDCONCEPTS-01-B05 | /hld-concepts/api-design/ | 2 Complete | P1 | Source `03-hld-concepts/api-design/README.md` pairs theory with Java and Python code (`v1-simple`, `v2-extended`, `v3-optimized`) and tests, none of which appear on `/hld-concepts/api-design/`. | Surface the `README.md` code-version summary and runnable examples/tests on the concept page. |
| P1-HLDCONCEPTS-01-B06 | /hld-concepts/cap-theorem/ | 2 Complete | P1 | Source `03-hld-concepts/cap-theorem/README.md` pairs theory with Java and Python simulator versions (`v1-simple`, `v2-extended`, `v3-optimized`) and tests, none of which appear on `/hld-concepts/cap-theorem/`. | Surface the `README.md` code-version summary and simulator examples/tests on the concept page. |
| P1-HLDCONCEPTS-01-B07 | /hld-concepts/cassandra/ | 2 Complete | P1 | Source `03-hld-concepts/cassandra/README.md` pairs theory with Java and Python table models (`v1-simple`, `v2-extended`, `v3-optimized`) and tests; `THEORY.md` line 75 references `cassandra/` with no link or code shown on `/hld-concepts/cassandra/`. | Surface the `README.md` code-version summary and implementation examples/tests on the concept page. |
| P1-HLDCONCEPTS-01-B08 | /hld-concepts/api-gateway/ | 4 Level | P1 | Labeled `intermediate`, but `03-hld-concepts/api-gateway/THEORY.md` assumes 3+ prerequisites (Load Balancing, Rate Limiting, Auth, Caching, Service Mesh) and covers control/data plane split, latency budget math, 9+ failure modes, mTLS, and Strangler Fig. | Change level label to `advanced`. |

### Level-Proposal Disagreements

- `/hld-concepts/api-gateway/`: Round A proposed `intermediate`; Round B proposes `advanced` because `THEORY.md` assumes 3+ prerequisites and covers control/data plane separation, latency budget arithmetic, 9+ production failure modes, mTLS, and Strangler Fig migration.
- `/hld-concepts/cdn/`: Round A proposed `advanced`; Round B initially proposed `intermediate` in Step 1, though `advanced` is also defensible under `LEVEL-RUBRIC.md` rule 4 ("If two levels fit, pick the higher one and say why") due to BGP route leaks, origin shields, multi-CDN failover, and egress cost arithmetic.

## Not checked

- Desktop-width rendering, visual layout, responsive overflow, and whether embedded Mermaid diagrams display correctly after client-side rendering. The evidence pack states static HTML only and notes that Mermaid is rendered client-side.
- The exact targets of GitHub and external links. The crawl reported no dead or failing links, but did not provide targets for every GitHub link in this section.
- Browser interactions, including search dialog behavior, anchor navigation, and client-side loading states.
- Whether every static link resolves after JavaScript navigation, because the evidence pack used static HTML.

## Round C

Orchestrator (Claude) re-check on 2026-12-05: live re-fetch of sampled pages compared with the crawl used by rounds A and B.

| Page | Status now | h1 count now / crawl | Words now / crawl | Result |
|---|---|---|---|---|
| `/hld-concepts/` | 200 | 1 / 1 | 206 / 206 | matches crawl |
| `/hld-concepts/api-gateway/` | 200 | 3 / 3 | 3321 / 3321 | matches crawl |
| `/hld-concepts/caching/` | 200 | 3 / 3 | 1101 / 1101 | matches crawl |

P0 rows re-checked: 0.
- none
