# W4: Code tracks and tests (hld)

15 tasks, first ID AT-1254, last ID AT-1268 (checkpoints may be interleaved). Global rules and the PR template are in [../README.md](../README.md). Each task is one branch, one commit and one PR; touch only the listed files.

### AT-1254: HLD: Add java v1-basic track to distributed-tracing-system

- id: AT-1254
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1254-hld-add-java-v1-basic-track-to-distributed-tracing`
- allowed files: `04-hld-projects/distributed-tracing-system/java/v1-basic/`; `04-hld-projects/distributed-tracing-system/java/tests/`
- goal: No java v1-basic folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add java v1-basic track to distributed-tracing-system`

### AT-1255: HLD: Add java v2-extended track to distributed-tracing-system

- id: AT-1255
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1254
- branch: `agent-task/at-1255-hld-add-java-v2-extended-track-to-distributed-trac`
- allowed files: `04-hld-projects/distributed-tracing-system/java/v2-extended/`; `04-hld-projects/distributed-tracing-system/java/tests/`
- goal: No java v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add java v2-extended track to distributed-tracing-system`

### AT-1256: HLD: Add java v3-optimized track to distributed-tracing-system

- id: AT-1256
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, all AT-1254..AT-1255
- branch: `agent-task/at-1256-hld-add-java-v3-optimized-track-to-distributed-tra`
- allowed files: `04-hld-projects/distributed-tracing-system/java/v3-optimized/`; `04-hld-projects/distributed-tracing-system/java/tests/`
- goal: No java v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add java v3-optimized track to distributed-tracing-system`

### AT-1257: HLD: Add python v1-basic track to distributed-tracing-system

- id: AT-1257
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1257-hld-add-python-v1-basic-track-to-distributed-traci`
- allowed files: `04-hld-projects/distributed-tracing-system/python/v1-basic/`; `04-hld-projects/distributed-tracing-system/python/tests/`
- goal: No python v1-basic folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 04-hld-projects/distributed-tracing-system/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v1-basic track to distributed-tracing-system`

### AT-1258: HLD: Add python v2-extended track to distributed-tracing-system

- id: AT-1258
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1257
- branch: `agent-task/at-1258-hld-add-python-v2-extended-track-to-distributed-tr`
- allowed files: `04-hld-projects/distributed-tracing-system/python/v2-extended/`; `04-hld-projects/distributed-tracing-system/python/tests/`
- goal: No python v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 04-hld-projects/distributed-tracing-system/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v2-extended track to distributed-tracing-system`

### AT-1259: HLD: Add python v3-optimized track to distributed-tracing-system

- id: AT-1259
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, all AT-1257..AT-1258
- branch: `agent-task/at-1259-hld-add-python-v3-optimized-track-to-distributed-t`
- allowed files: `04-hld-projects/distributed-tracing-system/python/v3-optimized/`; `04-hld-projects/distributed-tracing-system/python/tests/`
- goal: No python v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 04-hld-projects/distributed-tracing-system/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v3-optimized track to distributed-tracing-system`

### AT-1260: HLD: Add java v1-basic track to distributed-workflow-orchestrator

- id: AT-1260
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1260-hld-add-java-v1-basic-track-to-distributed-workflo`
- allowed files: `04-hld-projects/distributed-workflow-orchestrator/java/v1-basic/`; `04-hld-projects/distributed-workflow-orchestrator/java/tests/`
- goal: No java v1-basic folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add java v1-basic track to distributed-workflow-orchestrator`

### AT-1261: HLD: Add java v2-extended track to distributed-workflow-orchestrator

- id: AT-1261
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1260
- branch: `agent-task/at-1261-hld-add-java-v2-extended-track-to-distributed-work`
- allowed files: `04-hld-projects/distributed-workflow-orchestrator/java/v2-extended/`; `04-hld-projects/distributed-workflow-orchestrator/java/tests/`
- goal: No java v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add java v2-extended track to distributed-workflow-orchestrator`

### AT-1262: HLD: Add java v3-optimized track to distributed-workflow-orchestrator

- id: AT-1262
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, all AT-1260..AT-1261
- branch: `agent-task/at-1262-hld-add-java-v3-optimized-track-to-distributed-wor`
- allowed files: `04-hld-projects/distributed-workflow-orchestrator/java/v3-optimized/`; `04-hld-projects/distributed-workflow-orchestrator/java/tests/`
- goal: No java v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add java v3-optimized track to distributed-workflow-orchestrator`

