# W3: Depth content (lld)

188 tasks, first ID AT-633, last ID AT-820 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-633: LLD: Deepen PROBLEM.md in ad-click-aggregator (129 words now)

- id: AT-633
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-277, AT-632
- branch: `agent-task/at-633-lld-deepen-problem-md-in-ad-click-aggregator-129-w`
- allowed files: `02-lld-projects/ad-click-aggregator/PROBLEM.md`
- goal: Currently 129 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in ad-click-aggregator (129 words now)`

### AT-634: LLD: Deepen CODE-WALKTHROUGH.md in amazon-locker (370 words now)

- id: AT-634
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-468, AT-632
- branch: `agent-task/at-634-lld-deepen-code-walkthrough-md-in-amazon-locker-37`
- allowed files: `02-lld-projects/amazon-locker/CODE-WALKTHROUGH.md`
- goal: Currently 370 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in amazon-locker (370 words now)`

### AT-635: LLD: Deepen DESIGN.md in amazon-locker (160 words now)

- id: AT-635
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-278, AT-468, AT-632, AT-634
- branch: `agent-task/at-635-lld-deepen-design-md-in-amazon-locker-160-words-no`
- allowed files: `02-lld-projects/amazon-locker/DESIGN.md`
- goal: Currently 160 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in amazon-locker (160 words now)`

### AT-636: LLD: Deepen PROBLEM.md in amazon-locker (157 words now)

- id: AT-636
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-278, AT-632, AT-635
- branch: `agent-task/at-636-lld-deepen-problem-md-in-amazon-locker-157-words-n`
- allowed files: `02-lld-projects/amazon-locker/PROBLEM.md`
- goal: Currently 157 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in amazon-locker (157 words now)`

### AT-637: LLD: Deepen APPROACH.md in api-gateway (382 words now)

- id: AT-637
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-279, AT-632
- branch: `agent-task/at-637-lld-deepen-approach-md-in-api-gateway-382-words-no`
- allowed files: `02-lld-projects/api-gateway/APPROACH.md`
- goal: Currently 382 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in api-gateway (382 words now)`

### AT-638: LLD: Deepen PITFALLS.md in api-gateway-middleware (326 words now)

- id: AT-638
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-469, AT-632
- branch: `agent-task/at-638-lld-deepen-pitfalls-md-in-api-gateway-middleware-3`
- allowed files: `02-lld-projects/api-gateway-middleware/PITFALLS.md`
- goal: Currently 326 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in api-gateway-middleware (326 words now)`

### AT-639: LLD: Deepen CODE-WALKTHROUGH.md in atm-system (241 words now)

- id: AT-639
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-281, AT-632
- branch: `agent-task/at-639-lld-deepen-code-walkthrough-md-in-atm-system-241-w`
- allowed files: `02-lld-projects/atm-system/CODE-WALKTHROUGH.md`
- goal: Currently 241 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in atm-system (241 words now)`

### AT-640: LLD: Deepen PITFALLS.md in atm-system (388 words now)

- id: AT-640
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-639
- branch: `agent-task/at-640-lld-deepen-pitfalls-md-in-atm-system-388-words-now`
- allowed files: `02-lld-projects/atm-system/PITFALLS.md`
- goal: Currently 388 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in atm-system (388 words now)`

### AT-641: LLD: Deepen PROBLEM.md in atm-system (359 words now)

- id: AT-641
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-281, AT-632, AT-640
- branch: `agent-task/at-641-lld-deepen-problem-md-in-atm-system-359-words-now`
- allowed files: `02-lld-projects/atm-system/PROBLEM.md`
- goal: Currently 359 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in atm-system (359 words now)`

### AT-642: LLD: Deepen APPROACH.md in car-rental (362 words now)

- id: AT-642
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-282, AT-632
- branch: `agent-task/at-642-lld-deepen-approach-md-in-car-rental-362-words-now`
- allowed files: `02-lld-projects/car-rental/APPROACH.md`
- goal: Currently 362 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in car-rental (362 words now)`

### AT-643: LLD: Deepen CODE-WALKTHROUGH.md in car-rental (271 words now)

- id: AT-643
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-642
- branch: `agent-task/at-643-lld-deepen-code-walkthrough-md-in-car-rental-271-w`
- allowed files: `02-lld-projects/car-rental/CODE-WALKTHROUGH.md`
- goal: Currently 271 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in car-rental (271 words now)`

### AT-644: LLD: Deepen PITFALLS.md in car-rental (385 words now)

- id: AT-644
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-643
- branch: `agent-task/at-644-lld-deepen-pitfalls-md-in-car-rental-385-words-now`
- allowed files: `02-lld-projects/car-rental/PITFALLS.md`
- goal: Currently 385 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in car-rental (385 words now)`

### AT-645: LLD: Deepen PROBLEM.md in car-rental (375 words now)

- id: AT-645
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-644
- branch: `agent-task/at-645-lld-deepen-problem-md-in-car-rental-375-words-now`
- allowed files: `02-lld-projects/car-rental/PROBLEM.md`
- goal: Currently 375 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in car-rental (375 words now)`

### AT-646: LLD: Deepen CODE-WALKTHROUGH.md in circuit-breaker (396 words now)

- id: AT-646
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-284, AT-632
- branch: `agent-task/at-646-lld-deepen-code-walkthrough-md-in-circuit-breaker`
- allowed files: `02-lld-projects/circuit-breaker/CODE-WALKTHROUGH.md`
- goal: Currently 396 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in circuit-breaker (396 words now)`

### AT-647: LLD: Deepen RUBRIC.md in circuit-breaker (335 words now)

- id: AT-647
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-284, AT-632, AT-646
- branch: `agent-task/at-647-lld-deepen-rubric-md-in-circuit-breaker-335-words`
- allowed files: `02-lld-projects/circuit-breaker/RUBRIC.md`
- goal: Currently 335 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in circuit-breaker (335 words now)`

### AT-648: LLD: Deepen CODE-WALKTHROUGH.md in connect-four (122 words now)

- id: AT-648
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-470, AT-632
- branch: `agent-task/at-648-lld-deepen-code-walkthrough-md-in-connect-four-122`
- allowed files: `02-lld-projects/connect-four/CODE-WALKTHROUGH.md`
- goal: Currently 122 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in connect-four (122 words now)`

### AT-649: LLD: Deepen DESIGN.md in connect-four (165 words now)

- id: AT-649
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-286, AT-470, AT-632, AT-648
- branch: `agent-task/at-649-lld-deepen-design-md-in-connect-four-165-words-now`
- allowed files: `02-lld-projects/connect-four/DESIGN.md`
- goal: Currently 165 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in connect-four (165 words now)`

### AT-650: LLD: Deepen PROBLEM.md in connect-four (187 words now)

- id: AT-650
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-286, AT-632, AT-649
- branch: `agent-task/at-650-lld-deepen-problem-md-in-connect-four-187-words-no`
- allowed files: `02-lld-projects/connect-four/PROBLEM.md`
- goal: Currently 187 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in connect-four (187 words now)`

### AT-651: LLD: Deepen CODE-WALKTHROUGH.md in deck-of-cards (229 words now)

- id: AT-651
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-287, AT-632
- branch: `agent-task/at-651-lld-deepen-code-walkthrough-md-in-deck-of-cards-22`
- allowed files: `02-lld-projects/deck-of-cards/CODE-WALKTHROUGH.md`
- goal: Currently 229 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in deck-of-cards (229 words now)`

### AT-652: LLD: Deepen DESIGN.md in deck-of-cards (369 words now)

- id: AT-652
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-651
- branch: `agent-task/at-652-lld-deepen-design-md-in-deck-of-cards-369-words-no`
- allowed files: `02-lld-projects/deck-of-cards/DESIGN.md`
- goal: Currently 369 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in deck-of-cards (369 words now)`

### AT-653: LLD: Deepen PITFALLS.md in deck-of-cards (276 words now)

- id: AT-653
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-652
- branch: `agent-task/at-653-lld-deepen-pitfalls-md-in-deck-of-cards-276-words`
- allowed files: `02-lld-projects/deck-of-cards/PITFALLS.md`
- goal: Currently 276 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in deck-of-cards (276 words now)`

### AT-654: LLD: Deepen RUBRIC.md in deck-of-cards (235 words now)

- id: AT-654
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-653
- branch: `agent-task/at-654-lld-deepen-rubric-md-in-deck-of-cards-235-words-no`
- allowed files: `02-lld-projects/deck-of-cards/RUBRIC.md`
- goal: Currently 235 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in deck-of-cards (235 words now)`

### AT-655: LLD: Deepen APPROACH.md in distributed-counter (347 words now)

- id: AT-655
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-288, AT-632
- branch: `agent-task/at-655-lld-deepen-approach-md-in-distributed-counter-347`
- allowed files: `02-lld-projects/distributed-counter/APPROACH.md`
- goal: Currently 347 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in distributed-counter (347 words now)`

### AT-656: LLD: Deepen DESIGN.md in distributed-counter (175 words now)

- id: AT-656
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-288, AT-632, AT-655
- branch: `agent-task/at-656-lld-deepen-design-md-in-distributed-counter-175-wo`
- allowed files: `02-lld-projects/distributed-counter/DESIGN.md`
- goal: Currently 175 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in distributed-counter (175 words now)`

