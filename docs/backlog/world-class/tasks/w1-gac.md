# W1: Heading consistency (gac)

11 tasks, first ID AT-432, last ID AT-442 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-432: GAC: Align section headings in agents-mcp-memory

- id: AT-432
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-432-gac-align-section-headings-in-agents-mcp-memory`
- allowed files: `06-genai-systems/00-concepts/agents-mcp-memory/README.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to agents-mcp-memory: README.md lacks architecture diagrams, diagrams, when to use, tradeoffs. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in agents-mcp-memory`

### AT-433: GAC: Align section headings in attention-variants-gqa-mqa

- id: AT-433
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-433-gac-align-section-headings-in-attention-variants-g`
- allowed files: `06-genai-systems/00-concepts/attention-variants-gqa-mqa/README.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to attention-variants-gqa-mqa: README.md lacks architecture diagrams, diagrams, when to use, tradeoffs. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in attention-variants-gqa-mqa`

### AT-434: GAC: Align section headings in dpo-preference-optimization

- id: AT-434
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-434-gac-align-section-headings-in-dpo-preference-optim`
- allowed files: `06-genai-systems/00-concepts/dpo-preference-optimization/README.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to dpo-preference-optimization: README.md lacks architecture diagrams, diagrams, when to use, tradeoffs. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in dpo-preference-optimization`

### AT-435: GAC: Align section headings in fine-tuning-and-adaptation

- id: AT-435
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-435-gac-align-section-headings-in-fine-tuning-and-adap`
- allowed files: `06-genai-systems/00-concepts/fine-tuning-and-adaptation/README.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to fine-tuning-and-adaptation: README.md lacks architecture diagrams, diagrams, when to use, tradeoffs. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in fine-tuning-and-adaptation`

### AT-436: GAC: Align section headings in inference-serving

- id: AT-436
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-436-gac-align-section-headings-in-inference-serving`
- allowed files: `06-genai-systems/00-concepts/inference-serving/README.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to inference-serving: README.md lacks diagrams, when to use, tradeoffs, see also. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in inference-serving`

### AT-437: GAC: Align section headings in llmops-observability

- id: AT-437
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-437-gac-align-section-headings-in-llmops-observability`
- allowed files: `06-genai-systems/00-concepts/llmops-observability/README.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to llmops-observability: README.md lacks architecture diagrams, diagrams, when to use, tradeoffs. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in llmops-observability`

### AT-438: GAC: Align section headings in ml-generalization

- id: AT-438
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-438-gac-align-section-headings-in-ml-generalization`
- allowed files: `06-genai-systems/00-concepts/ml-generalization/README.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to ml-generalization: README.md lacks when to use, tradeoffs, see also, why do we need it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in ml-generalization`

### AT-439: GAC: Align section headings in model-adaptation-lora

- id: AT-439
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-439-gac-align-section-headings-in-model-adaptation-lor`
- allowed files: `06-genai-systems/00-concepts/model-adaptation-lora/README.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to model-adaptation-lora: README.md lacks see also, why do we need it, key takeaways, what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in model-adaptation-lora`

### AT-440: GAC: Align section headings in rope-positional-embedding

- id: AT-440
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-440-gac-align-section-headings-in-rope-positional-embe`
- allowed files: `06-genai-systems/00-concepts/rope-positional-embedding/README.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to rope-positional-embedding: README.md lacks see also, why do we need it, key takeaways, what is it. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in rope-positional-embedding`

### AT-441: GAC: Align section headings in safety-eval

- id: AT-441
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-441-gac-align-section-headings-in-safety-eval`
- allowed files: `06-genai-systems/00-concepts/safety-eval/README.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to safety-eval: README.md lacks when to use, tradeoffs, why do we need it, key takeaways. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in safety-eval`

### AT-442: GAC: Align section headings in vector-databases

- id: AT-442
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-442-gac-align-section-headings-in-vector-databases`
- allowed files: `06-genai-systems/00-concepts/vector-databases/README.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to vector-databases: README.md lacks tradeoffs. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in vector-databases`
