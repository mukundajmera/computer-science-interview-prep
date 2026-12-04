# Idempotency

Idempotency makes retries safe: a caller repeats a request with the same key and the service does the work once and replays the stored result. This unit pairs the theory with a small idempotency key manager in Java and Python that stores one record per key, rejects a reused key with a different payload, and replays a completed response.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): forms of idempotency, key design, storage and failure behavior.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.
- [Idempotency key flow](./diagrams/idempotency-key-flow.mmd): how a request moves from a new key to a stored response.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 and v3 are named `IdempotencyKeyManagerV2Test` and `IdempotencyKeyManagerV3Test` in Java, and `test_idempotency_key_manager_v2.py` and `test_idempotency_key_manager_v3.py` in Python.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | One record per key with a time to live. A new key starts `IN_PROGRESS`, the same payload replays the stored record, a different payload raises a conflict, and a second call while the first runs raises an in-progress error. |
| v2 | `v2-extended` | Retry after failure: a `FAILED` record with the same payload starts a new `IN_PROGRESS` record with `attempts` raised by one and a fresh time to live. v1 returned the failed record. The clock can be injected so tests control time. |
| v3 | `v3-optimized` | In-progress lease takeover, on top of the v2 retry: an `IN_PROGRESS` record older than the lease (30 seconds by default) is replaced by a new attempt, so a crashed worker does not block the key until the record expires. A late completion from the old worker completes the new attempt. |