### AT-657: LLD: Deepen FOLLOW-UPS.md in dynamic-config-feature-flag (390 words now)

- id: AT-657
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-289, AT-471, AT-632
- branch: `agent-task/at-657-lld-deepen-follow-ups-md-in-dynamic-config-feature`
- allowed files: `02-lld-projects/dynamic-config-feature-flag/FOLLOW-UPS.md`
- goal: Currently 390 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in dynamic-config-feature-flag (390 words now)`

### AT-658: LLD: Deepen PROBLEM.md in dynamic-config-feature-flag (353 words now)

- id: AT-658
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-289, AT-632, AT-657
- branch: `agent-task/at-658-lld-deepen-problem-md-in-dynamic-config-feature-fl`
- allowed files: `02-lld-projects/dynamic-config-feature-flag/PROBLEM.md`
- goal: Currently 353 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in dynamic-config-feature-flag (353 words now)`

### AT-659: LLD: Deepen RUBRIC.md in dynamic-config-feature-flag (345 words now)

- id: AT-659
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-289, AT-632, AT-658
- branch: `agent-task/at-659-lld-deepen-rubric-md-in-dynamic-config-feature-fla`
- allowed files: `02-lld-projects/dynamic-config-feature-flag/RUBRIC.md`
- goal: Currently 345 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in dynamic-config-feature-flag (345 words now)`

### AT-660: LLD: Deepen CODE-WALKTHROUGH.md in dynamic-config-service (286 words now)

- id: AT-660
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-290, AT-632
- branch: `agent-task/at-660-lld-deepen-code-walkthrough-md-in-dynamic-config-s`
- allowed files: `02-lld-projects/dynamic-config-service/CODE-WALKTHROUGH.md`
- goal: Currently 286 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in dynamic-config-service (286 words now)`

### AT-661: LLD: Deepen DESIGN.md in dynamic-config-service (201 words now)

- id: AT-661
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-290, AT-632, AT-660
- branch: `agent-task/at-661-lld-deepen-design-md-in-dynamic-config-service-201`
- allowed files: `02-lld-projects/dynamic-config-service/DESIGN.md`
- goal: Currently 201 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in dynamic-config-service (201 words now)`

### AT-662: LLD: Deepen PITFALLS.md in dynamic-config-service (301 words now)

- id: AT-662
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-661
- branch: `agent-task/at-662-lld-deepen-pitfalls-md-in-dynamic-config-service-3`
- allowed files: `02-lld-projects/dynamic-config-service/PITFALLS.md`
- goal: Currently 301 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in dynamic-config-service (301 words now)`

### AT-663: LLD: Deepen RUBRIC.md in dynamic-config-service (212 words now)

- id: AT-663
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-290, AT-632, AT-662
- branch: `agent-task/at-663-lld-deepen-rubric-md-in-dynamic-config-service-212`
- allowed files: `02-lld-projects/dynamic-config-service/RUBRIC.md`
- goal: Currently 212 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in dynamic-config-service (212 words now)`

### AT-664: LLD: Deepen FOLLOW-UPS.md in elevator-system (340 words now)

- id: AT-664
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-291, AT-472, AT-632
- branch: `agent-task/at-664-lld-deepen-follow-ups-md-in-elevator-system-340-wo`
- allowed files: `02-lld-projects/elevator-system/FOLLOW-UPS.md`
- goal: Currently 340 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in elevator-system (340 words now)`

### AT-665: LLD: Deepen PITFALLS.md in elevator-system (335 words now)

- id: AT-665
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-664
- branch: `agent-task/at-665-lld-deepen-pitfalls-md-in-elevator-system-335-word`
- allowed files: `02-lld-projects/elevator-system/PITFALLS.md`
- goal: Currently 335 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in elevator-system (335 words now)`

### AT-666: LLD: Deepen RUBRIC.md in elevator-system (389 words now)

- id: AT-666
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-291, AT-632, AT-665
- branch: `agent-task/at-666-lld-deepen-rubric-md-in-elevator-system-389-words`
- allowed files: `02-lld-projects/elevator-system/RUBRIC.md`
- goal: Currently 389 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in elevator-system (389 words now)`

### AT-667: LLD: Deepen APPROACH.md in event-bus-pubsub-broker (379 words now)

- id: AT-667
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-473, AT-632
- branch: `agent-task/at-667-lld-deepen-approach-md-in-event-bus-pubsub-broker`
- allowed files: `02-lld-projects/event-bus-pubsub-broker/APPROACH.md`
- goal: Currently 379 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in event-bus-pubsub-broker (379 words now)`

### AT-668: LLD: Deepen PROBLEM.md in event-bus-pubsub-broker (266 words now)

- id: AT-668
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-292, AT-632, AT-667
- branch: `agent-task/at-668-lld-deepen-problem-md-in-event-bus-pubsub-broker-2`
- allowed files: `02-lld-projects/event-bus-pubsub-broker/PROBLEM.md`
- goal: Currently 266 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in event-bus-pubsub-broker (266 words now)`

### AT-669: LLD: Deepen RUBRIC.md in event-bus-pubsub-broker (336 words now)

- id: AT-669
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-292, AT-632, AT-668
- branch: `agent-task/at-669-lld-deepen-rubric-md-in-event-bus-pubsub-broker-33`
- allowed files: `02-lld-projects/event-bus-pubsub-broker/RUBRIC.md`
- goal: Currently 336 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in event-bus-pubsub-broker (336 words now)`

### AT-670: LLD: Deepen CODE-WALKTHROUGH.md in file-system (285 words now)

- id: AT-670
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-293, AT-632
- branch: `agent-task/at-670-lld-deepen-code-walkthrough-md-in-file-system-285`
- allowed files: `02-lld-projects/file-system/CODE-WALKTHROUGH.md`
- goal: Currently 285 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in file-system (285 words now)`

### AT-671: LLD: Deepen RUBRIC.md in file-system (182 words now)

- id: AT-671
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-293, AT-632, AT-670
- branch: `agent-task/at-671-lld-deepen-rubric-md-in-file-system-182-words-now`
- allowed files: `02-lld-projects/file-system/RUBRIC.md`
- goal: Currently 182 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in file-system (182 words now)`

### AT-672: LLD: Deepen APPROACH.md in finite-state-machine (290 words now)

- id: AT-672
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-294, AT-632
- branch: `agent-task/at-672-lld-deepen-approach-md-in-finite-state-machine-290`
- allowed files: `02-lld-projects/finite-state-machine/APPROACH.md`
- goal: Currently 290 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in finite-state-machine (290 words now)`

### AT-673: LLD: Deepen CODE-WALKTHROUGH.md in finite-state-machine (219 words now)

- id: AT-673
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-672
- branch: `agent-task/at-673-lld-deepen-code-walkthrough-md-in-finite-state-mac`
- allowed files: `02-lld-projects/finite-state-machine/CODE-WALKTHROUGH.md`
- goal: Currently 219 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in finite-state-machine (219 words now)`

### AT-674: LLD: Deepen DESIGN.md in finite-state-machine (226 words now)

- id: AT-674
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-673
- branch: `agent-task/at-674-lld-deepen-design-md-in-finite-state-machine-226-w`
- allowed files: `02-lld-projects/finite-state-machine/DESIGN.md`
- goal: Currently 226 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in finite-state-machine (226 words now)`

### AT-675: LLD: Deepen PITFALLS.md in finite-state-machine (274 words now)

- id: AT-675
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-674
- branch: `agent-task/at-675-lld-deepen-pitfalls-md-in-finite-state-machine-274`
- allowed files: `02-lld-projects/finite-state-machine/PITFALLS.md`
- goal: Currently 274 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in finite-state-machine (274 words now)`

### AT-676: LLD: Deepen PROBLEM.md in finite-state-machine (394 words now)

- id: AT-676
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-294, AT-632, AT-675
- branch: `agent-task/at-676-lld-deepen-problem-md-in-finite-state-machine-394`
- allowed files: `02-lld-projects/finite-state-machine/PROBLEM.md`
- goal: Currently 394 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in finite-state-machine (394 words now)`

### AT-677: LLD: Deepen RUBRIC.md in finite-state-machine (281 words now)

- id: AT-677
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-676
- branch: `agent-task/at-677-lld-deepen-rubric-md-in-finite-state-machine-281-w`
- allowed files: `02-lld-projects/finite-state-machine/RUBRIC.md`
- goal: Currently 281 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in finite-state-machine (281 words now)`

### AT-678: LLD: Deepen APPROACH.md in food-delivery-platform (285 words now)

- id: AT-678
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-295, AT-632
- branch: `agent-task/at-678-lld-deepen-approach-md-in-food-delivery-platform-2`
- allowed files: `02-lld-projects/food-delivery-platform/APPROACH.md`
- goal: Currently 285 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in food-delivery-platform (285 words now)`

### AT-679: LLD: Deepen CODE-WALKTHROUGH.md in food-delivery-platform (301 words now)

