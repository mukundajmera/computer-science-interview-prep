# W5: Practice assets (flashcards)

50 tasks, first ID AT-1737, last ID AT-1786 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-1737: Add answer key for deck ai-coding-interview.md

- id: AT-1737
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1737-add-answer-key-for-deck-ai-coding-interview-md`
- allowed files: `resources/flashcard-answer-keys/ai-coding-interview/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck ai-coding-interview.md`

### AT-1738: Deck ai-coding-interview: raise to 60 cards with tags (12 detected)

- id: AT-1738
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1737
- branch: `agent-task/at-1738-deck-ai-coding-interview-raise-to-60-cards-with-ta`
- allowed files: `flashcards/ai-coding-interview.md`; `resources/flashcard-answer-keys/ai-coding-interview/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck ai-coding-interview: raise to 60 cards with tags (12 detected)`

### AT-1739: Add answer key for deck ai-coding-interviews.md

- id: AT-1739
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1739-add-answer-key-for-deck-ai-coding-interviews-md`
- allowed files: `resources/flashcard-answer-keys/ai-coding-interviews/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck ai-coding-interviews.md`

### AT-1740: Deck ai-coding-interviews: raise to 60 cards with tags (36 detected)

- id: AT-1740
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1739
- branch: `agent-task/at-1740-deck-ai-coding-interviews-raise-to-60-cards-with-t`
- allowed files: `flashcards/ai-coding-interviews.md`; `resources/flashcard-answer-keys/ai-coding-interviews/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck ai-coding-interviews: raise to 60 cards with tags (36 detected)`

### AT-1741: Add answer key for deck INSTRUCTIONS.md

- id: AT-1741
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1741-add-answer-key-for-deck-instructions-md`
- allowed files: `resources/flashcard-answer-keys/INSTRUCTIONS/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck INSTRUCTIONS.md`

### AT-1742: Deck INSTRUCTIONS: raise to 60 cards with tags (0 detected)

- id: AT-1742
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1741
- branch: `agent-task/at-1742-deck-instructions-raise-to-60-cards-with-tags-0-de`
- allowed files: `flashcards/anki-export/INSTRUCTIONS.md`; `resources/flashcard-answer-keys/INSTRUCTIONS/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck INSTRUCTIONS: raise to 60 cards with tags (0 detected)`

### AT-1743: Add answer key for deck applied-ml-system-design.md

- id: AT-1743
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1743-add-answer-key-for-deck-applied-ml-system-design-m`
- allowed files: `resources/flashcard-answer-keys/applied-ml-system-design/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck applied-ml-system-design.md`

### AT-1744: Deck applied-ml-system-design: raise to 60 cards with tags (40 detected)

- id: AT-1744
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1743
- branch: `agent-task/at-1744-deck-applied-ml-system-design-raise-to-60-cards-wi`
- allowed files: `flashcards/applied-ml-system-design.md`; `resources/flashcard-answer-keys/applied-ml-system-design/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck applied-ml-system-design: raise to 60 cards with tags (40 detecte`

### AT-1745: Add answer key for deck backtracking.md

- id: AT-1745
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1745-add-answer-key-for-deck-backtracking-md`
- allowed files: `resources/flashcard-answer-keys/backtracking/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck backtracking.md`

### AT-1746: Deck backtracking: raise to 60 cards with tags (20 detected)

- id: AT-1746
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1745
- branch: `agent-task/at-1746-deck-backtracking-raise-to-60-cards-with-tags-20-d`
- allowed files: `flashcards/backtracking.md`; `resources/flashcard-answer-keys/backtracking/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck backtracking: raise to 60 cards with tags (20 detected)`

### AT-1747: Add answer key for deck behavioral-interviews.md

- id: AT-1747
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1747-add-answer-key-for-deck-behavioral-interviews-md`
- allowed files: `resources/flashcard-answer-keys/behavioral-interviews/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck behavioral-interviews.md`

### AT-1748: Add answer key for deck bfs-dfs.md

