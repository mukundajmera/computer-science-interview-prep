# W7: Case studies and resources (solutions)

147 tasks, first ID AT-2675, last ID AT-2821 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-2675: Solution behavioral-leadership-deep-dive.md: add self-scoring anchors

- id: AT-2675
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2675-solution-behavioral-leadership-deep-dive-md-add-se`
- allowed files: `solutions/behavioral-leadership-deep-dive.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution behavioral-leadership-deep-dive.md: add self-scoring anchors`

### AT-2676: Solution behavioral-leadership-deep-dive.md: expand reasoning trace

- id: AT-2676
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2675
- branch: `agent-task/at-2676-solution-behavioral-leadership-deep-dive-md-expand`
- allowed files: `solutions/behavioral-leadership-deep-dive.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution behavioral-leadership-deep-dive.md: expand reasoning trace`

### AT-2677: Solution behavioral-special-rounds.md: expand reasoning trace

- id: AT-2677
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2677-solution-behavioral-special-rounds-md-expand-reaso`
- allowed files: `solutions/behavioral-special-rounds.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution behavioral-special-rounds.md: expand reasoning trace`

### AT-2678: Solution genai-hld-agentic-workflow-orchestrator.md: add self-scoring anchors

- id: AT-2678
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2678-solution-genai-hld-agentic-workflow-orchestrator-m`
- allowed files: `solutions/genai-hld-agentic-workflow-orchestrator.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution genai-hld-agentic-workflow-orchestrator.md: add self-scoring `

### AT-2679: Solution genai-hld-ai-coding-copilot.md: add self-scoring anchors

- id: AT-2679
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2679-solution-genai-hld-ai-coding-copilot-md-add-self-s`
- allowed files: `solutions/genai-hld-ai-coding-copilot.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution genai-hld-ai-coding-copilot.md: add self-scoring anchors`

### AT-2680: Solution genai-hld-fine-tuning-pipeline.md: add self-scoring anchors

- id: AT-2680
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2680-solution-genai-hld-fine-tuning-pipeline-md-add-sel`
- allowed files: `solutions/genai-hld-fine-tuning-pipeline.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution genai-hld-fine-tuning-pipeline.md: add self-scoring anchors`

### AT-2681: Solution genai-hld-inference-serving-platform.md: add self-scoring anchors

- id: AT-2681
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2681-solution-genai-hld-inference-serving-platform-md-a`
- allowed files: `solutions/genai-hld-inference-serving-platform.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution genai-hld-inference-serving-platform.md: add self-scoring anc`

### AT-2682: Solution genai-hld-llm-inference-serving-engine.md: add self-scoring anchors

- id: AT-2682
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2682-solution-genai-hld-llm-inference-serving-engine-md`
- allowed files: `solutions/genai-hld-llm-inference-serving-engine.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution genai-hld-llm-inference-serving-engine.md: add self-scoring a`

### AT-2683: Solution genai-hld-multi-tenant-chat-assistant.md: add self-scoring anchors

- id: AT-2683
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2683-solution-genai-hld-multi-tenant-chat-assistant-md`
- allowed files: `solutions/genai-hld-multi-tenant-chat-assistant.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution genai-hld-multi-tenant-chat-assistant.md: add self-scoring an`

### AT-2684: Solution genai-hld-multi-tenant-chat-assistant.md: expand reasoning trace

- id: AT-2684
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2683
- branch: `agent-task/at-2684-solution-genai-hld-multi-tenant-chat-assistant-md`
- allowed files: `solutions/genai-hld-multi-tenant-chat-assistant.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution genai-hld-multi-tenant-chat-assistant.md: expand reasoning tr`

### AT-2685: Solution genai-hld-multi-tenant-enterprise-rag.md: expand reasoning trace

- id: AT-2685
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2685-solution-genai-hld-multi-tenant-enterprise-rag-md`
- allowed files: `solutions/genai-hld-multi-tenant-enterprise-rag.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution genai-hld-multi-tenant-enterprise-rag.md: expand reasoning tr`

### AT-2686: Solution genai-hld-semantic-retrieval-platform.md: add self-scoring anchors

- id: AT-2686
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2686-solution-genai-hld-semantic-retrieval-platform-md`
- allowed files: `solutions/genai-hld-semantic-retrieval-platform.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution genai-hld-semantic-retrieval-platform.md: add self-scoring an`

### AT-2687: Solution genai-hld-semantic-retrieval-platform.md: expand reasoning trace

- id: AT-2687
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2686
- branch: `agent-task/at-2687-solution-genai-hld-semantic-retrieval-platform-md`
- allowed files: `solutions/genai-hld-semantic-retrieval-platform.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution genai-hld-semantic-retrieval-platform.md: expand reasoning tr`

### AT-2688: Solution genai-hld-text-to-sql-assistant.md: add self-scoring anchors

- id: AT-2688
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2688-solution-genai-hld-text-to-sql-assistant-md-add-se`
- allowed files: `solutions/genai-hld-text-to-sql-assistant.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution genai-hld-text-to-sql-assistant.md: add self-scoring anchors`

### AT-2689: Solution hld-ad-click-aggregator.md: add self-scoring anchors

- id: AT-2689
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2689-solution-hld-ad-click-aggregator-md-add-self-scori`
- allowed files: `solutions/hld-ad-click-aggregator.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-ad-click-aggregator.md: add self-scoring anchors`

### AT-2690: Solution hld-ad-click-aggregator.md: expand reasoning trace

- id: AT-2690
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2689
- branch: `agent-task/at-2690-solution-hld-ad-click-aggregator-md-expand-reasoni`
- allowed files: `solutions/hld-ad-click-aggregator.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-ad-click-aggregator.md: expand reasoning trace`

