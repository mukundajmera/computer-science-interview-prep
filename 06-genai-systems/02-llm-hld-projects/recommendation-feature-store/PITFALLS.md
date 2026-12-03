# Pitfalls

- Neglecting point-in-time joins, leading to data leakage and artificially high offline metrics that fail online.
- Applying LLM reranking to too many candidates, violating latency budgets.
- Failing to address training-serving skew, resulting in unpredictable online behavior.
- Lack of a coherent cold-start strategy, leading to a poor experience for new users.
- Skipping the filtering step, so deleted or banned items survive into the ranked list the user actually sees.
- Treating cold start as an edge case instead of a permanent condition, given continuous user and catalog churn.


## The Danger of Data Leakage
The most catastrophic pitfall in recommendation systems is data leakage during offline training. If a data scientist uses a standard SQL `JOIN` between the clicks table and the users table, they might inadvertently join a click from 2022 with the user's age in 2024. The model learns from future information. This results in offline metrics that look incredible (e.g., 0.95 AUC) but plummet the moment the model is deployed online. Point-in-time joins are the only defense.

## Feedback Loops and Filter Bubbles
If a system only trains on what it recommends, it creates a feedback loop. If the model thinks a user likes Action movies, it only recommends Action movies. The user clicks them because that's all they see. The model becomes even more confident they only like Action movies. This 'filter bubble' destroys discovery and long-term retention. Random exploration or bandit algorithms must be implemented to inject diversity into the feed.

## Ignoring Position Bias
Items shown higher in the feed get clicked more regardless of relevance, so a click is evidence about placement as much as about preference. A model trained on raw click labels learns position, not taste. The fix is debiasing the labels (for example propensity weighting, or a small randomization budget that reveals true click-through by position) before they are treated as ground truth.


## Extended Technical Analysis

The pitfalls share a root cause: optimizing the offline artifact while losing the online property that mattered.

- Data leakage inflates offline metrics precisely because it cheats on causality; point-in-time joins are the only defense, and they belong in the training pipeline, not in code review folklore.
- Feedback loops are self-reinforcing: every round of training on system-generated impressions narrows what the model can ever learn to recommend.
- Position bias means a click is evidence about placement as much as about preference, so click labels need debiasing before they are treated as ground truth.
