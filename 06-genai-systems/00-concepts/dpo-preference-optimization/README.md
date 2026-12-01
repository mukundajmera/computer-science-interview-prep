---
minutes: 30
difficulty: 3
tags:
  - genai
  - alignment
---
# Concept: Preference Alignment (RLHF, PPO, DPO)

## 1. Where Preference Alignment Fits

A production LLM usually goes through three training stages. Pretraining teaches language and knowledge from raw text. Supervised fine-tuning (SFT) teaches the instruction-following format from demonstrations. Preference alignment is the third stage: it teaches the model which of two acceptable answers a human would rather get.

This stage exists because "correct" is often the wrong target. Two answers can both be factually right, yet one is clearer, safer, or better formatted. Preference data captures exactly that distinction, and the alignment stage optimizes for it.

## 2. Reward Modeling from Preference Pairs

The classical pipeline (popularized by InstructGPT, Ouyang et al., 2022) starts by collecting comparisons: for a prompt $x$, a rater picks the better of two sampled answers, producing a chosen answer $y_w$ and a rejected answer $y_l$.

A reward model $r(x, y)$ is then trained so that chosen answers score higher than rejected ones, using the Bradley-Terry preference model:

`P(y_w preferred over y_l) = sigmoid(r(x, y_w) - r(x, y_l))`

Training minimizes the negative log-likelihood of the human choices. The reward model is a learned stand-in for human judgment: once trained, it can score answers nobody rated.

## 3. PPO-Based RLHF, Conceptually

With a reward model in hand, the language model (the policy $\pi$) is fine-tuned with reinforcement learning. PPO (Schulman et al., 2017) is the standard optimizer. The objective balances two forces:

- **Maximize reward:** sample answers from the policy and push up the probability of ones the reward model scores highly.
- **Stay near the reference:** a KL-divergence penalty against a frozen copy of the SFT model (the reference model $\pi_{ref}$) keeps the policy from drifting into degenerate text that exploits the reward model.

RLHF with PPO is powerful but operationally heavy: it needs the policy, the reference model, the reward model, and usually a value model in memory at once, plus a sampling loop inside training.

## 4. Direct Preference Optimization (DPO)

DPO (Rafailov et al., 2023) removes the explicit reward model entirely. The key insight is that the optimal RLHF policy has a closed-form relationship with its reward function, so the reward can be re-parameterized in terms of the policy itself and the frozen reference model. The result is a single supervised-style loss over preference pairs:

`Loss = -log sigmoid( beta * [ (log pi(y_w|x) - log pi_ref(y_w|x)) - (log pi(y_l|x) - log pi_ref(y_l|x)) ] )`

Each term:

- `log pi(y|x)`: the log-probability the current policy assigns to an answer.
- `log pi_ref(y|x)`: the same for the frozen reference model. The difference is how far the policy has moved from the reference on that answer.
- `beta`: a temperature that controls how strongly the policy may diverge from the reference. Larger beta means more conservatism.
- The whole bracket is the *implicit reward margin*: how much more the policy prefers the chosen answer over the rejected one, relative to the reference. The loss pushes this margin up.

In plain words: increase the policy's relative preference for chosen answers and decrease it for rejected ones, measured against the frozen SFT model. No reward model, no sampling loop, no RL machinery.

## 5. Worked Example

Assumptions: one preference pair, beta = 0.1, and log-probabilities already computed:

- Chosen answer $y_w$: `log pi(y_w|x) = -2.0`, `log pi_ref(y_w|x) = -2.5`, so the policy moved +0.5 from the reference.
- Rejected answer $y_l$: `log pi(y_l|x) = -3.0`, `log pi_ref(y_l|x) = -2.2`, so the policy moved -0.8.

The implicit reward margin is `0.5 - (-0.8) = 1.3`. Scaled by beta: `0.1 * 1.3 = 0.13`.

`Loss = -log sigmoid(0.13) = -log(0.5325) ≈ 0.63`

If training later increases the beta-scaled margin to 1.3, the loss falls to `-log sigmoid(1.3) ≈ 0.24`. As the margin grows the loss approaches 0, which means the policy prefers chosen answers over rejected ones by a wide margin relative to the reference - exactly what the preference data specifies. The beta-scaled scale matters: at beta = 0.1, a beta-scaled margin of 1.3 requires a raw log-probability margin of 13, so in practice margins and losses move gradually.

## 6. Data Needs

- **Preference pairs over demonstrations:** both RLHF and DPO consume (prompt, chosen, rejected) triples, not single gold answers.
- **Prompt coverage:** pairs should cover the prompts the product actually sees, including adversarial and boundary cases.
- **Rater quality:** inconsistent or hurried raters cap the achievable quality; the reward model or DPO loss faithfully learns rater noise.
- **On-policy freshness (RLHF):** PPO works best with pairs sampled from a recent policy, so data collection repeats as the policy improves. DPO is more tolerant of static, offline datasets.

## 7. Failure Modes