### AT-2691: Solution hld-bot-detection-platform.md: expand reasoning trace

- id: AT-2691
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2691-solution-hld-bot-detection-platform-md-expand-reas`
- allowed files: `solutions/hld-bot-detection-platform.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-bot-detection-platform.md: expand reasoning trace`

### AT-2692: Solution hld-bot-detection.md: add self-scoring anchors

- id: AT-2692
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2692-solution-hld-bot-detection-md-add-self-scoring-anc`
- allowed files: `solutions/hld-bot-detection.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-bot-detection.md: add self-scoring anchors`

### AT-2693: Solution hld-bot-detection.md: expand reasoning trace

- id: AT-2693
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2692
- branch: `agent-task/at-2693-solution-hld-bot-detection-md-expand-reasoning-tra`
- allowed files: `solutions/hld-bot-detection.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-bot-detection.md: expand reasoning trace`

### AT-2694: Solution hld-brokerage-platform.md: add self-scoring anchors

- id: AT-2694
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2694-solution-hld-brokerage-platform-md-add-self-scorin`
- allowed files: `solutions/hld-brokerage-platform.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-brokerage-platform.md: add self-scoring anchors`

### AT-2695: Solution hld-brokerage-platform.md: expand reasoning trace

- id: AT-2695
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2694
- branch: `agent-task/at-2695-solution-hld-brokerage-platform-md-expand-reasonin`
- allowed files: `solutions/hld-brokerage-platform.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-brokerage-platform.md: expand reasoning trace`

### AT-2696: Solution hld-collaborative-doc-editor.md: add self-scoring anchors

- id: AT-2696
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2696-solution-hld-collaborative-doc-editor-md-add-self`
- allowed files: `solutions/hld-collaborative-doc-editor.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-collaborative-doc-editor.md: add self-scoring anchors`

### AT-2697: Solution hld-collaborative-doc-editor.md: expand reasoning trace

- id: AT-2697
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2696
- branch: `agent-task/at-2697-solution-hld-collaborative-doc-editor-md-expand-re`
- allowed files: `solutions/hld-collaborative-doc-editor.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-collaborative-doc-editor.md: expand reasoning trace`

### AT-2698: Solution hld-content-moderation-platform.md: expand reasoning trace

- id: AT-2698
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2698-solution-hld-content-moderation-platform-md-expand`
- allowed files: `solutions/hld-content-moderation-platform.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-content-moderation-platform.md: expand reasoning trace`

### AT-2699: Solution hld-content-moderation.md: expand reasoning trace

- id: AT-2699
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2699-solution-hld-content-moderation-md-expand-reasonin`
- allowed files: `solutions/hld-content-moderation.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-content-moderation.md: expand reasoning trace`

### AT-2700: Solution hld-distributed-cache.md: add self-scoring anchors

- id: AT-2700
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2700-solution-hld-distributed-cache-md-add-self-scoring`
- allowed files: `solutions/hld-distributed-cache.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-distributed-cache.md: add self-scoring anchors`

### AT-2701: Solution hld-distributed-cache.md: expand reasoning trace

- id: AT-2701
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2700
- branch: `agent-task/at-2701-solution-hld-distributed-cache-md-expand-reasoning`
- allowed files: `solutions/hld-distributed-cache.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-distributed-cache.md: expand reasoning trace`

### AT-2702: Solution hld-job-scheduler.md: add self-scoring anchors

- id: AT-2702
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2702-solution-hld-job-scheduler-md-add-self-scoring-anc`
- allowed files: `solutions/hld-job-scheduler.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-job-scheduler.md: add self-scoring anchors`

### AT-2703: Solution hld-job-scheduler.md: expand reasoning trace

- id: AT-2703
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2702
- branch: `agent-task/at-2703-solution-hld-job-scheduler-md-expand-reasoning-tra`
- allowed files: `solutions/hld-job-scheduler.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-job-scheduler.md: expand reasoning trace`

### AT-2704: Solution hld-live-comments.md: add self-scoring anchors

- id: AT-2704
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2704-solution-hld-live-comments-md-add-self-scoring-anc`
- allowed files: `solutions/hld-live-comments.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-live-comments.md: add self-scoring anchors`

### AT-2705: Solution hld-live-comments.md: expand reasoning trace

- id: AT-2705
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2704
- branch: `agent-task/at-2705-solution-hld-live-comments-md-expand-reasoning-tra`
- allowed files: `solutions/hld-live-comments.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-live-comments.md: expand reasoning trace`

### AT-2706: Solution hld-metrics-monitoring.md: add self-scoring anchors

- id: AT-2706
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2706-solution-hld-metrics-monitoring-md-add-self-scorin`
- allowed files: `solutions/hld-metrics-monitoring.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-metrics-monitoring.md: add self-scoring anchors`

### AT-2707: Solution hld-metrics-monitoring.md: expand reasoning trace

- id: AT-2707
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2706
- branch: `agent-task/at-2707-solution-hld-metrics-monitoring-md-expand-reasonin`
- allowed files: `solutions/hld-metrics-monitoring.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-metrics-monitoring.md: expand reasoning trace`

### AT-2708: Solution hld-news-feed.md: add self-scoring anchors

- id: AT-2708
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2708-solution-hld-news-feed-md-add-self-scoring-anchors`
- allowed files: `solutions/hld-news-feed.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-news-feed.md: add self-scoring anchors`

### AT-2709: Solution hld-news-feed.md: expand reasoning trace

- id: AT-2709
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2708
- branch: `agent-task/at-2709-solution-hld-news-feed-md-expand-reasoning-trace`
- allowed files: `solutions/hld-news-feed.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-news-feed.md: expand reasoning trace`

### AT-2710: Solution hld-online-auction.md: add self-scoring anchors

- id: AT-2710
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2710-solution-hld-online-auction-md-add-self-scoring-an`
- allowed files: `solutions/hld-online-auction.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-online-auction.md: add self-scoring anchors`