- id: AT-1748
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1748-add-answer-key-for-deck-bfs-dfs-md`
- allowed files: `resources/flashcard-answer-keys/bfs-dfs/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck bfs-dfs.md`

### AT-1749: Deck bfs-dfs: raise to 60 cards with tags (20 detected)

- id: AT-1749
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1748
- branch: `agent-task/at-1749-deck-bfs-dfs-raise-to-60-cards-with-tags-20-detect`
- allowed files: `flashcards/bfs-dfs.md`; `resources/flashcard-answer-keys/bfs-dfs/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck bfs-dfs: raise to 60 cards with tags (20 detected)`

### AT-1750: Add answer key for deck binary-search.md

- id: AT-1750
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1750-add-answer-key-for-deck-binary-search-md`
- allowed files: `resources/flashcard-answer-keys/binary-search/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck binary-search.md`

### AT-1751: Deck binary-search: raise to 60 cards with tags (20 detected)

- id: AT-1751
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1750
- branch: `agent-task/at-1751-deck-binary-search-raise-to-60-cards-with-tags-20`
- allowed files: `flashcards/binary-search.md`; `resources/flashcard-answer-keys/binary-search/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck binary-search: raise to 60 cards with tags (20 detected)`

### AT-1752: Add answer key for deck database-internals.md

- id: AT-1752
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1752-add-answer-key-for-deck-database-internals-md`
- allowed files: `resources/flashcard-answer-keys/database-internals/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck database-internals.md`

### AT-1753: Deck database-internals: raise to 60 cards with tags (40 detected)

- id: AT-1753
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1752
- branch: `agent-task/at-1753-deck-database-internals-raise-to-60-cards-with-tag`
- allowed files: `flashcards/database-internals.md`; `resources/flashcard-answer-keys/database-internals/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck database-internals: raise to 60 cards with tags (40 detected)`

### AT-1754: Add answer key for deck design-patterns.md

- id: AT-1754
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1754-add-answer-key-for-deck-design-patterns-md`
- allowed files: `resources/flashcard-answer-keys/design-patterns/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck design-patterns.md`

### AT-1755: Deck design-patterns: raise to 60 cards with tags (50 detected)

- id: AT-1755
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1754
- branch: `agent-task/at-1755-deck-design-patterns-raise-to-60-cards-with-tags-5`
- allowed files: `flashcards/design-patterns.md`; `resources/flashcard-answer-keys/design-patterns/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck design-patterns: raise to 60 cards with tags (50 detected)`

### AT-1756: Add answer key for deck distributed-storage-consensus.md

