# AI Coding Interview Session Examples

These examples model one AI-enabled coding interview drill: a session moves through phases, logs AI actions and verification steps, and records rubric scores from 1 to 5 on four execution dimensions (approach, control, verification, communication). They sit next to the [design](../DESIGN.md) and the [interview guide](../INTERVIEW-GUIDE.md) for the AI coding copilot problem; the rubric in `RUBRIC.md` scores the design itself and uses different dimensions.

## 🧪 Code versions

Each Python version folder runs on its own and holds the same orchestrator calls (`startSession`, `transitionPhase`, `recordAiAction`, `recordVerificationEvent`, `recordRubricObservation`, `sessionSummary`). The Java `v1-basic` track is the v1 port only: v2 and v3 are Python only, and `java/` has no v2 or v3. Tests for v2 and v3 are `test_guarded_orchestrator_v2.py` and `test_bounded_orchestrator_v3.py`.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `python/v1-basic` | Phase changes, an event log and rubric scores from 1 to 5, with a summary. Any phase can follow any phase. |
| v2 | `python/v2-extended` | Guarded phase transitions: only orientation to implement, implement to verify, verify to implement or optimize, and optimize to verify. An illegal move raises and logs nothing. |
| v3 | `python/v3-optimized` | A bounded event log with running totals: the newest `max_events` events are kept, older ones are counted as dropped, and the summary reads running counts and a rubric sum instead of rescanning. |

## ▶️ Run

From `python/`: `python3 -m pytest tests`, or `python3 v2-extended/guarded_orchestrator.py` and `python3 v3-optimized/bounded_orchestrator.py` for the demos.
