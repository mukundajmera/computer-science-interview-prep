# W4: Code tracks and tests (gah)

20 tasks, first ID AT-1487, last ID AT-1506 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-1487: GAH: Add python v2-extended track to ai-search-engine

- id: AT-1487
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1487-gah-add-python-v2-extended-track-to-ai-search-engi`
- allowed files: `06-genai-systems/02-llm-hld-projects/ai-search-engine/python/v2-extended/`; `06-genai-systems/02-llm-hld-projects/ai-search-engine/python/tests/`
- goal: No python v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/ai-search-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v2-extended track to ai-search-engine`

### AT-1488: GAH: Add python v3-optimized track to ai-search-engine

- id: AT-1488
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1487
- branch: `agent-task/at-1488-gah-add-python-v3-optimized-track-to-ai-search-eng`
- allowed files: `06-genai-systems/02-llm-hld-projects/ai-search-engine/python/v3-optimized/`; `06-genai-systems/02-llm-hld-projects/ai-search-engine/python/tests/`
- goal: No python v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/ai-search-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v3-optimized track to ai-search-engine`

### AT-1489: GAH: Add python v2-extended track to fine-tuning-pipeline

- id: AT-1489
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1489-gah-add-python-v2-extended-track-to-fine-tuning-pi`
- allowed files: `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/python/v2-extended/`; `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/python/tests/`
- goal: No python v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v2-extended track to fine-tuning-pipeline`

### AT-1490: GAH: Add python v3-optimized track to fine-tuning-pipeline

- id: AT-1490
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1489
- branch: `agent-task/at-1490-gah-add-python-v3-optimized-track-to-fine-tuning-p`
- allowed files: `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/python/v3-optimized/`; `06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/python/tests/`
- goal: No python v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/fine-tuning-pipeline/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v3-optimized track to fine-tuning-pipeline`

### AT-1491: GAH: Add python v2-extended track to inference-serving-platform

- id: AT-1491
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1491-gah-add-python-v2-extended-track-to-inference-serv`
- allowed files: `06-genai-systems/02-llm-hld-projects/inference-serving-platform/python/v2-extended/`; `06-genai-systems/02-llm-hld-projects/inference-serving-platform/python/tests/`
- goal: No python v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/inference-serving-platform/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v2-extended track to inference-serving-platform`

### AT-1492: GAH: Add python v3-optimized track to inference-serving-platform

- id: AT-1492
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1491
- branch: `agent-task/at-1492-gah-add-python-v3-optimized-track-to-inference-ser`
- allowed files: `06-genai-systems/02-llm-hld-projects/inference-serving-platform/python/v3-optimized/`; `06-genai-systems/02-llm-hld-projects/inference-serving-platform/python/tests/`
- goal: No python v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/inference-serving-platform/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v3-optimized track to inference-serving-platform`

### AT-1493: GAH: Add python v2-extended track to llm-eval-benchmark-platform

- id: AT-1493
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1493-gah-add-python-v2-extended-track-to-llm-eval-bench`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-eval-benchmark-platform/python/v2-extended/`; `06-genai-systems/02-llm-hld-projects/llm-eval-benchmark-platform/python/tests/`
- goal: No python v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/llm-eval-benchmark-platform/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v2-extended track to llm-eval-benchmark-platform`

### AT-1494: GAH: Add python v3-optimized track to llm-eval-benchmark-platform

- id: AT-1494
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1493
- branch: `agent-task/at-1494-gah-add-python-v3-optimized-track-to-llm-eval-benc`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-eval-benchmark-platform/python/v3-optimized/`; `06-genai-systems/02-llm-hld-projects/llm-eval-benchmark-platform/python/tests/`
- goal: No python v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/llm-eval-benchmark-platform/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v3-optimized track to llm-eval-benchmark-platform`

### AT-1495: GAH: Add python v1-basic track to llm-evaluation-safety-platform

