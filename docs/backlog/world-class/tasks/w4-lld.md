# W4: Code tracks and tests (lld)

8 tasks, first ID AT-1246, last ID AT-1253 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-1246: LLD: Add java v2-extended track to api-gateway-middleware

- id: AT-1246
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1246-lld-add-java-v2-extended-track-to-api-gateway-midd`
- allowed files: `02-lld-projects/api-gateway-middleware/java/v2-extended/`; `02-lld-projects/api-gateway-middleware/java/tests/`
- goal: No java v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add java v2-extended track to api-gateway-middleware`

### AT-1247: LLD: Add java v3-optimized track to api-gateway-middleware

- id: AT-1247
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: all AT-1245..AT-1246
- branch: `agent-task/at-1247-lld-add-java-v3-optimized-track-to-api-gateway-mid`
- allowed files: `02-lld-projects/api-gateway-middleware/java/v3-optimized/`; `02-lld-projects/api-gateway-middleware/java/tests/`
- goal: No java v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add java v3-optimized track to api-gateway-middleware`

### AT-1248: LLD: Add python v2-extended track to api-gateway-middleware

- id: AT-1248
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1248-lld-add-python-v2-extended-track-to-api-gateway-mi`
- allowed files: `02-lld-projects/api-gateway-middleware/python/v2-extended/`; `02-lld-projects/api-gateway-middleware/python/tests/`
- goal: No python v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/api-gateway-middleware/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v2-extended track to api-gateway-middleware`

### AT-1249: LLD: Add python v3-optimized track to api-gateway-middleware

- id: AT-1249
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1248
- branch: `agent-task/at-1249-lld-add-python-v3-optimized-track-to-api-gateway-m`
- allowed files: `02-lld-projects/api-gateway-middleware/python/v3-optimized/`; `02-lld-projects/api-gateway-middleware/python/tests/`
- goal: No python v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/api-gateway-middleware/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v3-optimized track to api-gateway-middleware`

### AT-1250: LLD: Add java v2-extended track to circuit-breaker-engine

- id: AT-1250
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1250-lld-add-java-v2-extended-track-to-circuit-breaker`
- allowed files: `02-lld-projects/circuit-breaker-engine/java/v2-extended/`; `02-lld-projects/circuit-breaker-engine/java/tests/`
- goal: No java v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add java v2-extended track to circuit-breaker-engine`

### AT-1251: LLD: Add java v3-optimized track to circuit-breaker-engine

- id: AT-1251
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1250
- branch: `agent-task/at-1251-lld-add-java-v3-optimized-track-to-circuit-breaker`
- allowed files: `02-lld-projects/circuit-breaker-engine/java/v3-optimized/`; `02-lld-projects/circuit-breaker-engine/java/tests/`
- goal: No java v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add java v3-optimized track to circuit-breaker-engine`

### AT-1252: LLD: Add python v2-extended track to circuit-breaker-engine

- id: AT-1252
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1252-lld-add-python-v2-extended-track-to-circuit-breake`
- allowed files: `02-lld-projects/circuit-breaker-engine/python/v2-extended/`; `02-lld-projects/circuit-breaker-engine/python/tests/`
- goal: No python v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/circuit-breaker-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v2-extended track to circuit-breaker-engine`

### AT-1253: LLD: Add python v3-optimized track to circuit-breaker-engine

- id: AT-1253
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1252
- branch: `agent-task/at-1253-lld-add-python-v3-optimized-track-to-circuit-break`
- allowed files: `02-lld-projects/circuit-breaker-engine/python/v3-optimized/`; `02-lld-projects/circuit-breaker-engine/python/tests/`
- goal: No python v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 02-lld-projects/circuit-breaker-engine/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v3-optimized track to circuit-breaker-engine`
