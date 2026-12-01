# W8: Portal (portal)

26 tasks, first ID AT-2825, last ID AT-2850 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-2825: Add Playwright-free route smoke test that fetches every exported page and checks status and title

- id: AT-2825
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-276, AT-2824
- branch: `agent-task/at-2825-add-playwright-free-route-smoke-test-that-fetches`
- allowed files: `apps/portal/scripts/check-static-export.mjs`; `apps/portal/tests/static-export-config.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add Playwright-free route smoke test that fetches every exported page `

### AT-2826: Add per-route accessibility contract test for the quizzes pages

- id: AT-2826
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: all AT-2824..AT-2825
- branch: `agent-task/at-2826-add-per-route-accessibility-contract-test-for-the`
- allowed files: `apps/portal/src/components/quiz/QuizRunner.tsx`; `apps/portal/tests/quizzes.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add per-route accessibility contract test for the quizzes pages`

### AT-2827: Add per-route accessibility contract test for flashcards pages

- id: AT-2827
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2826
- branch: `agent-task/at-2827-add-per-route-accessibility-contract-test-for-flas`
- allowed files: `apps/portal/src/app/flashcards/FlashcardCatalog.tsx`; `apps/portal/tests/site-spaced-repetition.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add per-route accessibility contract test for flashcards pages`

### AT-2828: Add keyboard-only navigation test for the sidebar and search dialog

- id: AT-2828
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2827
- branch: `agent-task/at-2828-add-keyboard-only-navigation-test-for-the-sidebar`
- allowed files: `apps/portal/src/components/layout/SectionNav.tsx`; `apps/portal/src/components/layout/MobileNav.tsx`; `apps/portal/src/components/layout/SearchBox.tsx`; `apps/portal/tests/ui-a11y-contract.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add keyboard-only navigation test for the sidebar and search dialog`

### AT-2829: Add reduced-motion and prefers-color-scheme handling check

- id: AT-2829
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2828
- branch: `agent-task/at-2829-add-reduced-motion-and-prefers-color-scheme-handli`
- allowed files: `apps/portal/src/app/globals.css`; `apps/portal/src/components/layout/ThemeToggle.tsx`; `apps/portal/tests/site-site-02.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add reduced-motion and prefers-color-scheme handling check`

### AT-2830: Add print stylesheet for theory and project pages

- id: AT-2830
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, all AT-2828..AT-2829
- branch: `agent-task/at-2830-add-print-stylesheet-for-theory-and-project-pages`
- allowed files: `apps/portal/src/app/globals.css`; `apps/portal/tests/ui-a11y-contract.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add print stylesheet for theory and project pages`

### AT-2831: Add loading and empty states for search results

- id: AT-2831
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2828, AT-2830
- branch: `agent-task/at-2831-add-loading-and-empty-states-for-search-results`
- allowed files: `apps/portal/src/components/layout/SearchBox.tsx`; `apps/portal/tests/navigation.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add loading and empty states for search results`

### AT-2832: Extend existing breadcrumbs with content titles and invalid-route tests

- id: AT-2832
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2831
- branch: `agent-task/at-2832-extend-existing-breadcrumbs-with-content-titles-an`
- allowed files: `apps/portal/src/components/layout/Breadcrumb.tsx`; `apps/portal/tests/route-manifest.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Extend existing breadcrumbs with content titles and invalid-route test`

### AT-2833: Add related-content links block from CROSS-REFERENCE-GUIDE data

- id: AT-2833
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2832
- branch: `agent-task/at-2833-add-related-content-links-block-from-cross-referen`
- allowed files: `apps/portal/src/components/content/ContentArticlePage.tsx`; `apps/portal/src/content/resource-links.ts`; `apps/portal/tests/resource-links.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add related-content links block from CROSS-REFERENCE-GUIDE data`

### AT-2834: Add estimated reading time per page from word counts

- id: AT-2834
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2833
- branch: `agent-task/at-2834-add-estimated-reading-time-per-page-from-word-coun`
- allowed files: `apps/portal/src/components/content/ContentArticlePage.tsx`; `apps/portal/src/content/learning-metadata.ts`; `apps/portal/tests/site-learning-metadata.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add estimated reading time per page from word counts`

### AT-2835: Add difficulty and track filters to the HLD and LLD index pages

- id: AT-2835
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2834
- branch: `agent-task/at-2835-add-difficulty-and-track-filters-to-the-hld-and-ll`
- allowed files: `apps/portal/src/app/hld/page.tsx`; `apps/portal/src/app/lld/page.tsx`; `apps/portal/src/components/content/ContentList.tsx`; `apps/portal/tests/section-summaries.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add difficulty and track filters to the HLD and LLD index pages`

### AT-2836: Add a coverage dashboard page (units, tracks, diagrams, tests) fed by content stats

- id: AT-2836
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2835
- branch: `agent-task/at-2836-add-a-coverage-dashboard-page-units-tracks-diagram`
- allowed files: `apps/portal/src/app/progress/page.tsx`; `apps/portal/src/components/progress/ProgressDashboard.tsx`; `apps/portal/tests/progress-storage.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add a coverage dashboard page (units, tracks, diagrams, tests) fed by `

### AT-2837: Add a study-plan page with checkable days stored in local progress

- id: AT-2837
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2836
- branch: `agent-task/at-2837-add-a-study-plan-page-with-checkable-days-stored-i`
- allowed files: `apps/portal/src/app/learning-paths/page.tsx`; `apps/portal/src/components/learning-paths/`; `apps/portal/tests/learning-paths-links.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add a study-plan page with checkable days stored in local progress`

### AT-2838: Extend existing flashcard review queue with overdue and empty-state tests