### AT-2711: Solution hld-online-auction.md: expand reasoning trace

- id: AT-2711
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2710
- branch: `agent-task/at-2711-solution-hld-online-auction-md-expand-reasoning-tr`
- allowed files: `solutions/hld-online-auction.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-online-auction.md: expand reasoning trace`

### AT-2712: Solution hld-payment-system.md: add self-scoring anchors

- id: AT-2712
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2712-solution-hld-payment-system-md-add-self-scoring-an`
- allowed files: `solutions/hld-payment-system.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-payment-system.md: add self-scoring anchors`

### AT-2713: Solution hld-payment-system.md: expand reasoning trace

- id: AT-2713
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2712
- branch: `agent-task/at-2713-solution-hld-payment-system-md-expand-reasoning-tr`
- allowed files: `solutions/hld-payment-system.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-payment-system.md: expand reasoning trace`

### AT-2714: Solution hld-price-tracking-service.md: add self-scoring anchors

- id: AT-2714
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2714-solution-hld-price-tracking-service-md-add-self-sc`
- allowed files: `solutions/hld-price-tracking-service.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-price-tracking-service.md: add self-scoring anchors`

### AT-2715: Solution hld-price-tracking-service.md: expand reasoning trace

- id: AT-2715
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2714
- branch: `agent-task/at-2715-solution-hld-price-tracking-service-md-expand-reas`
- allowed files: `solutions/hld-price-tracking-service.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-price-tracking-service.md: expand reasoning trace`

### AT-2716: Solution hld-quick-commerce-delivery.md: add self-scoring anchors

- id: AT-2716
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2716-solution-hld-quick-commerce-delivery-md-add-self-s`
- allowed files: `solutions/hld-quick-commerce-delivery.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-quick-commerce-delivery.md: add self-scoring anchors`

### AT-2717: Solution hld-quick-commerce-delivery.md: expand reasoning trace

- id: AT-2717
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2716
- branch: `agent-task/at-2717-solution-hld-quick-commerce-delivery-md-expand-rea`
- allowed files: `solutions/hld-quick-commerce-delivery.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-quick-commerce-delivery.md: expand reasoning trace`

### AT-2718: Solution hld-realtime-metrics-platform.md: add self-scoring anchors

- id: AT-2718
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2718-solution-hld-realtime-metrics-platform-md-add-self`
- allowed files: `solutions/hld-realtime-metrics-platform.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-realtime-metrics-platform.md: add self-scoring anchors`

### AT-2719: Solution hld-realtime-metrics-platform.md: expand reasoning trace

- id: AT-2719
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2718
- branch: `agent-task/at-2719-solution-hld-realtime-metrics-platform-md-expand-r`
- allowed files: `solutions/hld-realtime-metrics-platform.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-realtime-metrics-platform.md: expand reasoning trace`

### AT-2720: Solution hld-ride-sharing.md: add self-scoring anchors

- id: AT-2720
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2720-solution-hld-ride-sharing-md-add-self-scoring-anch`
- allowed files: `solutions/hld-ride-sharing.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-ride-sharing.md: add self-scoring anchors`

### AT-2721: Solution hld-ride-sharing.md: expand reasoning trace

- id: AT-2721
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2720
- branch: `agent-task/at-2721-solution-hld-ride-sharing-md-expand-reasoning-trac`
- allowed files: `solutions/hld-ride-sharing.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-ride-sharing.md: expand reasoning trace`

### AT-2722: Solution hld-social-post-search.md: add self-scoring anchors

- id: AT-2722
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2722-solution-hld-social-post-search-md-add-self-scorin`
- allowed files: `solutions/hld-social-post-search.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-social-post-search.md: add self-scoring anchors`

### AT-2723: Solution hld-social-post-search.md: expand reasoning trace

- id: AT-2723
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2722
- branch: `agent-task/at-2723-solution-hld-social-post-search-md-expand-reasonin`
- allowed files: `solutions/hld-social-post-search.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-social-post-search.md: expand reasoning trace`

### AT-2724: Solution hld-ticketing-platform.md: add self-scoring anchors

- id: AT-2724
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2724-solution-hld-ticketing-platform-md-add-self-scorin`
- allowed files: `solutions/hld-ticketing-platform.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-ticketing-platform.md: add self-scoring anchors`

### AT-2725: Solution hld-ticketing-platform.md: expand reasoning trace

- id: AT-2725
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2724
- branch: `agent-task/at-2725-solution-hld-ticketing-platform-md-expand-reasonin`
- allowed files: `solutions/hld-ticketing-platform.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-ticketing-platform.md: expand reasoning trace`

### AT-2726: Solution hld-url-shortener.md: add self-scoring anchors

- id: AT-2726
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2726-solution-hld-url-shortener-md-add-self-scoring-anc`
- allowed files: `solutions/hld-url-shortener.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-url-shortener.md: add self-scoring anchors`

### AT-2727: Solution hld-url-shortener.md: expand reasoning trace

- id: AT-2727
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2726
- branch: `agent-task/at-2727-solution-hld-url-shortener-md-expand-reasoning-tra`
- allowed files: `solutions/hld-url-shortener.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-url-shortener.md: expand reasoning trace`

### AT-2728: Solution hld-video-recommendations.md: expand reasoning trace

