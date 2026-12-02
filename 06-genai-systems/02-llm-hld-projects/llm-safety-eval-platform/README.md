# ⚠️ Deprecated

This legacy project has been consolidated into the definitive, industry-grade [LLM Evaluation & Benchmark Platform](../llm-eval-benchmark-platform/). 

Please refer to the new directory for the unified architecture covering offline regression, online safety, RAG triad, and ELO benchmarking.

## Status

| Item | State |
|------|-------|
| Project | Deprecated, consolidated into [LLM Evaluation & Benchmark Platform](../llm-eval-benchmark-platform/) |
| Development | None. New work goes to the successor |
| Code track | None in this directory |
| Kept for | Historical context, the real-time flow diagrams and the concern-to-successor mapping in [DESIGN](./DESIGN.md) |

## What this project was

A real-time safety evaluation platform: it screened prompts and model outputs during inference to block harmful content, sitting in the live request path. Its distinguishing focus versus its sibling (llm-evaluation-safety-platform) was online intervention rather than offline benchmarking and historical analytics.

## Why it was retired

The unified platform absorbed online safety alongside offline regression, RAG triad scoring, and ELO benchmarking, keeping one judge infrastructure and one policy definition instead of two.

## Reading this directory

- [DESIGN](./DESIGN.md): the legacy design notes with the real-time flow diagrams, kept for historical context.
- For any current work, start from the [LLM Evaluation & Benchmark Platform](../llm-eval-benchmark-platform/) instead.

## Interview note

If an interviewer asks about real-time safety, describe the consolidated platform's online track. The legacy split is useful color: real-time intervention has a latency and fail-policy posture that offline benchmarking does not, which is why the two started as separate projects.

## Timeline of the consolidation

- This project and its sibling (llm-evaluation-safety-platform) began as separate efforts: one online, one offline.
- The split forced every judge improvement to be implemented twice, once per latency posture, and the two diverged.
- The consolidation into the benchmark platform merged the infrastructure while preserving both postures as tracks.

## What survived the move

- The real-time safety track retains its latency and fail-policy requirements inside the unified platform.
- The offline track retained the deep analytics; nothing in the merge removed either posture's requirements.

## Frequently asked

- **Can I still deploy this legacy platform?** No active development or support; use the successor's online track.
- **Do the old flow diagrams still describe production?** They describe the legacy design intent; the successor's docs describe the current system.
- **Where do new safety policies go?** The successor project, exclusively.

## Glossary

- **Real-time safety evaluation:** screening prompts and outputs during inference, inside the request path.
- **Fail policy:** what the system does when the safety layer itself fails; fail-open serves, fail-closed refuses.
- **Successor platform:** the unified [LLM Evaluation & Benchmark Platform](../llm-eval-benchmark-platform/).

## Directory contents

- `DESIGN.md`: legacy design notes, the reconstructed flow diagrams, and migration notes.
- `README.md`: this file.

## For contributors

- Do not add features here; open work in the successor project.
- Do not delete this directory; the historical record is referenced by earlier write-ups.
- Corrections to the historical record are welcome and should be small.

## Provenance of this notice

The deprecation decision is recorded by this README and the matching one in the sibling project. The expanded sections were added to make the legacy scope legible without reviving the project; they describe history, not a roadmap.

## Related reading

- [LLM Evaluation & Benchmark Platform](../llm-eval-benchmark-platform/README.md): the active project.
- The other legacy project's README: same consolidation, opposite track.

*Historical record: read for context, cite with care, and design in the successor.*
