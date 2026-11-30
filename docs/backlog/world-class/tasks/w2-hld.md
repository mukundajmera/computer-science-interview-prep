# W2: Missing artifacts and diagrams (hld)

97 tasks, first ID AT-479, last ID AT-575 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-479: HLD: Add CAPACITY.md (back-of-envelope sizing) to ad-click-aggregator

- id: AT-479
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-332, AT-467
- branch: `agent-task/at-479-hld-add-capacity-md-back-of-envelope-sizing-to-ad`
- allowed files: `04-hld-projects/ad-click-aggregator/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for ad-click-aggregator with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to ad-click-aggregator`

### AT-480: HLD: Add CODE-WALKTHROUGH.md to ad-click-aggregator

- id: AT-480
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-479
- branch: `agent-task/at-480-hld-add-code-walkthrough-md-to-ad-click-aggregator`
- allowed files: `04-hld-projects/ad-click-aggregator/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of ad-click-aggregator: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to ad-click-aggregator`

### AT-481: HLD: Add CAPACITY.md (back-of-envelope sizing) to api-gateway

- id: AT-481
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-333, AT-467
- branch: `agent-task/at-481-hld-add-capacity-md-back-of-envelope-sizing-to-api`
- allowed files: `04-hld-projects/api-gateway/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for api-gateway with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to api-gateway`

### AT-482: HLD: Add CAPACITY.md (back-of-envelope sizing) to bot-detection

- id: AT-482
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-334, AT-467
- branch: `agent-task/at-482-hld-add-capacity-md-back-of-envelope-sizing-to-bot`
- allowed files: `04-hld-projects/bot-detection/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for bot-detection with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to bot-detection`

### AT-483: HLD: Add CODE-WALKTHROUGH.md to bot-detection

- id: AT-483
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-482
- branch: `agent-task/at-483-hld-add-code-walkthrough-md-to-bot-detection`
- allowed files: `04-hld-projects/bot-detection/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of bot-detection: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to bot-detection`

### AT-484: HLD: Add CAPACITY.md (back-of-envelope sizing) to bot-detection-platform

- id: AT-484
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-335, AT-467
- branch: `agent-task/at-484-hld-add-capacity-md-back-of-envelope-sizing-to-bot`
- allowed files: `04-hld-projects/bot-detection-platform/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for bot-detection-platform with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to bot-detection-platform`

### AT-485: HLD: Add CODE-WALKTHROUGH.md to bot-detection-platform

- id: AT-485
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-484
- branch: `agent-task/at-485-hld-add-code-walkthrough-md-to-bot-detection-platf`
- allowed files: `04-hld-projects/bot-detection-platform/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of bot-detection-platform: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to bot-detection-platform`

### AT-486: HLD: Add CAPACITY.md (back-of-envelope sizing) to brokerage-platform

- id: AT-486
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-276, AT-467
- branch: `agent-task/at-486-hld-add-capacity-md-back-of-envelope-sizing-to-bro`
- allowed files: `04-hld-projects/brokerage-platform/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for brokerage-platform with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to brokerage-platform`

### AT-487: HLD: Add CODE-WALKTHROUGH.md to brokerage-platform

- id: AT-487
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-486
- branch: `agent-task/at-487-hld-add-code-walkthrough-md-to-brokerage-platform`
- allowed files: `04-hld-projects/brokerage-platform/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of brokerage-platform: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to brokerage-platform`

### AT-488: HLD: Add CAPACITY.md (back-of-envelope sizing) to chat-service

- id: AT-488
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-336, AT-467
- branch: `agent-task/at-488-hld-add-capacity-md-back-of-envelope-sizing-to-cha`
- allowed files: `04-hld-projects/chat-service/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for chat-service with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to chat-service`

### AT-489: HLD: Add CODE-WALKTHROUGH.md to chat-service

- id: AT-489
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-488
- branch: `agent-task/at-489-hld-add-code-walkthrough-md-to-chat-service`
- allowed files: `04-hld-projects/chat-service/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of chat-service: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to chat-service`

### AT-490: HLD: Add CAPACITY.md (back-of-envelope sizing) to collaborative-doc-editor

- id: AT-490
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-276, AT-467
- branch: `agent-task/at-490-hld-add-capacity-md-back-of-envelope-sizing-to-col`
- allowed files: `04-hld-projects/collaborative-doc-editor/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for collaborative-doc-editor with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to collaborative-doc-editor`