- id: AT-2728
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2728-solution-hld-video-recommendations-md-expand-reaso`
- allowed files: `solutions/hld-video-recommendations.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-video-recommendations.md: expand reasoning trace`

### AT-2729: Solution hld-video-streaming.md: add self-scoring anchors

- id: AT-2729
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2729-solution-hld-video-streaming-md-add-self-scoring-a`
- allowed files: `solutions/hld-video-streaming.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-video-streaming.md: add self-scoring anchors`

### AT-2730: Solution hld-video-streaming.md: expand reasoning trace

- id: AT-2730
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2729
- branch: `agent-task/at-2730-solution-hld-video-streaming-md-expand-reasoning-t`
- allowed files: `solutions/hld-video-streaming.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-video-streaming.md: expand reasoning trace`

### AT-2731: Solution hld-web-crawler.md: add self-scoring anchors

- id: AT-2731
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2731-solution-hld-web-crawler-md-add-self-scoring-ancho`
- allowed files: `solutions/hld-web-crawler.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-web-crawler.md: add self-scoring anchors`

### AT-2732: Solution hld-web-crawler.md: expand reasoning trace

- id: AT-2732
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2731
- branch: `agent-task/at-2732-solution-hld-web-crawler-md-expand-reasoning-trace`
- allowed files: `solutions/hld-web-crawler.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution hld-web-crawler.md: expand reasoning trace`

### AT-2733: Solution lld-ad-click-aggregator.md: add self-scoring anchors

- id: AT-2733
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2733-solution-lld-ad-click-aggregator-md-add-self-scori`
- allowed files: `solutions/lld-ad-click-aggregator.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-ad-click-aggregator.md: add self-scoring anchors`

### AT-2734: Solution lld-ad-click-aggregator.md: expand reasoning trace

- id: AT-2734
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2733
- branch: `agent-task/at-2734-solution-lld-ad-click-aggregator-md-expand-reasoni`
- allowed files: `solutions/lld-ad-click-aggregator.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-ad-click-aggregator.md: expand reasoning trace`

### AT-2735: Solution lld-amazon-locker.md: add self-scoring anchors

- id: AT-2735
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2735-solution-lld-amazon-locker-md-add-self-scoring-anc`
- allowed files: `solutions/lld-amazon-locker.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-amazon-locker.md: add self-scoring anchors`

### AT-2736: Solution lld-atm-system.md: add self-scoring anchors

- id: AT-2736
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2736-solution-lld-atm-system-md-add-self-scoring-anchor`
- allowed files: `solutions/lld-atm-system.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-atm-system.md: add self-scoring anchors`

### AT-2737: Solution lld-atm-system.md: expand reasoning trace

- id: AT-2737
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2736
- branch: `agent-task/at-2737-solution-lld-atm-system-md-expand-reasoning-trace`
- allowed files: `solutions/lld-atm-system.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-atm-system.md: expand reasoning trace`

### AT-2738: Solution lld-car-rental.md: add self-scoring anchors

- id: AT-2738
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2738-solution-lld-car-rental-md-add-self-scoring-anchor`
- allowed files: `solutions/lld-car-rental.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-car-rental.md: add self-scoring anchors`

### AT-2739: Solution lld-car-rental.md: expand reasoning trace

- id: AT-2739
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2738
- branch: `agent-task/at-2739-solution-lld-car-rental-md-expand-reasoning-trace`
- allowed files: `solutions/lld-car-rental.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-car-rental.md: expand reasoning trace`

### AT-2740: Solution lld-chess-game.md: add self-scoring anchors

- id: AT-2740
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2740-solution-lld-chess-game-md-add-self-scoring-anchor`
- allowed files: `solutions/lld-chess-game.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-chess-game.md: add self-scoring anchors`

### AT-2741: Solution lld-chess-game.md: expand reasoning trace

- id: AT-2741
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2740
- branch: `agent-task/at-2741-solution-lld-chess-game-md-expand-reasoning-trace`
- allowed files: `solutions/lld-chess-game.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-chess-game.md: expand reasoning trace`

### AT-2742: Solution lld-connect-four.md: add self-scoring anchors

- id: AT-2742
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2742-solution-lld-connect-four-md-add-self-scoring-anch`
- allowed files: `solutions/lld-connect-four.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-connect-four.md: add self-scoring anchors`

### AT-2743: Solution lld-deck-of-cards.md: expand reasoning trace

- id: AT-2743
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2743-solution-lld-deck-of-cards-md-expand-reasoning-tra`
- allowed files: `solutions/lld-deck-of-cards.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-deck-of-cards.md: expand reasoning trace`

### AT-2744: Solution lld-distributed-counter.md: add self-scoring anchors

- id: AT-2744
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2744-solution-lld-distributed-counter-md-add-self-scori`
- allowed files: `solutions/lld-distributed-counter.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-distributed-counter.md: add self-scoring anchors`

### AT-2745: Solution lld-dynamic-config-service.md: add self-scoring anchors

- id: AT-2745
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2745-solution-lld-dynamic-config-service-md-add-self-sc`
- allowed files: `solutions/lld-dynamic-config-service.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-dynamic-config-service.md: add self-scoring anchors`

### AT-2746: Solution lld-dynamic-config-service.md: expand reasoning trace

- id: AT-2746
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2745
- branch: `agent-task/at-2746-solution-lld-dynamic-config-service-md-expand-reas`
- allowed files: `solutions/lld-dynamic-config-service.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-dynamic-config-service.md: expand reasoning trace`

### AT-2747: Solution lld-elevator-system.md: add self-scoring anchors

