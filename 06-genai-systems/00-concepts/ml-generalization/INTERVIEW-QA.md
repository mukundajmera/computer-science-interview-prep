# Interview Q&A: ML Generalization in System Design

Questions run junior through staff level. All answers are drawn from this folder's README; wording is original.

## 1. What does generalization mean in an ML system? (Junior)
**Answer:**
Generalization is the ability of a model to perform well on unseen production data, not only on training or offline test slices. The model should capture the underlying phenomena rather than memorize the training set. It matters in interviews because candidates lose the room when they discuss models without discussing how those models behave after deployment - generalization is the bridge between a model that looks good offline and a system that works in production.

## 2. Name the four practical failure modes of generalization. (Junior)
**Answer:**
Overfitting: training metrics improve while validation and online metrics degrade - the model memorized the training data and its noise. Underfitting: both training and validation metrics stay weak - the model lacks the capacity or the right features. Data drift: input or label distributions shift over time. Objective mismatch: the model metric improves but the product or business metric degrades. Being able to recite these with a detection signal for each is the junior baseline.

## 3. What is data leakage, and what are its three forms? (Junior)
**Answer:**
Data leakage is when information from outside the training dataset is used to create the model, producing overly optimistic evaluation numbers that collapse in production. Temporal leakage: predicting the past using data from the future. Feature leakage: training on a feature that would not be available at inference time. Eval leakage: test or eval data accidentally included in training - a major issue for foundational GenAI models trained on web scrapes. The defense starts with a strict train/validation/test split, where the test set is touched only for final evaluation.

## 4. How do covariate shift and concept drift differ, and how do you mitigate each? (Senior)
**Answer:**
Covariate shift: the input distribution P(X) changes while the relationship P(Y|X) stays the same - a diagnosis model trained on younger patients deployed to a hospital with mostly older patients. Mitigate with importance weighting, retraining on new data, or domain adaptation. Concept drift: the relationship P(Y|X) itself changes even though inputs look the same - spammers inventing new tactics, or users developing novel jailbreak techniques against an LLM system. Mitigate with continuous monitoring, online learning, frequent retraining, and fresh datasets. The diagnostic difference: covariate shift shows up in input-distribution monitors; concept drift shows up as degrading outcomes on stable-looking inputs.

## 5. Walk through the interview-ready diagnostic flow when a deployed model degrades. (Senior)
**Answer:**
Five steps from the README. First confirm the business objective and product metric - degradation is defined against those, not against a model metric. Second, compare train, validation, and online metric deltas to localize where performance diverges. Third, segment by cohort - region, device, content class, risk band - because aggregates hide failing slices. Fourth, check label freshness, leakage risks, and delayed feedback bias. Fifth, classify the issue as model-capacity, data-quality, or policy-threshold related, since each has a different fix. The flow's value is that it converts "the model got worse" into a named, fixable cause.

## 6. What online evaluation guardrails should exist around a model launch? (Senior)
**Answer:**
Four from the README. A/B testing and canary releases: gradually route traffic to the new model while comparing online metrics against the baseline. Shadow mode: run the new model in parallel with the old one without affecting users, logging its predictions for offline comparison. Continuous monitoring: track distribution-shift metrics plus operational metrics like latency and error rates. Automated rollbacks: trigger recalibration or rollback on breach thresholds - for example if toxicity spikes or conversion drops. Relying solely on offline evaluation is dangerous; these guardrails are what make a launch survivable.

## 7. What are the main levers when a model overfits or underfits? (Senior)
**Answer:**
Two families of techniques. Capacity and regularization: tune model capacity to data scale, use L2, dropout, and early stopping to reduce memorization, and prefer simpler models when labels are scarce. Data-centric improvements: improve label quality and consistency, use targeted sampling for rare or important classes, and add domain-consistent augmentations where valid. The judgment call is which family to reach for: overfitting with plentiful data points to regularization; weak metrics with scarce or noisy labels point to data work first.

## 8. Offline metrics improved after your change, but a business metric dropped. Diagnose. (Staff)
**Answer:**
This is objective mismatch, one of the four failure modes: the model metric improved while the product or business metric degraded. Work the diagnostic flow. Confirm which business objective the model serves and which product metric proxies it - the offline gain may be on a metric that no longer tracks the objective. Segment by cohort, because an aggregate business drop is often one failing slice. Check delayed feedback: online product impact can lag the change, so confirm the drop is real and sustained rather than launch noise. Then decide: if the proxy metric decoupled from the objective, fix the metric or the training objective - retraining the model harder will not close a gap that lives in the objective definition.

## 9. How do you run a safe canary for a model update, end to end? (Staff)
**Answer:**
Start with shadow mode: run the candidate in parallel, log predictions, and compare offline against the incumbent without user impact. Then canary: route a small traffic slice to the candidate while monitoring cohort-level online metrics - aggregate-only monitoring is a named interview pitfall. Define rollback criteria before the canary starts, not during it: breach thresholds on the metrics that matter (toxicity, conversion, latency, error rate) wired to automated rollback. Guard against delayed feedback loops - if the model's outputs change the future data you measure it on, a short canary can look clean while the loop degrades. Finally, carry a cohort-level readout into the launch decision; an offline score alone is not sufficient grounds to ship.

## 10. What follow-up questions should you expect after presenting a generalization strategy? (Staff)
**Answer:**
The README lists the four the interviewer will reach for. "Which online metric would invalidate this model fastest?" - have a named metric and a breach threshold ready, not a category. "How would you detect covariate shift versus concept drift?" - input-distribution monitors versus degrading outcomes on stable inputs, with the different mitigations for each. "How do you run safe canaries with rollback criteria?" - shadow first, small slice, pre-committed thresholds, automated rollback. "How do you prioritize labels when annotation budget is constrained?" - targeted sampling of rare and important classes, and label-quality work over raw volume. The pitfall list is the inverse study guide: no "we will avoid overfitting" without a detection plan, no missing cohort metrics, no unguarded feedback loops, no offline-only launch decisions.
