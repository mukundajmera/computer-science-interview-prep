# AGENTS Guidance — apps/portal

## Scope
Applies to the Next.js learning portal under `apps/portal/`.

## Tech Stack
- **Framework:** Next.js 14 (App Router), TypeScript 5, React 18.
- **Styling:** Tailwind CSS 3, `@tailwindcss/typography` for prose rendering.
- **Markdown pipeline:** `unified` → `remark-parse` → `remark-gfm` → `remark-math` (with a guard that keeps prices like "$5 and $10" as text) → `remark-rehype` → `rehype-pretty-code` (`shiki` dual themes `github-light` / `github-dark`, skipping `mermaid` blocks) → `rehype-sanitize` (extended schema preserving highlighted `figure`/`pre`/`code`/`span` attributes) → `rehype-katex` (renders the math after sanitizing, trust off) → `rehype-stringify`, with `gray-matter` for frontmatter.
- **One h1 per page:** every route prints its own title as the only `h1`. Markdown headings are demoted one level (`#` becomes `h2`, `h6` stays `h6`) by `buildArticleOutline` for article pages, and by `demoteHeadings` for pages that render Markdown directly (coding overview, resources). Run `demoteHeadings` once on fresh renderer output.
- **No backend:** Content is read from the repository's Markdown files at build time; progress tracking uses browser `localStorage`.

## Directory Layout

```text
apps/portal/
├── src/
│   ├── app/              # Next.js App Router routes (one folder per section)
│   │   ├── theory/       # 00-theory
│   │   ├── patterns/     # 01-design-patterns
│   │   ├── lld/          # 02-lld-projects
│   │   ├── hld-concepts/ # 03-hld-concepts
│   │   ├── hld/          # 04-hld-projects
│   │   ├── genai/        # 06-genai-systems
│   │   ├── case-studies/ # case-studies
│   │   ├── progress/     # User progress dashboard
│   │   ├── layout.tsx    # Root layout (nav, footer)
│   │   ├── page.tsx      # Home / landing page
│   │   ├── sitemap.ts    # Metadata route → out/sitemap.xml
│   │   └── robots.ts     # Metadata route → out/robots.txt
│   ├── components/
│   │   ├── layout/       # Navigation bar, sidebar, footer
│   │   ├── content/      # Markdown rendering, topic page layout
│   │   └── progress/     # Progress tracker UI
│   ├── content/
│   │   ├── registry.ts   # Auto-discovery registry (scans content dirs at build time)
│   │   ├── loader.ts     # Build-time Markdown file reader
│   │   ├── heading-anchors.ts # Heading ids, anchor links, contents list, table boxes
│   │   └── types.ts      # TypeScript types for content objects
│   └── lib/
│       ├── article-metadata.ts # generateMetadata for the article routes
│       ├── sections.ts   # Portal section navigation contract
│       ├── progress-schema.ts # Versioned `sdp-progress` schema: validate, merge, export/import
│       └── utils.ts      # Shared utility functions and compatibility exports
├── package.json
├── next.config.mjs
├── tailwind.config.ts
├── tsconfig.json
└── postcss.config.mjs
```

## Content ↔ UI Map
For the full mapping of content directories to portal routes, categories, and
coverage status, see [`resources/CONTENT-UI-MAP.md`](../../resources/CONTENT-UI-MAP.md).
That document also contains extension guidelines for adding new categories and
a mismatch log from the latest coherence audit.

## How the Portal Reads Content
1. `registry.ts` **auto-discovers** topics by scanning content directories at build time using `listDirs()` and `listMarkdownFiles()`.
2. `loader.ts` reads the Markdown file at build time, extracts frontmatter via `gray-matter`, and converts the body to HTML via the `unified` pipeline.
3. Route handlers in `src/app/<section>/` call the loader and pass the result to page components.
4. **No content is duplicated.** The portal is a read-only view over the canonical Markdown in the repo.

## Article Reading Layout

`src/components/content/ContentArticlePage.tsx` owns the reading contract for
every article route (`/theory`, `/patterns`, `/lld`, `/hld-concepts`, `/hld`,
`/genai`, `/coding`, `/case-studies`):

- **Measure and type scale:** the article column is capped at `max-w-[70ch]`
  (`MarkdownRenderer`); body copy is 17 px on a 1.7 line grid (`globals.css`
  `.prose`). Keep the measure in the 65–75ch range when changing either.
