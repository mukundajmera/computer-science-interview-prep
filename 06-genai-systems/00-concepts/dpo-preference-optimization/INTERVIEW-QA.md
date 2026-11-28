# Interview Q&A: Preference Alignment (RLHF, PPO, DPO)

## 1. What problem does preference alignment solve that SFT does not?
**Answer:**
SFT teaches the instruction-following format from demonstrations: one gold answer per prompt. But many prompts have several acceptable answers that differ in helpfulness, tone, safety, or clarity. Preference alignment uses comparisons between answers - which of two is better - to optimize the model toward the qualities demonstrations alone cannot express. SFT gets you a model that follows instructions; alignment makes its judgment match human preferences on borderline cases.

## 2. Explain the reward model in RLHF. What data trains it and with what objective?
**Answer:**
The reward model is trained on preference triples: a prompt $x$, a chosen answer $y_w$, and a rejected answer $y_l$, where a human rater picked the better answer. It outputs a scalar score $r(x, y)$ and is trained with the Bradley-Terry model: the probability that $y_w$ is preferred is `sigmoid(r(x, y_w) - r(x, y_l))`, and training maximizes the log-likelihood of the observed human choices. Once trained, it scores new answers without human raters, which is what makes RL optimization possible.

## 3. Walk through PPO-based RLHF at a conceptual level. Why the KL penalty?
**Answer:**
The policy generates answers, the reward model scores them, and PPO updates the policy to increase the probability of high-reward answers. Two extra pieces keep this stable: a value model estimates expected reward to reduce gradient variance, and a KL-divergence penalty against a frozen copy of the SFT model (the reference) stops the policy from drifting into degenerate text that exploits reward model weaknesses. Without the KL term, the policy quickly finds reward hacks - answers that score high but read poorly, like excessive length or formulaic flattery.

## 4. How does DPO eliminate the reward model?
**Answer:**
DPO starts from the observation that the optimal RLHF policy has a closed-form relationship with its reward function: the reward can be written in terms of the policy's log-probabilities relative to the reference model. Substituting that relationship into the Bradley-Terry preference objective removes the reward model entirely. What remains is one supervised-style loss over preference pairs involving only the policy and the frozen reference: no sampling loop, no value model, no RL infrastructure.

## 5. Write out the DPO loss and explain each term.
**Answer:**
`Loss = -log sigmoid( beta * [ (log pi(y_w|x) - log pi_ref(y_w|x)) - (log pi(y_l|x) - log pi_ref(y_l|x)) ] )`
- `log pi(y|x)`: log-probability the current policy assigns to an answer.
- `log pi_ref(y|x)`: the same for the frozen reference; the difference measures how far the policy has moved on that answer.
- The bracket is the implicit reward margin: how much more the policy prefers chosen over rejected, relative to the reference.
- `beta`: temperature controlling how far the policy may diverge from the reference; larger beta is more conservative.
- Minimizing the loss increases the margin: chosen answers get relatively more likely, rejected ones relatively less.

## 6. Compute the DPO loss for a concrete preference pair.
**Answer:**
Assume beta = 0.1. For the chosen answer, `log pi = -2.0` and `log pi_ref = -2.5`, so the policy moved +0.5. For the rejected answer, `log pi = -3.0` and `log pi_ref = -2.2`, so it moved -0.8. The margin is `0.5 - (-0.8) = 1.3`; beta-scaled it is 0.13. The loss is `-log sigmoid(0.13) = -log(0.5325) ≈ 0.63`. If training raises the beta-scaled margin to 1.3, the loss drops to about 0.24; it approaches 0 as the policy's relative preference for chosen answers grows.

## 7. Compare DPO and PPO-based RLHF. When would you pick each?
**Answer:**
DPO: offline, stable, simple supervised loop over a fixed pair dataset; no reward model to hack and far less infrastructure. Pick it as the default when you have static preference data and limited training infrastructure. PPO-based RLHF: online, can optimize rewards that pairs cannot express (like a programmatic verifier for code or math), and can squeeze out more quality at scale, but it is fragile and expensive. Pick it when you can run sampling inside training and need a non-preference reward. In both cases, fix SFT data first if the gap is knowledge or format rather than preference.

## 8. What is reward hacking, and how do the two pipelines differ in exposure to it?
**Answer:**
Reward hacking is the policy exploiting imperfections in the reward model - producing answers that score high without being better, such as longer or more confidently formatted text. PPO-based RLHF is directly exposed because it optimizes the learned reward; the KL penalty is the main defense. DPO has no explicit reward model, but the equivalent failure is overfitting the preference pairs: the implicit reward is derived from the same noisy rater judgments, and small beta values let the policy drift far from the reference while chasing pair accuracy. Both inherit rater biases like length preference.

## 9. What data do you need for preference alignment, and what makes it good?
**Answer:**
Both pipelines need (prompt, chosen, rejected) triples. Quality factors: prompts should match the real production distribution including boundary and adversarial cases; raters need clear guidelines and inter-rater consistency checks because the objective faithfully learns rater noise; pairs should be reasonably on-policy - sampled from a model close to the current policy - which matters more for PPO than for DPO. Volume helps less than coverage and consistency; a small clean dataset beats a large noisy one.

## 10. What is over-optimization, and how would you detect it in practice?
**Answer:**
Over-optimization is Goodhart's law applied to alignment: as you optimize the proxy (reward model score or pair accuracy) harder, true human-rated quality first rises, then falls. Detect it by holding out a gold human evaluation set - or a strong independent judge - and rating model outputs at increasing numbers of training steps. The proxy metric keeps improving while the gold metric turns down; the peak of the gold curve is where to stop. Practical mitigations: early stopping on gold evals, conservative beta or KL strength, and refreshing the reward model or pair data as the policy moves.
