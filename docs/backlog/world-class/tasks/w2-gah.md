# W2: Missing artifacts and diagrams (gah)

27 tasks, first ID AT-605, last ID AT-631 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-605: GAH: Add missing README.md to agentic-workflow-orchestrator

- id: AT-605
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-276, AT-467
- branch: `agent-task/at-605-gah-add-missing-readme-md-to-agentic-workflow-orch`
- allowed files: `06-genai-systems/02-llm-hld-projects/agentic-workflow-orchestrator/README.md`
- goal: The GenAI HLD project section expects README.md in most units, agentic-workflow-orchestrator has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing README.md to agentic-workflow-orchestrator`

### AT-606: GAH: Add missing README.md to ai-coding-copilot

- id: AT-606
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-276, AT-467
- branch: `agent-task/at-606-gah-add-missing-readme-md-to-ai-coding-copilot`
- allowed files: `06-genai-systems/02-llm-hld-projects/ai-coding-copilot/README.md`
- goal: The GenAI HLD project section expects README.md in most units, ai-coding-copilot has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing README.md to ai-coding-copilot`

### AT-607: GAH: Add missing COMPARISON.md to ai-search-engine

- id: AT-607
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-457, AT-467
- branch: `agent-task/at-607-gah-add-missing-comparison-md-to-ai-search-engine`
- allowed files: `06-genai-systems/02-llm-hld-projects/ai-search-engine/COMPARISON.md`
- goal: The GenAI HLD project section expects COMPARISON.md in most units, ai-search-engine has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing COMPARISON.md to ai-search-engine`

### AT-608: GAH: Add missing README.md to document-qa-rag

- id: AT-608
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-276, AT-467
- branch: `agent-task/at-608-gah-add-missing-readme-md-to-document-qa-rag`
- allowed files: `06-genai-systems/02-llm-hld-projects/document-qa-rag/README.md`
- goal: The GenAI HLD project section expects README.md in most units, document-qa-rag has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing README.md to document-qa-rag`

### AT-609: GAH: Add missing COMPARISON.md to fine-tuning-pipeline

- id: AT-609
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-458, AT-467
- branch: `agent-task/at-609-gah-add-missing-comparison-md-to-fine-tuning-pipel`
- allowed files: `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/COMPARISON.md`
- goal: The GenAI HLD project section expects COMPARISON.md in most units, fine-tuning-pipeline has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing COMPARISON.md to fine-tuning-pipeline`

### AT-610: GAH: Add missing PITFALLS.md to fine-tuning-pipeline

- id: AT-610
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-609
- branch: `agent-task/at-610-gah-add-missing-pitfalls-md-to-fine-tuning-pipelin`
- allowed files: `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/PITFALLS.md`
- goal: The GenAI HLD project section expects PITFALLS.md in most units, fine-tuning-pipeline has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing PITFALLS.md to fine-tuning-pipeline`

### AT-611: GAH: Add missing RUBRIC.md to fine-tuning-pipeline

- id: AT-611
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-610
- branch: `agent-task/at-611-gah-add-missing-rubric-md-to-fine-tuning-pipeline`
- allowed files: `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/RUBRIC.md`
- goal: The GenAI HLD project section expects RUBRIC.md in most units, fine-tuning-pipeline has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing RUBRIC.md to fine-tuning-pipeline`

### AT-612: GAH: Add missing COMPARISON.md to inference-serving-platform

- id: AT-612
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-459, AT-467
- branch: `agent-task/at-612-gah-add-missing-comparison-md-to-inference-serving`
- allowed files: `06-genai-systems/02-llm-hld-projects/inference-serving-platform/COMPARISON.md`
- goal: The GenAI HLD project section expects COMPARISON.md in most units, inference-serving-platform has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing COMPARISON.md to inference-serving-platform`

### AT-613: GAH: Add missing PITFALLS.md to inference-serving-platform