### AT-491: HLD: Add CODE-WALKTHROUGH.md to collaborative-doc-editor

- id: AT-491
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-490
- branch: `agent-task/at-491-hld-add-code-walkthrough-md-to-collaborative-doc-e`
- allowed files: `04-hld-projects/collaborative-doc-editor/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of collaborative-doc-editor: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to collaborative-doc-editor`

### AT-492: HLD: Add CAPACITY.md (back-of-envelope sizing) to content-moderation

- id: AT-492
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-276, AT-467
- branch: `agent-task/at-492-hld-add-capacity-md-back-of-envelope-sizing-to-con`
- allowed files: `04-hld-projects/content-moderation/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for content-moderation with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to content-moderation`

### AT-493: HLD: Add CODE-WALKTHROUGH.md to content-moderation

- id: AT-493
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-492
- branch: `agent-task/at-493-hld-add-code-walkthrough-md-to-content-moderation`
- allowed files: `04-hld-projects/content-moderation/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of content-moderation: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to content-moderation`

### AT-494: HLD: Add CAPACITY.md (back-of-envelope sizing) to content-moderation-platform

- id: AT-494
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-338, AT-467
- branch: `agent-task/at-494-hld-add-capacity-md-back-of-envelope-sizing-to-con`
- allowed files: `04-hld-projects/content-moderation-platform/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for content-moderation-platform with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to content-moderation-platfo`

### AT-495: HLD: Add CODE-WALKTHROUGH.md to content-moderation-platform

- id: AT-495
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-494
- branch: `agent-task/at-495-hld-add-code-walkthrough-md-to-content-moderation`
- allowed files: `04-hld-projects/content-moderation-platform/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of content-moderation-platform: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to content-moderation-platform`

### AT-496: HLD: Add CAPACITY.md (back-of-envelope sizing) to digital-wallet

- id: AT-496
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-339, AT-467
- branch: `agent-task/at-496-hld-add-capacity-md-back-of-envelope-sizing-to-dig`
- allowed files: `04-hld-projects/digital-wallet/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for digital-wallet with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to digital-wallet`

### AT-497: HLD: Add CODE-WALKTHROUGH.md to digital-wallet

- id: AT-497
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-496
- branch: `agent-task/at-497-hld-add-code-walkthrough-md-to-digital-wallet`
- allowed files: `04-hld-projects/digital-wallet/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of digital-wallet: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to digital-wallet`

### AT-498: HLD: Add CAPACITY.md (back-of-envelope sizing) to distributed-cache

- id: AT-498
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-276, AT-467
- branch: `agent-task/at-498-hld-add-capacity-md-back-of-envelope-sizing-to-dis`
- allowed files: `04-hld-projects/distributed-cache/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for distributed-cache with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to distributed-cache`

### AT-499: HLD: Add CODE-WALKTHROUGH.md to distributed-cache

- id: AT-499
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-498
- branch: `agent-task/at-499-hld-add-code-walkthrough-md-to-distributed-cache`
- allowed files: `04-hld-projects/distributed-cache/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of distributed-cache: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to distributed-cache`

### AT-500: HLD: Add CAPACITY.md (back-of-envelope sizing) to distributed-cloud-storage-s3

- id: AT-500
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-340, AT-467
- branch: `agent-task/at-500-hld-add-capacity-md-back-of-envelope-sizing-to-dis`
- allowed files: `04-hld-projects/distributed-cloud-storage-s3/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for distributed-cloud-storage-s3 with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to distributed-cloud-storage`

### AT-501: HLD: Add CAPACITY.md (back-of-envelope sizing) to distributed-email-service

- id: AT-501
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-341, AT-467
- branch: `agent-task/at-501-hld-add-capacity-md-back-of-envelope-sizing-to-dis`
- allowed files: `04-hld-projects/distributed-email-service/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for distributed-email-service with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to distributed-email-service`

### AT-502: HLD: Add CODE-WALKTHROUGH.md to distributed-email-service

- id: AT-502
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-501
- branch: `agent-task/at-502-hld-add-code-walkthrough-md-to-distributed-email-s`
- allowed files: `04-hld-projects/distributed-email-service/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of distributed-email-service: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to distributed-email-service`

