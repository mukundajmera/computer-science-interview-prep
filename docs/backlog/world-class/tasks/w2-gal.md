# W2: Missing artifacts and diagrams (gal)

2 tasks, first ID AT-603, last ID AT-604 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-603: GAL: Add architecture or class diagram for semantic-embedding-cache

- id: AT-603
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-451, AT-467
- branch: `agent-task/at-603-gal-add-architecture-or-class-diagram-for-semantic`
- allowed files: `06-genai-systems/01-llm-lld-projects/semantic-embedding-cache/diagrams/*.mmd`; `06-genai-systems/01-llm-lld-projects/semantic-embedding-cache/DESIGN.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for semantic-embedding-cache`

### AT-604: GAL: Add architecture or class diagram for token-streaming-server

- id: AT-604
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-454, AT-467
- branch: `agent-task/at-604-gal-add-architecture-or-class-diagram-for-token-st`
- allowed files: `06-genai-systems/01-llm-lld-projects/token-streaming-server/diagrams/*.mmd`; `06-genai-systems/01-llm-lld-projects/token-streaming-server/DESIGN.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for token-streaming-server`