- id: AT-2747
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2747-solution-lld-elevator-system-md-add-self-scoring-a`
- allowed files: `solutions/lld-elevator-system.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-elevator-system.md: add self-scoring anchors`

### AT-2748: Solution lld-elevator-system.md: expand reasoning trace

- id: AT-2748
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2747
- branch: `agent-task/at-2748-solution-lld-elevator-system-md-expand-reasoning-t`
- allowed files: `solutions/lld-elevator-system.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-elevator-system.md: expand reasoning trace`

### AT-2749: Solution lld-file-system.md: add self-scoring anchors

- id: AT-2749
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2749-solution-lld-file-system-md-add-self-scoring-ancho`
- allowed files: `solutions/lld-file-system.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-file-system.md: add self-scoring anchors`

### AT-2750: Solution lld-file-system.md: expand reasoning trace

- id: AT-2750
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2749
- branch: `agent-task/at-2750-solution-lld-file-system-md-expand-reasoning-trace`
- allowed files: `solutions/lld-file-system.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-file-system.md: expand reasoning trace`

### AT-2751: Solution lld-finite-state-machine.md: add self-scoring anchors

- id: AT-2751
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2751-solution-lld-finite-state-machine-md-add-self-scor`
- allowed files: `solutions/lld-finite-state-machine.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-finite-state-machine.md: add self-scoring anchors`

### AT-2752: Solution lld-finite-state-machine.md: expand reasoning trace

- id: AT-2752
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2751
- branch: `agent-task/at-2752-solution-lld-finite-state-machine-md-expand-reason`
- allowed files: `solutions/lld-finite-state-machine.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-finite-state-machine.md: expand reasoning trace`

### AT-2753: Solution lld-food-delivery-platform.md: add self-scoring anchors

- id: AT-2753
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2753-solution-lld-food-delivery-platform-md-add-self-sc`
- allowed files: `solutions/lld-food-delivery-platform.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-food-delivery-platform.md: add self-scoring anchors`

### AT-2754: Solution lld-food-delivery-platform.md: expand reasoning trace

- id: AT-2754
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2753
- branch: `agent-task/at-2754-solution-lld-food-delivery-platform-md-expand-reas`
- allowed files: `solutions/lld-food-delivery-platform.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-food-delivery-platform.md: expand reasoning trace`

### AT-2755: Solution lld-hotel-management-system.md: add self-scoring anchors

- id: AT-2755
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2755-solution-lld-hotel-management-system-md-add-self-s`
- allowed files: `solutions/lld-hotel-management-system.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-hotel-management-system.md: add self-scoring anchors`

### AT-2756: Solution lld-hotel-management-system.md: expand reasoning trace

- id: AT-2756
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2755
- branch: `agent-task/at-2756-solution-lld-hotel-management-system-md-expand-rea`
- allowed files: `solutions/lld-hotel-management-system.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-hotel-management-system.md: expand reasoning trace`

### AT-2757: Solution lld-hotel-reservation.md: add self-scoring anchors

- id: AT-2757
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2757-solution-lld-hotel-reservation-md-add-self-scoring`
- allowed files: `solutions/lld-hotel-reservation.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-hotel-reservation.md: add self-scoring anchors`

### AT-2758: Solution lld-hotel-reservation.md: expand reasoning trace

- id: AT-2758
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2757
- branch: `agent-task/at-2758-solution-lld-hotel-reservation-md-expand-reasoning`
- allowed files: `solutions/lld-hotel-reservation.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-hotel-reservation.md: expand reasoning trace`

### AT-2759: Solution lld-instagram-core.md: add self-scoring anchors

- id: AT-2759
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2759-solution-lld-instagram-core-md-add-self-scoring-an`
- allowed files: `solutions/lld-instagram-core.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-instagram-core.md: add self-scoring anchors`

### AT-2760: Solution lld-instagram-core.md: expand reasoning trace

- id: AT-2760
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2759
- branch: `agent-task/at-2760-solution-lld-instagram-core-md-expand-reasoning-tr`
- allowed files: `solutions/lld-instagram-core.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-instagram-core.md: expand reasoning trace`

### AT-2761: Solution lld-inventory-management.md: add self-scoring anchors

- id: AT-2761
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2761-solution-lld-inventory-management-md-add-self-scor`
- allowed files: `solutions/lld-inventory-management.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-inventory-management.md: add self-scoring anchors`

### AT-2762: Solution lld-inventory-management.md: expand reasoning trace

- id: AT-2762
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2761
- branch: `agent-task/at-2762-solution-lld-inventory-management-md-expand-reason`
- allowed files: `solutions/lld-inventory-management.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-inventory-management.md: expand reasoning trace`

### AT-2763: Solution lld-job-scheduler.md: add self-scoring anchors

- id: AT-2763
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2763-solution-lld-job-scheduler-md-add-self-scoring-anc`
- allowed files: `solutions/lld-job-scheduler.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-job-scheduler.md: add self-scoring anchors`

### AT-2764: Solution lld-job-scheduler.md: expand reasoning trace

- id: AT-2764
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2763
- branch: `agent-task/at-2764-solution-lld-job-scheduler-md-expand-reasoning-tra`
- allowed files: `solutions/lld-job-scheduler.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-job-scheduler.md: expand reasoning trace`

### AT-2765: Solution lld-key-value-store-lsm.md: add self-scoring anchors

- id: AT-2765
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2765-solution-lld-key-value-store-lsm-md-add-self-scori`
- allowed files: `solutions/lld-key-value-store-lsm.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-key-value-store-lsm.md: add self-scoring anchors`

### AT-2766: Solution lld-key-value-store-lsm.md: expand reasoning trace

- id: AT-2766
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2765
- branch: `agent-task/at-2766-solution-lld-key-value-store-lsm-md-expand-reasoni`
- allowed files: `solutions/lld-key-value-store-lsm.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-key-value-store-lsm.md: expand reasoning trace`