- id: AT-679
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-678
- branch: `agent-task/at-679-lld-deepen-code-walkthrough-md-in-food-delivery-pl`
- allowed files: `02-lld-projects/food-delivery-platform/CODE-WALKTHROUGH.md`
- goal: Currently 301 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in food-delivery-platform (301 words now)`

### AT-680: LLD: Deepen DESIGN.md in food-delivery-platform (184 words now)

- id: AT-680
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-679
- branch: `agent-task/at-680-lld-deepen-design-md-in-food-delivery-platform-184`
- allowed files: `02-lld-projects/food-delivery-platform/DESIGN.md`
- goal: Currently 184 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in food-delivery-platform (184 words now)`

### AT-681: LLD: Deepen DESIGN.md in food-delivery-system (354 words now)

- id: AT-681
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-296, AT-632
- branch: `agent-task/at-681-lld-deepen-design-md-in-food-delivery-system-354-w`
- allowed files: `02-lld-projects/food-delivery-system/DESIGN.md`
- goal: Currently 354 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in food-delivery-system (354 words now)`

### AT-682: LLD: Deepen FOLLOW-UPS.md in food-delivery-system (365 words now)

- id: AT-682
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-296, AT-632, AT-681
- branch: `agent-task/at-682-lld-deepen-follow-ups-md-in-food-delivery-system-3`
- allowed files: `02-lld-projects/food-delivery-system/FOLLOW-UPS.md`
- goal: Currently 365 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in food-delivery-system (365 words now)`

### AT-683: LLD: Deepen PROBLEM.md in food-delivery-system (364 words now)

- id: AT-683
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-296, AT-632, AT-682
- branch: `agent-task/at-683-lld-deepen-problem-md-in-food-delivery-system-364`
- allowed files: `02-lld-projects/food-delivery-system/PROBLEM.md`
- goal: Currently 364 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in food-delivery-system (364 words now)`

### AT-684: LLD: Deepen RUBRIC.md in food-delivery-system (383 words now)

- id: AT-684
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-296, AT-632, AT-683
- branch: `agent-task/at-684-lld-deepen-rubric-md-in-food-delivery-system-383-w`
- allowed files: `02-lld-projects/food-delivery-system/RUBRIC.md`
- goal: Currently 383 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in food-delivery-system (383 words now)`

### AT-685: LLD: Deepen DESIGN.md in hotel-management-system (352 words now)

- id: AT-685
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-297, AT-632
- branch: `agent-task/at-685-lld-deepen-design-md-in-hotel-management-system-35`
- allowed files: `02-lld-projects/hotel-management-system/DESIGN.md`
- goal: Currently 352 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in hotel-management-system (352 words now)`

### AT-686: LLD: Deepen CODE-WALKTHROUGH.md in hotel-reservation (240 words now)

- id: AT-686
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-298, AT-632
- branch: `agent-task/at-686-lld-deepen-code-walkthrough-md-in-hotel-reservatio`
- allowed files: `02-lld-projects/hotel-reservation/CODE-WALKTHROUGH.md`
- goal: Currently 240 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in hotel-reservation (240 words now)`

### AT-687: LLD: Deepen PROBLEM.md in hotel-reservation (383 words now)

- id: AT-687
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-298, AT-632, AT-686
- branch: `agent-task/at-687-lld-deepen-problem-md-in-hotel-reservation-383-wor`
- allowed files: `02-lld-projects/hotel-reservation/PROBLEM.md`
- goal: Currently 383 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in hotel-reservation (383 words now)`

### AT-688: LLD: Deepen CODE-WALKTHROUGH.md in in-memory-event-bus (283 words now)

- id: AT-688
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-299, AT-632
- branch: `agent-task/at-688-lld-deepen-code-walkthrough-md-in-in-memory-event`
- allowed files: `02-lld-projects/in-memory-event-bus/CODE-WALKTHROUGH.md`
- goal: Currently 283 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in in-memory-event-bus (283 words now)`

### AT-689: LLD: Deepen DESIGN.md in in-memory-event-bus (157 words now)

- id: AT-689
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-299, AT-632, AT-688
- branch: `agent-task/at-689-lld-deepen-design-md-in-in-memory-event-bus-157-wo`
- allowed files: `02-lld-projects/in-memory-event-bus/DESIGN.md`
- goal: Currently 157 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in in-memory-event-bus (157 words now)`

### AT-690: LLD: Deepen FOLLOW-UPS.md in in-memory-event-bus (80 words now)

- id: AT-690
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-299, AT-632, AT-689
- branch: `agent-task/at-690-lld-deepen-follow-ups-md-in-in-memory-event-bus-80`
- allowed files: `02-lld-projects/in-memory-event-bus/FOLLOW-UPS.md`
- goal: Currently 80 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in in-memory-event-bus (80 words now)`

### AT-691: LLD: Deepen PITFALLS.md in in-memory-event-bus (89 words now)

- id: AT-691
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-690
- branch: `agent-task/at-691-lld-deepen-pitfalls-md-in-in-memory-event-bus-89-w`
- allowed files: `02-lld-projects/in-memory-event-bus/PITFALLS.md`
- goal: Currently 89 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in in-memory-event-bus (89 words now)`

### AT-692: LLD: Deepen STRONG-ANSWER.md in in-memory-event-bus (99 words now)

- id: AT-692
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-691
- branch: `agent-task/at-692-lld-deepen-strong-answer-md-in-in-memory-event-bus`
- allowed files: `02-lld-projects/in-memory-event-bus/STRONG-ANSWER.md`
- goal: Currently 99 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen STRONG-ANSWER.md in in-memory-event-bus (99 words now)`

### AT-693: LLD: Deepen FOLLOW-UPS.md in instagram-core (148 words now)

- id: AT-693
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-300, AT-632
- branch: `agent-task/at-693-lld-deepen-follow-ups-md-in-instagram-core-148-wor`
- allowed files: `02-lld-projects/instagram-core/FOLLOW-UPS.md`
- goal: Currently 148 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in instagram-core (148 words now)`

### AT-694: LLD: Deepen PITFALLS.md in instagram-core (171 words now)

- id: AT-694
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-693
- branch: `agent-task/at-694-lld-deepen-pitfalls-md-in-instagram-core-171-words`
- allowed files: `02-lld-projects/instagram-core/PITFALLS.md`
- goal: Currently 171 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in instagram-core (171 words now)`

### AT-695: LLD: Deepen PROBLEM.md in instagram-core (106 words now)

- id: AT-695
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-694
- branch: `agent-task/at-695-lld-deepen-problem-md-in-instagram-core-106-words`
- allowed files: `02-lld-projects/instagram-core/PROBLEM.md`
- goal: Currently 106 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in instagram-core (106 words now)`

### AT-696: LLD: Deepen RUBRIC.md in instagram-core (183 words now)

- id: AT-696
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-695
- branch: `agent-task/at-696-lld-deepen-rubric-md-in-instagram-core-183-words-n`
- allowed files: `02-lld-projects/instagram-core/RUBRIC.md`
- goal: Currently 183 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in instagram-core (183 words now)`

### AT-697: LLD: Deepen APPROACH.md in inventory-management (226 words now)

- id: AT-697
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-301, AT-632
- branch: `agent-task/at-697-lld-deepen-approach-md-in-inventory-management-226`
- allowed files: `02-lld-projects/inventory-management/APPROACH.md`
- goal: Currently 226 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in inventory-management (226 words now)`

### AT-698: LLD: Deepen CODE-WALKTHROUGH.md in inventory-management (150 words now)

- id: AT-698
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-697
- branch: `agent-task/at-698-lld-deepen-code-walkthrough-md-in-inventory-manage`
- allowed files: `02-lld-projects/inventory-management/CODE-WALKTHROUGH.md`
- goal: Currently 150 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in inventory-management (150 words now)`

### AT-699: LLD: Deepen DESIGN.md in inventory-management (231 words now)

- id: AT-699
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-301, AT-632, AT-698
- branch: `agent-task/at-699-lld-deepen-design-md-in-inventory-management-231-w`
- allowed files: `02-lld-projects/inventory-management/DESIGN.md`
- goal: Currently 231 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in inventory-management (231 words now)`

### AT-700: LLD: Deepen PROBLEM.md in inventory-management (389 words now)

- id: AT-700
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-699
- branch: `agent-task/at-700-lld-deepen-problem-md-in-inventory-management-389`
- allowed files: `02-lld-projects/inventory-management/PROBLEM.md`
- goal: Currently 389 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in inventory-management (389 words now)`

### AT-701: LLD: Deepen RUBRIC.md in inventory-management (152 words now)

- id: AT-701
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-301, AT-632, AT-700
- branch: `agent-task/at-701-lld-deepen-rubric-md-in-inventory-management-152-w`
- allowed files: `02-lld-projects/inventory-management/RUBRIC.md`
- goal: Currently 152 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in inventory-management (152 words now)`

### AT-702: LLD: Deepen APPROACH.md in job-scheduler (251 words now)

- id: AT-702
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-302, AT-632
- branch: `agent-task/at-702-lld-deepen-approach-md-in-job-scheduler-251-words`
- allowed files: `02-lld-projects/job-scheduler/APPROACH.md`
- goal: Currently 251 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in job-scheduler (251 words now)`

