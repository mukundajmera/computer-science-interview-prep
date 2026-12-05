# P1-THEORY-09 — Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out

- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Live-site evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-09.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-THEORY-09-F01 | `/theory/oop-principles/encapsulation-abstraction/`; `/theory/oop-principles/solid-principles/`; all five `/theory/security-and-auth/` lesson pages | 1 | P1 | Evidence records `h1_count: 2` on each article; e.g. `pages[path].h1` contains both the generated title and the Markdown title (with a trailing `#`). `ContentArticlePage.tsx:63-68` emits a title `<h1>`, while the source lessons begin with `#` (e.g. `00-theory/oop-principles/encapsulation-abstraction.md:1`). | Avoid rendering the source H1 as a second H1 (or derive the page title from the Markdown heading); remove the visible trailing `#` from heading text. Keep one accessible page H1. |
| P1-THEORY-09-F02 | `/theory/security-and-auth/` lesson sequence | 5 | P1 | Evidence `prev_next_links` show alphabetical order: Application Security → Authentication → Authorization → Cryptography → OAuth. `loader.ts:89-99` sorts Markdown filenames and `registry.ts:168-184` emits them in that order; authentication source assumes distributed-system/security concepts (`authentication-sessions-and-jwts.md:58-63`). | Order by prerequisites rather than filenames: retain threat modeling as an introductory overview, move cryptography before authentication, then authorization, then OAuth/OIDC. Update navigation order consistently. |
| P1-THEORY-09-F03 | `/theory/oop-principles/solid-principles/` | 4 | P1 | Evidence `level_badges_shown: ["beginner"]`; lesson covers five principles with examples and interview application (`00-theory/oop-principles/solid-principles.md:7-11`, `618-657`). | Change level to intermediate: applying five principles and evaluating design trade-offs goes beyond a single introductory idea. |
| P1-THEORY-09-F04 | `/theory/security-and-auth/application-security-and-threat-modeling/` | 4 | P1 | Evidence `level_badges_shown: ["beginner"]`; source combines STRIDE, trust boundaries, and OWASP engineering defenses (`00-theory/security-and-auth/application-security-and-threat-modeling.md:7-19`, `65-74`). | Change level to advanced: it assumes distributed-system/security context and combines threat modeling with production-oriented defensive controls. |
| P1-THEORY-09-F05 | `/theory/security-and-auth/authentication-sessions-and-jwts/` | 4 | P1 | Evidence `level_badges_shown: ["beginner"]`; source compares revocation strategies and scale/performance trade-offs, including 100k requests/s (`00-theory/security-and-auth/authentication-sessions-and-jwts.md:48-63`). | Change level to advanced: distributed revocation, replay failure modes, and quantified scale/performance analysis meet the rubric's senior-depth signals. |
| P1-THEORY-09-F06 | `/theory/security-and-auth/authorization-rbac-abac-rebac/` | 4 | P1 | Evidence `level_badges_shown: ["beginner"]`; source covers Zanzibar/ReBAC, graph traversal, consistency tokens, and an evaluator (`00-theory/security-and-auth/authorization-rbac-abac-rebac.md:89-110`, `168-215`). | Change level to advanced: the page depends on authorization fundamentals and treats distributed consistency and architecture trade-offs. |
| P1-THEORY-09-F07 | `/theory/security-and-auth/cryptography-tls-and-password-hashing/` | 4 | P1 | Evidence `level_badges_shown: ["beginner"]`; source combines cryptography, TLS 1.3, early-data replay risk, and password KDF choices (`00-theory/security-and-auth/cryptography-tls-and-password-hashing.md:5-23`, `33-57`, `59-85`). | Change level to intermediate: this combines several security concepts and trade-offs rather than introducing one idea. |
| P1-THEORY-09-F08 | `/theory/security-and-auth/oauth2-and-oidc-protocols/` | 4 | P1 | Evidence `level_badges_shown: ["beginner"]`; source assumes OAuth roles and compares PKCE, client credentials, refresh, and deprecated flows (`00-theory/security-and-auth/oauth2-and-oidc-protocols.md:5-19`, `21-46`). | Change level to intermediate: readers apply multiple protocol roles and flows and need authentication/security prerequisites. |
| P1-THEORY-09-F09 | `/theory/security-and-auth/application-security-and-threat-modeling/` | 1 | P2 | Evidence `overflow_390px: {"docScroll": false, "wide": 2}` (desktop `overflow_1280px` is clear). | Inspect the two wide elements at mobile width and make them wrap or scroll within their own containers without horizontal page overflow. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/theory/oop-principles/encapsulation-abstraction/` | beginner | beginner | Defines two foundational OOP ideas with small examples; this fits the rubric's introductory level. |
| `/theory/oop-principles/solid-principles/` | beginner | intermediate | Applies five principles with examples and interview-oriented design considerations. |
| `/theory/security-and-auth/` | beginner badges on listed cards | N/A — section index | This is a lesson listing, not a lesson unit; assign levels to the linked pages rather than the index. |
| `/theory/security-and-auth/application-security-and-threat-modeling/` | beginner | advanced | Combines distributed-system threat modeling and concrete defensive controls; assumes cross-topic security knowledge. |
| `/theory/security-and-auth/authentication-sessions-and-jwts/` | beginner | advanced | Includes distributed revocation/replay concerns and scale/performance trade-offs. |
| `/theory/security-and-auth/authorization-rbac-abac-rebac/` | beginner | advanced | Covers Zanzibar-style distributed authorization, graph traversal, and consistency behavior. |
| `/theory/security-and-auth/cryptography-tls-and-password-hashing/` | beginner | intermediate | Combines cryptographic primitives, TLS and credential storage with security trade-offs. |
| `/theory/security-and-auth/oauth2-and-oidc-protocols/` | beginner | intermediate | Requires applying several protocol roles, flows, and security invariants. |

## Not checked

- Round B has not been performed; it is pending for Phase 2 Instinct AI. No Round B confirmation status is reported here.
- I treated the supplied Playwright crawl and polite link-check JSON as the live-page observation, as requested; I did not independently re-open the live pages. The evidence reports HTTP 200, no load/console errors, no raw Markdown or unrendered Mermaid, and no broken or blocked links for these pages. The security index is a section listing, so its lack of previous/next article links is expected; it has a breadcrumb and links to its five lessons.