### AT-2767: Solution lld-library-management.md: add self-scoring anchors

- id: AT-2767
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2767-solution-lld-library-management-md-add-self-scorin`
- allowed files: `solutions/lld-library-management.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-library-management.md: add self-scoring anchors`

### AT-2768: Solution lld-library-management.md: expand reasoning trace

- id: AT-2768
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2767
- branch: `agent-task/at-2768-solution-lld-library-management-md-expand-reasonin`
- allowed files: `solutions/lld-library-management.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-library-management.md: expand reasoning trace`

### AT-2769: Solution lld-linkedin-connection.md: add self-scoring anchors

- id: AT-2769
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2769-solution-lld-linkedin-connection-md-add-self-scori`
- allowed files: `solutions/lld-linkedin-connection.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-linkedin-connection.md: add self-scoring anchors`

### AT-2770: Solution lld-linkedin-connection.md: expand reasoning trace

- id: AT-2770
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2769
- branch: `agent-task/at-2770-solution-lld-linkedin-connection-md-expand-reasoni`
- allowed files: `solutions/lld-linkedin-connection.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-linkedin-connection.md: expand reasoning trace`

### AT-2771: Solution lld-live-comments.md: add self-scoring anchors

- id: AT-2771
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2771-solution-lld-live-comments-md-add-self-scoring-anc`
- allowed files: `solutions/lld-live-comments.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-live-comments.md: add self-scoring anchors`

### AT-2772: Solution lld-live-comments.md: expand reasoning trace

- id: AT-2772
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2771
- branch: `agent-task/at-2772-solution-lld-live-comments-md-expand-reasoning-tra`
- allowed files: `solutions/lld-live-comments.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-live-comments.md: expand reasoning trace`

### AT-2773: Solution lld-logging-framework.md: add self-scoring anchors

- id: AT-2773
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2773-solution-lld-logging-framework-md-add-self-scoring`
- allowed files: `solutions/lld-logging-framework.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-logging-framework.md: add self-scoring anchors`

### AT-2774: Solution lld-lru-cache.md: add self-scoring anchors

- id: AT-2774
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2774-solution-lld-lru-cache-md-add-self-scoring-anchors`
- allowed files: `solutions/lld-lru-cache.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-lru-cache.md: add self-scoring anchors`

### AT-2775: Solution lld-lru-cache.md: expand reasoning trace

- id: AT-2775
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2774
- branch: `agent-task/at-2775-solution-lld-lru-cache-md-expand-reasoning-trace`
- allowed files: `solutions/lld-lru-cache.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-lru-cache.md: expand reasoning trace`

### AT-2776: Solution lld-meeting-room-scheduler.md: add self-scoring anchors

- id: AT-2776
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2776-solution-lld-meeting-room-scheduler-md-add-self-sc`
- allowed files: `solutions/lld-meeting-room-scheduler.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-meeting-room-scheduler.md: add self-scoring anchors`

### AT-2777: Solution lld-message-queue.md: add self-scoring anchors

- id: AT-2777
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2777-solution-lld-message-queue-md-add-self-scoring-anc`
- allowed files: `solutions/lld-message-queue.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-message-queue.md: add self-scoring anchors`

### AT-2778: Solution lld-message-queue.md: expand reasoning trace

- id: AT-2778
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2777
- branch: `agent-task/at-2778-solution-lld-message-queue-md-expand-reasoning-tra`
- allowed files: `solutions/lld-message-queue.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-message-queue.md: expand reasoning trace`

### AT-2779: Solution lld-movie-ticket-booking.md: add self-scoring anchors

- id: AT-2779
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2779-solution-lld-movie-ticket-booking-md-add-self-scor`
- allowed files: `solutions/lld-movie-ticket-booking.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-movie-ticket-booking.md: add self-scoring anchors`

### AT-2780: Solution lld-movie-ticket-booking.md: expand reasoning trace

- id: AT-2780
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2779
- branch: `agent-task/at-2780-solution-lld-movie-ticket-booking-md-expand-reason`
- allowed files: `solutions/lld-movie-ticket-booking.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-movie-ticket-booking.md: expand reasoning trace`

### AT-2781: Solution lld-multi-policy-cache.md: add self-scoring anchors

- id: AT-2781
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2781-solution-lld-multi-policy-cache-md-add-self-scorin`
- allowed files: `solutions/lld-multi-policy-cache.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-multi-policy-cache.md: add self-scoring anchors`

### AT-2782: Solution lld-notification-service.md: add self-scoring anchors

- id: AT-2782
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2782-solution-lld-notification-service-md-add-self-scor`
- allowed files: `solutions/lld-notification-service.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-notification-service.md: add self-scoring anchors`

### AT-2783: Solution lld-online-auction.md: add self-scoring anchors

- id: AT-2783
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2783-solution-lld-online-auction-md-add-self-scoring-an`
- allowed files: `solutions/lld-online-auction.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-online-auction.md: add self-scoring anchors`

### AT-2784: Solution lld-online-code-judge.md: add self-scoring anchors

- id: AT-2784
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2784-solution-lld-online-code-judge-md-add-self-scoring`
- allowed files: `solutions/lld-online-code-judge.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-online-code-judge.md: add self-scoring anchors`

### AT-2785: Solution lld-online-code-judge.md: expand reasoning trace

- id: AT-2785
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2784
- branch: `agent-task/at-2785-solution-lld-online-code-judge-md-expand-reasoning`
- allowed files: `solutions/lld-online-code-judge.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-online-code-judge.md: expand reasoning trace`

### AT-2786: Solution lld-online-shopping-cart.md: add self-scoring anchors