### AT-503: HLD: Add CAPACITY.md (back-of-envelope sizing) to distributed-lock

- id: AT-503
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-342, AT-467
- branch: `agent-task/at-503-hld-add-capacity-md-back-of-envelope-sizing-to-dis`
- allowed files: `04-hld-projects/distributed-lock/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for distributed-lock with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to distributed-lock`

### AT-504: HLD: Add CODE-WALKTHROUGH.md to distributed-lock

- id: AT-504
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-503
- branch: `agent-task/at-504-hld-add-code-walkthrough-md-to-distributed-lock`
- allowed files: `04-hld-projects/distributed-lock/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of distributed-lock: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to distributed-lock`

### AT-505: HLD: Add CAPACITY.md (back-of-envelope sizing) to distributed-object-storage

- id: AT-505
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-343, AT-467
- branch: `agent-task/at-505-hld-add-capacity-md-back-of-envelope-sizing-to-dis`
- allowed files: `04-hld-projects/distributed-object-storage/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for distributed-object-storage with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to distributed-object-storag`

### AT-506: HLD: Add CODE-WALKTHROUGH.md to distributed-object-storage

- id: AT-506
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-505
- branch: `agent-task/at-506-hld-add-code-walkthrough-md-to-distributed-object`
- allowed files: `04-hld-projects/distributed-object-storage/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of distributed-object-storage: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to distributed-object-storage`

### AT-507: HLD: Add CAPACITY.md (back-of-envelope sizing) to distributed-tracing

- id: AT-507
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-344, AT-467
- branch: `agent-task/at-507-hld-add-capacity-md-back-of-envelope-sizing-to-dis`
- allowed files: `04-hld-projects/distributed-tracing/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for distributed-tracing with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to distributed-tracing`

### AT-508: HLD: Add CODE-WALKTHROUGH.md to distributed-tracing-system

- id: AT-508
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-345, AT-467
- branch: `agent-task/at-508-hld-add-code-walkthrough-md-to-distributed-tracing`
- allowed files: `04-hld-projects/distributed-tracing-system/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of distributed-tracing-system: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to distributed-tracing-system`

### AT-509: HLD: Add CAPACITY.md (back-of-envelope sizing) to distributed-unique-id-snowflake

- id: AT-509
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-346, AT-467
- branch: `agent-task/at-509-hld-add-capacity-md-back-of-envelope-sizing-to-dis`
- allowed files: `04-hld-projects/distributed-unique-id-snowflake/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for distributed-unique-id-snowflake with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to distributed-unique-id-sno`

### AT-510: HLD: Add CAPACITY.md (back-of-envelope sizing) to distributed-workflow-orchestrator

- id: AT-510
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-347, AT-467
- branch: `agent-task/at-510-hld-add-capacity-md-back-of-envelope-sizing-to-dis`
- allowed files: `04-hld-projects/distributed-workflow-orchestrator/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for distributed-workflow-orchestrator with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to distributed-workflow-orch`

### AT-511: HLD: Add CODE-WALKTHROUGH.md to distributed-workflow-orchestrator

- id: AT-511
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-510
- branch: `agent-task/at-511-hld-add-code-walkthrough-md-to-distributed-workflo`
- allowed files: `04-hld-projects/distributed-workflow-orchestrator/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of distributed-workflow-orchestrator: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to distributed-workflow-orchestrator`

### AT-512: HLD: Add CAPACITY.md (back-of-envelope sizing) to ecommerce-backend

- id: AT-512
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-348, AT-467
- branch: `agent-task/at-512-hld-add-capacity-md-back-of-envelope-sizing-to-eco`
- allowed files: `04-hld-projects/ecommerce-backend/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for ecommerce-backend with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to ecommerce-backend`

### AT-513: HLD: Add CODE-WALKTHROUGH.md to ecommerce-backend

- id: AT-513
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-512
- branch: `agent-task/at-513-hld-add-code-walkthrough-md-to-ecommerce-backend`
- allowed files: `04-hld-projects/ecommerce-backend/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of ecommerce-backend: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to ecommerce-backend`

### AT-514: HLD: Add CAPACITY.md (back-of-envelope sizing) to file-storage

- id: AT-514
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-349, AT-467
- branch: `agent-task/at-514-hld-add-capacity-md-back-of-envelope-sizing-to-fil`
- allowed files: `04-hld-projects/file-storage/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for file-storage with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to file-storage`