- **Heading anchors and contents:** `src/content/heading-anchors.ts` is a pure,
  dependency-free pass over the already-sanitised section HTML. It writes
  heading ids from the heading text (hand-rolled slug, no
  `rehype-slug`/`github-slugger`), adds the `#` anchor link, gives each Markdown
  table its own `.table-scroll` box, and returns the headings in document order
  so ids stay unique across *all* sections a page renders. Run the pass once per
  page — do not move it into `loader.ts`, which renders one file at a time.
- **Contents rail:** `Toc.tsx` is the only client component here; it highlights
  the current heading with `IntersectionObserver` and is hidden below `lg`.
- **Previous/next:** `PrevNext.tsx` reads `buildRegistry()` on the server and
  walks the registry's own order, grouping theory by `topicArea` and patterns by
  `patternCategory`. Registry order is the reading order; do not re-sort it.

Because ids are derived from heading text, renaming a Markdown heading changes
its anchor. `tests/site-reading-layout.test.mjs` checks the contract in source
and, when `out/` exists, that every contents link resolves inside the same page.

- **Mobile layout (SITE-07):** `html, body` (`globals.css`) and `<main>` (`AppShell.tsx`) use `overflow-x: clip` / `overflow-x-clip` with `min-w-0` on flex children so 360/390/768 px viewports never scroll sideways; `.prose table`, `.table-scroll`, and `.prose pre` own `overflow-x: auto` scrollbars. Interactive `<button>`, `<Link>`, and `<a>` elements in `src/components/layout/` keep at least a 44 px tap target (`min-h-11` / `min-w-11`), and `MobileNav.tsx` exposes `/progress`, `/flashcards`, and `/resources` inside the drawer below `sm`. `tests/site-mobile-contract.test.mjs` enforces this source contract.
- **Full-text search (SITE-06):** `package.json` runs `pagefind --site out` in `postbuild`, `MarkdownRenderer.tsx` marks `<article data-pagefind-body>` so nav/footer chrome is excluded, and `scripts/check-static-export.mjs` accepts `out/pagefind/` while excluding `/pagefind/` assets from the per-route JS budget. `src/app/layout.tsx` sets `data-base-path` on `<html>` and stops serializing `searchEntries` into client props (`searchEntries={[]}`). `SearchBox.tsx` opens a focus-trapped Ctrl/Cmd+K dialog (key mapping in `src/components/layout/search-keys.ts`), dynamically imports `${basePath}/pagefind/pagefind.js` with `/* webpackIgnore: true */`, and falls back lazily to `/sitemap.xml` / section title search when Pagefind is absent (e.g. `next dev`). `tests/site-search.test.mjs` verifies the key helper, source contracts, and export checks.

## When to Update the Portal

