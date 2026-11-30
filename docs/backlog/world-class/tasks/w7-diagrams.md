# W7: Case studies and resources (diagrams)

2 tasks, first ID AT-2822, last ID AT-2823 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-2822: Shared diagram library components: audit labels and source links

- id: AT-2822
- status: PLANNED
- type: diagram | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2822-shared-diagram-library-components-audit-labels-and`
- allowed files: `diagrams/components/**/*.mmd`; `diagrams/components/README.md`
- goal: Inventory shared Mermaid sources, identify orphaned diagrams and misleading labels, link each used source to its actual teaching page. Keep source IDs stable.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Shared diagram library components: audit labels and source links`

### AT-2823: Shared diagram library patterns: audit labels and source links

- id: AT-2823
- status: PLANNED
- type: diagram | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2823-shared-diagram-library-patterns-audit-labels-and-s`
- allowed files: `diagrams/patterns/**/*.mmd`; `diagrams/patterns/README.md`
- goal: Inventory shared Mermaid sources, identify orphaned diagrams and misleading labels, link each used source to its actual teaching page. Keep source IDs stable.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Shared diagram library patterns: audit labels and source links`