- id: AT-1756
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1756-add-answer-key-for-deck-distributed-storage-consen`
- allowed files: `resources/flashcard-answer-keys/distributed-storage-consensus/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck distributed-storage-consensus.md`

### AT-1757: Deck distributed-storage-consensus: raise to 60 cards with tags (40 detected)

- id: AT-1757
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1756
- branch: `agent-task/at-1757-deck-distributed-storage-consensus-raise-to-60-car`
- allowed files: `flashcards/distributed-storage-consensus.md`; `resources/flashcard-answer-keys/distributed-storage-consensus/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck distributed-storage-consensus: raise to 60 cards with tags (40 de`

### AT-1758: Add answer key for deck distributed-systems-core.md

- id: AT-1758
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1758-add-answer-key-for-deck-distributed-systems-core-m`
- allowed files: `resources/flashcard-answer-keys/distributed-systems-core/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck distributed-systems-core.md`

### AT-1759: Add answer key for deck dynamic-programming.md

- id: AT-1759
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1759-add-answer-key-for-deck-dynamic-programming-md`
- allowed files: `resources/flashcard-answer-keys/dynamic-programming/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck dynamic-programming.md`

### AT-1760: Deck dynamic-programming: raise to 60 cards with tags (20 detected)

- id: AT-1760
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1759
- branch: `agent-task/at-1760-deck-dynamic-programming-raise-to-60-cards-with-ta`
- allowed files: `flashcards/dynamic-programming.md`; `resources/flashcard-answer-keys/dynamic-programming/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck dynamic-programming: raise to 60 cards with tags (20 detected)`

### AT-1761: Add answer key for deck genai-inference-serving.md

- id: AT-1761
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1761-add-answer-key-for-deck-genai-inference-serving-md`
- allowed files: `resources/flashcard-answer-keys/genai-inference-serving/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck genai-inference-serving.md`

### AT-1762: Deck genai-inference-serving: raise to 60 cards with tags (40 detected)

- id: AT-1762
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1761
- branch: `agent-task/at-1762-deck-genai-inference-serving-raise-to-60-cards-wit`
- allowed files: `flashcards/genai-inference-serving.md`; `resources/flashcard-answer-keys/genai-inference-serving/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck genai-inference-serving: raise to 60 cards with tags (40 detected`

### AT-1763: Add answer key for deck genai-rag-and-vectors.md

- id: AT-1763
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1763-add-answer-key-for-deck-genai-rag-and-vectors-md`
- allowed files: `resources/flashcard-answer-keys/genai-rag-and-vectors/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck genai-rag-and-vectors.md`

### AT-1764: Deck genai-rag-and-vectors: raise to 60 cards with tags (40 detected)

- id: AT-1764
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1763
- branch: `agent-task/at-1764-deck-genai-rag-and-vectors-raise-to-60-cards-with`
- allowed files: `flashcards/genai-rag-and-vectors.md`; `resources/flashcard-answer-keys/genai-rag-and-vectors/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck genai-rag-and-vectors: raise to 60 cards with tags (40 detected)`

### AT-1765: Add answer key for deck genai-system-design.md

- id: AT-1765
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1765-add-answer-key-for-deck-genai-system-design-md`
- allowed files: `resources/flashcard-answer-keys/genai-system-design/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck genai-system-design.md`

### AT-1766: Add answer key for deck greedy.md

- id: AT-1766
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1766-add-answer-key-for-deck-greedy-md`
- allowed files: `resources/flashcard-answer-keys/greedy/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck greedy.md`

### AT-1767: Deck greedy: raise to 60 cards with tags (20 detected)

- id: AT-1767
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1766
- branch: `agent-task/at-1767-deck-greedy-raise-to-60-cards-with-tags-20-detecte`
- allowed files: `flashcards/greedy.md`; `resources/flashcard-answer-keys/greedy/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck greedy: raise to 60 cards with tags (20 detected)`

### AT-1768: Add answer key for deck heap-priority-queue.md

- id: AT-1768
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1768-add-answer-key-for-deck-heap-priority-queue-md`
- allowed files: `resources/flashcard-answer-keys/heap-priority-queue/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck heap-priority-queue.md`

### AT-1769: Deck heap-priority-queue: raise to 60 cards with tags (20 detected)

- id: AT-1769
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1768
- branch: `agent-task/at-1769-deck-heap-priority-queue-raise-to-60-cards-with-ta`
- allowed files: `flashcards/heap-priority-queue.md`; `resources/flashcard-answer-keys/heap-priority-queue/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck heap-priority-queue: raise to 60 cards with tags (20 detected)`

### AT-1770: Add answer key for deck hld-concepts.md

- id: AT-1770
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1770-add-answer-key-for-deck-hld-concepts-md`
- allowed files: `resources/flashcard-answer-keys/hld-concepts/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck hld-concepts.md`

### AT-1771: Deck hld-projects: raise to 60 cards with tags (40 detected)

- id: AT-1771
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1771-deck-hld-projects-raise-to-60-cards-with-tags-40-d`
- allowed files: `flashcards/hld-projects.md`; `resources/flashcard-answer-keys/hld-projects/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck hld-projects: raise to 60 cards with tags (40 detected)`

### AT-1772: Add answer key for deck infra-technologies.md

- id: AT-1772
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1772-add-answer-key-for-deck-infra-technologies-md`
- allowed files: `resources/flashcard-answer-keys/infra-technologies/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck infra-technologies.md`

### AT-1773: Deck infra-technologies: raise to 60 cards with tags (56 detected)

- id: AT-1773
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1772
- branch: `agent-task/at-1773-deck-infra-technologies-raise-to-60-cards-with-tag`
- allowed files: `flashcards/infra-technologies.md`; `resources/flashcard-answer-keys/infra-technologies/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck infra-technologies: raise to 60 cards with tags (56 detected)`

### AT-1774: Add answer key for deck lld-concepts.md

- id: AT-1774
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1774-add-answer-key-for-deck-lld-concepts-md`
- allowed files: `resources/flashcard-answer-keys/lld-concepts/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck lld-concepts.md`

### AT-1775: Deck lld-concepts: raise to 60 cards with tags (50 detected)

- id: AT-1775
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1774
- branch: `agent-task/at-1775-deck-lld-concepts-raise-to-60-cards-with-tags-50-d`
- allowed files: `flashcards/lld-concepts.md`; `resources/flashcard-answer-keys/lld-concepts/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck lld-concepts: raise to 60 cards with tags (50 detected)`

### AT-1776: Deck lld-projects: raise to 60 cards with tags (20 detected)

- id: AT-1776
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1776-deck-lld-projects-raise-to-60-cards-with-tags-20-d`
- allowed files: `flashcards/lld-projects.md`; `resources/flashcard-answer-keys/lld-projects/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck lld-projects: raise to 60 cards with tags (20 detected)`

### AT-1777: Deck networking-and-protocols: raise to 60 cards with tags (40 detected)

- id: AT-1777
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1777-deck-networking-and-protocols-raise-to-60-cards-wi`
- allowed files: `flashcards/networking-and-protocols.md`; `resources/flashcard-answer-keys/networking-and-protocols/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck networking-and-protocols: raise to 60 cards with tags (40 detecte`

### AT-1778: Add answer key for deck salary-negotiation.md

- id: AT-1778
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1778-add-answer-key-for-deck-salary-negotiation-md`
- allowed files: `resources/flashcard-answer-keys/salary-negotiation/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck salary-negotiation.md`

### AT-1779: Add answer key for deck sliding-window.md

- id: AT-1779
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1779-add-answer-key-for-deck-sliding-window-md`
- allowed files: `resources/flashcard-answer-keys/sliding-window/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck sliding-window.md`

### AT-1780: Deck sliding-window: raise to 60 cards with tags (20 detected)

- id: AT-1780
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1779
- branch: `agent-task/at-1780-deck-sliding-window-raise-to-60-cards-with-tags-20`
- allowed files: `flashcards/sliding-window.md`; `resources/flashcard-answer-keys/sliding-window/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck sliding-window: raise to 60 cards with tags (20 detected)`

### AT-1781: Add answer key for deck trie.md

- id: AT-1781
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1781-add-answer-key-for-deck-trie-md`
- allowed files: `resources/flashcard-answer-keys/trie/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck trie.md`

### AT-1782: Deck trie: raise to 60 cards with tags (20 detected)

- id: AT-1782
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1781
- branch: `agent-task/at-1782-deck-trie-raise-to-60-cards-with-tags-20-detected`
- allowed files: `flashcards/trie.md`; `resources/flashcard-answer-keys/trie/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck trie: raise to 60 cards with tags (20 detected)`

### AT-1783: Add answer key for deck two-pointers.md

- id: AT-1783
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1783-add-answer-key-for-deck-two-pointers-md`
- allowed files: `resources/flashcard-answer-keys/two-pointers/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck two-pointers.md`

### AT-1784: Deck two-pointers: raise to 60 cards with tags (20 detected)

- id: AT-1784
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1783
- branch: `agent-task/at-1784-deck-two-pointers-raise-to-60-cards-with-tags-20-d`
- allowed files: `flashcards/two-pointers.md`; `resources/flashcard-answer-keys/two-pointers/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck two-pointers: raise to 60 cards with tags (20 detected)`

### AT-1785: Add answer key for deck union-find.md

- id: AT-1785
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705
- branch: `agent-task/at-1785-add-answer-key-for-deck-union-find-md`
- allowed files: `resources/flashcard-answer-keys/union-find/`
- goal: Deck has no answer key. Write keys for every card.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Add answer key for deck union-find.md`

### AT-1786: Deck union-find: raise to 60 cards with tags (20 detected)

- id: AT-1786
- status: PLANNED
- type: docs | wave: W5 | size: M
- depends_on: AT-276, AT-1705, AT-1785
- branch: `agent-task/at-1786-deck-union-find-raise-to-60-cards-with-tags-20-det`
- allowed files: `flashcards/union-find.md`; `resources/flashcard-answer-keys/union-find/`
- goal: Add new question-only cards until there are at least 60, tag difficulty, update every answer key for the added cards; no duplicate questions.
- checks: python3 scripts/check_markdown_links.py `<allowed-markdown-paths>`; python3 scripts/check_readability_style.py `<allowed-markdown-paths>`; manually verify each new example and acceptance item. Run content-inventory and report any expected catalog delta for W9, never label it a pass
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `docs: Deck union-find: raise to 60 cards with tags (20 detected)`
