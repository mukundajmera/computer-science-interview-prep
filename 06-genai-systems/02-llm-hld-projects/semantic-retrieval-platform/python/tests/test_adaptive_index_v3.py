"""v3-optimized tests: section 8.16 adaptive HNSW vs brute-force k-NN."""

import importlib.util
import os
import sys
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
PYTHON_DIR = os.path.dirname(HERE)


def _load(name, path):
    existing = sys.modules.get(name)
    if existing is not None:
        return existing
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


v1 = _load("retrieval_platform", os.path.join(PYTHON_DIR, "v1-basic", "retrieval_platform.py"))
v3 = _load("adaptive_index_v3", os.path.join(PYTHON_DIR, "v3-optimized", "adaptive_index_v3.py"))


def _chunk(cid, text, acl):
    return v1.DocumentChunk(
        chunk_id=cid, tenant_id="t1", text=text,
        embedding=v1.EmbeddingService().embed_text(text),
        metadata={}, acl_groups=acl,
    )


def _corpus(n_public, n_secret):
    chunks = [_chunk("pub%d" % i, "public handbook page %d" % i, []) for i in range(n_public)]
    chunks += [_chunk("sec%d" % i, "secret runbook page %d" % i, ["secops"]) for i in range(n_secret)]
    return chunks


class TestAdaptiveAclIndex(unittest.TestCase):
    def test_tiny_subset_uses_brute_force(self):
        # Public chunks are authorized for everyone (v1 ACL semantics), so
        # the tiny subset is the single public chunk in a sea of secret ones.
        index = v3.AdaptiveAclIndex()
        for chunk in _corpus(n_public=1, n_secret=199):
            index.insert(chunk)
        emb = v1.EmbeddingService().embed_text("handbook")
        results = index.search(emb, top_k=5, acl_groups=[])
        self.assertEqual(v3.AdaptiveAclIndex.MODE_BRUTE_FORCE, index.last_mode)
        # 1/200 = 0.5% < 1%: exact scan over the subset only.
        self.assertEqual(200, index.acl_evaluations)
        self.assertEqual(1, index.nodes_visited)
        self.assertEqual(1, index.distance_computations)
        self.assertEqual(["pub0"], [r.chunk_id for r in results])

    def test_large_subset_uses_hnsw_single_stage(self):
        index = v3.AdaptiveAclIndex()
        for chunk in _corpus(n_public=100, n_secret=100):
            index.insert(chunk)
        emb = v1.EmbeddingService().embed_text("runbook")
        index.search(emb, top_k=5, acl_groups=[])
        self.assertEqual(v3.AdaptiveAclIndex.MODE_HNSW_SINGLE_STAGE, index.last_mode)
        self.assertEqual(200, index.nodes_visited)
        self.assertEqual(200, index.distance_computations)

    def test_results_identical_across_modes(self):
        # Same corpus and ACLs, both code paths, identical ordering.
        chunks = _corpus(n_public=2, n_secret=298)
        emb = v1.EmbeddingService().embed_text("handbook page")

        brute = v3.AdaptiveAclIndex()
        for c in chunks:
            brute.insert(c)
        brute_results = brute.search(emb, top_k=2, acl_groups=[])
        self.assertEqual(v3.AdaptiveAclIndex.MODE_BRUTE_FORCE, brute.last_mode)

        hnsw = v3.AdaptiveAclIndex()
        for c in chunks:
            hnsw.insert(c)
        hnsw_results = hnsw._hnsw_single_stage([], emb, 2)

        self.assertEqual(
            [r.chunk_id for r in hnsw_results],
            [r.chunk_id for r in brute_results],
        )
        self.assertEqual({"pub0", "pub1"}, {r.chunk_id for r in brute_results})
        # Brute force visited 2 nodes; graph traversal visited all 300.
        self.assertEqual(2, brute.nodes_visited)
        self.assertEqual(300, hnsw.nodes_visited)

    def test_exactly_one_percent_stays_on_graph(self):
        index = v3.AdaptiveAclIndex()
        for chunk in _corpus(n_public=2, n_secret=198):
            index.insert(chunk)
        # 2/200 = exactly 1%, which is NOT "< 1%".
        index.search(v1.EmbeddingService().embed_text("x"), top_k=1, acl_groups=[])
        self.assertEqual(v3.AdaptiveAclIndex.MODE_HNSW_SINGLE_STAGE, index.last_mode)

    def test_middle_fraction_defaults_to_graph(self):
        index = v3.AdaptiveAclIndex()
        for chunk in _corpus(n_public=10, n_secret=190):
            index.insert(chunk)
        # 5%: between the two documented thresholds; recall-safe default.
        index.search(v1.EmbeddingService().embed_text("x"), top_k=1, acl_groups=[])
        self.assertEqual(v3.AdaptiveAclIndex.MODE_HNSW_SINGLE_STAGE, index.last_mode)

    def test_empty_index_and_small_authorized_corpus(self):
        index = v3.AdaptiveAclIndex()
        self.assertEqual([], index.search([0.1], top_k=3, acl_groups=[]))
        for chunk in _corpus(n_public=0, n_secret=2):
            index.insert(chunk)
        results = index.search(v1.EmbeddingService().embed_text("runbook"), top_k=5, acl_groups=["secops"])
        self.assertEqual(2, len(results))


if __name__ == "__main__":
    unittest.main()
