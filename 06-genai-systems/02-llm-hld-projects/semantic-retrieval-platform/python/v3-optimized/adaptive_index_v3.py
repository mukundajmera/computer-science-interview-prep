"""v3-optimized track: the DESIGN.md section 8.16 adaptive index heuristic.

Modern vector DBs pick the retrieval strategy by the size of the
pre-filtered subset relative to the corpus:

- If the ACL-authorized subset is large (e.g. > 10% of the corpus), the
  engine uses the HNSW graph with single-stage filtering: traversal
  visits graph nodes, evaluates the ACL bitset on each, ignores
  unauthorized nodes as candidates, and keeps expanding.
- If the authorized subset is tiny (e.g. < 1% of the corpus), the engine
  abandons the graph entirely and runs a brute-force exact k-NN scan
  over just that subset, which is faster and guarantees perfect recall.

The measurable difference is exact operation counts, never wall time:
graph mode visits every node in the tenant's index (and pays a distance
computation per visited node to navigate), while brute-force mode visits
only the authorized subset. Both modes return identical results, which
the tests assert.
"""

import importlib.util
import os
import sys
from typing import Any, List, Sequence, Tuple

_V1_PATH = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    "v1-basic",
    "retrieval_platform.py",
)


def load_v1():
    existing = sys.modules.get("retrieval_platform")
    if existing is not None:
        return existing
    spec = importlib.util.spec_from_file_location("retrieval_platform", _V1_PATH)
    module = importlib.util.module_from_spec(spec)
    sys.modules["retrieval_platform"] = module
    spec.loader.exec_module(module)
    return module


v1 = load_v1()

# Design constants (section 8.16 thresholds, verbatim).
BRUTE_FORCE_MAX_SUBSET_FRACTION = 0.01
HNSW_MIN_SUBSET_FRACTION = 0.10


class AdaptiveAclIndex:
    """Chooses between single-stage HNSW filtering and brute-force k-NN
    by the authorized-subset fraction, counting exact operations."""

    MODE_BRUTE_FORCE = "brute_force_knn"
    MODE_HNSW_SINGLE_STAGE = "hnsw_single_stage"

    def __init__(self):
        self._chunks: List[Any] = []
        # Exact operation counters for the last search.
        self.nodes_visited = 0
        self.acl_evaluations = 0
        self.distance_computations = 0
        self.last_mode = None

    def insert(self, chunk: Any) -> None:
        self._chunks.append(chunk)

    @staticmethod
    def _authorized(chunk: Any, acl_groups: Sequence[str]) -> bool:
        return not chunk.acl_groups or bool(set(acl_groups).intersection(chunk.acl_groups))

    def _rank(self, candidates: List[Any], query_emb: List[float], top_k: int) -> List[Any]:
        scored = [
            v1.RetrievalResult(
                chunk_id=chunk.chunk_id,
                text=chunk.text,
                score=v1.cosine_similarity(query_emb, chunk.embedding),
                metadata=chunk.metadata,
            )
            for chunk in candidates
        ]
        scored.sort(key=lambda r: (-r.score, r.chunk_id))
        return scored[:top_k]

    def _brute_force(self, subset: List[Any], query_emb: List[float], top_k: int) -> List[Any]:
        # Exact scan over the pre-filtered subset only.
        self.nodes_visited += len(subset)
        self.distance_computations += len(subset)
        return self._rank(subset, query_emb, top_k)

    def _hnsw_single_stage(self, acl_groups: Sequence[str], query_emb: List[float], top_k: int) -> List[Any]:
        # Simulated graph traversal: every node is visited and its ACL
        # bitset evaluated; navigating to a node costs one distance
        # computation; unauthorized nodes are skipped as candidates but
        # traversal continues through them.
        candidates = []
        for chunk in self._chunks:
            self.nodes_visited += 1
            self.acl_evaluations += 1
            self.distance_computations += 1
            if self._authorized(chunk, acl_groups):
                candidates.append(chunk)
        return self._rank(candidates, query_emb, top_k)

    def search(self, query_emb: List[float], top_k: int, acl_groups: Sequence[str]) -> List[Any]:
        self.nodes_visited = 0
        self.distance_computations = 0
        self.acl_evaluations = 0
        if not self._chunks:
            self.last_mode = self.MODE_BRUTE_FORCE
            return []

        subset = [c for c in self._chunks if self._authorized(c, acl_groups)]
        fraction = len(subset) / len(self._chunks)
        if fraction < BRUTE_FORCE_MAX_SUBSET_FRACTION:
            # Tiny subset: abandon the graph, exact k-NN over the subset.
            # The metadata inverted index supplies the subset, so no graph
            # nodes are visited at all.
            self.acl_evaluations += len(self._chunks)
            self.last_mode = self.MODE_BRUTE_FORCE
            return self._brute_force(subset, query_emb, top_k)
        # Large (or middle) subset: HNSW with single-stage filtering is
        # the recall-safe default.
        self.last_mode = self.MODE_HNSW_SINGLE_STAGE
        return self._hnsw_single_stage(acl_groups, query_emb, top_k)