### AT-515: HLD: Add CODE-WALKTHROUGH.md to file-storage

- id: AT-515
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-514
- branch: `agent-task/at-515-hld-add-code-walkthrough-md-to-file-storage`
- allowed files: `04-hld-projects/file-storage/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of file-storage: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to file-storage`

### AT-516: HLD: Add CAPACITY.md (back-of-envelope sizing) to google-maps

- id: AT-516
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-350, AT-467
- branch: `agent-task/at-516-hld-add-capacity-md-back-of-envelope-sizing-to-goo`
- allowed files: `04-hld-projects/google-maps/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for google-maps with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to google-maps`

### AT-517: HLD: Add CODE-WALKTHROUGH.md to google-maps

- id: AT-517
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-516
- branch: `agent-task/at-517-hld-add-code-walkthrough-md-to-google-maps`
- allowed files: `04-hld-projects/google-maps/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of google-maps: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to google-maps`

### AT-518: HLD: Add CAPACITY.md (back-of-envelope sizing) to job-scheduler

- id: AT-518
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-351, AT-467
- branch: `agent-task/at-518-hld-add-capacity-md-back-of-envelope-sizing-to-job`
- allowed files: `04-hld-projects/job-scheduler/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for job-scheduler with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to job-scheduler`

### AT-519: HLD: Add CODE-WALKTHROUGH.md to job-scheduler

- id: AT-519
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-518
- branch: `agent-task/at-519-hld-add-code-walkthrough-md-to-job-scheduler`
- allowed files: `04-hld-projects/job-scheduler/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of job-scheduler: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to job-scheduler`

### AT-520: HLD: Add CAPACITY.md (back-of-envelope sizing) to kafka-distributed-broker

- id: AT-520
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-352, AT-467
- branch: `agent-task/at-520-hld-add-capacity-md-back-of-envelope-sizing-to-kaf`
- allowed files: `04-hld-projects/kafka-distributed-broker/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for kafka-distributed-broker with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to kafka-distributed-broker`

### AT-521: HLD: Add CAPACITY.md (back-of-envelope sizing) to key-value-store

- id: AT-521
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-353, AT-467
- branch: `agent-task/at-521-hld-add-capacity-md-back-of-envelope-sizing-to-key`
- allowed files: `04-hld-projects/key-value-store/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for key-value-store with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to key-value-store`

### AT-522: HLD: Add CODE-WALKTHROUGH.md to key-value-store

- id: AT-522
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-521
- branch: `agent-task/at-522-hld-add-code-walkthrough-md-to-key-value-store`
- allowed files: `04-hld-projects/key-value-store/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of key-value-store: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to key-value-store`

### AT-523: HLD: Add CAPACITY.md (back-of-envelope sizing) to live-comments

- id: AT-523
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-354, AT-467
- branch: `agent-task/at-523-hld-add-capacity-md-back-of-envelope-sizing-to-liv`
- allowed files: `04-hld-projects/live-comments/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for live-comments with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to live-comments`

### AT-524: HLD: Add CODE-WALKTHROUGH.md to live-comments

- id: AT-524
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-523
- branch: `agent-task/at-524-hld-add-code-walkthrough-md-to-live-comments`
- allowed files: `04-hld-projects/live-comments/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of live-comments: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to live-comments`

### AT-525: HLD: Add CAPACITY.md (back-of-envelope sizing) to live-video-streaming-pipeline

- id: AT-525
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-355, AT-467
- branch: `agent-task/at-525-hld-add-capacity-md-back-of-envelope-sizing-to-liv`
- allowed files: `04-hld-projects/live-video-streaming-pipeline/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for live-video-streaming-pipeline with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to live-video-streaming-pipe`

### AT-526: HLD: Add CODE-WALKTHROUGH.md to live-video-streaming-pipeline

- id: AT-526
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-525
- branch: `agent-task/at-526-hld-add-code-walkthrough-md-to-live-video-streamin`
- allowed files: `04-hld-projects/live-video-streaming-pipeline/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of live-video-streaming-pipeline: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to live-video-streaming-pipeline`

### AT-527: HLD: Add CAPACITY.md (back-of-envelope sizing) to metrics-monitoring

