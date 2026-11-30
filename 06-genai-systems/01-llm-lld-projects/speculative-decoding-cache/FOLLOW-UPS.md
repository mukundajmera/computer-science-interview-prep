# Speculative Decoding: Advanced Follow-Ups

Once the core sequential Speculative Decoding algorithm (the Mandatory Interview Baseline) is implemented and understood, interviewers will often push for architectural extensions that increase the expected value of generated tokens per forward pass. **Note: These are Optional Staff Follow-ups not present in the current baseline implementation, and implementing them is explicitly optional.**

## 1. Tree-Based Speculative Decoding (Speculative Tree Attention)
**The Concept:** Instead of drafting a single linear sequence of $K$ tokens, the draft model generates a tree of possible token paths (e.g., $N$ possible branches). The target model then verifies all paths simultaneously.
**Mechanics (tree attention):**
-   To verify a tree in a single forward pass, the system uses a specialized 2D attention mask (Tree Attention) so that tokens in one branch do not attend to tokens in a mutually exclusive sibling branch.
-   **Why it's better:** In linear speculative decoding, if token $i$ is rejected, tokens $i+1 \dots K$ are entirely discarded, capping the speedup. With a tree, a rejection on one branch does not invalidate alternative parallel branches drafted from the same root. This dramatically increases the probability of finding a long accepted sequence in highly stochastic text generation.

## 2. Speculative Streaming 
**The Concept:** Integrating speculative decoding within a streaming API where partial outputs must be returned to the client in real-time.
**Mechanics (streaming cadence):**
-   Because speculative decoding generates tokens in "chunks" (e.g., yielding 1 to $K+1$ tokens unpredictably per forward pass), the cadence of the stream becomes "bursty" rather than a steady character-by-character flow.
-   A system design must buffer or smoothly interpolate these chunks in the presentation layer (frontend) or carefully manage the network flush intervals so that the bursty output doesn't cause UI stuttering or timeout errors on the client side. 

## 3. Speculative Sampling with Temperature > 0
**The Concept:** Our mathematical proof of distribution preservation holds true, but the dynamics of acceptance change wildly depending on the sampling temperature applied to the model logits.
**Mechanics (temperature dynamics):**
-   **Temperature = 0 (Greedy):** The acceptance probability simplifies to exact matching. If the draft model's `argmax` matches the target model's `argmax`, it is accepted; otherwise, it is rejected.
-   **Temperature > 0 (Stochastic):** The distributions $p_{draft}$ and $p_{target}$ are flattened. This can actually *increase* the acceptance rate of "imperfect" drafts because the target model assigns a non-zero probability to a wider array of tokens, making the ratio $p_{target} / p_{draft}$ higher and more likely to pass the $random \le P_{accept}$ threshold. Candidates should be able to discuss how higher temperature modifies the threshold math in favor of broader acceptance.

## Expected direction per follow-up

1. **Tree-based drafting**: the win is acceptance probability per forward pass, since sibling branches survive a rejection on one path. The cost is mask complexity and larger verification batches; expect the question "what does this do to worst-case VRAM?" and answer in terms of the tree's node count, not the linear K.
2. **Speculative streaming**: the core tension is bursty yields (1 to K+1 tokens per pass) versus a client expecting steady cadence. Buffering in the presentation layer or paced flushes both work; the wrong answer is re-running tokens to smooth the stream, which destroys the speedup.
3. **Temperature effects**: greedy acceptance is exact argmax matching; stochastic acceptance uses the ratio test. Higher temperature flattens both distributions and tends to raise acceptance of imperfect drafts, which candidates should connect back to the `min(1, pt/pd)` threshold math rather than asserting folklore.

## Additional follow-ups to prepare

1. **How do you choose K (draft length)?**
   - *Answer strategy*: K trades draft cost against expected accepted length; too large wastes draft compute on tokens past the first rejection, too small underuses the verification pass. The honest answer is adaptive: track observed acceptance rate and tune K toward the expected acceptance horizon.
2. **Medusa/EAGLE-style heads versus a separate draft model?**
   - *Answer strategy*: Draft heads on the target model eliminate the second model's VRAM and keep draft distribution close to the target, at the cost of training and architecture changes; a separate small model is simpler and model-agnostic.
3. **What breaks speculative decoding's correctness guarantee?**
   - *Answer strategy*: Anything that makes verification non-identical to direct sampling: mismatched tokenizers between draft and target, different sampling parameters, or a residual resampling step that is skipped or approximated.

## Level expectations

- **Mid-level**: the linear algorithm, acceptance ratio, and rejection short-circuit.
- **Senior**: KV-cache prefix-reuse boundary and temperature's effect on acceptance.
- **Staff**: tree attention mechanics, draft-head architectures, and adaptive K.

## Interviewer probes to prepare

- *Probe*: "Token 3 of 5 is rejected. What exactly is kept, resampled, and discarded?"
  - *Response*: Tokens 1-2 are accepted; token 3 is replaced by a residual-resampled token from the adjusted distribution; tokens 4-5 and their KV states are discarded.
- *Probe*: "Why can verification of K tokens cost roughly one forward pass?"
  - *Response*: The K drafted positions are scored in parallel under a causal mask; the target model's cost is one pass over K positions, not K passes.

## Questions to ask back

- "Is the target distribution required to be preserved exactly, or is a small approximation acceptable?"
- "Are draft and target tokenizers guaranteed identical?"
- "What is the deployment's binding constraint: latency, throughput, or VRAM?"
