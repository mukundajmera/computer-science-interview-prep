# ML Generalization in System Design

ML system design interviews often fail when candidates discuss models without discussing how those models behave after deployment. This note focuses on practical generalization signals and intervention strategy, particularly in ML and GenAI systems.

---

## Why Do We Need It

A model is trained on yesterday's data and paid for by tomorrow's users. Offline scores only describe the first. Generalization checks tell you whether the score will carry over, so you find out from a dashboard instead of from a customer complaint or a revenue dip.

They also give you a way to act. When a metric drops, the split between train, validation and online numbers points to the cause: capacity, data quality or a shifted population. That keeps the fix targeted instead of a retrain by default.

---

## What Generalization Means

Generalization is the ability of a model to perform well on unseen production data, not only on training or offline test slices. In both traditional ML and GenAI systems, this means ensuring that a model captures the underlying phenomena without merely memorizing the training set.

### Practical failure modes

1. **Overfitting:** training metrics improve while validation/online metrics degrade. The model has memorized the training data and noise.
2. **Underfitting:** both training and validation metrics remain weak. The model lacks the capacity or the right features to learn the pattern.
3. **Data drift:** input or label distributions shift over time.
4. **Objective mismatch:** model metric improves but product/business metric degrades.

---

## Model Evaluation: Training/Eval Split

Proper evaluation starts with correctly splitting data:
- **Training Set:** Used to update model weights.
- **Validation Set:** Used for hyperparameter tuning and early stopping.
- **Test/Eval Set:** Held-out data used only for final evaluation.

A strict training/eval split prevents the model from "cheating" and gives a realistic estimate of its performance. In GenAI, the "eval split" often takes the form of a "Golden Set" of prompts and expected behaviors (or rubrics).

### Data Leakage

Data leakage occurs when information from outside the training dataset is used to create the model. This often results in overly optimistic performance during evaluation but poor generalization in production.
- **Temporal Leakage:** Predicting the past using data from the future.
- **Feature Leakage:** Using a feature in training that would not be available at inference time.
- **Eval Leakage:** Accidental inclusion of test/eval data in the training set (a major issue for foundational GenAI models trained on web scrapes).

---

## Distribution Shifts

Models degrade when the production data distribution diverges from the training distribution.

### Covariate Shift

Covariate shift happens when the distribution of the input features $P(X)$ changes, but the relationship between the features and the target $P(Y|X)$ remains the same.
- **Example:** A medical diagnosis model trained on data from younger patients is deployed to a hospital with predominantly older patients.
- **Mitigation:** Importance weighting, retraining on new data, or domain adaptation techniques.

### Concept Drift

Concept drift happens when the underlying relationship between inputs and targets $P(Y|X)$ changes over time, even if the input distribution $P(X)$ remains the same.
- **Example:** A spam filter starts failing because spammers invent new tactics, changing the definition of what constitutes "spam". In GenAI, this could be users developing novel jailbreak techniques.
- **Mitigation:** Continuous monitoring, online learning, frequent retraining, and maintaining fresh datasets.

---

## Interview-Ready Diagnostic Flow

1. Confirm business objective and product metric first.
2. Compare train, validation, and online metric deltas.
3. Segment by cohort (region, device, content class, risk band).
4. Check label freshness, leakage risks, and delayed feedback bias.
5. Decide whether issue is model-capacity, data-quality, or policy-threshold related.

---

## Core Techniques

### Capacity and regularization

- Tune model capacity to data scale.
- Use L2/dropout/early stopping to reduce memorization.
- Prefer simpler models when labels are scarce.

### Data-centric improvements

- Improve label quality and consistency.
- Use targeted sampling for rare/important classes.
- Add domain-consistent augmentations where valid.

### Online Evaluation Guardrails

Relying solely on offline evaluation is dangerous. Online guardrails ensure safety during and after deployment.
- **A/B Testing & Canary Releases:** Gradually route traffic to the new model, comparing online metrics against the baseline.
- **Shadow Mode:** Run the new model in parallel with the old one without impacting users, logging its predictions for offline comparison.
- **Continuous Monitoring:** Track distribution shift metrics and operational metrics (latency, error rates).
- **Automated Rollbacks:** Trigger recalibration or automatic rollbacks on breach thresholds (e.g., if toxicity spikes or conversion rate drops).

---

## Common Interview Pitfalls

1. “We will avoid overfitting” without a detection plan.
2. No mention of cohort-level metrics.
3. No guardrails for delayed feedback loops.
4. Treating offline scores as sufficient for launch decisions.

---

## Recommended Follow-Up Questions

- Which online metric would invalidate this model fastest?
- How would you detect covariate shift vs concept drift?
- How do you run safe canaries with rollback criteria?
- How do you prioritize labels when annotation budget is constrained?

---

## When to Use These Checks

- **Before launch:** build a held-out split that matches production, and slice it by the cohorts that matter.
- **After launch:** monitor input distributions and delayed labels, since drift is slow and rarely raises an error.
- **After a change:** rerun slice evaluation when you change the model, the features, the prompt or the data source.
- **In an interview:** use the diagnostic flow when asked why a model that looked good offline underperforms in production.

Skip heavy drift tooling for a one-off analysis or a model that is retrained on every run with fresh labels. A simple holdout check is enough there.

---

## Trade-offs

| Choice | Benefit | Cost |
|--------|---------|------|
| More regularization or a smaller model | Less overfitting, cheaper serving | Can underfit and lose accuracy on hard cases |
| More training data or augmentation | Better coverage of rare cases | Labeling cost; synthetic data can add bias |
| Fine-grained slice evaluation | Finds weak subpopulations | More metrics to track and more noisy small slices |
| Frequent retraining | Follows drift closely | Compute cost and risk of training on bad recent data |
| Tight online guardrails | Quick rollback on harm | More false alarms and slower experiments |

---

## Cross-links

- [Interview Framework](../../../resources/interview-tips/interview-framework.md)
- [LLM Evaluation](../llm-evaluation/)
- [Monitoring & Observability](../../../03-hld-concepts/monitoring-observability/)


## Architecture Diagrams

```mermaid
graph TD;
  A[Production Data] --> B[Distribution Monitor];
  B --> C{Drift Detected?};
  C -- Yes --> D[Trigger Retrain/Eval];
  C -- No --> E[Continue];
```
*Data Drift Monitoring*

```mermaid
graph LR;
  A[Dataset] --> B[Slice 1];
  A --> C[Slice 2];
  B --> D[Eval];
  C --> E[Eval];
```
*Data Slicing Evaluation*

## 📊 Diagrams

- [Drift monitoring loop](../../diagrams/ml_drift.mmd) - shows production data watched by a distribution monitor, with detected drift triggering retraining or re-evaluation.
- [Slice-based evaluation](../../diagrams/ml_slices.mmd) - shows a dataset broken into slices that are each evaluated separately, so weak subpopulations stop hiding inside aggregate metrics.
