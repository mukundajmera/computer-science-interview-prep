# API Design

API design defines how clients and services interact. A strong HLD answer keeps the contract short, driven by requirements, and safe under retries and growth. This unit pairs the theory with a small booking API in Java and Python that shows idempotent create and pagination.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): resource contracts, pagination, versioning and retry safety.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.
- [Pagination selection](./diagrams/pagination-selection.mmd) and [versioning evolution flow](./diagrams/versioning-evolution-flow.mmd): the two decision diagrams.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 and v3 are named `VersionedBookingApiV2Test` and `VersionedBookingApiV3Test` in Java, and `test_versioned_booking_api_v2.py` and `test_versioned_booking_api_v3.py` in Python.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | Idempotent create by key, offset pagination, and position-based cursor pagination. |
| v2 | `v2-extended` | A reused idempotency key with a different event or user is rejected instead of silently returning the first booking. |
| v3 | `v3-optimized` | Opaque keyset cursor: the cursor encodes the last sequence number seen, a binary search finds the next page, and a cursor the server did not issue is rejected. The v2 check is kept. |
