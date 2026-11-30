# W4: Code tracks and tests (gal)

3 tasks, first ID AT-1484, last ID AT-1486 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-1484: GAL: Add python v1-basic track to conversation-memory-store

- id: AT-1484
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1484-gal-add-python-v1-basic-track-to-conversation-memo`
- allowed files: `06-genai-systems/01-llm-lld-projects/conversation-memory-store/python/v1-basic/`; `06-genai-systems/01-llm-lld-projects/conversation-memory-store/python/tests/`
- goal: No python v1-basic folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/conversation-memory-store/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v1-basic track to conversation-memory-store`

### AT-1485: GAL: Add python v2-extended track to conversation-memory-store

- id: AT-1485
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1484
- branch: `agent-task/at-1485-gal-add-python-v2-extended-track-to-conversation-m`
- allowed files: `06-genai-systems/01-llm-lld-projects/conversation-memory-store/python/v2-extended/`; `06-genai-systems/01-llm-lld-projects/conversation-memory-store/python/tests/`
- goal: No python v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/conversation-memory-store/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v2-extended track to conversation-memory-store`

### AT-1486: GAL: Add python v3-optimized track to conversation-memory-store

- id: AT-1486
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, all AT-1484..AT-1485
- branch: `agent-task/at-1486-gal-add-python-v3-optimized-track-to-conversation`
- allowed files: `06-genai-systems/01-llm-lld-projects/conversation-memory-store/python/v3-optimized/`; `06-genai-systems/01-llm-lld-projects/conversation-memory-store/python/tests/`
- goal: No python v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/01-llm-lld-projects/conversation-memory-store/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v3-optimized track to conversation-memory-store`
