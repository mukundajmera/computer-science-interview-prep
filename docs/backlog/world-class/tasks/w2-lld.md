# W2: Missing artifacts and diagrams (lld)

11 tasks, first ID AT-468, last ID AT-478 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-468: LLD: Add architecture or class diagram for amazon-locker

- id: AT-468
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-278, AT-467
- branch: `agent-task/at-468-lld-add-architecture-or-class-diagram-for-amazon-l`
- allowed files: `02-lld-projects/amazon-locker/diagrams/*.mmd`; `02-lld-projects/amazon-locker/DESIGN.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for amazon-locker`

### AT-469: LLD: Add architecture or class diagram for api-gateway-middleware

- id: AT-469
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-280, AT-467
- branch: `agent-task/at-469-lld-add-architecture-or-class-diagram-for-api-gate`
- allowed files: `02-lld-projects/api-gateway-middleware/diagrams/*.mmd`; `02-lld-projects/api-gateway-middleware/DESIGN.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for api-gateway-middleware`

### AT-470: LLD: Add architecture or class diagram for connect-four

- id: AT-470
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-286, AT-467
- branch: `agent-task/at-470-lld-add-architecture-or-class-diagram-for-connect`
- allowed files: `02-lld-projects/connect-four/diagrams/*.mmd`; `02-lld-projects/connect-four/DESIGN.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for connect-four`

### AT-471: LLD: Add architecture or class diagram for dynamic-config-feature-flag

- id: AT-471
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-289, AT-467
- branch: `agent-task/at-471-lld-add-architecture-or-class-diagram-for-dynamic`
- allowed files: `02-lld-projects/dynamic-config-feature-flag/diagrams/*.mmd`; `02-lld-projects/dynamic-config-feature-flag/DESIGN.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for dynamic-config-feature-flag`

### AT-472: LLD: Add architecture or class diagram for elevator-system

- id: AT-472
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-291, AT-467
- branch: `agent-task/at-472-lld-add-architecture-or-class-diagram-for-elevator`
- allowed files: `02-lld-projects/elevator-system/diagrams/*.mmd`; `02-lld-projects/elevator-system/DESIGN.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for elevator-system`

### AT-473: LLD: Add architecture or class diagram for event-bus-pubsub-broker

- id: AT-473
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-292, AT-467
- branch: `agent-task/at-473-lld-add-architecture-or-class-diagram-for-event-bu`
- allowed files: `02-lld-projects/event-bus-pubsub-broker/diagrams/*.mmd`; `02-lld-projects/event-bus-pubsub-broker/DESIGN.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for event-bus-pubsub-broker`

### AT-474: LLD: Add architecture or class diagram for multi-policy-cache

- id: AT-474
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-313, AT-467
- branch: `agent-task/at-474-lld-add-architecture-or-class-diagram-for-multi-po`
- allowed files: `02-lld-projects/multi-policy-cache/diagrams/*.mmd`; `02-lld-projects/multi-policy-cache/DESIGN.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for multi-policy-cache`

### AT-475: LLD: Add architecture or class diagram for parking-lot

- id: AT-475
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-317, AT-467
- branch: `agent-task/at-475-lld-add-architecture-or-class-diagram-for-parking`
- allowed files: `02-lld-projects/parking-lot/diagrams/*.mmd`; `02-lld-projects/parking-lot/DESIGN.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for parking-lot`

### AT-476: LLD: Add architecture or class diagram for rideshare-matching-engine

- id: AT-476
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-323, AT-467
- branch: `agent-task/at-476-lld-add-architecture-or-class-diagram-for-rideshar`
- allowed files: `02-lld-projects/rideshare-matching-engine/diagrams/*.mmd`; `02-lld-projects/rideshare-matching-engine/DESIGN.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for rideshare-matching-engine`

### AT-477: LLD: Add architecture or class diagram for unix-vfs

- id: AT-477
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-328, AT-467
- branch: `agent-task/at-477-lld-add-architecture-or-class-diagram-for-unix-vfs`
- allowed files: `02-lld-projects/unix-vfs/diagrams/*.mmd`; `02-lld-projects/unix-vfs/DESIGN.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for unix-vfs`

### AT-478: LLD: Add architecture or class diagram for webhook-dispatcher

- id: AT-478
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-330, AT-467
- branch: `agent-task/at-478-lld-add-architecture-or-class-diagram-for-webhook`
- allowed files: `02-lld-projects/webhook-dispatcher/diagrams/*.mmd`; `02-lld-projects/webhook-dispatcher/DESIGN.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for webhook-dispatcher`