- **Reward hacking (RLHF):** the policy finds answers that score high with the reward model without being better - longer responses, flattery, confident formatting. The KL penalty exists precisely to bound this.
- **Over-optimization:** pushing too hard against a proxy metric degrades true quality (Goodhart's law). Measured as gold-human-rated quality rising then falling as optimization steps increase.
- **Length and style bias:** raters and reward models often prefer longer or more confident answers, and both pipelines inherit the bias.
- **Distribution shift (DPO):** because DPO trains offline on fixed pairs, a policy that drifts far from the data's sampling policy can degrade in ways online RLHF would catch. Very small beta values amplify this.
- **Reference collapse:** if the reference model is weak, both methods anchor to a weak starting point; alignment improves preferences, not missing knowledge.

## 8. When to Choose Which

- **Choose DPO** when you have a static preference dataset, limited infrastructure, and want a stable supervised-style training loop. This is the default for most open-source alignment work today.
- **Choose PPO-based RLHF** when you can run online sampling, need to optimize a reward that preference pairs alone cannot express (for example a programmatic verifier), or are pushing the last few points of quality at scale.
- **Consider neither** when the gap is knowledge or format, not preference: fix SFT data first. Alignment cannot teach facts the base model lacks.
- **Variants:** IPO, KTO and others adjust the DPO loss shape or drop the need for pairs; treat them as incremental refinements and evaluate on your own data before adopting.

## Trade-offs: DPO Versus PPO-Based RLHF

| Dimension | DPO | PPO-based RLHF |
|-----------|-----|----------------|
| Models in memory during training | Policy and a frozen reference model | Policy, reference, reward model, and usually a value model |
| Training loop | One supervised-style pass over stored preference pairs | Repeated rounds of sampling, scoring, and policy updates |
| Data | Static, offline (prompt, chosen, rejected) triples | Fresh samples from the current policy, scored by the reward model |
| Main tuning knob | `beta`, plus the learning rate | The KL coefficient, clipping range, reward scaling, and sampling settings |
| Stability | Usually steady, close to ordinary fine-tuning | Sensitive to reward scaling and hyperparameters, and needs more babysitting |
| Reward flexibility | Only what preference pairs express | Any scalar reward, including a programmatic verifier |
| Exploration | None beyond the dataset | The policy can find answers the dataset never contained, good or bad |
| Cost and effort | Lower: closer to an SFT job | Higher: more GPU memory, more code, more moving parts |

The cost of DPO's simplicity is that it learns only from the answers in the dataset. If those answers came from a very different model, the training signal can be weak or misleading, so check the dataset's sampling policy as well as its size.

## 9. 60-90 Second Answer

"Preference alignment is the stage after SFT that teaches a model which of two good answers humans prefer. The classical pipeline trains a reward model on preference pairs with a Bradley-Terry objective, then optimizes the policy against it with PPO, with a KL penalty to a frozen reference model to stop reward hacking. DPO gets the same effect without the reward model: it re-parameterizes the reward through the policy and reference log-probabilities, giving one supervised loss - minus log sigmoid of beta times the margin between how much the policy prefers the chosen versus the rejected answer, relative to the reference.

"Concretely, if the policy moved +0.5 on the chosen answer and -0.8 on the rejected one, the margin is 1.3, and at beta 0.1 the loss is about 0.63. DPO is simpler and more stable, so it is the default offline choice; PPO-based RLHF still wins when you need online sampling or a non-preference reward. The big failure modes are reward hacking, over-optimization, and inheriting rater biases like preferring longer answers."

## Architecture Diagrams

The first diagram is the classical pipeline with a separate reward model. The second shows how DPO folds the reward model into the loss. Both start from the same SFT model and the same preference pairs.

```mermaid
flowchart LR
    SFT["SFT model"] --> Ref["Frozen reference model"]
    Pairs["Preference pairs: prompt, chosen, rejected"] --> RM["Train reward model with Bradley-Terry loss"]
    RM --> Score["Reward model scores samples"]
    SFT --> Policy["Policy model, starts as a copy of SFT"]
    Policy --> Sample["Sample answers for prompts"]
    Sample --> Score
    Score --> PPO["PPO update: maximize reward minus KL penalty"]
    Ref --> PPO
    PPO --> Policy
    Policy --> Aligned["Aligned model"]
```
*RLHF with PPO. The loop between policy, sampling, scoring and update repeats for many rounds.*

```mermaid
flowchart LR
    SFT2["SFT model"] --> Ref2["Frozen reference model"]
    SFT2 --> Policy2["Policy model, starts as a copy of SFT"]
    Pairs2["Preference pairs: prompt, chosen, rejected"] --> Loss["DPO loss: beta times the margin of policy-versus-reference log-probability, chosen over rejected"]
    Policy2 --> Loss
    Ref2 --> Loss
    Loss --> Update["Gradient update to the policy"]
    Update --> Policy2
    Policy2 --> Aligned2["Aligned model"]
```
*DPO. No reward model and no sampling loop: each step reads stored pairs and scores them under both models.*

## 10. Cross-links

- GenAI concepts: [Fine-Tuning & Adaptation](../fine-tuning-and-adaptation/), [Model Adaptation & LoRA](../model-adaptation-lora/), [LLM Evaluation](../llm-evaluation/)
- Classical concepts: [Monitoring & Observability](../../../03-hld-concepts/monitoring-observability/)
- GenAI HLD projects: [LLM Evaluation & Safety Platform](../../02-llm-hld-projects/llm-evaluation-safety-platform/), [Fine-Tuning Pipeline](../../02-llm-hld-projects/fine-tuning-pipeline/)
