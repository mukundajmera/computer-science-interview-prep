# W3: Depth content (patterns)

69 tasks, first ID AT-1109, last ID AT-1177 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-1109: Pattern chain-of-responsibility: add when-not-to-use and misuse section

- id: AT-1109
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1109-pattern-chain-of-responsibility-add-when-not-to-us`
- allowed files: `01-design-patterns/behavioral/chain-of-responsibility/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern chain-of-responsibility: add when-not-to-use and misuse sectio`

### AT-1110: Pattern chain-of-responsibility: add comparison with its two nearest patterns

- id: AT-1110
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1109
- branch: `agent-task/at-1110-pattern-chain-of-responsibility-add-comparison-wit`
- allowed files: `01-design-patterns/behavioral/chain-of-responsibility/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern chain-of-responsibility: add comparison with its two nearest p`

### AT-1111: Pattern chain-of-responsibility: add class and sequence diagrams

- id: AT-1111
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1109..AT-1110
- branch: `agent-task/at-1111-pattern-chain-of-responsibility-add-class-and-sequ`
- allowed files: `01-design-patterns/behavioral/chain-of-responsibility/diagrams/*.mmd`; `01-design-patterns/behavioral/chain-of-responsibility/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern chain-of-responsibility: add class and sequence diagrams`

### AT-1112: Pattern command: add when-not-to-use and misuse section

- id: AT-1112
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1112-pattern-command-add-when-not-to-use-and-misuse-sec`
- allowed files: `01-design-patterns/behavioral/command/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern command: add when-not-to-use and misuse section`

### AT-1113: Pattern command: add comparison with its two nearest patterns

- id: AT-1113
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1112
- branch: `agent-task/at-1113-pattern-command-add-comparison-with-its-two-neares`
- allowed files: `01-design-patterns/behavioral/command/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern command: add comparison with its two nearest patterns`

### AT-1114: Pattern command: add class and sequence diagrams

- id: AT-1114
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1112..AT-1113
- branch: `agent-task/at-1114-pattern-command-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/behavioral/command/diagrams/*.mmd`; `01-design-patterns/behavioral/command/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern command: add class and sequence diagrams`

### AT-1115: Pattern interpreter: add when-not-to-use and misuse section

- id: AT-1115
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1115-pattern-interpreter-add-when-not-to-use-and-misuse`
- allowed files: `01-design-patterns/behavioral/interpreter/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern interpreter: add when-not-to-use and misuse section`

### AT-1116: Pattern interpreter: add comparison with its two nearest patterns

- id: AT-1116
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1115
- branch: `agent-task/at-1116-pattern-interpreter-add-comparison-with-its-two-ne`
- allowed files: `01-design-patterns/behavioral/interpreter/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern interpreter: add comparison with its two nearest patterns`

### AT-1117: Pattern interpreter: add class and sequence diagrams

- id: AT-1117
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1115..AT-1116
- branch: `agent-task/at-1117-pattern-interpreter-add-class-and-sequence-diagram`
- allowed files: `01-design-patterns/behavioral/interpreter/diagrams/*.mmd`; `01-design-patterns/behavioral/interpreter/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern interpreter: add class and sequence diagrams`

### AT-1118: Pattern iterator: add when-not-to-use and misuse section

- id: AT-1118
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1118-pattern-iterator-add-when-not-to-use-and-misuse-se`
- allowed files: `01-design-patterns/behavioral/iterator/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern iterator: add when-not-to-use and misuse section`

### AT-1119: Pattern iterator: add comparison with its two nearest patterns

- id: AT-1119
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1118
- branch: `agent-task/at-1119-pattern-iterator-add-comparison-with-its-two-neare`
- allowed files: `01-design-patterns/behavioral/iterator/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern iterator: add comparison with its two nearest patterns`

### AT-1120: Pattern iterator: add class and sequence diagrams

- id: AT-1120
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1118..AT-1119
- branch: `agent-task/at-1120-pattern-iterator-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/behavioral/iterator/diagrams/*.mmd`; `01-design-patterns/behavioral/iterator/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern iterator: add class and sequence diagrams`

### AT-1121: Pattern mediator: add when-not-to-use and misuse section

- id: AT-1121
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1121-pattern-mediator-add-when-not-to-use-and-misuse-se`
- allowed files: `01-design-patterns/behavioral/mediator/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern mediator: add when-not-to-use and misuse section`

### AT-1122: Pattern mediator: add comparison with its two nearest patterns

- id: AT-1122
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1121
- branch: `agent-task/at-1122-pattern-mediator-add-comparison-with-its-two-neare`
- allowed files: `01-design-patterns/behavioral/mediator/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern mediator: add comparison with its two nearest patterns`

### AT-1123: Pattern mediator: add class and sequence diagrams

- id: AT-1123
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1121..AT-1122
- branch: `agent-task/at-1123-pattern-mediator-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/behavioral/mediator/diagrams/*.mmd`; `01-design-patterns/behavioral/mediator/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern mediator: add class and sequence diagrams`

### AT-1124: Pattern memento: add when-not-to-use and misuse section

- id: AT-1124
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1124-pattern-memento-add-when-not-to-use-and-misuse-sec`
- allowed files: `01-design-patterns/behavioral/memento/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern memento: add when-not-to-use and misuse section`

### AT-1125: Pattern memento: add comparison with its two nearest patterns

- id: AT-1125
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1124
- branch: `agent-task/at-1125-pattern-memento-add-comparison-with-its-two-neares`
- allowed files: `01-design-patterns/behavioral/memento/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern memento: add comparison with its two nearest patterns`

### AT-1126: Pattern memento: add class and sequence diagrams

- id: AT-1126
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1124..AT-1125
- branch: `agent-task/at-1126-pattern-memento-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/behavioral/memento/diagrams/*.mmd`; `01-design-patterns/behavioral/memento/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern memento: add class and sequence diagrams`

### AT-1127: Pattern observer: add when-not-to-use and misuse section

- id: AT-1127
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1127-pattern-observer-add-when-not-to-use-and-misuse-se`
- allowed files: `01-design-patterns/behavioral/observer/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern observer: add when-not-to-use and misuse section`

### AT-1128: Pattern observer: add comparison with its two nearest patterns

- id: AT-1128
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1127
- branch: `agent-task/at-1128-pattern-observer-add-comparison-with-its-two-neare`
- allowed files: `01-design-patterns/behavioral/observer/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern observer: add comparison with its two nearest patterns`

### AT-1129: Pattern observer: add class and sequence diagrams

- id: AT-1129
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1127..AT-1128
- branch: `agent-task/at-1129-pattern-observer-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/behavioral/observer/diagrams/*.mmd`; `01-design-patterns/behavioral/observer/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern observer: add class and sequence diagrams`

### AT-1130: Pattern state: add when-not-to-use and misuse section

- id: AT-1130
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1130-pattern-state-add-when-not-to-use-and-misuse-secti`
- allowed files: `01-design-patterns/behavioral/state/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern state: add when-not-to-use and misuse section`

### AT-1131: Pattern state: add comparison with its two nearest patterns

- id: AT-1131
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1130
- branch: `agent-task/at-1131-pattern-state-add-comparison-with-its-two-nearest`
- allowed files: `01-design-patterns/behavioral/state/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern state: add comparison with its two nearest patterns`

### AT-1132: Pattern state: add class and sequence diagrams

- id: AT-1132
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1130..AT-1131
- branch: `agent-task/at-1132-pattern-state-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/behavioral/state/diagrams/*.mmd`; `01-design-patterns/behavioral/state/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern state: add class and sequence diagrams`

### AT-1133: Pattern strategy: add when-not-to-use and misuse section

- id: AT-1133
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1133-pattern-strategy-add-when-not-to-use-and-misuse-se`
- allowed files: `01-design-patterns/behavioral/strategy/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern strategy: add when-not-to-use and misuse section`

### AT-1134: Pattern strategy: add comparison with its two nearest patterns

- id: AT-1134
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1133
- branch: `agent-task/at-1134-pattern-strategy-add-comparison-with-its-two-neare`
- allowed files: `01-design-patterns/behavioral/strategy/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern strategy: add comparison with its two nearest patterns`

### AT-1135: Pattern strategy: add class and sequence diagrams

- id: AT-1135
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1133..AT-1134
- branch: `agent-task/at-1135-pattern-strategy-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/behavioral/strategy/diagrams/*.mmd`; `01-design-patterns/behavioral/strategy/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern strategy: add class and sequence diagrams`

### AT-1136: Pattern template-method: add when-not-to-use and misuse section

- id: AT-1136
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1136-pattern-template-method-add-when-not-to-use-and-mi`
- allowed files: `01-design-patterns/behavioral/template-method/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern template-method: add when-not-to-use and misuse section`

### AT-1137: Pattern template-method: add comparison with its two nearest patterns

- id: AT-1137
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1136
- branch: `agent-task/at-1137-pattern-template-method-add-comparison-with-its-tw`
- allowed files: `01-design-patterns/behavioral/template-method/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern template-method: add comparison with its two nearest patterns`

### AT-1138: Pattern template-method: add class and sequence diagrams

- id: AT-1138
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1136..AT-1137
- branch: `agent-task/at-1138-pattern-template-method-add-class-and-sequence-dia`
- allowed files: `01-design-patterns/behavioral/template-method/diagrams/*.mmd`; `01-design-patterns/behavioral/template-method/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern template-method: add class and sequence diagrams`

### AT-1139: Pattern visitor: add when-not-to-use and misuse section

- id: AT-1139
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1139-pattern-visitor-add-when-not-to-use-and-misuse-sec`
- allowed files: `01-design-patterns/behavioral/visitor/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern visitor: add when-not-to-use and misuse section`

### AT-1140: Pattern visitor: add comparison with its two nearest patterns

- id: AT-1140
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1139
- branch: `agent-task/at-1140-pattern-visitor-add-comparison-with-its-two-neares`
- allowed files: `01-design-patterns/behavioral/visitor/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern visitor: add comparison with its two nearest patterns`

### AT-1141: Pattern visitor: add class and sequence diagrams

- id: AT-1141
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1139..AT-1140
- branch: `agent-task/at-1141-pattern-visitor-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/behavioral/visitor/diagrams/*.mmd`; `01-design-patterns/behavioral/visitor/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern visitor: add class and sequence diagrams`

### AT-1142: Pattern abstract-factory: add when-not-to-use and misuse section

- id: AT-1142
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1142-pattern-abstract-factory-add-when-not-to-use-and-m`
- allowed files: `01-design-patterns/creational/abstract-factory/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern abstract-factory: add when-not-to-use and misuse section`

### AT-1143: Pattern abstract-factory: add comparison with its two nearest patterns

- id: AT-1143
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1142
- branch: `agent-task/at-1143-pattern-abstract-factory-add-comparison-with-its-t`
- allowed files: `01-design-patterns/creational/abstract-factory/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern abstract-factory: add comparison with its two nearest patterns`

### AT-1144: Pattern abstract-factory: add class and sequence diagrams

- id: AT-1144
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1142..AT-1143
- branch: `agent-task/at-1144-pattern-abstract-factory-add-class-and-sequence-di`
- allowed files: `01-design-patterns/creational/abstract-factory/diagrams/*.mmd`; `01-design-patterns/creational/abstract-factory/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern abstract-factory: add class and sequence diagrams`

### AT-1145: Pattern builder: add when-not-to-use and misuse section

- id: AT-1145
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1145-pattern-builder-add-when-not-to-use-and-misuse-sec`
- allowed files: `01-design-patterns/creational/builder/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern builder: add when-not-to-use and misuse section`

### AT-1146: Pattern builder: add comparison with its two nearest patterns

- id: AT-1146
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1145
- branch: `agent-task/at-1146-pattern-builder-add-comparison-with-its-two-neares`
- allowed files: `01-design-patterns/creational/builder/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern builder: add comparison with its two nearest patterns`

### AT-1147: Pattern builder: add class and sequence diagrams

- id: AT-1147
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1145..AT-1146
- branch: `agent-task/at-1147-pattern-builder-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/creational/builder/diagrams/*.mmd`; `01-design-patterns/creational/builder/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern builder: add class and sequence diagrams`

### AT-1148: Pattern factory-method: add when-not-to-use and misuse section

- id: AT-1148
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1148-pattern-factory-method-add-when-not-to-use-and-mis`
- allowed files: `01-design-patterns/creational/factory-method/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern factory-method: add when-not-to-use and misuse section`

### AT-1149: Pattern factory-method: add comparison with its two nearest patterns

- id: AT-1149
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1148
- branch: `agent-task/at-1149-pattern-factory-method-add-comparison-with-its-two`
- allowed files: `01-design-patterns/creational/factory-method/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern factory-method: add comparison with its two nearest patterns`

### AT-1150: Pattern factory-method: add class and sequence diagrams

- id: AT-1150
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1148..AT-1149
- branch: `agent-task/at-1150-pattern-factory-method-add-class-and-sequence-diag`
- allowed files: `01-design-patterns/creational/factory-method/diagrams/*.mmd`; `01-design-patterns/creational/factory-method/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern factory-method: add class and sequence diagrams`

### AT-1151: Pattern prototype: add when-not-to-use and misuse section

- id: AT-1151
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1151-pattern-prototype-add-when-not-to-use-and-misuse-s`
- allowed files: `01-design-patterns/creational/prototype/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern prototype: add when-not-to-use and misuse section`

### AT-1152: Pattern prototype: add comparison with its two nearest patterns

- id: AT-1152
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1151
- branch: `agent-task/at-1152-pattern-prototype-add-comparison-with-its-two-near`
- allowed files: `01-design-patterns/creational/prototype/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern prototype: add comparison with its two nearest patterns`

### AT-1153: Pattern prototype: add class and sequence diagrams

- id: AT-1153
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1151..AT-1152
- branch: `agent-task/at-1153-pattern-prototype-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/creational/prototype/diagrams/*.mmd`; `01-design-patterns/creational/prototype/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern prototype: add class and sequence diagrams`

### AT-1154: Pattern singleton: add when-not-to-use and misuse section

- id: AT-1154
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1154-pattern-singleton-add-when-not-to-use-and-misuse-s`
- allowed files: `01-design-patterns/creational/singleton/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern singleton: add when-not-to-use and misuse section`

### AT-1155: Pattern singleton: add comparison with its two nearest patterns

- id: AT-1155
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1154
- branch: `agent-task/at-1155-pattern-singleton-add-comparison-with-its-two-near`
- allowed files: `01-design-patterns/creational/singleton/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern singleton: add comparison with its two nearest patterns`

### AT-1156: Pattern singleton: add class and sequence diagrams

- id: AT-1156
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1154..AT-1155
- branch: `agent-task/at-1156-pattern-singleton-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/creational/singleton/diagrams/*.mmd`; `01-design-patterns/creational/singleton/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern singleton: add class and sequence diagrams`

### AT-1157: Pattern adapter: add when-not-to-use and misuse section

- id: AT-1157
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1157-pattern-adapter-add-when-not-to-use-and-misuse-sec`
- allowed files: `01-design-patterns/structural/adapter/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern adapter: add when-not-to-use and misuse section`

### AT-1158: Pattern adapter: add comparison with its two nearest patterns

- id: AT-1158
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1157
- branch: `agent-task/at-1158-pattern-adapter-add-comparison-with-its-two-neares`
- allowed files: `01-design-patterns/structural/adapter/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern adapter: add comparison with its two nearest patterns`

### AT-1159: Pattern adapter: add class and sequence diagrams

- id: AT-1159
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1157..AT-1158
- branch: `agent-task/at-1159-pattern-adapter-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/structural/adapter/diagrams/*.mmd`; `01-design-patterns/structural/adapter/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern adapter: add class and sequence diagrams`

### AT-1160: Pattern bridge: add when-not-to-use and misuse section

- id: AT-1160
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1160-pattern-bridge-add-when-not-to-use-and-misuse-sect`
- allowed files: `01-design-patterns/structural/bridge/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern bridge: add when-not-to-use and misuse section`

### AT-1161: Pattern bridge: add comparison with its two nearest patterns

- id: AT-1161
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1160
- branch: `agent-task/at-1161-pattern-bridge-add-comparison-with-its-two-nearest`
- allowed files: `01-design-patterns/structural/bridge/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern bridge: add comparison with its two nearest patterns`

### AT-1162: Pattern bridge: add class and sequence diagrams

- id: AT-1162
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1160..AT-1161
- branch: `agent-task/at-1162-pattern-bridge-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/structural/bridge/diagrams/*.mmd`; `01-design-patterns/structural/bridge/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern bridge: add class and sequence diagrams`

### AT-1163: Pattern composite: add when-not-to-use and misuse section

- id: AT-1163
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1163-pattern-composite-add-when-not-to-use-and-misuse-s`
- allowed files: `01-design-patterns/structural/composite/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern composite: add when-not-to-use and misuse section`

### AT-1164: Pattern composite: add comparison with its two nearest patterns

- id: AT-1164
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1163
- branch: `agent-task/at-1164-pattern-composite-add-comparison-with-its-two-near`
- allowed files: `01-design-patterns/structural/composite/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern composite: add comparison with its two nearest patterns`

### AT-1165: Pattern composite: add class and sequence diagrams

- id: AT-1165
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1163..AT-1164
- branch: `agent-task/at-1165-pattern-composite-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/structural/composite/diagrams/*.mmd`; `01-design-patterns/structural/composite/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern composite: add class and sequence diagrams`

### AT-1166: Pattern decorator: add when-not-to-use and misuse section

- id: AT-1166
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1166-pattern-decorator-add-when-not-to-use-and-misuse-s`
- allowed files: `01-design-patterns/structural/decorator/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern decorator: add when-not-to-use and misuse section`

### AT-1167: Pattern decorator: add comparison with its two nearest patterns

- id: AT-1167
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1166
- branch: `agent-task/at-1167-pattern-decorator-add-comparison-with-its-two-near`
- allowed files: `01-design-patterns/structural/decorator/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern decorator: add comparison with its two nearest patterns`

### AT-1168: Pattern decorator: add class and sequence diagrams

- id: AT-1168
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1166..AT-1167
- branch: `agent-task/at-1168-pattern-decorator-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/structural/decorator/diagrams/*.mmd`; `01-design-patterns/structural/decorator/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern decorator: add class and sequence diagrams`

### AT-1169: Pattern facade: add when-not-to-use and misuse section

- id: AT-1169
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1169-pattern-facade-add-when-not-to-use-and-misuse-sect`
- allowed files: `01-design-patterns/structural/facade/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern facade: add when-not-to-use and misuse section`

### AT-1170: Pattern facade: add comparison with its two nearest patterns

- id: AT-1170
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1169
- branch: `agent-task/at-1170-pattern-facade-add-comparison-with-its-two-nearest`
- allowed files: `01-design-patterns/structural/facade/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern facade: add comparison with its two nearest patterns`

### AT-1171: Pattern facade: add class and sequence diagrams

- id: AT-1171
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1169..AT-1170
- branch: `agent-task/at-1171-pattern-facade-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/structural/facade/diagrams/*.mmd`; `01-design-patterns/structural/facade/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern facade: add class and sequence diagrams`

### AT-1172: Pattern flyweight: add when-not-to-use and misuse section

- id: AT-1172
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1172-pattern-flyweight-add-when-not-to-use-and-misuse-s`
- allowed files: `01-design-patterns/structural/flyweight/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern flyweight: add when-not-to-use and misuse section`

### AT-1173: Pattern flyweight: add comparison with its two nearest patterns

- id: AT-1173
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1172
- branch: `agent-task/at-1173-pattern-flyweight-add-comparison-with-its-two-near`
- allowed files: `01-design-patterns/structural/flyweight/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern flyweight: add comparison with its two nearest patterns`

### AT-1174: Pattern flyweight: add class and sequence diagrams

- id: AT-1174
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1172..AT-1173
- branch: `agent-task/at-1174-pattern-flyweight-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/structural/flyweight/diagrams/*.mmd`; `01-design-patterns/structural/flyweight/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern flyweight: add class and sequence diagrams`

### AT-1175: Pattern proxy: add when-not-to-use and misuse section

- id: AT-1175
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-276, AT-632
- branch: `agent-task/at-1175-pattern-proxy-add-when-not-to-use-and-misuse-secti`
- allowed files: `01-design-patterns/structural/proxy/THEORY.md`
- goal: Add a section on when this pattern is the wrong choice, three real misuse symptoms and the simpler alternative.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern proxy: add when-not-to-use and misuse section`

### AT-1176: Pattern proxy: add comparison with its two nearest patterns

- id: AT-1176
- status: PLANNED
- type: docs | wave: W3 | size: S
- depends_on: AT-632, AT-1175
- branch: `agent-task/at-1176-pattern-proxy-add-comparison-with-its-two-nearest`
- allowed files: `01-design-patterns/structural/proxy/THEORY.md`
- goal: Add a short comparison table against the two patterns most often confused with it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern proxy: add comparison with its two nearest patterns`

### AT-1177: Pattern proxy: add class and sequence diagrams

- id: AT-1177
- status: PLANNED
- type: diagram | wave: W3 | size: S
- depends_on: AT-632, all AT-1175..AT-1176
- branch: `agent-task/at-1177-pattern-proxy-add-class-and-sequence-diagrams`
- allowed files: `01-design-patterns/structural/proxy/diagrams/*.mmd`; `01-design-patterns/structural/proxy/THEORY.md`
- goal: Check whether both a class view and an interaction sequence exist; add the missing one.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Pattern proxy: add class and sequence diagrams`