| Content event | Portal action required |
|---------------|----------------------|
| New topic or project added under an existing section | **No action needed** — auto-discovered from the content folder. Optionally update the `DIFFICULTY` map in `registry.ts` if the default difficulty needs adjustment. |
| New quiz added | **No action needed** — place `<topic>-quiz.md` in `quizzes/` and it's auto-discovered. |
| New interview problem added | Add an entry to the `INTERVIEW_PROBLEMS` array in `src/components/interview/interview-data.ts` and add a solution file in `solutions/`. |
| Topic renamed or folder moved within the same section | **No action needed** — auto-discovery picks up the change. Verify the route in `src/app/` and update any internal links that referenced the old path. |
| New top-level section added (e.g., a new numbered folder) | Create a route folder under `src/app/`, add nav entry in `src/lib/sections.ts` `PORTAL_SECTIONS`, and add auto-discovery logic in `registry.ts`. See [Extension Guidelines](../../resources/CONTENT-UI-MAP.md#extension-guidelines). |
| Difficulty metadata changed | Update the `DIFFICULTY` map in `registry.ts` if the portal needs a different difficulty than the default. |
| Content-only edit (text/code inside an existing Markdown file) | **No portal change needed** — content is read at build time |

## Adding a New Route / Section
1. Create `src/app/<section-name>/page.tsx` (and optionally `[slug]/page.tsx` for dynamic routes).
2. Import and call `loader.ts` to fetch content for the section.
3. Add a navigation entry to the `PORTAL_SECTIONS` array in `src/lib/sections.ts`; `src/lib/utils.ts` re-exports it as `SECTIONS` for compatibility.
4. Add route-manifest coverage in `src/content/route-manifest.ts` and auto-discovery logic in `registry.ts` for the new section's content directory (following the pattern used by existing sections).

> For a full step-by-step checklist, see the Extension Guidelines in
> [`resources/CONTENT-UI-MAP.md`](../../resources/CONTENT-UI-MAP.md#extension-guidelines).

## Coding Standards
- Follow existing patterns: use Server Components by default; use `'use client'` only where browser APIs are required (e.g., `localStorage` in progress tracker).
- Keep components small and composable; co-locate styles via Tailwind utility classes.
- No additional npm dependencies without maintainer approval.
- Use TypeScript strict mode; avoid `any` types.

## Validation
```bash
cd apps/portal
npm ci             # Reproducible install from package-lock.json
npm run lint       # ESLint check
npm run build      # GitHub Pages static export build (catches type errors and broken imports)
npm run build:local # Local Next.js production build without GitHub Pages base path
npm run check:export # Validate generated static export routes and reveal pages
npm run dev        # Dev server for manual testing at http://localhost:3000
```

Use Node.js 20.x with the committed `package-lock.json`; CI and GitHub Pages workflows pin Node 20.

### GitHub Pages Deployment Opt-In
- The `Portal Pages` workflow always tests and builds the static export.
- Deployment is disabled by default because the repository may not have Pages enabled (and is currently private).
- **Treat opt-in as public publication.** A private source repository does not make the published Pages site private: it is public by default when the plan supports Pages. Private site visibility is limited to eligible GitHub Enterprise Cloud organizations and must be configured separately; a private source repo also requires an eligible GitHub plan.
- Before enabling deployment, the repository owner must explicitly approve the intended audience, confirm that all exported Markdown/content is safe for that audience, verify plan eligibility and the site's visibility in GitHub settings, and enable GitHub Pages with **GitHub Actions** as the source. Then set repository variable `ENABLE_GITHUB_PAGES_DEPLOYMENT=true` to publish. Leave it unset/false for build-only validation. This variable gates this workflow only; it does not configure or privatize the Pages site.

## SEO & Sharing
- **One site URL.** `SITE_URL` (see `site-config.mjs`) is the only public origin used for
  canonical links, sitemap entries and social tags. It defaults to
  `https://mukundajmera.github.io/computer-science-interview-prep`; set the `SITE_URL`
  environment variable to override it — a custom domain, and for a domain-root build
  together with `GITHUB_PAGES_BASE_PATH=""`. With no `SITE_URL` the default follows
  `GITHUB_PAGES_BASE_PATH`. A value without a scheme fails the build.
- **Static files.** `src/app/sitemap.ts` and `src/app/robots.ts` are Next.js metadata
  routes, so `next build` writes `out/sitemap.xml` and `out/robots.txt`. The sitemap is
  derived from `route-manifest.ts` — the same public-route contract that search and the
  export checks use — so a route missing from the manifest is missing from the sitemap.
  `/start-here` is a client redirect and is deliberately not listed. Metadata routes are
  always emitted statically, so no route segment config (`export const dynamic`) is used.
- **Per-page metadata.** The root layout carries the site defaults (`metadataBase`, title,
  description, Open Graph `siteName`, `twitter:card`, robots). Each of the 10 article routes
  (`theory`, `patterns`, `coding`, `lld`, `hld-concepts`, `hld`, `genai/concepts`,
  `genai/lld`, `genai/hld`, `case-studies`) exports a `generateMetadata` that looks up the
  same registry item as the page and returns `buildArticleMetadata` from `src/lib/article-metadata.ts`:
  title, description (first sentence of the item's Markdown via `articleDescriptionFromMarkdown`
  → `buildMetaDescription`, capped at 160 characters), absolute canonical, and Open
  Graph/Twitter tags. `ContentArticlePage` renders the body only — head tags written there are
  hoisted **next to** the layout defaults and duplicate `description`, `og:title` and `og:url`,
  which is why they must go through the metadata API. `not-found.tsx` keeps the 404 UI and adds
  `noindex, follow`.
- **Known gap.** Routes that are not article routes (home, section and grouping indexes,
  `resources`, `quizzes`, `interview`, `reveal`, `progress`) inherit the layout defaults and
  therefore still have no page-specific canonical URL. Closing it needs a `generateMetadata`
  export in each of those page files (SITE-09 in
  [`docs/SITE-BACKLOG.md`](docs/SITE-BACKLOG.md)).
- **Validation.** `npm run test` checks the config and these source contracts; the
  `out/`-based assertions in `tests/site-seo.test.mjs` self-skip until a build exists.
- Do not add `robots` disallows for routes the sitemap lists — crawlable URLs and listed
  URLs must stay identical.

## Stability Guarantees — What NOT to Touch
- **Route paths** (`/theory`, `/patterns`, `/coding`, `/lld`, `/hld-concepts`, `/hld`, `/genai`, `/case-studies`, `/interview`, `/quizzes`, `/resources`, `/progress`) are stable; do not rename without coordinating with cross-links and bookmarks.
- **`PORTAL_SECTIONS` array** in `src/lib/sections.ts` determines the navigation; adding entries is fine, but removing or reordering requires coordination. `src/lib/utils.ts` keeps the legacy `SECTIONS` export.
- **`route-manifest.ts`** is the public-route contract for search, static export checks, and duplicate-route protection; every new route family must be represented there.
- **`registry.ts` schema** (the shape of content entries) is a contract between content and rendering; schema changes require updating all existing entries.
- **`loader.ts` Markdown pipeline** plugins are deliberately minimal; do not add heavy remark/rehype plugins without verifying build performance.
- **`localStorage` keys** used by the progress tracker must remain backward-compatible so learners don't lose their progress data.

## Progress ID Policy
- Treat registry `id` values and public route slugs as stable persistence keys.
- Keep the `sdp-progress` localStorage key stable; migrate the stored value in place.
- Before any folder/slug/registry ID rename, add an entry to the progress alias map, preserve unknown IDs as legacy progress, and verify migration idempotency with `npm run test`.
- `/progress` must exclude unmapped legacy IDs from completion counts while still surfacing them for manual cleanup or future alias recovery.

## Progress Export/Import (SITE-08)
- Export downloads the whole `sdp-progress` state as `cs-prep-progress-YYYY-MM-DD.json` (UTC day). Build the name with `progressExportFileName()` and the body with `serializeProgressExport()` — both pure functions in `src/lib/progress-schema.ts`, so `tests/progress-export-import.test.mjs` can assert the export/import round trip without a browser.
- Import is validated against the versioned schema by `parseProgressExportFile` (corrupt JSON, missing version, unknown version, wrong field types, empty file). `importProgressFile` returns before writing on any rejection, so a bad file can never blank stored progress. Do not add a write path that runs ahead of that validation.
- Merge vs replace is the learner's choice, and replace is confirmed twice. Merging keeps the newer timestamp per id and unions spaced-repetition reviews.
- All progress storage access goes through `readProgressFromStorage` / `writeProgressToStorage`, which are try/catch wrapped; `window.localStorage` is acquired defensively in `use-progress.ts` because touching it throws when site data is blocked. Progress stays `localStorage`-only — server sync is deferred to SITE-12.
- Section completion percentages come from `CATEGORY_TO_SECTION_LABEL` in `src/lib/sections.ts`, rendered by `SectionProgressBadge` through `SectionCard`; do not keep a second copy of that category map inside a component.

## Gotchas
- For the private-site login steps (Cloudflare Access), see [`docs/AUTH-RUNBOOK.md`](docs/AUTH-RUNBOOK.md). The public repository content is already public; the private site is built from a separate private repository.
- The portal's `next.config.mjs` may reference paths outside `apps/portal/` to read repo Markdown; do not move or rename top-level content directories without updating the config.
- Fenced `mermaid` blocks in Markdown are skipped by build-time syntax highlighting and rendered lazily on the client by `MermaidBlock` (`securityLevel: "strict"`, `startOnLoad: false`, theme synced with the `dark` class, source fallback with notice on error); pages without diagrams never load the `mermaid` chunk. Standalone `.mmd` diagram links remain unchanged.
- The portal has its own `.gitignore` and `node_modules/`; do not commit `node_modules` or `.next/` build output.
