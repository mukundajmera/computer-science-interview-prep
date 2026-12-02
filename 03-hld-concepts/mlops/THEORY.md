# MLOps: Theory for System Design Interviews

## What is it?

MLOps is the set of practices and systems that move a machine learning model from a notebook to a reliable production service and keep it correct afterwards. A model is only one artifact in that system. The rest is data pipelines, feature computation, training jobs, a model registry, a serving tier, and monitoring that closes the loop back to retraining.

Two guides in this folder go deep on single parts: [Feature Store Architecture](feature-store-architecture.md) covers feature consistency, and [LLM Inference Serving Engines](model-inference-serving.md) covers serving cost and latency. This page is the map that connects them.

## Why do we need it?

A model that scored well offline fails in production for reasons that have nothing to do with the algorithm:

- **Training-serving skew.** Features are computed one way in a batch job and another way in the request path, so the model sees inputs it was never trained on.
- **Silent decay.** Code does not change, but the world does. A fraud model trained on last spring's behavior loses recall as attackers adapt, and no exception is raised.
- **No rollback story.** Without versioned models and a registry, "go back to yesterday's model" is a manual, error-prone operation.

MLOps turns these into engineered concerns with owners, metrics, and automation.

## How it works

### The lifecycle loop

1. **Ingest and validate data.** Schema and distribution checks run before data reaches training. Reject a batch that has a column full of nulls instead of training on it.
2. **Compute features once.** Offline (training) and online (serving) paths read from the same feature definitions.
3. **Train and evaluate.** Every run records code version, data snapshot, hyperparameters, and metrics so the result can be reproduced.
4. **Register.** A passing model is stored with its metadata and a lifecycle stage (staging, production, archived).
5. **Deploy gradually.** Shadow, canary, then full rollout.
6. **Monitor and trigger.** Quality and drift signals decide whether to retrain, roll back, or do nothing.

### Deployment strategies

| Strategy | What users see | Use it to learn |
|---|---|---|
| Shadow | Old model's answer; new model scores the same traffic silently | Latency, errors, score distribution, with zero user risk |
| Canary | New model for a small slice, for example 1 percent, then 5, 25, 100 | Real business metrics on a small blast radius |
| A/B test | Two models by random user split | A causal answer to "is it better", not just "is it healthy" |
| Blue/green | Instant switch between two full stacks | Fast rollback when capacity allows two copies |

### Drift and monitoring

- **Data drift:** the input distribution moves. Measure it with a population stability index (PSI) per feature. A common rule of thumb is below 0.1 stable, 0.1 to 0.25 worth watching, above 0.25 investigate.
- **Concept drift:** the relationship between inputs and the label moves. It is only visible once labels arrive, which can take days (a chargeback) or never (an ignored recommendation).
- **Proxy metrics** fill the gap while labels are delayed: score distribution, prediction rate, and feature null rates.

Retraining triggers are usually a mix: a schedule as a floor, plus drift or quality thresholds as an accelerator.

### Worked example: fraud scoring at checkout

Assume 5,000 requests per second at peak and a 50 ms p99 budget for the whole scoring call. Feature fetch from the online store gets about 10 ms, model inference about 15 ms, network and serialization the rest. At 5,000 RPS and 15 ms per inference, Little's Law gives 5,000 x 0.015 = 75 requests in flight, so a fleet of roughly 8 replicas at 10 concurrent requests each, plus headroom, covers it. Shadow the new model for 24 hours (about 430 million scored requests), compare score histograms, then canary at 1 percent while watching the false-positive rate.

## Trade-offs

| Decision | Option A | Option B |
|---|---|---|
| Retrain cadence | Fixed schedule: simple, predictable cost | Drift-triggered: fresher, needs reliable monitoring |
| Serving | Batch scoring: cheap, stale | Online scoring: fresh, needs a low-latency feature path |
| Feature computation | Shared definitions: consistent, platform work up front | Per-team code: fast to start, skew later |
| Rollout | Canary: slow, safe | Big bang: fast, risky |

## When to use

Any model whose output affects revenue, safety, or user experience, and any model retrained more than once.

## When NOT to use

A one-off analysis, a prototype that will not be served, or a model retrained once a year by one person. A full platform there is overhead. A versioned script and a README are enough.

## Common pitfalls

- Evaluating only offline accuracy and never measuring the business metric the model exists for.
- Monitoring service health (latency, errors) but not model quality.
- Retraining automatically with no evaluation gate, so a bad data day ships a bad model.
- Letting the training pipeline and the serving path use different feature code.

## Key Takeaways

- The model is the smallest part of the system. Data, features, and monitoring decide whether it keeps working.
- Make skew impossible by sharing feature definitions, not by testing for it afterwards.
- Roll out with shadow then canary, and always keep the previous version one command away.
- Pair every quality metric with a delayed-label plan, because ground truth often arrives late.

## Related concepts

[Feature Store Architecture](feature-store-architecture.md), [LLM Inference Serving Engines](model-inference-serving.md), [Interview Q&A](INTERVIEW-QA.md), and the [Monitoring & Observability](../monitoring-observability/) overview for the metrics side.

## 📊 Diagrams

- [ML lifecycle loop](./diagrams/ml-lifecycle-loop.mmd) - shows data validation, shared features, training, the registry, staged rollout, and the monitoring signals that feed back into retraining.
