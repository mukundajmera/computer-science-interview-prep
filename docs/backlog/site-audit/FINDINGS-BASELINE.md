# Findings baseline (orchestrator, 2026-12-04)

Measured from a local static build of main (`GITHUB_PAGES=true npx next build`, then a crawl of `out/`). Treat as a starting point: phase 1 must confirm or correct each line against the live site.

## Numbers
- 785 pages built.
- 0 dead internal links in the build output.
- 436 links to GitHub, all valid. 116 other external links are not checked yet (task P1-X02).

## Level assignment (root cause)
Levels are hard-coded per section in `apps/portal/src/content/registry.ts`, not read from content.

| Section | Pages | Level given to all |
|---|---:|---|
| Theory | 89 | beginner |
| Design patterns | 27 | intermediate |
| HLD concepts | 65 | intermediate |
| GenAI | 54 | advanced |
| Coding problems | 28 | intermediate |
| Case studies | 20 | advanced |
| Interview, flashcards, reveal, resources, quizzes, core | n/a | no real level |

Lists inside sections are alphabetical or by folder, not by learning order.

## Content problems seen
- Interview, flashcard and reveal pages are thin.
- Several hub pages have about 200 words.
- LLD, HLD and pattern pages show the written docs inline but send the code (Java, Python, v1 to v3) to GitHub.
- Live rendering of diagrams and mobile layout is unverified (task P1-X06).

## Likely fix direction (to be decided after the audit)
1. Move level into per-unit metadata (front matter or a map keyed by unit) and show it on every list.
2. Add a learner path ordered beginner to advanced, plus sorted lists.
3. Render code and docs inline instead of linking out.
4. Expand thin pages or merge them into their parents.
5. Add previous/next and back-to-section navigation on every page.