### AT-703: LLD: Deepen FOLLOW-UPS.md in job-scheduler (138 words now)

- id: AT-703
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-702
- branch: `agent-task/at-703-lld-deepen-follow-ups-md-in-job-scheduler-138-word`
- allowed files: `02-lld-projects/job-scheduler/FOLLOW-UPS.md`
- goal: Currently 138 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in job-scheduler (138 words now)`

### AT-704: LLD: Deepen PITFALLS.md in job-scheduler (155 words now)

- id: AT-704
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-703
- branch: `agent-task/at-704-lld-deepen-pitfalls-md-in-job-scheduler-155-words`
- allowed files: `02-lld-projects/job-scheduler/PITFALLS.md`
- goal: Currently 155 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in job-scheduler (155 words now)`

### AT-705: LLD: Deepen PROBLEM.md in job-scheduler (341 words now)

- id: AT-705
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-302, AT-632, AT-704
- branch: `agent-task/at-705-lld-deepen-problem-md-in-job-scheduler-341-words-n`
- allowed files: `02-lld-projects/job-scheduler/PROBLEM.md`
- goal: Currently 341 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in job-scheduler (341 words now)`

### AT-706: LLD: Deepen RUBRIC.md in job-scheduler (165 words now)

- id: AT-706
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-705
- branch: `agent-task/at-706-lld-deepen-rubric-md-in-job-scheduler-165-words-no`
- allowed files: `02-lld-projects/job-scheduler/RUBRIC.md`
- goal: Currently 165 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in job-scheduler (165 words now)`

### AT-707: LLD: Deepen DESIGN.md in key-value-store-lsm (264 words now)

- id: AT-707
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-303, AT-632
- branch: `agent-task/at-707-lld-deepen-design-md-in-key-value-store-lsm-264-wo`
- allowed files: `02-lld-projects/key-value-store-lsm/DESIGN.md`
- goal: Currently 264 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in key-value-store-lsm (264 words now)`

### AT-708: LLD: Deepen PROBLEM.md in key-value-store-lsm (293 words now)

- id: AT-708
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-303, AT-632, AT-707
- branch: `agent-task/at-708-lld-deepen-problem-md-in-key-value-store-lsm-293-w`
- allowed files: `02-lld-projects/key-value-store-lsm/PROBLEM.md`
- goal: Currently 293 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in key-value-store-lsm (293 words now)`

### AT-709: LLD: Deepen CODE-WALKTHROUGH.md in library-management (248 words now)

- id: AT-709
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-304, AT-632
- branch: `agent-task/at-709-lld-deepen-code-walkthrough-md-in-library-manageme`
- allowed files: `02-lld-projects/library-management/CODE-WALKTHROUGH.md`
- goal: Currently 248 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in library-management (248 words now)`

### AT-710: LLD: Deepen CODE-WALKTHROUGH.md in linkedin-connection (310 words now)

- id: AT-710
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-305, AT-632
- branch: `agent-task/at-710-lld-deepen-code-walkthrough-md-in-linkedin-connect`
- allowed files: `02-lld-projects/linkedin-connection/CODE-WALKTHROUGH.md`
- goal: Currently 310 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in linkedin-connection (310 words now)`

### AT-711: LLD: Deepen FOLLOW-UPS.md in live-comments (138 words now)

- id: AT-711
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-306, AT-632
- branch: `agent-task/at-711-lld-deepen-follow-ups-md-in-live-comments-138-word`
- allowed files: `02-lld-projects/live-comments/FOLLOW-UPS.md`
- goal: Currently 138 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in live-comments (138 words now)`

### AT-712: LLD: Deepen PITFALLS.md in live-comments (144 words now)

- id: AT-712
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-711
- branch: `agent-task/at-712-lld-deepen-pitfalls-md-in-live-comments-144-words`
- allowed files: `02-lld-projects/live-comments/PITFALLS.md`
- goal: Currently 144 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in live-comments (144 words now)`

### AT-713: LLD: Deepen PROBLEM.md in live-comments (106 words now)

- id: AT-713
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-712
- branch: `agent-task/at-713-lld-deepen-problem-md-in-live-comments-106-words-n`
- allowed files: `02-lld-projects/live-comments/PROBLEM.md`
- goal: Currently 106 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in live-comments (106 words now)`

### AT-714: LLD: Deepen RUBRIC.md in live-comments (179 words now)

- id: AT-714
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-713
- branch: `agent-task/at-714-lld-deepen-rubric-md-in-live-comments-179-words-no`
- allowed files: `02-lld-projects/live-comments/RUBRIC.md`
- goal: Currently 179 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in live-comments (179 words now)`

### AT-715: LLD: Deepen DESIGN.md in logging-framework (320 words now)

- id: AT-715
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-307, AT-632
- branch: `agent-task/at-715-lld-deepen-design-md-in-logging-framework-320-word`
- allowed files: `02-lld-projects/logging-framework/DESIGN.md`
- goal: Currently 320 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in logging-framework (320 words now)`

### AT-716: LLD: Deepen PROBLEM.md in logging-framework (358 words now)

- id: AT-716
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-307, AT-632, AT-715
- branch: `agent-task/at-716-lld-deepen-problem-md-in-logging-framework-358-wor`
- allowed files: `02-lld-projects/logging-framework/PROBLEM.md`
- goal: Currently 358 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in logging-framework (358 words now)`

### AT-717: LLD: Deepen CODE-WALKTHROUGH.md in lru-cache (321 words now)

- id: AT-717
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-308, AT-632
- branch: `agent-task/at-717-lld-deepen-code-walkthrough-md-in-lru-cache-321-wo`
- allowed files: `02-lld-projects/lru-cache/CODE-WALKTHROUGH.md`
- goal: Currently 321 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in lru-cache (321 words now)`

### AT-718: LLD: Deepen DESIGN.md in market-alert-engine (193 words now)

- id: AT-718
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-309, AT-632
- branch: `agent-task/at-718-lld-deepen-design-md-in-market-alert-engine-193-wo`
- allowed files: `02-lld-projects/market-alert-engine/DESIGN.md`
- goal: Currently 193 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in market-alert-engine (193 words now)`

### AT-719: LLD: Deepen PITFALLS.md in market-alert-engine (275 words now)

- id: AT-719
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-718
- branch: `agent-task/at-719-lld-deepen-pitfalls-md-in-market-alert-engine-275`
- allowed files: `02-lld-projects/market-alert-engine/PITFALLS.md`
- goal: Currently 275 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in market-alert-engine (275 words now)`

### AT-720: LLD: Deepen PROBLEM.md in market-alert-engine (189 words now)

- id: AT-720
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-309, AT-632, AT-719
- branch: `agent-task/at-720-lld-deepen-problem-md-in-market-alert-engine-189-w`
- allowed files: `02-lld-projects/market-alert-engine/PROBLEM.md`
- goal: Currently 189 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in market-alert-engine (189 words now)`

### AT-721: LLD: Deepen APPROACH.md in meeting-room-scheduler (167 words now)

- id: AT-721
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-310, AT-632
- branch: `agent-task/at-721-lld-deepen-approach-md-in-meeting-room-scheduler-1`
- allowed files: `02-lld-projects/meeting-room-scheduler/APPROACH.md`
- goal: Currently 167 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in meeting-room-scheduler (167 words now)`

### AT-722: LLD: Deepen DESIGN.md in meeting-room-scheduler (201 words now)

- id: AT-722
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-721
- branch: `agent-task/at-722-lld-deepen-design-md-in-meeting-room-scheduler-201`
- allowed files: `02-lld-projects/meeting-room-scheduler/DESIGN.md`
- goal: Currently 201 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in meeting-room-scheduler (201 words now)`

### AT-723: LLD: Deepen PROBLEM.md in meeting-room-scheduler (290 words now)

- id: AT-723
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-310, AT-632, AT-722
- branch: `agent-task/at-723-lld-deepen-problem-md-in-meeting-room-scheduler-29`
- allowed files: `02-lld-projects/meeting-room-scheduler/PROBLEM.md`
- goal: Currently 290 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in meeting-room-scheduler (290 words now)`

### AT-724: LLD: Deepen DESIGN.md in message-queue (146 words now)

- id: AT-724
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-311, AT-632
- branch: `agent-task/at-724-lld-deepen-design-md-in-message-queue-146-words-no`
- allowed files: `02-lld-projects/message-queue/DESIGN.md`
- goal: Currently 146 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in message-queue (146 words now)`

### AT-725: LLD: Deepen PROBLEM.md in message-queue (265 words now)

- id: AT-725
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-311, AT-632, AT-724
- branch: `agent-task/at-725-lld-deepen-problem-md-in-message-queue-265-words-n`
- allowed files: `02-lld-projects/message-queue/PROBLEM.md`
- goal: Currently 265 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in message-queue (265 words now)`

### AT-726: LLD: Deepen APPROACH.md in movie-ticket-booking (286 words now)

- id: AT-726
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-312, AT-632
- branch: `agent-task/at-726-lld-deepen-approach-md-in-movie-ticket-booking-286`
- allowed files: `02-lld-projects/movie-ticket-booking/APPROACH.md`
- goal: Currently 286 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in movie-ticket-booking (286 words now)`

