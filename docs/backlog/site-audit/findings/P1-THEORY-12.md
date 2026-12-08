# P1-THEORY-12

- Round A: AGY CLI (assigned; current-round findings file unavailable during this review)
- Round B: Copilot CLI
- Date: 2026-12-09

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-THEORY-12-F01 | `/theory/system-design-fundamentals/system-design-interview-delivery-framework/` | 1 | P1 | The legacy same-task Round A report dated 2026-12-05 recorded two H1s: the source article title and the portal title. | Ensure the rendered lesson and page chrome provide one semantic and visually clear title. |
| P1-THEORY-12-F02 | `/theory/system-design-fundamentals/system-design-interview-delivery-framework/` | 4 | P1 | The legacy same-task Round A report dated 2026-12-05 recorded a beginner badge, although the combined interview workflow and trade-off content fits intermediate. | Keep the level based on lesson content; use intermediate for this page. |
| P1-THEORY-12-F03 | `/theory/system-design-fundamentals/system-design-interview-delivery-framework/` | 5 | P1 | The section index places this page after multiple concurrency topics, including Concurrency Paradigms; the page navigation shows Concurrency Paradigms before it and Lambda vs Kappa Architecture after it. | Move this interview-method page after foundational system-design topics such as estimation and before advanced concurrency/distributed-systems topics. |
| P1-THEORY-12-B01 | `/theory/system-design-fundamentals/system-design-interview-delivery-framework/` | 3 | P1 | “HLD Design Template” links to `https://mukundajmera.github.io/computer-science-interview-prep/hld/`, which loads the HLD Projects landing page (HTTP 200), not the named design template. | Link to a readable template page or relabel the link to match the HLD Projects landing page. |
| P1-THEORY-12-B02 | `/theory/system-design-fundamentals/system-design-interview-delivery-framework/` | 1 | P2 | At desktop width, the page title is repeated as the article's first heading, and visible headings have a trailing literal `#` (for example, “System Design Interview Delivery Framework #”). | Avoid repeating the title in the article body and hide or replace the visible heading permalink marker. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/theory/system-design-fundamentals/system-design-interview-delivery-framework/` | Intermediate (live page; task inventory says beginner) | Intermediate | It combines requirements, estimation, interfaces, data modeling, architecture, trade-offs, and risk framing for a standard system-design interview; it is beyond one introductory idea but lacks senior-level production depth. |

## Round B

- **P1-THEORY-12-F01 — NOT REPRODUCIBLE.** The current page has one H1. Its source title is repeated as an H2 and headings visibly show `#`; the latter presentation issue is recorded separately as B02.
- **P1-THEORY-12-F02 — NOT REPRODUCIBLE.** The live level badge says intermediate, which fits the content. The task inventory's beginner value does not match the live page.
- **P1-THEORY-12-F03 — CONFIRMED.** The page remains after advanced concurrency material in the section list; it would better follow foundational estimation and precede advanced system-design topics.
- **P1-THEORY-12-B01 — NEW.** The HLD Design Template link resolves to the HLD Projects index rather than the named template.
- **P1-THEORY-12-B02 — NEW.** The repeated article title and visible `#` heading markers are present in the desktop rendering.

## Not checked

- No live page checks remained unreachable. The lesson page, section breadcrumb, previous/next links, six cross-references, and visible global navigation links loaded successfully; all in-page fragment links resolved. The lesson has no GitHub or external links.
- A current-round Round A findings file was not present when this review began. Comparisons above use the available same-task baseline at `docs/audit/site-audit-2026-12-05/theory/P1-THEORY-12.md`; current-round AGY findings, if produced separately, could not be compared.
- Round C was not performed; it is assigned to Claude.
