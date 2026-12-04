# Large Blob Handling

Large blobs should not pass through application servers as one request. The client splits the blob into chunks, uploads them under a session, asks which chunks are still missing, and the server checks the whole blob against its checksum before it stores it. This unit pairs the theory with a small chunked upload session in Java and Python.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): direct upload, chunking, resumable uploads and integrity checks.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.
- [Direct upload and download](./diagrams/direct-upload-and-download.mmd): how a blob moves between client, storage and the service.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 and v3 are named `ChunkedBlobUploaderV2Test` and `ChunkedBlobUploaderV3Test` in Java, and `test_chunked_blob_uploader_v2.py` and `test_chunked_blob_uploader_v3.py` in Python.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | An upload session that takes chunks in any order, reports the missing chunk indexes, and checks the SHA-256 of the assembled blob on completion. |
| v2 | `v2-extended` | Per-chunk integrity: `upload_chunk` (`uploadChunk` in Java) can take the chunk's SHA-256 and rejects a corrupt chunk at once, without storing it, so the client re-sends only that chunk instead of finding the damage at completion. |
| v3 | `v3-optimized` | Idle-session expiry on top of the v2 check: a session with no accepted chunk for longer than the TTL (one hour by default) is dropped and raises "Session expired", and `cleanup` drops all idle sessions so abandoned uploads do not hold memory. The clock can be injected. |
