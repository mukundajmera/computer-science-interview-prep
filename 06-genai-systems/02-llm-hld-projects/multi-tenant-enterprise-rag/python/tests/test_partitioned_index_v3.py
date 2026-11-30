import importlib.util
import os
import sys
import unittest


def _load(name, relpath):
    if name in sys.modules:
        return sys.modules[name]
    path = os.path.abspath(os.path.join(os.path.dirname(__file__), relpath))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


v1 = _load("enterprise_rag_v1", "../v1-basic/enterprise_rag.py")
v2 = _load("enterprise_rag_v2", "../v2-extended/enterprise_rag_v2.py")
v3 = _load("partitioned_index_v3", "../v3-optimized/partitioned_index_v3.py")

ALICE_ACLS = ["mktg-leadership", "public"]


def chunk(cid, tenant, content, acls):
    return v1.DocumentChunk(cid, tenant, content, acls)


def corpus():
    docs = [
        chunk("m1", "T-MKTG", "Q4 unreleased campaign strategy",
              ["mktg-leadership"]),
        chunk("m2", "T-MKTG", "public holiday calendar", ["public"]),
        chunk("m3", "T-MKTG", "public brand guidelines", ["public"]),
    ]
    # A large foreign tenant: 50 engineering chunks.
    for index in range(50):
        docs.append(chunk("e%d" % index, "T-ENG",
                          "engineering doc %d" % index, ["eng-staff"]))
    return docs


def build(index_cls):
    embedder = v2.RetryingEmbedder(v2.FakeEmbeddingModel())
    index = index_cls()
    pipeline = v2.IngestionPipeline(embedder, index)
    for doc in corpus():
        pipeline.ingest_chunk(doc)
    service = v2.EnterpriseRAGService(
        index, embedder, v2.FakeCrossEncoderReranker())
    return service, index


class TestPartitionedIndexV3(unittest.TestCase):
    def test_v3_reuses_shared_v2_module(self):
        self.assertIs(v2, v3.v2)

    def test_exact_examined_counts_vs_flat_index(self):
        # Measurable difference, exact operation counts: v2's flat store
        # examines all 53 chunks for the ACL filter; v3 opens only the 3
        # authorized partitions' chunks.
        flat_service, flat = build(v2.ChunkIndex)
        partitioned_service, partitioned = build(v3.TenantPartitionedIndex)
        flat_service.retrieve("campaign", "T-MKTG", ALICE_ACLS)
        partitioned_service.retrieve("campaign", "T-MKTG", ALICE_ACLS)
        self.assertEqual(53, flat.chunks_examined)
        self.assertEqual(3, partitioned.chunks_examined)
        # Distance work is identical: both score only authorized chunks.
        self.assertEqual(flat.distance_computations,
                         partitioned.distance_computations)
        self.assertEqual(3, partitioned.distance_computations)

    def test_results_identical_to_flat_index(self):
        flat_service, _ = build(v2.ChunkIndex)
        partitioned_service, _ = build(v3.TenantPartitionedIndex)
        flat_ids = [c.chunk_id for c in flat_service.retrieve(
            "campaign calendar", "T-MKTG", ALICE_ACLS)]
        partitioned_ids = [c.chunk_id for c in partitioned_service.retrieve(
            "campaign calendar", "T-MKTG", ALICE_ACLS)]
        self.assertEqual(flat_ids, partitioned_ids)
        self.assertEqual({"m1", "m2"}, set(partitioned_ids[:2]))
        self.assertNotIn("e0", partitioned_ids)

    def test_foreign_tenant_partition_never_opened(self):
        service, index = build(v3.TenantPartitionedIndex)
        results = service.retrieve("engineering", "T-MKTG", ALICE_ACLS)
        self.assertTrue(all(c.tenant_id == "T-MKTG" for c in results))
        self.assertEqual(3, index.chunks_examined)

    def test_no_authorized_partition_returns_nothing(self):
        service, index = build(v3.TenantPartitionedIndex)
        results = service.retrieve("campaign", "T-MKTG", ["nonexistent"])
        self.assertEqual([], results)
        self.assertEqual(0, index.chunks_examined)
        self.assertEqual(0, index.distance_computations)

    def test_replacement_cleans_old_partition(self):
        service, index = build(v3.TenantPartitionedIndex)
        moved = chunk("m1", "T-MKTG", "Q4 unreleased campaign strategy v2",
                      ["mktg-all-hands"])
        pipeline = v2.IngestionPipeline(
            v2.RetryingEmbedder(v2.FakeEmbeddingModel()), index)
        pipeline.ingest_chunk(moved)
        # The old acl partition no longer surfaces the chunk.
        old_view = service.retrieve("campaign", "T-MKTG", ALICE_ACLS)
        self.assertNotIn("m1", [c.chunk_id for c in old_view])
        new_view = service.retrieve("campaign", "T-MKTG",
                                    ["mktg-all-hands"])
        self.assertIn("m1", [c.chunk_id for c in new_view])


if __name__ == '__main__':
    unittest.main()
