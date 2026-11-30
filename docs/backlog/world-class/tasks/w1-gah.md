# W1: Heading consistency (gah)

10 tasks, first ID AT-457, last ID AT-466 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-457: GAH: Align section headings in ai-search-engine

- id: AT-457
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-457-gah-align-section-headings-in-ai-search-engine`
- allowed files: `06-genai-systems/02-llm-hld-projects/ai-search-engine/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to ai-search-engine: PROBLEM.md lacks functional requirements, out of scope, problem statement. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in ai-search-engine`

### AT-458: GAH: Align section headings in fine-tuning-pipeline

- id: AT-458
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-458-gah-align-section-headings-in-fine-tuning-pipeline`
- allowed files: `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/DESIGN.md`; `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to fine-tuning-pipeline: DESIGN.md lacks diagrams; PROBLEM.md lacks functional requirements, out of scope, problem statement. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in fine-tuning-pipeline`

### AT-459: GAH: Align section headings in inference-serving-platform

- id: AT-459
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-459-gah-align-section-headings-in-inference-serving-pl`
- allowed files: `06-genai-systems/02-llm-hld-projects/inference-serving-platform/DESIGN.md`; `06-genai-systems/02-llm-hld-projects/inference-serving-platform/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to inference-serving-platform: DESIGN.md lacks diagrams; PROBLEM.md lacks functional requirements, out of scope, problem statement. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in inference-serving-platform`

### AT-460: GAH: Align section headings in llm-eval-benchmark-platform

- id: AT-460
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-460-gah-align-section-headings-in-llm-eval-benchmark-p`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-eval-benchmark-platform/DESIGN.md`; `06-genai-systems/02-llm-hld-projects/llm-eval-benchmark-platform/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to llm-eval-benchmark-platform: DESIGN.md lacks diagrams; PROBLEM.md lacks functional requirements, out of scope, problem statement. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in llm-eval-benchmark-platform`

### AT-461: GAH: Align section headings in llm-evaluation-safety-platform

- id: AT-461
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-461-gah-align-section-headings-in-llm-evaluation-safet`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/DESIGN.md`; `06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/README.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to llm-evaluation-safety-platform: DESIGN.md lacks diagrams; README.md lacks status. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in llm-evaluation-safety-platform`

### AT-462: GAH: Align section headings in llm-safety-eval-platform

- id: AT-462
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-462-gah-align-section-headings-in-llm-safety-eval-plat`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/DESIGN.md`; `06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/README.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to llm-safety-eval-platform: DESIGN.md lacks diagrams; README.md lacks status. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in llm-safety-eval-platform`

### AT-463: GAH: Align section headings in multi-tenant-enterprise-rag

- id: AT-463
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-463-gah-align-section-headings-in-multi-tenant-enterpr`
- allowed files: `06-genai-systems/02-llm-hld-projects/multi-tenant-enterprise-rag/DESIGN.md`; `06-genai-systems/02-llm-hld-projects/multi-tenant-enterprise-rag/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to multi-tenant-enterprise-rag: DESIGN.md lacks diagrams; PROBLEM.md lacks functional requirements. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in multi-tenant-enterprise-rag`

### AT-464: GAH: Align section headings in recommendation-feature-store

- id: AT-464
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-464-gah-align-section-headings-in-recommendation-featu`
- allowed files: `06-genai-systems/02-llm-hld-projects/recommendation-feature-store/DESIGN.md`; `06-genai-systems/02-llm-hld-projects/recommendation-feature-store/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to recommendation-feature-store: DESIGN.md lacks diagrams; PROBLEM.md lacks out of scope. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in recommendation-feature-store`

### AT-465: GAH: Align section headings in text-to-sql-assistant

- id: AT-465
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-465-gah-align-section-headings-in-text-to-sql-assistan`
- allowed files: `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/DESIGN.md`; `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to text-to-sql-assistant: DESIGN.md lacks diagrams; PROBLEM.md lacks functional requirements, out of scope, problem statement. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in text-to-sql-assistant`

### AT-466: GAH: Align section headings in voice-assistant

- id: AT-466
- status: PLANNED
- type: docs | wave: W1 | size: S
- depends_on: AT-276
- branch: `agent-task/at-466-gah-align-section-headings-in-voice-assistant`
- allowed files: `06-genai-systems/02-llm-hld-projects/voice-assistant/PROBLEM.md`
- goal: Compare the section template with these absent peer headings; add only applicable sections and record an explicit non-applicable reason for the others. Write original content specific to voice-assistant: PROBLEM.md lacks problem statement. Do not rename valid existing equivalents just to satisfy a heading counter.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Align section headings in voice-assistant`