- id: AT-527
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-356, AT-467
- branch: `agent-task/at-527-hld-add-capacity-md-back-of-envelope-sizing-to-met`
- allowed files: `04-hld-projects/metrics-monitoring/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for metrics-monitoring with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to metrics-monitoring`

### AT-528: HLD: Add CODE-WALKTHROUGH.md to metrics-monitoring

- id: AT-528
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-527
- branch: `agent-task/at-528-hld-add-code-walkthrough-md-to-metrics-monitoring`
- allowed files: `04-hld-projects/metrics-monitoring/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of metrics-monitoring: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to metrics-monitoring`

### AT-529: HLD: Add CAPACITY.md (back-of-envelope sizing) to multi-region-active-active

- id: AT-529
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-357, AT-467
- branch: `agent-task/at-529-hld-add-capacity-md-back-of-envelope-sizing-to-mul`
- allowed files: `04-hld-projects/multi-region-active-active/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for multi-region-active-active with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to multi-region-active-activ`

### AT-530: HLD: Add CAPACITY.md (back-of-envelope sizing) to nearby-friends

- id: AT-530
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-358, AT-467
- branch: `agent-task/at-530-hld-add-capacity-md-back-of-envelope-sizing-to-nea`
- allowed files: `04-hld-projects/nearby-friends/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for nearby-friends with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to nearby-friends`

### AT-531: HLD: Add CODE-WALKTHROUGH.md to nearby-friends

- id: AT-531
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-530
- branch: `agent-task/at-531-hld-add-code-walkthrough-md-to-nearby-friends`
- allowed files: `04-hld-projects/nearby-friends/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of nearby-friends: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to nearby-friends`

### AT-532: HLD: Add CAPACITY.md (back-of-envelope sizing) to news-feed

- id: AT-532
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-359, AT-467
- branch: `agent-task/at-532-hld-add-capacity-md-back-of-envelope-sizing-to-new`
- allowed files: `04-hld-projects/news-feed/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for news-feed with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to news-feed`

### AT-533: HLD: Add CODE-WALKTHROUGH.md to news-feed

- id: AT-533
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-532
- branch: `agent-task/at-533-hld-add-code-walkthrough-md-to-news-feed`
- allowed files: `04-hld-projects/news-feed/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of news-feed: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to news-feed`

### AT-534: HLD: Add CAPACITY.md (back-of-envelope sizing) to notification-service

- id: AT-534
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-360, AT-467
- branch: `agent-task/at-534-hld-add-capacity-md-back-of-envelope-sizing-to-not`
- allowed files: `04-hld-projects/notification-service/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for notification-service with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to notification-service`

### AT-535: HLD: Add CODE-WALKTHROUGH.md to notification-service

- id: AT-535
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-534
- branch: `agent-task/at-535-hld-add-code-walkthrough-md-to-notification-servic`
- allowed files: `04-hld-projects/notification-service/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of notification-service: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to notification-service`

### AT-536: HLD: Add CAPACITY.md (back-of-envelope sizing) to online-auction

- id: AT-536
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-361, AT-467
- branch: `agent-task/at-536-hld-add-capacity-md-back-of-envelope-sizing-to-onl`
- allowed files: `04-hld-projects/online-auction/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for online-auction with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to online-auction`

### AT-537: HLD: Add CODE-WALKTHROUGH.md to online-auction

- id: AT-537
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-536
- branch: `agent-task/at-537-hld-add-code-walkthrough-md-to-online-auction`
- allowed files: `04-hld-projects/online-auction/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of online-auction: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to online-auction`

### AT-538: HLD: Add CAPACITY.md (back-of-envelope sizing) to pastebin

- id: AT-538
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-362, AT-467
- branch: `agent-task/at-538-hld-add-capacity-md-back-of-envelope-sizing-to-pas`
- allowed files: `04-hld-projects/pastebin/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for pastebin with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to pastebin`

### AT-539: HLD: Add CODE-WALKTHROUGH.md to pastebin

- id: AT-539
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-538
- branch: `agent-task/at-539-hld-add-code-walkthrough-md-to-pastebin`
- allowed files: `04-hld-projects/pastebin/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of pastebin: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to pastebin`

### AT-540: HLD: Add CAPACITY.md (back-of-envelope sizing) to payment-system

- id: AT-540
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-363, AT-467
- branch: `agent-task/at-540-hld-add-capacity-md-back-of-envelope-sizing-to-pay`
- allowed files: `04-hld-projects/payment-system/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for payment-system with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to payment-system`

