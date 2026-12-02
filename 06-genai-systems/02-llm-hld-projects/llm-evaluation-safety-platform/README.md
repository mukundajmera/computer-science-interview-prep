# ⚠️ Deprecated

This legacy project has been consolidated into the definitive, industry-grade [LLM Evaluation & Benchmark Platform](../llm-eval-benchmark-platform/). 

Please refer to the new directory for the unified architecture covering offline regression, online safety, RAG triad, and ELO benchmarking.

## Status

| Item | State |
|------|-------|
| Project | Deprecated, consolidated into [LLM Evaluation & Benchmark Platform](../llm-eval-benchmark-platform/) |
| Development | None. New work goes to the successor |
| Code track | None in this directory |
| Kept for | Historical context and the concern-to-successor mapping in [DESIGN](./DESIGN.md) |

## What this project was

An offline evaluation and benchmarking platform: it ran evaluation suites against candidate models outside the request path and kept historical results for comparison. Its distinguishing focus versus its sibling (llm-safety-eval-platform) was depth of offline analytics rather than real-time intervention.

## Why it was retired

The unified platform absorbed offline regression, online safety, RAG triad scoring, and ELO benchmarking into one architecture, removing duplicated judge integrations and metric definitions.

## Reading this directory

- [DESIGN](./DESIGN.md): the legacy design notes, kept for historical context, with a mapping of each concern to its successor location.
- For any current work, start from the [LLM Evaluation & Benchmark Platform](../llm-eval-benchmark-platform/) instead.

## Interview note

If an interviewer asks about this space, describe the consolidated platform. Mentioning the split history is useful color: it shows why judge infrastructure and metric definitions were unified, and what the offline-versus-online split used to look like.

## Timeline of the consolidation

- This project and its sibling (llm-safety-eval-platform) began as separate efforts: one offline, one online.
- Over time the duplicated judge integrations, policy definitions, and result schemas drifted, making cross-track comparisons unreliable.
- The consolidation into the benchmark platform merged the infrastructure while preserving both tracks: offline regression and online safety.

## What survived the move

- The offline-versus-online distinction survives as tracks within the unified platform, not as separate services.
- Historical evaluation records were retained; always read them through the successor's comparison views for consistent metric definitions.

## Frequently asked

- **Can I still run this legacy platform?** No active development or support; use the successor.
- **Are old results still valid?** As historical record, yes; for decisions, re-run on the successor so metric definitions match.
- **Where do new evaluation features go?** The successor project, exclusively.

## Glossary

- **Offline evaluation:** scoring a model against a fixed suite, outside the live request path.
- **Historical comparison:** contrasting scores across runs, models, or suite versions over time.
- **Successor platform:** the unified [LLM Evaluation & Benchmark Platform](../llm-eval-benchmark-platform/).

## Directory contents

- `DESIGN.md`: legacy design notes, scope history, and migration mapping.
- `README.md`: this file.

## For contributors

- Do not add features here; open work in the successor project.
- Do not delete this directory; the historical record is referenced by earlier write-ups.
- Corrections to the historical record (wrong dates, wrong scope descriptions) are welcome and should be small.

## Provenance of this notice

The deprecation decision is recorded by this README and the matching one in the sibling project. The expanded sections were added to make the legacy scope legible without reviving the project; they describe history, not a roadmap.

## Related reading

- [LLM Evaluation & Benchmark Platform](../llm-eval-benchmark-platform/README.md): the active project.
- The other legacy project's README: same consolidation, opposite track.

*Historical record: read for context, cite with care.*