### AT-727: LLD: Deepen CODE-WALKTHROUGH.md in movie-ticket-booking (325 words now)

- id: AT-727
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-726
- branch: `agent-task/at-727-lld-deepen-code-walkthrough-md-in-movie-ticket-boo`
- allowed files: `02-lld-projects/movie-ticket-booking/CODE-WALKTHROUGH.md`
- goal: Currently 325 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in movie-ticket-booking (325 words now)`

### AT-728: LLD: Deepen FOLLOW-UPS.md in movie-ticket-booking (143 words now)

- id: AT-728
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-727
- branch: `agent-task/at-728-lld-deepen-follow-ups-md-in-movie-ticket-booking-1`
- allowed files: `02-lld-projects/movie-ticket-booking/FOLLOW-UPS.md`
- goal: Currently 143 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in movie-ticket-booking (143 words now)`

### AT-729: LLD: Deepen PITFALLS.md in movie-ticket-booking (125 words now)

- id: AT-729
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-728
- branch: `agent-task/at-729-lld-deepen-pitfalls-md-in-movie-ticket-booking-125`
- allowed files: `02-lld-projects/movie-ticket-booking/PITFALLS.md`
- goal: Currently 125 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in movie-ticket-booking (125 words now)`

### AT-730: LLD: Deepen RUBRIC.md in movie-ticket-booking (143 words now)

- id: AT-730
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-729
- branch: `agent-task/at-730-lld-deepen-rubric-md-in-movie-ticket-booking-143-w`
- allowed files: `02-lld-projects/movie-ticket-booking/RUBRIC.md`
- goal: Currently 143 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in movie-ticket-booking (143 words now)`

### AT-731: LLD: Deepen APPROACH.md in multi-policy-cache (342 words now)

- id: AT-731
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-474, AT-632
- branch: `agent-task/at-731-lld-deepen-approach-md-in-multi-policy-cache-342-w`
- allowed files: `02-lld-projects/multi-policy-cache/APPROACH.md`
- goal: Currently 342 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in multi-policy-cache (342 words now)`

### AT-732: LLD: Deepen CODE-WALKTHROUGH.md in multi-policy-cache (317 words now)

- id: AT-732
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-731
- branch: `agent-task/at-732-lld-deepen-code-walkthrough-md-in-multi-policy-cac`
- allowed files: `02-lld-projects/multi-policy-cache/CODE-WALKTHROUGH.md`
- goal: Currently 317 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in multi-policy-cache (317 words now)`

### AT-733: LLD: Deepen DESIGN.md in multi-policy-cache (279 words now)

- id: AT-733
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-313, AT-474, AT-632, AT-732
- branch: `agent-task/at-733-lld-deepen-design-md-in-multi-policy-cache-279-wor`
- allowed files: `02-lld-projects/multi-policy-cache/DESIGN.md`
- goal: Currently 279 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in multi-policy-cache (279 words now)`

### AT-734: LLD: Deepen PROBLEM.md in multi-policy-cache (303 words now)

- id: AT-734
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-313, AT-632, AT-733
- branch: `agent-task/at-734-lld-deepen-problem-md-in-multi-policy-cache-303-wo`
- allowed files: `02-lld-projects/multi-policy-cache/PROBLEM.md`
- goal: Currently 303 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in multi-policy-cache (303 words now)`

### AT-735: LLD: Deepen APPROACH.md in notification-service (171 words now)

- id: AT-735
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-314, AT-632
- branch: `agent-task/at-735-lld-deepen-approach-md-in-notification-service-171`
- allowed files: `02-lld-projects/notification-service/APPROACH.md`
- goal: Currently 171 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in notification-service (171 words now)`

### AT-736: LLD: Deepen DESIGN.md in notification-service (365 words now)

- id: AT-736
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-735
- branch: `agent-task/at-736-lld-deepen-design-md-in-notification-service-365-w`
- allowed files: `02-lld-projects/notification-service/DESIGN.md`
- goal: Currently 365 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in notification-service (365 words now)`

### AT-737: LLD: Deepen FOLLOW-UPS.md in notification-service (68 words now)

- id: AT-737
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-314, AT-632, AT-736
- branch: `agent-task/at-737-lld-deepen-follow-ups-md-in-notification-service-6`
- allowed files: `02-lld-projects/notification-service/FOLLOW-UPS.md`
- goal: Currently 68 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in notification-service (68 words now)`

### AT-738: LLD: Deepen PITFALLS.md in notification-service (75 words now)

- id: AT-738
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-737
- branch: `agent-task/at-738-lld-deepen-pitfalls-md-in-notification-service-75`
- allowed files: `02-lld-projects/notification-service/PITFALLS.md`
- goal: Currently 75 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in notification-service (75 words now)`

### AT-739: LLD: Deepen RUBRIC.md in notification-service (91 words now)

- id: AT-739
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-314, AT-632, AT-738
- branch: `agent-task/at-739-lld-deepen-rubric-md-in-notification-service-91-wo`
- allowed files: `02-lld-projects/notification-service/RUBRIC.md`
- goal: Currently 91 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in notification-service (91 words now)`

### AT-740: LLD: Deepen FOLLOW-UPS.md in online-auction (147 words now)

- id: AT-740
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-315, AT-632
- branch: `agent-task/at-740-lld-deepen-follow-ups-md-in-online-auction-147-wor`
- allowed files: `02-lld-projects/online-auction/FOLLOW-UPS.md`
- goal: Currently 147 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in online-auction (147 words now)`

### AT-741: LLD: Deepen PITFALLS.md in online-auction (181 words now)

- id: AT-741
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-740
- branch: `agent-task/at-741-lld-deepen-pitfalls-md-in-online-auction-181-words`
- allowed files: `02-lld-projects/online-auction/PITFALLS.md`
- goal: Currently 181 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in online-auction (181 words now)`

### AT-742: LLD: Deepen PROBLEM.md in online-auction (109 words now)

- id: AT-742
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-741
- branch: `agent-task/at-742-lld-deepen-problem-md-in-online-auction-109-words`
- allowed files: `02-lld-projects/online-auction/PROBLEM.md`
- goal: Currently 109 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in online-auction (109 words now)`

### AT-743: LLD: Deepen RUBRIC.md in online-auction (177 words now)

- id: AT-743
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-742
- branch: `agent-task/at-743-lld-deepen-rubric-md-in-online-auction-177-words-n`
- allowed files: `02-lld-projects/online-auction/RUBRIC.md`
- goal: Currently 177 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in online-auction (177 words now)`

### AT-744: LLD: Deepen APPROACH.md in online-code-judge (310 words now)

- id: AT-744
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-316, AT-632
- branch: `agent-task/at-744-lld-deepen-approach-md-in-online-code-judge-310-wo`
- allowed files: `02-lld-projects/online-code-judge/APPROACH.md`
- goal: Currently 310 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in online-code-judge (310 words now)`

### AT-745: LLD: Deepen CODE-WALKTHROUGH.md in online-code-judge (259 words now)

- id: AT-745
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-744
- branch: `agent-task/at-745-lld-deepen-code-walkthrough-md-in-online-code-judg`
- allowed files: `02-lld-projects/online-code-judge/CODE-WALKTHROUGH.md`
- goal: Currently 259 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in online-code-judge (259 words now)`

### AT-746: LLD: Deepen DESIGN.md in online-code-judge (192 words now)

- id: AT-746
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-316, AT-632, AT-745
- branch: `agent-task/at-746-lld-deepen-design-md-in-online-code-judge-192-word`
- allowed files: `02-lld-projects/online-code-judge/DESIGN.md`
- goal: Currently 192 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in online-code-judge (192 words now)`

### AT-747: LLD: Deepen PROBLEM.md in online-code-judge (294 words now)

- id: AT-747
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-316, AT-632, AT-746
- branch: `agent-task/at-747-lld-deepen-problem-md-in-online-code-judge-294-wor`
- allowed files: `02-lld-projects/online-code-judge/PROBLEM.md`
- goal: Currently 294 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in online-code-judge (294 words now)`

### AT-748: LLD: Deepen CODE-WALKTHROUGH.md in online-shopping-cart (252 words now)

- id: AT-748
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-276, AT-632
- branch: `agent-task/at-748-lld-deepen-code-walkthrough-md-in-online-shopping`
- allowed files: `02-lld-projects/online-shopping-cart/CODE-WALKTHROUGH.md`
- goal: Currently 252 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in online-shopping-cart (252 words now)`

### AT-749: LLD: Deepen FOLLOW-UPS.md in online-shopping-cart (154 words now)

- id: AT-749
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-748
- branch: `agent-task/at-749-lld-deepen-follow-ups-md-in-online-shopping-cart-1`
- allowed files: `02-lld-projects/online-shopping-cart/FOLLOW-UPS.md`
- goal: Currently 154 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in online-shopping-cart (154 words now)`

### AT-750: LLD: Deepen PITFALLS.md in online-shopping-cart (184 words now)

- id: AT-750
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-749
- branch: `agent-task/at-750-lld-deepen-pitfalls-md-in-online-shopping-cart-184`
- allowed files: `02-lld-projects/online-shopping-cart/PITFALLS.md`
- goal: Currently 184 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in online-shopping-cart (184 words now)`

