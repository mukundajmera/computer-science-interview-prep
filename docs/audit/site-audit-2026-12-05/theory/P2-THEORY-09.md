# P2-THEORY-09 Findings

- Task ID: P2-THEORY-09
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-09.md`
- Live site reachable: yes. Fetched `/theory/security-and-auth/` on 2026-12-06; the page loads with the browser title "System Design Prep". All other evidence is from `main` source (commit 5cb1c550). Crawl counters such as `h1_count`, `level_badges_shown` and `overflow_390px` were not re-measured; the underlying mechanisms were confirmed in source where possible.

## Finding check

Verdict tally: 8 CONFIRMED, 0 NOT SUPPORTED, 1 CANNOT TELL. 9 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-THEORY-09-F01 | CONFIRMED | All seven sources begin with their own H1 at line 1 (verified): encapsulation-abstraction.md `# Encapsulation & Abstraction`, solid-principles.md `# SOLID Principles`, and the five security-and-auth files (application-security..., authentication-sessions-and-jwts, authorization-rbac-abac-rebac, cryptography-tls-and-password-hashing, oauth2-and-oidc-protocols). `ContentArticlePage.tsx:66` renders a second H1 (verified; P1 cited 63-68). The trailing `#` in P1's H1 text is a crawl artifact of the heading anchor link, not source text (source lines checked contain no trailing `#`). |
| P1-THEORY-09-F02 | CONFIRMED | Reading order is sorted filenames (`loader.ts:89-99`, `PrevNext.tsx:22-26`, verified). Directory listing verified: application-security < authentication < authorization < cryptography < oauth2, matching P1. `authentication-sessions-and-jwts.md:58-63` is the "Scale & Performance Tradeoffs" section (verified). |
| P1-THEORY-09-F03 | CONFIRMED | `registry.ts:180` hard-codes "beginner" (verified). `solid-principles.md:7-9` starts the SRP walkthrough and `:618-620` is the Quick Reference Table (verified). |
| P1-THEORY-09-F04 | CONFIRMED | Same registry default (verified). `application-security-and-threat-modeling.md:7-9` is "Threat Modeling Frameworks / STRIDE" and `:65-67` is "OWASP Top 10 Engineering Defenses" (verified). |
| P1-THEORY-09-F05 | CONFIRMED | Same registry default (verified). `authentication-sessions-and-jwts.md:48-50` is "The Token Revocation Dilemma in Distributed Systems"; the file mentions 100k (one occurrence, verified). |
| P1-THEORY-09-F06 | CONFIRMED | Same registry default (verified). `authorization-rbac-abac-rebac.md:89-91` is the ReBAC and Google Zanzibar section and `:168-170` lists the `Check` and `Expand` graph-traversal APIs (verified). |
| P1-THEORY-09-F07 | CONFIRMED | Same registry default (verified). `cryptography-tls-and-password-hashing.md:5-7` is symmetric vs asymmetric cryptography and `:33-35` is the TLS 1.3 handshake (verified). |
| P1-THEORY-09-F08 | CONFIRMED | Same registry default (verified). `oauth2-and-oidc-protocols.md:5-7` is "Core Roles" and `:21-23` is the grant types and flows section (verified). |
| P1-THEORY-09-F09 | CANNOT TELL | The finding rests on a 390px viewport measurement (`overflow_390px: {"docScroll": false, "wide": 2}`). I cannot render a mobile viewport, so I could not reproduce it. Note the crawl itself reports `docScroll: false`, meaning no page-level horizontal scroll; only two elements are wider than the viewport. P1 rated it P2. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| Seven article pages (two oop-principles, five security-and-auth) | P1-THEORY-09-F01 | P1 | Duplicate H1s (wrapper title + source H1). | The seven source files / `ContentArticlePage.tsx` |
| `/theory/security-and-auth/` sequence | P1-THEORY-09-F02 | P1 | Reading order is filename-alphabetical: authentication before cryptography. | `registry.ts` / `loader.ts` |
| Six lesson pages (F03-F08 set) | P1-THEORY-09-F03..F08 | P1 | Beginner badges misstate depth (root cause: hard-coded default). | `registry.ts` / per-item metadata |

## Level comparison

P1 proposes: Beginner for encapsulation-abstraction; Intermediate for solid-principles, cryptography-tls-and-password-hashing, oauth2-and-oidc-protocols; Advanced for application-security-and-threat-modeling, authentication-sessions-and-jwts, authorization-rbac-abac-rebac; the security-and-auth index is N/A. P1 also proposes cryptography before authentication, then authorization, then OAuth/OIDC, with threat modeling kept as an introductory overview. The cited content evidence exists in source (verified above). The per-page level calls and the sequence are rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals with that caveat. One tension worth a human look: P1 asks to keep threat modeling as the introduction but also rates it Advanced.

## Not checked

- Live-site `h1_count`, `level_badges_shown`, `prev_next_links`: from P1's crawl, not re-measured; mechanisms confirmed in source.
- Mobile viewport overflow (F09): not measured, CANNOT TELL.
- External link crawl: not repeated; P1 reported no broken links.
- Reviewer-follow-up from prior rounds: none.
