# Circuit Breaker Engine

State-pattern circuit breaker with an execution wrapper, retry policy, fallback strategy and an injectable clock.

## Versions

| Version | Folder | What it adds |
| --- | --- | --- |
| v1-basic | `java/v1-basic/`, `python/v1-basic/` | Closed, open and half-open states with atomic transitions, immediate retries through `RetryStrategy`, and a single fallback strategy. |
| v2-extended | `java/v2-extended/`, `python/v2-extended/` | Retries with exponential backoff and capped jitter inside the execution wrapper, using an injectable clock, random source and sleeper; a retry is never spent on an OPEN breaker; and an ordered fallback chain whose steps run until one answers. |
| v3-optimized | planned | Not built in this unit yet. |