- id: AT-2786
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2786-solution-lld-online-shopping-cart-md-add-self-scor`
- allowed files: `solutions/lld-online-shopping-cart.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-online-shopping-cart.md: add self-scoring anchors`

### AT-2787: Solution lld-online-shopping-cart.md: expand reasoning trace

- id: AT-2787
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2786
- branch: `agent-task/at-2787-solution-lld-online-shopping-cart-md-expand-reason`
- allowed files: `solutions/lld-online-shopping-cart.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-online-shopping-cart.md: expand reasoning trace`

### AT-2788: Solution lld-parking-lot.md: add self-scoring anchors

- id: AT-2788
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2788-solution-lld-parking-lot-md-add-self-scoring-ancho`
- allowed files: `solutions/lld-parking-lot.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-parking-lot.md: add self-scoring anchors`

### AT-2789: Solution lld-parking-lot.md: expand reasoning trace

- id: AT-2789
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2788
- branch: `agent-task/at-2789-solution-lld-parking-lot-md-expand-reasoning-trace`
- allowed files: `solutions/lld-parking-lot.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-parking-lot.md: expand reasoning trace`

### AT-2790: Solution lld-payment-gateway-router.md: add self-scoring anchors

- id: AT-2790
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2790-solution-lld-payment-gateway-router-md-add-self-sc`
- allowed files: `solutions/lld-payment-gateway-router.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-payment-gateway-router.md: add self-scoring anchors`

### AT-2791: Solution lld-payment-gateway-router.md: expand reasoning trace

- id: AT-2791
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2790
- branch: `agent-task/at-2791-solution-lld-payment-gateway-router-md-expand-reas`
- allowed files: `solutions/lld-payment-gateway-router.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-payment-gateway-router.md: expand reasoning trace`

### AT-2792: Solution lld-payment-system.md: add self-scoring anchors

- id: AT-2792
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2792-solution-lld-payment-system-md-add-self-scoring-an`
- allowed files: `solutions/lld-payment-system.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-payment-system.md: add self-scoring anchors`

### AT-2793: Solution lld-payment-system.md: expand reasoning trace

- id: AT-2793
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2792
- branch: `agent-task/at-2793-solution-lld-payment-system-md-expand-reasoning-tr`
- allowed files: `solutions/lld-payment-system.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-payment-system.md: expand reasoning trace`

### AT-2794: Solution lld-price-tracking-service.md: add self-scoring anchors

- id: AT-2794
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2794-solution-lld-price-tracking-service-md-add-self-sc`
- allowed files: `solutions/lld-price-tracking-service.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-price-tracking-service.md: add self-scoring anchors`

### AT-2795: Solution lld-price-tracking-service.md: expand reasoning trace

- id: AT-2795
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2794
- branch: `agent-task/at-2795-solution-lld-price-tracking-service-md-expand-reas`
- allowed files: `solutions/lld-price-tracking-service.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-price-tracking-service.md: expand reasoning trace`

### AT-2796: Solution lld-rate-limiter.md: add self-scoring anchors

- id: AT-2796
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2796-solution-lld-rate-limiter-md-add-self-scoring-anch`
- allowed files: `solutions/lld-rate-limiter.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-rate-limiter.md: add self-scoring anchors`

### AT-2797: Solution lld-rate-limiter.md: expand reasoning trace

- id: AT-2797
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2796
- branch: `agent-task/at-2797-solution-lld-rate-limiter-md-expand-reasoning-trac`
- allowed files: `solutions/lld-rate-limiter.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-rate-limiter.md: expand reasoning trace`

### AT-2798: Solution lld-restaurant-management.md: add self-scoring anchors

- id: AT-2798
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2798-solution-lld-restaurant-management-md-add-self-sco`
- allowed files: `solutions/lld-restaurant-management.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-restaurant-management.md: add self-scoring anchors`

### AT-2799: Solution lld-restaurant-management.md: expand reasoning trace

- id: AT-2799
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2798
- branch: `agent-task/at-2799-solution-lld-restaurant-management-md-expand-reaso`
- allowed files: `solutions/lld-restaurant-management.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-restaurant-management.md: expand reasoning trace`

### AT-2800: Solution lld-ride-sharing-system.md: add self-scoring anchors

- id: AT-2800
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2800-solution-lld-ride-sharing-system-md-add-self-scori`
- allowed files: `solutions/lld-ride-sharing-system.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-ride-sharing-system.md: add self-scoring anchors`

### AT-2801: Solution lld-ride-sharing-system.md: expand reasoning trace

- id: AT-2801
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2800
- branch: `agent-task/at-2801-solution-lld-ride-sharing-system-md-expand-reasoni`
- allowed files: `solutions/lld-ride-sharing-system.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-ride-sharing-system.md: expand reasoning trace`

### AT-2802: Solution lld-rideshare-matching-engine.md: add self-scoring anchors

- id: AT-2802
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2802-solution-lld-rideshare-matching-engine-md-add-self`
- allowed files: `solutions/lld-rideshare-matching-engine.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-rideshare-matching-engine.md: add self-scoring anchors`

### AT-2803: Solution lld-rideshare-matching-engine.md: expand reasoning trace

- id: AT-2803
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2802
- branch: `agent-task/at-2803-solution-lld-rideshare-matching-engine-md-expand-r`
- allowed files: `solutions/lld-rideshare-matching-engine.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-rideshare-matching-engine.md: expand reasoning trace`

### AT-2804: Solution lld-snake-and-ladder.md: add self-scoring anchors

- id: AT-2804
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2804-solution-lld-snake-and-ladder-md-add-self-scoring`
- allowed files: `solutions/lld-snake-and-ladder.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-snake-and-ladder.md: add self-scoring anchors`

