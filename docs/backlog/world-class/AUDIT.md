# Audit baseline and coverage

Snapshot: `1bf033c1578eba595e40fd0af78f81db28790f5b` on main. Plan-only branch. Audit date: December 1, 2026 (Asia/Calcutta).

## Coverage
| Area | Tracked units | Method |
|---|---:|---|
| `02-lld-projects` | 61 | Top-level teaching folders, excluding helper-only directories |
| `03-hld-concepts` | 64 | Top-level teaching folders, excluding helper-only directories |
| `04-hld-projects` | 53 | Top-level teaching folders, excluding helper-only directories |
| `06-genai-systems/00-concepts` | 20 | Top-level teaching folders, excluding helper-only directories |
| `06-genai-systems/01-llm-lld-projects` | 17 | Top-level teaching folders, excluding helper-only directories |
| `06-genai-systems/02-llm-hld-projects` | 16 | Top-level teaching folders, excluding helper-only directories |
| `00-theory` | 83 files | Tracked-file inventory and scoped content/structure inspection |
| `01-design-patterns` | 259 files | Tracked-file inventory and scoped content/structure inspection |
| `05-coding-problems` | 2388 files | Tracked-file inventory and scoped content/structure inspection |
| `case-studies` | 25 files | Tracked-file inventory and scoped content/structure inspection |
| `resources` | 87 files | Tracked-file inventory and scoped content/structure inspection |
| `quizzes` | 84 files | Tracked-file inventory and scoped content/structure inspection |
| `flashcards` | 31 files | Tracked-file inventory and scoped content/structure inspection |
| `solutions` | 112 files | Tracked-file inventory and scoped content/structure inspection |
| `diagrams` | 41 files | Tracked-file inventory and scoped content/structure inspection |
| `apps/portal` | 141 files | Tracked-file inventory and scoped content/structure inspection |
| `scripts` | 63 files | Tracked-file inventory and scoped content/structure inspection |
| `.github` | 3 files | Tracked-file inventory and scoped content/structure inspection |

## Evidence signals and task families
- W1: absent common peer headings are candidates for a template comparison, not proof that a section is missing. Equivalent existing headings must be preserved.
- W2: required artifacts absent from the audited teaching folder, plus capacity sheets and code walkthroughs for HLD. Diagram detection includes local sources, Mermaid fences and linked `.mmd` sources.
- W3: documents below a rough word-count threshold, plus explicit worked-example, comparison and self-check improvements. Counts are measured from the snapshot, not acceptance substitutes.
- W4: absent v1/v2/v3 prefixes among actual source files or folders, plus missing test files. Prefix detection supports `v1-basic`, `v1_simple` and flat `v1_example.py`. HLD concepts without any existing executable track are not assumed to need one.
- W5: quiz counts from Question headings, flashcard counts from Card/Front patterns, and existing answer-key directories inspected before proposing missing keys.
- W6: dedicated curriculum additions, checked against tracked paths and common aliases. These are proposals, not established defects. Each requires an overlap check before creating a new unit.
- W7: resource depth, case-study stress reasoning and sources, solution-reveal scoring and worked reasoning, shared diagram traceability.
- W8: bounded portal extensions and regression coverage, preserving implemented breadcrumbs, safe-content handling and spaced repetition.
- W0/W9/W10: tool regressions, shared catalog integration and final checks.

## Pending work to reconcile before execution
- PR #288 is already open for the Python runner discovery fix. The first task records this and must verify it instead of duplicating it if it lands.
- PR #290 is open for Mermaid rendering fixes. This plan does not repeat those syntax changes; its tooling tasks concern future regression coverage.
- PR #285 and #289 are also open for inventory/ledger and Mermaid-source normalization. Reconcile the current tree before W0/W9 changes.
- PR #137 and #138 are outside this job. Leave them untouched. Before starting a task that overlaps them, ask the owner to settle the collision.

## What the plan does not claim
The audit inspected structure and selected source content across the repository. It did not line-review every code path or independently verify every technical statement. Neither word count nor a larger number of topics proves educational quality. Each future task includes checks and requires factual review.

No tasks are executed by creating this plan, and no PR is merged by it. New network services, deployments, paid dependencies and public sharing outside this repository are not covered.

## Review record
1. Scope and evidence: removed helper directories from teaching-unit discovery and reconciled pending PRs.
2. Inventory accuracy: fixed alternative version names, flat version files, existing answer-key directories and question-count formats.
3. Dependency and conflict review: interleaved checkpoints, serialized shared files and portal/tooling lanes, added docs-to-code dependencies.
4. Content review: removed known duplicate topic proposals, preserved existing portal features, made size thresholds advisory rather than padding targets.
5. Delivery checks: validate the machine-readable manifest, all references and Markdown layout before publishing the PR.