- id: AT-1495
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1495-gah-add-python-v1-basic-track-to-llm-evaluation-sa`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/python/v1-basic/`; `06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/python/tests/`
- goal: No python v1-basic folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v1-basic track to llm-evaluation-safety-platform`

### AT-1496: GAH: Add python v2-extended track to llm-evaluation-safety-platform

- id: AT-1496
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1495
- branch: `agent-task/at-1496-gah-add-python-v2-extended-track-to-llm-evaluation`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/python/v2-extended/`; `06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/python/tests/`
- goal: No python v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v2-extended track to llm-evaluation-safety-platform`

### AT-1497: GAH: Add python v3-optimized track to llm-evaluation-safety-platform

- id: AT-1497
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, all AT-1495..AT-1496
- branch: `agent-task/at-1497-gah-add-python-v3-optimized-track-to-llm-evaluatio`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/python/v3-optimized/`; `06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/python/tests/`
- goal: No python v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v3-optimized track to llm-evaluation-safety-platform`

### AT-1498: GAH: Add python v1-basic track to llm-safety-eval-platform

- id: AT-1498
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1498-gah-add-python-v1-basic-track-to-llm-safety-eval-p`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/python/v1-basic/`; `06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/python/tests/`
- goal: No python v1-basic folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v1-basic track to llm-safety-eval-platform`

### AT-1499: GAH: Add python v2-extended track to llm-safety-eval-platform

- id: AT-1499
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1498
- branch: `agent-task/at-1499-gah-add-python-v2-extended-track-to-llm-safety-eva`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/python/v2-extended/`; `06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/python/tests/`
- goal: No python v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v2-extended track to llm-safety-eval-platform`

### AT-1500: GAH: Add python v3-optimized track to llm-safety-eval-platform

- id: AT-1500
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, all AT-1498..AT-1499
- branch: `agent-task/at-1500-gah-add-python-v3-optimized-track-to-llm-safety-ev`
- allowed files: `06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/python/v3-optimized/`; `06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/python/tests/`
- goal: No python v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v3-optimized track to llm-safety-eval-platform`

### AT-1501: GAH: Add python v2-extended track to recommendation-feature-store

- id: AT-1501
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1501-gah-add-python-v2-extended-track-to-recommendation`
- allowed files: `06-genai-systems/02-llm-hld-projects/recommendation-feature-store/python/v2-extended/`; `06-genai-systems/02-llm-hld-projects/recommendation-feature-store/python/tests/`
- goal: No python v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/recommendation-feature-store/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v2-extended track to recommendation-feature-store`

### AT-1502: GAH: Add python v3-optimized track to recommendation-feature-store

- id: AT-1502
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1501
- branch: `agent-task/at-1502-gah-add-python-v3-optimized-track-to-recommendatio`
- allowed files: `06-genai-systems/02-llm-hld-projects/recommendation-feature-store/python/v3-optimized/`; `06-genai-systems/02-llm-hld-projects/recommendation-feature-store/python/tests/`
- goal: No python v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/recommendation-feature-store/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v3-optimized track to recommendation-feature-store`

### AT-1503: GAH: Add python v2-extended track to text-to-sql-assistant

- id: AT-1503
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1503-gah-add-python-v2-extended-track-to-text-to-sql-as`
- allowed files: `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/python/v2-extended/`; `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/python/tests/`
- goal: No python v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v2-extended track to text-to-sql-assistant`

### AT-1504: GAH: Add python v3-optimized track to text-to-sql-assistant

- id: AT-1504
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1503
- branch: `agent-task/at-1504-gah-add-python-v3-optimized-track-to-text-to-sql-a`
- allowed files: `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/python/v3-optimized/`; `06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/python/tests/`
- goal: No python v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/text-to-sql-assistant/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v3-optimized track to text-to-sql-assistant`

### AT-1505: GAH: Add python v2-extended track to voice-assistant

- id: AT-1505
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1505-gah-add-python-v2-extended-track-to-voice-assistan`
- allowed files: `06-genai-systems/02-llm-hld-projects/voice-assistant/python/v2-extended/`; `06-genai-systems/02-llm-hld-projects/voice-assistant/python/tests/`
- goal: No python v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/voice-assistant/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v2-extended track to voice-assistant`

### AT-1506: GAH: Add python v3-optimized track to voice-assistant

- id: AT-1506
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1505
- branch: `agent-task/at-1506-gah-add-python-v3-optimized-track-to-voice-assista`
- allowed files: `06-genai-systems/02-llm-hld-projects/voice-assistant/python/v3-optimized/`; `06-genai-systems/02-llm-hld-projects/voice-assistant/python/tests/`
- goal: No python v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 06-genai-systems/02-llm-hld-projects/voice-assistant/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v3-optimized track to voice-assistant`