- id: AT-2838
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2827, AT-2837
- branch: `agent-task/at-2838-extend-existing-flashcard-review-queue-with-overdu`
- allowed files: `apps/portal/src/app/flashcards/FlashcardCatalog.tsx`; `apps/portal/src/lib/spaced-repetition.ts`; `apps/portal/tests/site-spaced-repetition.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Extend existing flashcard review queue with overdue and empty-state te`

### AT-2839: Add quiz history and score trend on the progress page

- id: AT-2839
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2836, AT-2838
- branch: `agent-task/at-2839-add-quiz-history-and-score-trend-on-the-progress-p`
- allowed files: `apps/portal/src/components/progress/ProgressDashboard.tsx`; `apps/portal/src/components/progress/progress-storage.ts`; `apps/portal/src/app/quizzes/quiz-results.ts`; `apps/portal/tests/site-scored-quizzes.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add quiz history and score trend on the progress page`

### AT-2840: Add copy button for code blocks with a11y label

- id: AT-2840
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2839
- branch: `agent-task/at-2840-add-copy-button-for-code-blocks-with-a11y-label`
- allowed files: `apps/portal/src/components/content/MarkdownRenderer.tsx`; `apps/portal/tests/safe-content.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add copy button for code blocks with a11y label`

### AT-2841: Add code tab switcher for Java and Python tracks

- id: AT-2841
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, all AT-2833..AT-2834, AT-2840
- branch: `agent-task/at-2841-add-code-tab-switcher-for-java-and-python-tracks`
- allowed files: `apps/portal/src/components/content/MarkdownRenderer.tsx`; `apps/portal/src/components/content/ContentArticlePage.tsx`; `apps/portal/tests/safe-content.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add code tab switcher for Java and Python tracks`

### AT-2842: Add page-level last-reviewed badge for GenAI pages

- id: AT-2842
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, all AT-2833..AT-2834, AT-2841
- branch: `agent-task/at-2842-add-page-level-last-reviewed-badge-for-genai-pages`
- allowed files: `apps/portal/src/components/content/ContentArticlePage.tsx`; `apps/portal/src/content/learning-metadata.ts`; `apps/portal/tests/site-learning-metadata.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add page-level last-reviewed badge for GenAI pages`

### AT-2843: Audit sharing metadata and add a deterministic static image fallback

- id: AT-2843
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2842
- branch: `agent-task/at-2843-audit-sharing-metadata-and-add-a-deterministic-sta`
- allowed files: `apps/portal/src/app/layout.tsx`; `apps/portal/src/content/source-provenance.ts`; `apps/portal/tests/source-provenance.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Audit sharing metadata and add a deterministic static image fallback`

### AT-2844: Document route and link-health report without publishing internal diagnostics

- id: AT-2844
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2833, AT-2843
- branch: `agent-task/at-2844-document-route-and-link-health-report-without-publ`
- allowed files: `apps/portal/docs/LINK-HEALTH.md`; `apps/portal/tests/resource-links.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Document route and link-health report without publishing internal diag`

### AT-2845: Add performance budget per route in the size gate

- id: AT-2845
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: all AT-2824..AT-2825, AT-2844
- branch: `agent-task/at-2845-add-performance-budget-per-route-in-the-size-gate`
- allowed files: `apps/portal/scripts/check-static-export.mjs`; `apps/portal/scripts/route-js-baseline.json`; `apps/portal/tests/site-size-gate.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add performance budget per route in the size gate`

### AT-2846: Extend existing safe-content checks with adversarial link and HTML fixtures

- id: AT-2846
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, all AT-2840..AT-2841, AT-2845
- branch: `agent-task/at-2846-extend-existing-safe-content-checks-with-adversari`
- allowed files: `apps/portal/src/content/safe-content.ts`; `apps/portal/tests/safe-content.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Extend existing safe-content checks with adversarial link and HTML fix`

### AT-2847: Add 404 suggestions based on nearest route names

- id: AT-2847
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2846
- branch: `agent-task/at-2847-add-404-suggestions-based-on-nearest-route-names`
- allowed files: `apps/portal/src/app/not-found.tsx`; `apps/portal/tests/not-found-contract.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add 404 suggestions based on nearest route names`

### AT-2848: Add structured data (JSON-LD) for article pages

- id: AT-2848
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, all AT-2833..AT-2834, all AT-2841..AT-2843, AT-2847
- branch: `agent-task/at-2848-add-structured-data-json-ld-for-article-pages`
- allowed files: `apps/portal/src/components/content/ContentArticlePage.tsx`; `apps/portal/tests/source-provenance.test.mjs`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add structured data (JSON-LD) for article pages`

### AT-2849: Add offline reading support documentation and cache headers guide

- id: AT-2849
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2848
- branch: `agent-task/at-2849-add-offline-reading-support-documentation-and-cach`
- allowed files: `apps/portal/docs/OFFLINE-READING.md`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add offline reading support documentation and cache headers guide`

### AT-2850: Document portal architecture, data flow and test map in apps/portal/docs

- id: AT-2850
- status: PLANNED
- type: portal | wave: W8 | size: M
- depends_on: AT-2824, AT-2849
- branch: `agent-task/at-2850-document-portal-architecture-data-flow-and-test-ma`
- allowed files: `apps/portal/docs/ARCHITECTURE.md`
- goal: Inspect the current implementation and extend it, never replace a completed SITE feature. No new dependency, deployment or network service. Regression tests must fail before the change and pass after. Visual changes require desktop and 390px screenshots with keyboard focus states. Preserve static export.
- checks: cd apps/portal && npm test && npm run build && npm run check:export; inspect actual exported page screenshots for UI changes
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Document portal architecture, data flow and test map in apps/portal/do`