### AT-541: HLD: Add CODE-WALKTHROUGH.md to payment-system

- id: AT-541
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-540
- branch: `agent-task/at-541-hld-add-code-walkthrough-md-to-payment-system`
- allowed files: `04-hld-projects/payment-system/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of payment-system: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to payment-system`

### AT-542: HLD: Add CAPACITY.md (back-of-envelope sizing) to price-tracking-service

- id: AT-542
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-364, AT-467
- branch: `agent-task/at-542-hld-add-capacity-md-back-of-envelope-sizing-to-pri`
- allowed files: `04-hld-projects/price-tracking-service/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for price-tracking-service with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to price-tracking-service`

### AT-543: HLD: Add CODE-WALKTHROUGH.md to price-tracking-service

- id: AT-543
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-542
- branch: `agent-task/at-543-hld-add-code-walkthrough-md-to-price-tracking-serv`
- allowed files: `04-hld-projects/price-tracking-service/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of price-tracking-service: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to price-tracking-service`

### AT-544: HLD: Add CAPACITY.md (back-of-envelope sizing) to proximity-service-yelp

- id: AT-544
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-365, AT-467
- branch: `agent-task/at-544-hld-add-capacity-md-back-of-envelope-sizing-to-pro`
- allowed files: `04-hld-projects/proximity-service-yelp/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for proximity-service-yelp with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to proximity-service-yelp`

### AT-545: HLD: Add CODE-WALKTHROUGH.md to proximity-service-yelp

- id: AT-545
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-544
- branch: `agent-task/at-545-hld-add-code-walkthrough-md-to-proximity-service-y`
- allowed files: `04-hld-projects/proximity-service-yelp/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of proximity-service-yelp: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to proximity-service-yelp`

### AT-546: HLD: Add CAPACITY.md (back-of-envelope sizing) to quick-commerce-delivery

- id: AT-546
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-366, AT-467
- branch: `agent-task/at-546-hld-add-capacity-md-back-of-envelope-sizing-to-qui`
- allowed files: `04-hld-projects/quick-commerce-delivery/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for quick-commerce-delivery with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to quick-commerce-delivery`

### AT-547: HLD: Add CODE-WALKTHROUGH.md to quick-commerce-delivery

- id: AT-547
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-546
- branch: `agent-task/at-547-hld-add-code-walkthrough-md-to-quick-commerce-deli`
- allowed files: `04-hld-projects/quick-commerce-delivery/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of quick-commerce-delivery: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to quick-commerce-delivery`

### AT-548: HLD: Add CAPACITY.md (back-of-envelope sizing) to realtime-gaming-leaderboard

- id: AT-548
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-367, AT-467
- branch: `agent-task/at-548-hld-add-capacity-md-back-of-envelope-sizing-to-rea`
- allowed files: `04-hld-projects/realtime-gaming-leaderboard/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for realtime-gaming-leaderboard with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to realtime-gaming-leaderboa`

### AT-549: HLD: Add CODE-WALKTHROUGH.md to realtime-gaming-leaderboard

- id: AT-549
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-548
- branch: `agent-task/at-549-hld-add-code-walkthrough-md-to-realtime-gaming-lea`
- allowed files: `04-hld-projects/realtime-gaming-leaderboard/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of realtime-gaming-leaderboard: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to realtime-gaming-leaderboard`

### AT-550: HLD: Add CAPACITY.md (back-of-envelope sizing) to realtime-metrics-platform

- id: AT-550
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-368, AT-467
- branch: `agent-task/at-550-hld-add-capacity-md-back-of-envelope-sizing-to-rea`
- allowed files: `04-hld-projects/realtime-metrics-platform/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for realtime-metrics-platform with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to realtime-metrics-platform`

### AT-551: HLD: Add CODE-WALKTHROUGH.md to realtime-metrics-platform

- id: AT-551
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-550
- branch: `agent-task/at-551-hld-add-code-walkthrough-md-to-realtime-metrics-pl`
- allowed files: `04-hld-projects/realtime-metrics-platform/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of realtime-metrics-platform: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to realtime-metrics-platform`

### AT-552: HLD: Add CAPACITY.md (back-of-envelope sizing) to ride-sharing