- id: AT-613
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-612
- branch: `agent-task/at-613-gah-add-missing-pitfalls-md-to-inference-serving-p`
- allowed files: `06-genai-systems/02-llm-hld-projects/inference-serving-platform/PITFALLS.md`
- goal: The GenAI HLD project section expects PITFALLS.md in most units, inference-serving-platform has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing PITFALLS.md to inference-serving-platform`

### AT-614: GAH: Add missing RUBRIC.md to inference-serving-platform

- id: AT-614
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-613
- branch: `agent-task/at-614-gah-add-missing-rubric-md-to-inference-serving-pla`
- allowed files: `06-genai-systems/02-llm-hld-projects/inference-serving-platform/RUBRIC.md`
- goal: The GenAI HLD project section expects RUBRIC.md in most units, inference-serving-platform has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing RUBRIC.md to inference-serving-platform`

### AT-615: GAH: Add missing APPROACH.md to llm-evaluation-safety-platform

- id: AT-615
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-461, AT-467
- branch: `agent-task/at-615-gah-add-missing-approach-md-to-llm-evaluation-safe`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/APPROACH.md`
- goal: The GenAI HLD project section expects APPROACH.md in most units, llm-evaluation-safety-platform has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing APPROACH.md to llm-evaluation-safety-platform`

### AT-616: GAH: Add missing COMPARISON.md to llm-evaluation-safety-platform

- id: AT-616
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-615
- branch: `agent-task/at-616-gah-add-missing-comparison-md-to-llm-evaluation-sa`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/COMPARISON.md`
- goal: The GenAI HLD project section expects COMPARISON.md in most units, llm-evaluation-safety-platform has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing COMPARISON.md to llm-evaluation-safety-platform`

### AT-617: GAH: Add missing PITFALLS.md to llm-evaluation-safety-platform

- id: AT-617
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-616
- branch: `agent-task/at-617-gah-add-missing-pitfalls-md-to-llm-evaluation-safe`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/PITFALLS.md`
- goal: The GenAI HLD project section expects PITFALLS.md in most units, llm-evaluation-safety-platform has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing PITFALLS.md to llm-evaluation-safety-platform`

### AT-618: GAH: Add missing PROBLEM.md to llm-evaluation-safety-platform

- id: AT-618
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-617
- branch: `agent-task/at-618-gah-add-missing-problem-md-to-llm-evaluation-safet`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/PROBLEM.md`
- goal: The GenAI HLD project section expects PROBLEM.md in most units, llm-evaluation-safety-platform has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing PROBLEM.md to llm-evaluation-safety-platform`

### AT-619: GAH: Add missing RUBRIC.md to llm-evaluation-safety-platform

- id: AT-619
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-618
- branch: `agent-task/at-619-gah-add-missing-rubric-md-to-llm-evaluation-safety`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/RUBRIC.md`
- goal: The GenAI HLD project section expects RUBRIC.md in most units, llm-evaluation-safety-platform has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing RUBRIC.md to llm-evaluation-safety-platform`

### AT-620: GAH: Add architecture or class diagram for llm-evaluation-safety-platform

