# Interview Q&A: Model Adaptation and LoRA

Questions run junior through staff level. All answers are drawn from this folder's README; wording is original.

## 1. What are the three problems with full fine-tuning? (Junior)
**Answer:**
Full fine-tuning updates every parameter in the model, and that creates three severe trade-offs. Storage explosion: every fine-tuned variant needs a complete copy of the weights - hundreds of gigabytes for a single large model. Catastrophic forgetting: tuning all weights at once risks the model forgetting its pre-trained knowledge. Deployment friction: serving many task-specific models independently demands massive compute, because each model needs its own dedicated GPU memory. Parameter-efficient fine-tuning (PEFT) mitigates all three by freezing the original weights and training only a small number of extra parameters.

## 2. What is LoRA and what hypothesis is it built on? (Junior)
**Answer:**
LoRA (Low-Rank Adaptation) is a dominant PEFT technique built on the hypothesis that the change in model weights during adaptation has a low intrinsic rank. So instead of learning a full update matrix, LoRA represents the update as the product of two small low-rank matrices, A and B, and the adapted weight becomes W = W0 + (alpha/r) * B * A, where W0 stays frozen, r is much smaller than either weight dimension, and alpha is a scaling factor. Only A and B are trained; the base model never changes.

## 3. How much does LoRA actually shrink the parameter count? (Junior)
**Answer:**
A full update of a d-by-k weight matrix needs d times k parameters - roughly d squared when the dimensions are similar. LoRA's two matrices need (d times r) plus (r times k), and because r is very small, that works out to 2rd, which is far less than d squared. The result is a trainable parameter count reduced by thousands of times, which is why LoRA makes adaptation feasible on modest hardware and makes storing hundreds of task variants practical.

## 4. Why is LoRA initialized the way it is? (Senior)
**Answer:**
The initialization guarantees the model starts training behaving exactly like the frozen base model. Matrix A is initialized with a random Gaussian distribution; matrix B is initialized to strictly zero. Because B is zero, the product BA is zero at the start, so the weight update is zero and the initial forward pass matches the pre-trained model exactly - no initial degradation. This matters because a random nonzero update at step zero would start training from a corrupted version of the base model.

## 5. What does the alpha-over-r scaling factor do, and why is it designed that way? (Senior)
**Answer:**
The LoRA update is scaled by alpha divided by r, where alpha acts like a learning-rate multiplier. Dividing by the rank normalizes the scale of the activations, and the payoff is practical: you can change the rank r during hyperparameter tuning without having to significantly retune the base learning rate. Without that normalization, every rank change would force a fresh learning-rate search, making r much more expensive to explore.

## 6. What is the evidence that low-rank adaptation should work at all? (Senior)
**Answer:**
Neural networks are over-parameterized, and their representations live in a lower-dimensional space. If you take a fully fine-tuned weight update matrix and decompose it with singular value decomposition, the spectrum of singular values drops off precipitously - most directions carry almost none of the learned change. That means the essential learning during adaptation has low intrinsic dimensionality. LoRA exploits exactly this: constraining the update to rank r filters out noise and focuses training on the most critical parameter shifts. The SVD spectrum observation is the theoretical justification to cite when asked why LoRA does not just lose information.

## 7. What does QLoRA add on top of LoRA? (Senior)
**Answer:**
QLoRA attacks the memory footprint of the frozen base model during training with three innovations. First, 4-bit NormalFloat (NF4): a quantization data type that is information-theoretically optimal for normally distributed neural network weights, keeping high precision in a 4-bit footprint. Second, double quantization: quantizing the quantization constants themselves, saving roughly another 0.37 bits per parameter without performance loss. Third, paged optimizers: using unified memory to page optimizer states to CPU RAM during memory spikes, preventing out-of-memory errors. Together these make training large models on consumer-grade GPUs feasible.

## 8. How do you serve hundreds of LoRA adapters over one base model in production? (Staff)
**Answer:**
The multi-tenant serving architecture from the README has three pieces. Base model VRAM sharing: the heavy frozen weight matrix loads into GPU memory exactly once, no matter how many tenants exist. Host RAM storage: the hundreds of lightweight adapter weight matrices live in cheap CPU host RAM and are fetched to the GPU dynamically as requests need them. Batched Segmented GEMM (BGMV): when a batch contains requests for different adapters, specialized kernels compute the different adapter multiplications in a single batched operation without padding overhead, keeping GPU utilization high. The strategic point: this architecture is what makes personalized models economically viable for a multi-tenant SaaS platform - the alternative, one full model per tenant in VRAM, is simply impossible at scale.

## 9. What are LoRA's trade-offs, and when would you still choose full fine-tuning? (Staff)
**Answer:**
Three named trade-offs. Memory versus compute: LoRA saves massive memory in training and deployment, but applying unmerged adapters dynamically at inference adds slight compute overhead. Expressivity: for completely novel tasks far outside the pre-trained distribution, the low-rank constraint can limit what the model learns compared to full fine-tuning - that is the case where FFT remains justified. Serving complexity: multi-tenant BGMV serving requires specialized inference engines and adds architectural complexity. So the decision rule: default to LoRA for domain or task specialization and multi-tenant serving; reach for full fine-tuning only when the target behavior is genuinely far from the base distribution and the low-rank bottleneck is demonstrably binding.

## 10. Where does LoRA fit in the broader GenAI system-design picture? (Staff)
**Answer:**
LoRA is the adaptation layer that connects to several neighboring concerns, and a staff answer names the connections. To prompting and agents: LoRA specializes behavior that prompting alone cannot reliably produce, like strict JSON extraction or SQL generation. To LLM-oriented system design: adapters change the capacity math - one base model serves many task variants, so storage and VRAM stop scaling with tenant count. To streaming and KV-cache work: adapter multiplexing and KV cache both compete for the same GPU memory budget. To token economics: LoRA does not change per-token inference economics much, but it changes the fixed cost of offering specialized models at all. The through-line: LoRA turns model specialization from a storage-and-fleet problem into a lightweight adapter-management problem.