- id: AT-552
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-276, AT-467
- branch: `agent-task/at-552-hld-add-capacity-md-back-of-envelope-sizing-to-rid`
- allowed files: `04-hld-projects/ride-sharing/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for ride-sharing with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to ride-sharing`

### AT-553: HLD: Add CODE-WALKTHROUGH.md to ride-sharing

- id: AT-553
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-552
- branch: `agent-task/at-553-hld-add-code-walkthrough-md-to-ride-sharing`
- allowed files: `04-hld-projects/ride-sharing/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of ride-sharing: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to ride-sharing`

### AT-554: HLD: Add CAPACITY.md (back-of-envelope sizing) to search-autocomplete

- id: AT-554
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-369, AT-467
- branch: `agent-task/at-554-hld-add-capacity-md-back-of-envelope-sizing-to-sea`
- allowed files: `04-hld-projects/search-autocomplete/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for search-autocomplete with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to search-autocomplete`

### AT-555: HLD: Add CODE-WALKTHROUGH.md to search-autocomplete

- id: AT-555
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-554
- branch: `agent-task/at-555-hld-add-code-walkthrough-md-to-search-autocomplete`
- allowed files: `04-hld-projects/search-autocomplete/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of search-autocomplete: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to search-autocomplete`

### AT-556: HLD: Add CAPACITY.md (back-of-envelope sizing) to social-graph-engine-tao

- id: AT-556
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-370, AT-467
- branch: `agent-task/at-556-hld-add-capacity-md-back-of-envelope-sizing-to-soc`
- allowed files: `04-hld-projects/social-graph-engine-tao/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for social-graph-engine-tao with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to social-graph-engine-tao`

### AT-557: HLD: Add CODE-WALKTHROUGH.md to social-graph-engine-tao

- id: AT-557
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-556
- branch: `agent-task/at-557-hld-add-code-walkthrough-md-to-social-graph-engine`
- allowed files: `04-hld-projects/social-graph-engine-tao/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of social-graph-engine-tao: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to social-graph-engine-tao`

### AT-558: HLD: Add CAPACITY.md (back-of-envelope sizing) to social-post-search

- id: AT-558
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-371, AT-467
- branch: `agent-task/at-558-hld-add-capacity-md-back-of-envelope-sizing-to-soc`
- allowed files: `04-hld-projects/social-post-search/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for social-post-search with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to social-post-search`

### AT-559: HLD: Add CODE-WALKTHROUGH.md to social-post-search

- id: AT-559
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-558
- branch: `agent-task/at-559-hld-add-code-walkthrough-md-to-social-post-search`
- allowed files: `04-hld-projects/social-post-search/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of social-post-search: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to social-post-search`

### AT-560: HLD: Add CAPACITY.md (back-of-envelope sizing) to stock-exchange-matching-engine

- id: AT-560
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-372, AT-467
- branch: `agent-task/at-560-hld-add-capacity-md-back-of-envelope-sizing-to-sto`
- allowed files: `04-hld-projects/stock-exchange-matching-engine/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for stock-exchange-matching-engine with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to stock-exchange-matching-e`

### AT-561: HLD: Add CODE-WALKTHROUGH.md to stock-exchange-matching-engine

- id: AT-561
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-560
- branch: `agent-task/at-561-hld-add-code-walkthrough-md-to-stock-exchange-matc`
- allowed files: `04-hld-projects/stock-exchange-matching-engine/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of stock-exchange-matching-engine: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to stock-exchange-matching-engine`

### AT-562: HLD: Add CAPACITY.md (back-of-envelope sizing) to ticketing-platform

- id: AT-562
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-373, AT-467
- branch: `agent-task/at-562-hld-add-capacity-md-back-of-envelope-sizing-to-tic`
- allowed files: `04-hld-projects/ticketing-platform/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for ticketing-platform with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to ticketing-platform`

### AT-563: HLD: Add CODE-WALKTHROUGH.md to ticketing-platform

- id: AT-563
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-562
- branch: `agent-task/at-563-hld-add-code-walkthrough-md-to-ticketing-platform`
- allowed files: `04-hld-projects/ticketing-platform/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of ticketing-platform: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to ticketing-platform`

### AT-564: HLD: Add CAPACITY.md (back-of-envelope sizing) to typeahead-autocomplete

