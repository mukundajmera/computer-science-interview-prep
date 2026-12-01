# W2: Missing artifacts and diagrams (gac)

2 tasks, first ID AT-601, last ID AT-602 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-601: GAC: Add architecture or class diagram for attention-variants-gqa-mqa

- id: AT-601
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-433, AT-467
- branch: `agent-task/at-601-gac-add-architecture-or-class-diagram-for-attentio`
- allowed files: `06-genai-systems/00-concepts/attention-variants-gqa-mqa/diagrams/*.mmd`; `06-genai-systems/00-concepts/attention-variants-gqa-mqa/README.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for attention-variants-gqa-mqa`

### AT-602: GAC: Add architecture or class diagram for dpo-preference-optimization

- id: AT-602
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-434, AT-467
- branch: `agent-task/at-602-gac-add-architecture-or-class-diagram-for-dpo-pref`
- allowed files: `06-genai-systems/00-concepts/dpo-preference-optimization/diagrams/*.mmd`; `06-genai-systems/00-concepts/dpo-preference-optimization/README.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for dpo-preference-optimization`