### AT-751: LLD: Deepen RUBRIC.md in online-shopping-cart (189 words now)

- id: AT-751
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-750
- branch: `agent-task/at-751-lld-deepen-rubric-md-in-online-shopping-cart-189-w`
- allowed files: `02-lld-projects/online-shopping-cart/RUBRIC.md`
- goal: Currently 189 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in online-shopping-cart (189 words now)`

### AT-752: LLD: Deepen FOLLOW-UPS.md in parking-lot (302 words now)

- id: AT-752
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-317, AT-475, AT-632
- branch: `agent-task/at-752-lld-deepen-follow-ups-md-in-parking-lot-302-words`
- allowed files: `02-lld-projects/parking-lot/FOLLOW-UPS.md`
- goal: Currently 302 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in parking-lot (302 words now)`

### AT-753: LLD: Deepen PITFALLS.md in parking-lot (340 words now)

- id: AT-753
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-752
- branch: `agent-task/at-753-lld-deepen-pitfalls-md-in-parking-lot-340-words-no`
- allowed files: `02-lld-projects/parking-lot/PITFALLS.md`
- goal: Currently 340 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in parking-lot (340 words now)`

### AT-754: LLD: Deepen RUBRIC.md in parking-lot (352 words now)

- id: AT-754
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-317, AT-632, AT-753
- branch: `agent-task/at-754-lld-deepen-rubric-md-in-parking-lot-352-words-now`
- allowed files: `02-lld-projects/parking-lot/RUBRIC.md`
- goal: Currently 352 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in parking-lot (352 words now)`

### AT-755: LLD: Deepen DESIGN.md in payment-gateway-router (215 words now)

- id: AT-755
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-318, AT-632
- branch: `agent-task/at-755-lld-deepen-design-md-in-payment-gateway-router-215`
- allowed files: `02-lld-projects/payment-gateway-router/DESIGN.md`
- goal: Currently 215 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in payment-gateway-router (215 words now)`

### AT-756: LLD: Deepen FOLLOW-UPS.md in payment-system (152 words now)

- id: AT-756
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-319, AT-632
- branch: `agent-task/at-756-lld-deepen-follow-ups-md-in-payment-system-152-wor`
- allowed files: `02-lld-projects/payment-system/FOLLOW-UPS.md`
- goal: Currently 152 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in payment-system (152 words now)`

### AT-757: LLD: Deepen PITFALLS.md in payment-system (160 words now)

- id: AT-757
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-756
- branch: `agent-task/at-757-lld-deepen-pitfalls-md-in-payment-system-160-words`
- allowed files: `02-lld-projects/payment-system/PITFALLS.md`
- goal: Currently 160 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in payment-system (160 words now)`

### AT-758: LLD: Deepen PROBLEM.md in payment-system (127 words now)

- id: AT-758
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-319, AT-632, AT-757
- branch: `agent-task/at-758-lld-deepen-problem-md-in-payment-system-127-words`
- allowed files: `02-lld-projects/payment-system/PROBLEM.md`
- goal: Currently 127 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in payment-system (127 words now)`

### AT-759: LLD: Deepen RUBRIC.md in payment-system (179 words now)

- id: AT-759
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-758
- branch: `agent-task/at-759-lld-deepen-rubric-md-in-payment-system-179-words-n`
- allowed files: `02-lld-projects/payment-system/RUBRIC.md`
- goal: Currently 179 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in payment-system (179 words now)`

### AT-760: LLD: Deepen FOLLOW-UPS.md in price-tracking-service (150 words now)

- id: AT-760
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-320, AT-632
- branch: `agent-task/at-760-lld-deepen-follow-ups-md-in-price-tracking-service`
- allowed files: `02-lld-projects/price-tracking-service/FOLLOW-UPS.md`
- goal: Currently 150 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in price-tracking-service (150 words now)`

### AT-761: LLD: Deepen PITFALLS.md in price-tracking-service (169 words now)

- id: AT-761
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-760
- branch: `agent-task/at-761-lld-deepen-pitfalls-md-in-price-tracking-service-1`
- allowed files: `02-lld-projects/price-tracking-service/PITFALLS.md`
- goal: Currently 169 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in price-tracking-service (169 words now)`

### AT-762: LLD: Deepen PROBLEM.md in price-tracking-service (109 words now)

- id: AT-762
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-761
- branch: `agent-task/at-762-lld-deepen-problem-md-in-price-tracking-service-10`
- allowed files: `02-lld-projects/price-tracking-service/PROBLEM.md`
- goal: Currently 109 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in price-tracking-service (109 words now)`

### AT-763: LLD: Deepen RUBRIC.md in price-tracking-service (180 words now)

- id: AT-763
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-762
- branch: `agent-task/at-763-lld-deepen-rubric-md-in-price-tracking-service-180`
- allowed files: `02-lld-projects/price-tracking-service/RUBRIC.md`
- goal: Currently 180 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in price-tracking-service (180 words now)`

### AT-764: LLD: Deepen APPROACH.md in rate-limiter (266 words now)

- id: AT-764
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-321, AT-632
- branch: `agent-task/at-764-lld-deepen-approach-md-in-rate-limiter-266-words-n`
- allowed files: `02-lld-projects/rate-limiter/APPROACH.md`
- goal: Currently 266 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in rate-limiter (266 words now)`

### AT-765: LLD: Deepen CODE-WALKTHROUGH.md in rate-limiter (356 words now)

- id: AT-765
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-764
- branch: `agent-task/at-765-lld-deepen-code-walkthrough-md-in-rate-limiter-356`
- allowed files: `02-lld-projects/rate-limiter/CODE-WALKTHROUGH.md`
- goal: Currently 356 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in rate-limiter (356 words now)`

### AT-766: LLD: Deepen FOLLOW-UPS.md in rate-limiter (148 words now)

- id: AT-766
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-765
- branch: `agent-task/at-766-lld-deepen-follow-ups-md-in-rate-limiter-148-words`
- allowed files: `02-lld-projects/rate-limiter/FOLLOW-UPS.md`
- goal: Currently 148 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in rate-limiter (148 words now)`

### AT-767: LLD: Deepen PITFALLS.md in rate-limiter (124 words now)

- id: AT-767
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-766
- branch: `agent-task/at-767-lld-deepen-pitfalls-md-in-rate-limiter-124-words-n`
- allowed files: `02-lld-projects/rate-limiter/PITFALLS.md`
- goal: Currently 124 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in rate-limiter (124 words now)`

### AT-768: LLD: Deepen PROBLEM.md in rate-limiter (355 words now)

- id: AT-768
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-321, AT-632, AT-767
- branch: `agent-task/at-768-lld-deepen-problem-md-in-rate-limiter-355-words-no`
- allowed files: `02-lld-projects/rate-limiter/PROBLEM.md`
- goal: Currently 355 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in rate-limiter (355 words now)`

### AT-769: LLD: Deepen RUBRIC.md in rate-limiter (140 words now)

- id: AT-769
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-768
- branch: `agent-task/at-769-lld-deepen-rubric-md-in-rate-limiter-140-words-now`
- allowed files: `02-lld-projects/rate-limiter/RUBRIC.md`
- goal: Currently 140 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in rate-limiter (140 words now)`

### AT-770: LLD: Deepen APPROACH.md in restaurant-management (273 words now)

- id: AT-770
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-276, AT-632
- branch: `agent-task/at-770-lld-deepen-approach-md-in-restaurant-management-27`
- allowed files: `02-lld-projects/restaurant-management/APPROACH.md`
- goal: Currently 273 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in restaurant-management (273 words now)`

### AT-771: LLD: Deepen CODE-WALKTHROUGH.md in restaurant-management (234 words now)

- id: AT-771
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-770
- branch: `agent-task/at-771-lld-deepen-code-walkthrough-md-in-restaurant-manag`
- allowed files: `02-lld-projects/restaurant-management/CODE-WALKTHROUGH.md`
- goal: Currently 234 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in restaurant-management (234 words now)`

### AT-772: LLD: Deepen FOLLOW-UPS.md in restaurant-management (152 words now)

- id: AT-772
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-771
- branch: `agent-task/at-772-lld-deepen-follow-ups-md-in-restaurant-management`
- allowed files: `02-lld-projects/restaurant-management/FOLLOW-UPS.md`
- goal: Currently 152 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in restaurant-management (152 words now)`

### AT-773: LLD: Deepen PITFALLS.md in restaurant-management (194 words now)

- id: AT-773
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-772
- branch: `agent-task/at-773-lld-deepen-pitfalls-md-in-restaurant-management-19`
- allowed files: `02-lld-projects/restaurant-management/PITFALLS.md`
- goal: Currently 194 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in restaurant-management (194 words now)`

### AT-774: LLD: Deepen PROBLEM.md in restaurant-management (298 words now)

- id: AT-774
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-773
- branch: `agent-task/at-774-lld-deepen-problem-md-in-restaurant-management-298`
- allowed files: `02-lld-projects/restaurant-management/PROBLEM.md`
- goal: Currently 298 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in restaurant-management (298 words now)`

