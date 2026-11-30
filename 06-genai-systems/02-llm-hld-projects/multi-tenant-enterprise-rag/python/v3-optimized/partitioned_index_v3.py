"""v3-optimized: the metadata-filtered index from DESIGN.md section 7.

The design's latency analysis calls for "highly optimized Vector DB
indices (like HNSW with metadata filtering)": the ACL filter is pushed
into the index structure itself. v3 partitions chunks by (tenant_id,
acl) at ingest time, so a query only ever touches the partitions the
caller is authorized for; v2's flat store examines every chunk and
computes distances over the filtered survivor list.

The measurable difference is exact operation counts: chunks examined
and distance computations per query, counted directly, never wall
time. Results are asserted identical to v2's flat index.
"""

import importlib.util
import os
import sys


def _load(name, relpath):
    if name in sys.modules:
        return sys.modules[name]
    path = os.path.abspath(os.path.join(os.path.dirname(__file__), relpath))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


v2 = _load("enterprise_rag_v2", "../v2-extended/enterprise_rag_v2.py")


class TenantPartitionedIndex(object):
    """ChunkIndex with (tenant_id, acl) partitions as metadata filtering."""

    def __init__(self):
        self.chunks = {}       # chunk_id -> DocumentChunk (authoritative)
        self.bm25 = v2.BM25Index()
        self._partitions = {}  # tenant_id -> {acl -> set(chunk_id)}
        self.distance_computations = 0
        self.chunks_examined = 0

    def add(self, chunk):
        existing = self.chunks.get(chunk.chunk_id)
        if existing is not None:
            self._remove(existing)
        self.chunks[chunk.chunk_id] = chunk
        self.bm25.add(chunk.chunk_id, chunk.content)
        tenant = self._partitions.setdefault(chunk.tenant_id, {})
        for acl in chunk.acl_list:
            tenant.setdefault(acl, set()).add(chunk.chunk_id)

    def _remove(self, chunk):
        self.bm25.remove(chunk.chunk_id)
        tenant = self._partitions.get(chunk.tenant_id, {})
        for acl in chunk.acl_list:
            members = tenant.get(acl, set())
            members.discard(chunk.chunk_id)

    def acl_filter(self, tenant_id, user_acls):
        # Metadata filtering: only authorized partitions are opened.
        tenant = self._partitions.get(tenant_id, {})
        candidate_ids = set()
        for acl in user_acls:
            candidate_ids |= tenant.get(acl, set())
        self.chunks_examined += len(candidate_ids)
        return [self.chunks[cid] for cid in sorted(candidate_ids)
                if not self.chunks[cid].is_deleted]

    def dense_scores(self, query_vector, candidate_ids):
        self.distance_computations += len(candidate_ids)
        return {cid: v2.cosine_similarity(query_vector,
                                          self.chunks[cid].embedding)
                for cid in candidate_ids}