### AT-2805: Solution lld-snake-and-ladder.md: expand reasoning trace

- id: AT-2805
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2804
- branch: `agent-task/at-2805-solution-lld-snake-and-ladder-md-expand-reasoning`
- allowed files: `solutions/lld-snake-and-ladder.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-snake-and-ladder.md: expand reasoning trace`

### AT-2806: Solution lld-splitwise.md: add self-scoring anchors

- id: AT-2806
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2806-solution-lld-splitwise-md-add-self-scoring-anchors`
- allowed files: `solutions/lld-splitwise.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-splitwise.md: add self-scoring anchors`

### AT-2807: Solution lld-splitwise.md: expand reasoning trace

- id: AT-2807
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2806
- branch: `agent-task/at-2807-solution-lld-splitwise-md-expand-reasoning-trace`
- allowed files: `solutions/lld-splitwise.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-splitwise.md: expand reasoning trace`

### AT-2808: Solution lld-task-planner.md: add self-scoring anchors

- id: AT-2808
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2808-solution-lld-task-planner-md-add-self-scoring-anch`
- allowed files: `solutions/lld-task-planner.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-task-planner.md: add self-scoring anchors`

### AT-2809: Solution lld-task-planner.md: expand reasoning trace

- id: AT-2809
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2808
- branch: `agent-task/at-2809-solution-lld-task-planner-md-expand-reasoning-trac`
- allowed files: `solutions/lld-task-planner.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-task-planner.md: expand reasoning trace`

### AT-2810: Solution lld-text-editor.md: add self-scoring anchors

- id: AT-2810
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2810-solution-lld-text-editor-md-add-self-scoring-ancho`
- allowed files: `solutions/lld-text-editor.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-text-editor.md: add self-scoring anchors`

### AT-2811: Solution lld-tic-tac-toe.md: add self-scoring anchors

- id: AT-2811
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2811-solution-lld-tic-tac-toe-md-add-self-scoring-ancho`
- allowed files: `solutions/lld-tic-tac-toe.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-tic-tac-toe.md: add self-scoring anchors`

### AT-2812: Solution lld-tic-tac-toe.md: expand reasoning trace

- id: AT-2812
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2811
- branch: `agent-task/at-2812-solution-lld-tic-tac-toe-md-expand-reasoning-trace`
- allowed files: `solutions/lld-tic-tac-toe.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-tic-tac-toe.md: expand reasoning trace`

### AT-2813: Solution lld-unix-vfs.md: add self-scoring anchors

- id: AT-2813
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2813-solution-lld-unix-vfs-md-add-self-scoring-anchors`
- allowed files: `solutions/lld-unix-vfs.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-unix-vfs.md: add self-scoring anchors`

### AT-2814: Solution lld-vending-machine.md: add self-scoring anchors

- id: AT-2814
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2814-solution-lld-vending-machine-md-add-self-scoring-a`
- allowed files: `solutions/lld-vending-machine.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-vending-machine.md: add self-scoring anchors`

### AT-2815: Solution lld-vending-machine.md: expand reasoning trace

- id: AT-2815
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2814
- branch: `agent-task/at-2815-solution-lld-vending-machine-md-expand-reasoning-t`
- allowed files: `solutions/lld-vending-machine.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-vending-machine.md: expand reasoning trace`

### AT-2816: Solution lld-web-crawler.md: add self-scoring anchors

- id: AT-2816
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2816-solution-lld-web-crawler-md-add-self-scoring-ancho`
- allowed files: `solutions/lld-web-crawler.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-web-crawler.md: add self-scoring anchors`

### AT-2817: Solution lld-web-crawler.md: expand reasoning trace

- id: AT-2817
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2816
- branch: `agent-task/at-2817-solution-lld-web-crawler-md-expand-reasoning-trace`
- allowed files: `solutions/lld-web-crawler.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-web-crawler.md: expand reasoning trace`

### AT-2818: Solution lld-webhook-dispatcher.md: add self-scoring anchors

- id: AT-2818
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2818-solution-lld-webhook-dispatcher-md-add-self-scorin`
- allowed files: `solutions/lld-webhook-dispatcher.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-webhook-dispatcher.md: add self-scoring anchors`

### AT-2819: Solution lld-webhook-dispatcher.md: expand reasoning trace

- id: AT-2819
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2818
- branch: `agent-task/at-2819-solution-lld-webhook-dispatcher-md-expand-reasonin`
- allowed files: `solutions/lld-webhook-dispatcher.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-webhook-dispatcher.md: expand reasoning trace`

### AT-2820: Solution lld-youtube-top-k.md: add self-scoring anchors

- id: AT-2820
- status: PLANNED
- type: docs | wave: W7 | size: S
- depends_on: AT-276, AT-2545
- branch: `agent-task/at-2820-solution-lld-youtube-top-k-md-add-self-scoring-anc`
- allowed files: `solutions/lld-youtube-top-k.md`
- goal: Add a concise scoring table tied to the prompt; distinguish a correct baseline, strong reasoning and advanced trade-offs. Preserve reveal separation from the teaching page.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-youtube-top-k.md: add self-scoring anchors`

### AT-2821: Solution lld-youtube-top-k.md: expand reasoning trace

- id: AT-2821
- status: PLANNED
- type: docs | wave: W7 | size: M
- depends_on: AT-2545, AT-2820
- branch: `agent-task/at-2821-solution-lld-youtube-top-k-md-expand-reasoning-tra`
- allowed files: `solutions/lld-youtube-top-k.md`
- goal: Audit the answer against the matching teaching unit, fill unstated assumptions, show a worked example and one counterexample to a tempting wrong approach. Do not duplicate the question pack.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Solution lld-youtube-top-k.md: expand reasoning trace`