### AT-1263: HLD: Add java v1-basic track to social-graph-engine-tao

- id: AT-1263
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1263-hld-add-java-v1-basic-track-to-social-graph-engine`
- allowed files: `04-hld-projects/social-graph-engine-tao/java/v1-basic/`; `04-hld-projects/social-graph-engine-tao/java/tests/`
- goal: No java v1-basic folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add java v1-basic track to social-graph-engine-tao`

### AT-1264: HLD: Add java v2-extended track to social-graph-engine-tao

- id: AT-1264
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1263
- branch: `agent-task/at-1264-hld-add-java-v2-extended-track-to-social-graph-eng`
- allowed files: `04-hld-projects/social-graph-engine-tao/java/v2-extended/`; `04-hld-projects/social-graph-engine-tao/java/tests/`
- goal: No java v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add java v2-extended track to social-graph-engine-tao`

### AT-1265: HLD: Add java v3-optimized track to social-graph-engine-tao

- id: AT-1265
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, all AT-1263..AT-1264
- branch: `agent-task/at-1265-hld-add-java-v3-optimized-track-to-social-graph-en`
- allowed files: `04-hld-projects/social-graph-engine-tao/java/v3-optimized/`; `04-hld-projects/social-graph-engine-tao/java/tests/`
- goal: No java v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 scripts/check_java_all_compile.py (or javac into /tmp on the touched folder); python3 scripts/check_java_smoke.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add java v3-optimized track to social-graph-engine-tao`

### AT-1266: HLD: Add python v1-basic track to social-graph-engine-tao

- id: AT-1266
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-276, AT-1245
- branch: `agent-task/at-1266-hld-add-python-v1-basic-track-to-social-graph-engi`
- allowed files: `04-hld-projects/social-graph-engine-tao/python/v1-basic/`; `04-hld-projects/social-graph-engine-tao/python/tests/`
- goal: No python v1-basic folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 04-hld-projects/social-graph-engine-tao/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v1-basic track to social-graph-engine-tao`

### AT-1267: HLD: Add python v2-extended track to social-graph-engine-tao

- id: AT-1267
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, AT-1266
- branch: `agent-task/at-1267-hld-add-python-v2-extended-track-to-social-graph-e`
- allowed files: `04-hld-projects/social-graph-engine-tao/python/v2-extended/`; `04-hld-projects/social-graph-engine-tao/python/tests/`
- goal: No python v2-extended folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 04-hld-projects/social-graph-engine-tao/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v2-extended track to social-graph-engine-tao`

### AT-1268: HLD: Add python v3-optimized track to social-graph-engine-tao

- id: AT-1268
- status: PLANNED
- type: code | wave: W4 | size: L
- depends_on: AT-1245, all AT-1266..AT-1267
- branch: `agent-task/at-1268-hld-add-python-v3-optimized-track-to-social-graph`
- allowed files: `04-hld-projects/social-graph-engine-tao/python/v3-optimized/`; `04-hld-projects/social-graph-engine-tao/python/tests/`
- goal: No python v3-optimized folder detected. First resolve equivalent version names. Implement only a meaningful next track from the previous track (see PITFALLS/FOLLOW-UPS), with deterministic success, boundary and failure tests. Document the behavioral difference in module comments, and keep public contracts compatible.
- checks: python3 -m pytest -p no:cacheprovider 04-hld-projects/social-graph-engine-tao/python -q (N>0 passed); Python 3.8 ast parse of touched files; python3 scripts/check_python38_syntax.py
- completion: attach actual command output, positive test count where applicable, and a scoped diff; record a justified exception instead of padding or duplicate implementation.
- commit: `feat: Add python v3-optimized track to social-graph-engine-tao`