### AT-775: LLD: Deepen RUBRIC.md in restaurant-management (212 words now)

- id: AT-775
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-774
- branch: `agent-task/at-775-lld-deepen-rubric-md-in-restaurant-management-212`
- allowed files: `02-lld-projects/restaurant-management/RUBRIC.md`
- goal: Currently 212 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in restaurant-management (212 words now)`

### AT-776: LLD: Deepen CODE-WALKTHROUGH.md in ride-sharing-system (261 words now)

- id: AT-776
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-322, AT-632
- branch: `agent-task/at-776-lld-deepen-code-walkthrough-md-in-ride-sharing-sys`
- allowed files: `02-lld-projects/ride-sharing-system/CODE-WALKTHROUGH.md`
- goal: Currently 261 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in ride-sharing-system (261 words now)`

### AT-777: LLD: Deepen CODE-WALKTHROUGH.md in rideshare-matching-engine (361 words now)

- id: AT-777
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-476, AT-632
- branch: `agent-task/at-777-lld-deepen-code-walkthrough-md-in-rideshare-matchi`
- allowed files: `02-lld-projects/rideshare-matching-engine/CODE-WALKTHROUGH.md`
- goal: Currently 361 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in rideshare-matching-engine (361 words now`

### AT-778: LLD: Deepen DESIGN.md in rideshare-matching-engine (388 words now)

- id: AT-778
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-323, AT-476, AT-632, AT-777
- branch: `agent-task/at-778-lld-deepen-design-md-in-rideshare-matching-engine`
- allowed files: `02-lld-projects/rideshare-matching-engine/DESIGN.md`
- goal: Currently 388 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in rideshare-matching-engine (388 words now)`

### AT-779: LLD: Deepen CODE-WALKTHROUGH.md in snake-and-ladder (253 words now)

- id: AT-779
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-276, AT-632
- branch: `agent-task/at-779-lld-deepen-code-walkthrough-md-in-snake-and-ladder`
- allowed files: `02-lld-projects/snake-and-ladder/CODE-WALKTHROUGH.md`
- goal: Currently 253 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in snake-and-ladder (253 words now)`

### AT-780: LLD: Deepen FOLLOW-UPS.md in snake-and-ladder (154 words now)

- id: AT-780
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-779
- branch: `agent-task/at-780-lld-deepen-follow-ups-md-in-snake-and-ladder-154-w`
- allowed files: `02-lld-projects/snake-and-ladder/FOLLOW-UPS.md`
- goal: Currently 154 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in snake-and-ladder (154 words now)`

### AT-781: LLD: Deepen PITFALLS.md in snake-and-ladder (185 words now)

- id: AT-781
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-780
- branch: `agent-task/at-781-lld-deepen-pitfalls-md-in-snake-and-ladder-185-wor`
- allowed files: `02-lld-projects/snake-and-ladder/PITFALLS.md`
- goal: Currently 185 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in snake-and-ladder (185 words now)`

### AT-782: LLD: Deepen RUBRIC.md in snake-and-ladder (202 words now)

- id: AT-782
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-781
- branch: `agent-task/at-782-lld-deepen-rubric-md-in-snake-and-ladder-202-words`
- allowed files: `02-lld-projects/snake-and-ladder/RUBRIC.md`
- goal: Currently 202 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in snake-and-ladder (202 words now)`

### AT-783: LLD: Deepen APPROACH.md in social-post-search (392 words now)

- id: AT-783
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-324, AT-632
- branch: `agent-task/at-783-lld-deepen-approach-md-in-social-post-search-392-w`
- allowed files: `02-lld-projects/social-post-search/APPROACH.md`
- goal: Currently 392 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in social-post-search (392 words now)`

### AT-784: LLD: Deepen FOLLOW-UPS.md in social-post-search (125 words now)

- id: AT-784
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-783
- branch: `agent-task/at-784-lld-deepen-follow-ups-md-in-social-post-search-125`
- allowed files: `02-lld-projects/social-post-search/FOLLOW-UPS.md`
- goal: Currently 125 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in social-post-search (125 words now)`

### AT-785: LLD: Deepen PITFALLS.md in social-post-search (142 words now)

- id: AT-785
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-784
- branch: `agent-task/at-785-lld-deepen-pitfalls-md-in-social-post-search-142-w`
- allowed files: `02-lld-projects/social-post-search/PITFALLS.md`
- goal: Currently 142 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in social-post-search (142 words now)`

### AT-786: LLD: Deepen PROBLEM.md in social-post-search (108 words now)

- id: AT-786
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-785
- branch: `agent-task/at-786-lld-deepen-problem-md-in-social-post-search-108-wo`
- allowed files: `02-lld-projects/social-post-search/PROBLEM.md`
- goal: Currently 108 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in social-post-search (108 words now)`

### AT-787: LLD: Deepen RUBRIC.md in social-post-search (177 words now)

- id: AT-787
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-786
- branch: `agent-task/at-787-lld-deepen-rubric-md-in-social-post-search-177-wor`
- allowed files: `02-lld-projects/social-post-search/RUBRIC.md`
- goal: Currently 177 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in social-post-search (177 words now)`

### AT-788: LLD: Deepen FOLLOW-UPS.md in splitwise (143 words now)

- id: AT-788
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-276, AT-632
- branch: `agent-task/at-788-lld-deepen-follow-ups-md-in-splitwise-143-words-no`
- allowed files: `02-lld-projects/splitwise/FOLLOW-UPS.md`
- goal: Currently 143 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in splitwise (143 words now)`

### AT-789: LLD: Deepen PITFALLS.md in splitwise (175 words now)

- id: AT-789
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-788
- branch: `agent-task/at-789-lld-deepen-pitfalls-md-in-splitwise-175-words-now`
- allowed files: `02-lld-projects/splitwise/PITFALLS.md`
- goal: Currently 175 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in splitwise (175 words now)`

### AT-790: LLD: Deepen RUBRIC.md in splitwise (179 words now)

- id: AT-790
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-789
- branch: `agent-task/at-790-lld-deepen-rubric-md-in-splitwise-179-words-now`
- allowed files: `02-lld-projects/splitwise/RUBRIC.md`
- goal: Currently 179 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in splitwise (179 words now)`

### AT-791: LLD: Deepen APPROACH.md in stack-overflow (315 words now)

- id: AT-791
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-276, AT-632
- branch: `agent-task/at-791-lld-deepen-approach-md-in-stack-overflow-315-words`
- allowed files: `02-lld-projects/stack-overflow/APPROACH.md`
- goal: Currently 315 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in stack-overflow (315 words now)`

### AT-792: LLD: Deepen CODE-WALKTHROUGH.md in stack-overflow (237 words now)

- id: AT-792
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-791
- branch: `agent-task/at-792-lld-deepen-code-walkthrough-md-in-stack-overflow-2`
- allowed files: `02-lld-projects/stack-overflow/CODE-WALKTHROUGH.md`
- goal: Currently 237 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in stack-overflow (237 words now)`

### AT-793: LLD: Deepen FOLLOW-UPS.md in stack-overflow (151 words now)

- id: AT-793
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-792
- branch: `agent-task/at-793-lld-deepen-follow-ups-md-in-stack-overflow-151-wor`
- allowed files: `02-lld-projects/stack-overflow/FOLLOW-UPS.md`
- goal: Currently 151 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in stack-overflow (151 words now)`

### AT-794: LLD: Deepen PITFALLS.md in stack-overflow (181 words now)

- id: AT-794
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-793
- branch: `agent-task/at-794-lld-deepen-pitfalls-md-in-stack-overflow-181-words`
- allowed files: `02-lld-projects/stack-overflow/PITFALLS.md`
- goal: Currently 181 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in stack-overflow (181 words now)`

### AT-795: LLD: Deepen PROBLEM.md in stack-overflow (359 words now)

- id: AT-795
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-794
- branch: `agent-task/at-795-lld-deepen-problem-md-in-stack-overflow-359-words`
- allowed files: `02-lld-projects/stack-overflow/PROBLEM.md`
- goal: Currently 359 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in stack-overflow (359 words now)`

### AT-796: LLD: Deepen RUBRIC.md in stack-overflow (203 words now)

- id: AT-796
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-795
- branch: `agent-task/at-796-lld-deepen-rubric-md-in-stack-overflow-203-words-n`
- allowed files: `02-lld-projects/stack-overflow/RUBRIC.md`
- goal: Currently 203 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in stack-overflow (203 words now)`

### AT-797: LLD: Deepen DESIGN.md in task-planner (231 words now)

- id: AT-797
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-325, AT-632
- branch: `agent-task/at-797-lld-deepen-design-md-in-task-planner-231-words-now`
- allowed files: `02-lld-projects/task-planner/DESIGN.md`
- goal: Currently 231 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in task-planner (231 words now)`

### AT-798: LLD: Deepen PROBLEM.md in task-planner (214 words now)

- id: AT-798
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-325, AT-632, AT-797
- branch: `agent-task/at-798-lld-deepen-problem-md-in-task-planner-214-words-no`
- allowed files: `02-lld-projects/task-planner/PROBLEM.md`
- goal: Currently 214 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in task-planner (214 words now)`

### AT-799: LLD: Deepen APPROACH.md in text-editor (341 words now)

- id: AT-799
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-326, AT-632
- branch: `agent-task/at-799-lld-deepen-approach-md-in-text-editor-341-words-no`
- allowed files: `02-lld-projects/text-editor/APPROACH.md`
- goal: Currently 341 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in text-editor (341 words now)`

### AT-800: LLD: Deepen DESIGN.md in text-editor (265 words now)

- id: AT-800
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-326, AT-632, AT-799
- branch: `agent-task/at-800-lld-deepen-design-md-in-text-editor-265-words-now`
- allowed files: `02-lld-projects/text-editor/DESIGN.md`
- goal: Currently 265 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in text-editor (265 words now)`

### AT-801: LLD: Deepen PITFALLS.md in text-editor (290 words now)

- id: AT-801
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-800
- branch: `agent-task/at-801-lld-deepen-pitfalls-md-in-text-editor-290-words-no`
- allowed files: `02-lld-projects/text-editor/PITFALLS.md`
- goal: Currently 290 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in text-editor (290 words now)`

### AT-802: LLD: Deepen PROBLEM.md in text-editor (320 words now)

- id: AT-802
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-326, AT-632, AT-801
- branch: `agent-task/at-802-lld-deepen-problem-md-in-text-editor-320-words-now`
- allowed files: `02-lld-projects/text-editor/PROBLEM.md`
- goal: Currently 320 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in text-editor (320 words now)`

### AT-803: LLD: Deepen FOLLOW-UPS.md in tic-tac-toe (156 words now)

- id: AT-803
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-327, AT-632
- branch: `agent-task/at-803-lld-deepen-follow-ups-md-in-tic-tac-toe-156-words`
- allowed files: `02-lld-projects/tic-tac-toe/FOLLOW-UPS.md`
- goal: Currently 156 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in tic-tac-toe (156 words now)`

### AT-804: LLD: Deepen PITFALLS.md in tic-tac-toe (192 words now)

- id: AT-804
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-803
- branch: `agent-task/at-804-lld-deepen-pitfalls-md-in-tic-tac-toe-192-words-no`
- allowed files: `02-lld-projects/tic-tac-toe/PITFALLS.md`
- goal: Currently 192 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in tic-tac-toe (192 words now)`

### AT-805: LLD: Deepen RUBRIC.md in tic-tac-toe (187 words now)

- id: AT-805
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-804
- branch: `agent-task/at-805-lld-deepen-rubric-md-in-tic-tac-toe-187-words-now`
- allowed files: `02-lld-projects/tic-tac-toe/RUBRIC.md`
- goal: Currently 187 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in tic-tac-toe (187 words now)`

### AT-806: LLD: Deepen APPROACH.md in unix-vfs (263 words now)

- id: AT-806
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-477, AT-632
- branch: `agent-task/at-806-lld-deepen-approach-md-in-unix-vfs-263-words-now`
- allowed files: `02-lld-projects/unix-vfs/APPROACH.md`
- goal: Currently 263 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen APPROACH.md in unix-vfs (263 words now)`

### AT-807: LLD: Deepen CODE-WALKTHROUGH.md in unix-vfs (359 words now)

- id: AT-807
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-806
- branch: `agent-task/at-807-lld-deepen-code-walkthrough-md-in-unix-vfs-359-wor`
- allowed files: `02-lld-projects/unix-vfs/CODE-WALKTHROUGH.md`
- goal: Currently 359 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in unix-vfs (359 words now)`

### AT-808: LLD: Deepen CODE-WALKTHROUGH.md in vending-machine (396 words now)

- id: AT-808
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-276, AT-632
- branch: `agent-task/at-808-lld-deepen-code-walkthrough-md-in-vending-machine`
- allowed files: `02-lld-projects/vending-machine/CODE-WALKTHROUGH.md`
- goal: Currently 396 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen CODE-WALKTHROUGH.md in vending-machine (396 words now)`

### AT-809: LLD: Deepen FOLLOW-UPS.md in vending-machine (139 words now)

- id: AT-809
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-808
- branch: `agent-task/at-809-lld-deepen-follow-ups-md-in-vending-machine-139-wo`
- allowed files: `02-lld-projects/vending-machine/FOLLOW-UPS.md`
- goal: Currently 139 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in vending-machine (139 words now)`

### AT-810: LLD: Deepen PITFALLS.md in vending-machine (152 words now)

- id: AT-810
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-809
- branch: `agent-task/at-810-lld-deepen-pitfalls-md-in-vending-machine-152-word`
- allowed files: `02-lld-projects/vending-machine/PITFALLS.md`
- goal: Currently 152 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in vending-machine (152 words now)`

### AT-811: LLD: Deepen RUBRIC.md in vending-machine (169 words now)

- id: AT-811
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-810
- branch: `agent-task/at-811-lld-deepen-rubric-md-in-vending-machine-169-words`
- allowed files: `02-lld-projects/vending-machine/RUBRIC.md`
- goal: Currently 169 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in vending-machine (169 words now)`

### AT-812: LLD: Deepen FOLLOW-UPS.md in web-crawler (143 words now)

- id: AT-812
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-329, AT-632
- branch: `agent-task/at-812-lld-deepen-follow-ups-md-in-web-crawler-143-words`
- allowed files: `02-lld-projects/web-crawler/FOLLOW-UPS.md`
- goal: Currently 143 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in web-crawler (143 words now)`

### AT-813: LLD: Deepen PITFALLS.md in web-crawler (154 words now)

- id: AT-813
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-812
- branch: `agent-task/at-813-lld-deepen-pitfalls-md-in-web-crawler-154-words-no`
- allowed files: `02-lld-projects/web-crawler/PITFALLS.md`
- goal: Currently 154 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in web-crawler (154 words now)`

### AT-814: LLD: Deepen PROBLEM.md in web-crawler (138 words now)

- id: AT-814
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-329, AT-632, AT-813
- branch: `agent-task/at-814-lld-deepen-problem-md-in-web-crawler-138-words-now`
- allowed files: `02-lld-projects/web-crawler/PROBLEM.md`
- goal: Currently 138 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in web-crawler (138 words now)`

### AT-815: LLD: Deepen RUBRIC.md in web-crawler (184 words now)

- id: AT-815
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-814
- branch: `agent-task/at-815-lld-deepen-rubric-md-in-web-crawler-184-words-now`
- allowed files: `02-lld-projects/web-crawler/RUBRIC.md`
- goal: Currently 184 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in web-crawler (184 words now)`

### AT-816: LLD: Deepen DESIGN.md in webhook-dispatcher (191 words now)

- id: AT-816
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-330, AT-478, AT-632
- branch: `agent-task/at-816-lld-deepen-design-md-in-webhook-dispatcher-191-wor`
- allowed files: `02-lld-projects/webhook-dispatcher/DESIGN.md`
- goal: Currently 191 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen DESIGN.md in webhook-dispatcher (191 words now)`

### AT-817: LLD: Deepen FOLLOW-UPS.md in youtube-top-k (133 words now)

- id: AT-817
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-331, AT-632
- branch: `agent-task/at-817-lld-deepen-follow-ups-md-in-youtube-top-k-133-word`
- allowed files: `02-lld-projects/youtube-top-k/FOLLOW-UPS.md`
- goal: Currently 133 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen FOLLOW-UPS.md in youtube-top-k (133 words now)`

### AT-818: LLD: Deepen PITFALLS.md in youtube-top-k (141 words now)

- id: AT-818
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-817
- branch: `agent-task/at-818-lld-deepen-pitfalls-md-in-youtube-top-k-141-words`
- allowed files: `02-lld-projects/youtube-top-k/PITFALLS.md`
- goal: Currently 141 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PITFALLS.md in youtube-top-k (141 words now)`

### AT-819: LLD: Deepen PROBLEM.md in youtube-top-k (106 words now)

- id: AT-819
- status: PLANNED
- type: docs | wave: W3 | size: L
- depends_on: AT-632, AT-818
- branch: `agent-task/at-819-lld-deepen-problem-md-in-youtube-top-k-106-words-n`
- allowed files: `02-lld-projects/youtube-top-k/PROBLEM.md`
- goal: Currently 106 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen PROBLEM.md in youtube-top-k (106 words now)`

### AT-820: LLD: Deepen RUBRIC.md in youtube-top-k (180 words now)

- id: AT-820
- status: PLANNED
- type: docs | wave: W3 | size: M
- depends_on: AT-632, AT-819
- branch: `agent-task/at-820-lld-deepen-rubric-md-in-youtube-top-k-180-words-no`
- allowed files: `02-lld-projects/youtube-top-k/RUBRIC.md`
- goal: Currently 180 words. Review against the section template, then fill actual omissions toward 400 useful words: worked example, trade-offs and edge cases relevant to this document type. Problem statements specify inputs and constraints; rubrics specify scoring anchors, and walkthroughs cite real symbols. Never pad to a count; a justified short document is acceptable.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass; wc -w shows >= 400
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deepen RUBRIC.md in youtube-top-k (180 words now)`