- id: AT-620
- status: PLANNED
- type: diagram | wave: W2 | size: S
- depends_on: AT-461, AT-467, AT-619
- branch: `agent-task/at-620-gah-add-architecture-or-class-diagram-for-llm-eval`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/diagrams/*.mmd`; `06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/DESIGN.md`
- goal: Unit has no Mermaid diagram. Add one .mmd source (component or class view) and embed or link it where the design is described.
- checks: python3 scripts/check_mermaid_sources.py; render each changed source or Mermaid fence with mmdc into /tmp and inspect the resulting image; python3 scripts/check_markdown_links.py `<changed-docs>`
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add architecture or class diagram for llm-evaluation-safety-platform`

### AT-621: GAH: Add missing COMPARISON.md to llm-inference-serving-engine

- id: AT-621
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-276, AT-467
- branch: `agent-task/at-621-gah-add-missing-comparison-md-to-llm-inference-ser`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-inference-serving-engine/COMPARISON.md`
- goal: The GenAI HLD project section expects COMPARISON.md in most units, llm-inference-serving-engine has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing COMPARISON.md to llm-inference-serving-engine`

### AT-622: GAH: Add missing README.md to llm-inference-serving-engine

- id: AT-622
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-621
- branch: `agent-task/at-622-gah-add-missing-readme-md-to-llm-inference-serving`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-inference-serving-engine/README.md`
- goal: The GenAI HLD project section expects README.md in most units, llm-inference-serving-engine has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing README.md to llm-inference-serving-engine`

### AT-623: GAH: Add missing APPROACH.md to llm-safety-eval-platform

- id: AT-623
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-462, AT-467
- branch: `agent-task/at-623-gah-add-missing-approach-md-to-llm-safety-eval-pla`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/APPROACH.md`
- goal: The GenAI HLD project section expects APPROACH.md in most units, llm-safety-eval-platform has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing APPROACH.md to llm-safety-eval-platform`

### AT-624: GAH: Add missing COMPARISON.md to llm-safety-eval-platform

- id: AT-624
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-623
- branch: `agent-task/at-624-gah-add-missing-comparison-md-to-llm-safety-eval-p`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/COMPARISON.md`
- goal: The GenAI HLD project section expects COMPARISON.md in most units, llm-safety-eval-platform has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing COMPARISON.md to llm-safety-eval-platform`

### AT-625: GAH: Add missing PITFALLS.md to llm-safety-eval-platform

- id: AT-625
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-624
- branch: `agent-task/at-625-gah-add-missing-pitfalls-md-to-llm-safety-eval-pla`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/PITFALLS.md`
- goal: The GenAI HLD project section expects PITFALLS.md in most units, llm-safety-eval-platform has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing PITFALLS.md to llm-safety-eval-platform`

### AT-626: GAH: Add missing PROBLEM.md to llm-safety-eval-platform

- id: AT-626
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-625
- branch: `agent-task/at-626-gah-add-missing-problem-md-to-llm-safety-eval-plat`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/PROBLEM.md`
- goal: The GenAI HLD project section expects PROBLEM.md in most units, llm-safety-eval-platform has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing PROBLEM.md to llm-safety-eval-platform`

### AT-627: GAH: Add missing RUBRIC.md to llm-safety-eval-platform

- id: AT-627
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-626
- branch: `agent-task/at-627-gah-add-missing-rubric-md-to-llm-safety-eval-platf`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/RUBRIC.md`
- goal: The GenAI HLD project section expects RUBRIC.md in most units, llm-safety-eval-platform has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing RUBRIC.md to llm-safety-eval-platform`

### AT-628: GAH: Add missing README.md to multi-tenant-chat-assistant

- id: AT-628
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-276, AT-467
- branch: `agent-task/at-628-gah-add-missing-readme-md-to-multi-tenant-chat-ass`
- allowed files: `06-genai-systems/02-llm-hld-projects/multi-tenant-chat-assistant/README.md`
- goal: The GenAI HLD project section expects README.md in most units, multi-tenant-chat-assistant has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing README.md to multi-tenant-chat-assistant`

### AT-629: GAH: Add missing README.md to multi-tenant-enterprise-rag

- id: AT-629
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-463, AT-467
- branch: `agent-task/at-629-gah-add-missing-readme-md-to-multi-tenant-enterpri`
- allowed files: `06-genai-systems/02-llm-hld-projects/multi-tenant-enterprise-rag/README.md`
- goal: The GenAI HLD project section expects README.md in most units, multi-tenant-enterprise-rag has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing README.md to multi-tenant-enterprise-rag`

### AT-630: GAH: Add missing README.md to semantic-retrieval-platform

- id: AT-630
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-276, AT-467
- branch: `agent-task/at-630-gah-add-missing-readme-md-to-semantic-retrieval-pl`
- allowed files: `06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/README.md`
- goal: The GenAI HLD project section expects README.md in most units, semantic-retrieval-platform has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing README.md to semantic-retrieval-platform`

### AT-631: GAH: Add missing COMPARISON.md to text-to-sql-assistant

- id: AT-631
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-465, AT-467
- branch: `agent-task/at-631-gah-add-missing-comparison-md-to-text-to-sql-assis`
- allowed files: `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/COMPARISON.md`
- goal: The GenAI HLD project section expects COMPARISON.md in most units, text-to-sql-assistant has none. Write it from the unit own PROBLEM/DESIGN and code, at least 400 words.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add missing COMPARISON.md to text-to-sql-assistant`
