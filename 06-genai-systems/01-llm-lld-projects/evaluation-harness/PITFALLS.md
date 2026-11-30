## Common pitfalls
1. Over-reliance on exact string matching for generative outputs, leading to false negatives.
2. Inconsistent normalization (casing, punctuation, whitespace) skewing evaluation scores.
3. Division by zero in precision/recall calculations when predicted or ground-truth token sets are empty.
4. Tightly coupling the evaluation harness to live LLM API calls, making offline benchmarking slow and expensive.
5. Inability to evaluate deterministic vs non-deterministic tasks with appropriate threshold tolerances.

## Why these fail interviews
- Fails to recognize the non-deterministic nature of generative AI outputs.
- Inflexible metric implementations that break on real-world test sets.

## Mitigations
- Implement canonical tokenization and text normalization prior to metric evaluation.
- Provide defensive bounds checks for precision, recall, and F1 calculations.
- Use mockable model outputs and decouple dataset evaluation from live network inference.

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Design details](./DESIGN.md)

## Additional pitfalls to prepare

1. **Judge calls without budget control.** *Signal:* evaluation cost scales with suite size and nobody noticed until the bill. *Fix:* cap judge calls per run, cache judge verdicts by content hash, and prefer rule-based metrics where they suffice. *Validation:* a cost fixture asserting judge-call count per suite.
2. **Results accumulated in memory for huge suites.** *Signal:* OOM on the 100k-example benchmark. *Fix:* stream results to storage per shard; keep only aggregate statistics in memory. *Validation:* a memory-bounded run over a large synthetic suite.
3. **One tolerance for all tasks.** *Signal:* CI flakes on generative tasks while deterministic tasks pass trivially. *Fix:* per-metric, per-task tolerance bands recorded with the suite definition. *Validation:* CI fixture where a deterministic task uses exact thresholds and a generative one uses bands.
4. **Normalization applied inconsistently between metric and dataset.** *Signal:* scores shift when the dataset loader changes. *Fix:* one canonical normalization function shared by ingestion and scoring. *Validation:* a fixture comparing scores across two ingestion paths.

## The pattern underneath

Evaluation code is held to a lower standard than production code, and that is the root of most of these: untested metrics, unbounded resources, live dependencies in what should be offline runs. The fix is to treat the harness as production software: mockable models, bounded memory, explicit tolerances, and costs that are measured.

## Review cues

- Is normalization one shared function or reimplemented per metric?
- Are judge calls treated as expensive model calls or as free functions?
- Can the suite run fully offline?

## Recovery moves

- If exact string match is the only metric, ask what a correct answer with different wording scores.
- If CI integration is hand-waved, ask for the tolerance policy per task type.
- If memory is unbounded, ask for the number at 100k examples.

## Pre-submission checklist

- [ ] Canonical normalization shared by ingestion and scoring.
- [ ] Precision/recall/F1 have empty-set guards.
- [ ] Metrics are Strategy-implementations, mockable and offline.
- [ ] Judge calls are budgeted and cached.
- [ ] Tolerances are per task type, not global.

## Level expectations

- **Mid-level**: normalization, empty-set guards, offline mock evaluation.
- **Senior**: per-task tolerances and incremental result writing.
- **Staff**: judge validity measured against human agreement, and harness costs tracked like infrastructure.