- id: AT-564
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-374, AT-467
- branch: `agent-task/at-564-hld-add-capacity-md-back-of-envelope-sizing-to-typ`
- allowed files: `04-hld-projects/typeahead-autocomplete/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for typeahead-autocomplete with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to typeahead-autocomplete`

### AT-565: HLD: Add CODE-WALKTHROUGH.md to typeahead-autocomplete

- id: AT-565
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-564
- branch: `agent-task/at-565-hld-add-code-walkthrough-md-to-typeahead-autocompl`
- allowed files: `04-hld-projects/typeahead-autocomplete/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of typeahead-autocomplete: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to typeahead-autocomplete`

### AT-566: HLD: Add CAPACITY.md (back-of-envelope sizing) to unique-id-generator

- id: AT-566
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-375, AT-467
- branch: `agent-task/at-566-hld-add-capacity-md-back-of-envelope-sizing-to-uni`
- allowed files: `04-hld-projects/unique-id-generator/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for unique-id-generator with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to unique-id-generator`

### AT-567: HLD: Add CODE-WALKTHROUGH.md to unique-id-generator

- id: AT-567
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-566
- branch: `agent-task/at-567-hld-add-code-walkthrough-md-to-unique-id-generator`
- allowed files: `04-hld-projects/unique-id-generator/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of unique-id-generator: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to unique-id-generator`

### AT-568: HLD: Add CAPACITY.md (back-of-envelope sizing) to url-shortener

- id: AT-568
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-376, AT-467
- branch: `agent-task/at-568-hld-add-capacity-md-back-of-envelope-sizing-to-url`
- allowed files: `04-hld-projects/url-shortener/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for url-shortener with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to url-shortener`

### AT-569: HLD: Add CODE-WALKTHROUGH.md to url-shortener

- id: AT-569
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-568
- branch: `agent-task/at-569-hld-add-code-walkthrough-md-to-url-shortener`
- allowed files: `04-hld-projects/url-shortener/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of url-shortener: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to url-shortener`

### AT-570: HLD: Add CAPACITY.md (back-of-envelope sizing) to video-recommendations

- id: AT-570
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-276, AT-467
- branch: `agent-task/at-570-hld-add-capacity-md-back-of-envelope-sizing-to-vid`
- allowed files: `04-hld-projects/video-recommendations/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for video-recommendations with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to video-recommendations`

### AT-571: HLD: Add CODE-WALKTHROUGH.md to video-recommendations

- id: AT-571
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-570
- branch: `agent-task/at-571-hld-add-code-walkthrough-md-to-video-recommendatio`
- allowed files: `04-hld-projects/video-recommendations/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of video-recommendations: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to video-recommendations`

### AT-572: HLD: Add CAPACITY.md (back-of-envelope sizing) to video-streaming

- id: AT-572
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-377, AT-467
- branch: `agent-task/at-572-hld-add-capacity-md-back-of-envelope-sizing-to-vid`
- allowed files: `04-hld-projects/video-streaming/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for video-streaming with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to video-streaming`

### AT-573: HLD: Add CODE-WALKTHROUGH.md to video-streaming

- id: AT-573
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-572
- branch: `agent-task/at-573-hld-add-code-walkthrough-md-to-video-streaming`
- allowed files: `04-hld-projects/video-streaming/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of video-streaming: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to video-streaming`

### AT-574: HLD: Add CAPACITY.md (back-of-envelope sizing) to web-crawler

- id: AT-574
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-378, AT-467
- branch: `agent-task/at-574-hld-add-capacity-md-back-of-envelope-sizing-to-web`
- allowed files: `04-hld-projects/web-crawler/CAPACITY.md`
- goal: Add users, QPS, storage, bandwidth, cache sizing and the bottleneck for web-crawler with each number derived in a visible line of arithmetic.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CAPACITY.md (back-of-envelope sizing) to web-crawler`

### AT-575: HLD: Add CODE-WALKTHROUGH.md to web-crawler

- id: AT-575
- status: PLANNED
- type: docs | wave: W2 | size: M
- depends_on: AT-467, AT-574
- branch: `agent-task/at-575-hld-add-code-walkthrough-md-to-web-crawler`
- allowed files: `04-hld-projects/web-crawler/CODE-WALKTHROUGH.md`
- goal: Walk through the Python and Java tracks of web-crawler: entry points, key classes, the one tricky path, how tests cover it.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add CODE-WALKTHROUGH.md to web-crawler`
