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


tq = _load("text_to_sql_v3_cache", "../v3-optimized/text_to_sql.py")

SCHEMAS = [
    tq.TableSchema(name="orders",
                   description="customer orders with order total and status",
                   columns=("order_id", "tenant_id", "total", "status")),
    tq.TableSchema(name="customers",
                   description="customer accounts with name and region",
                   columns=("customer_id", "tenant_id", "name", "region")),
]


class CountingGenerator(tq.FakeSqlGenerator):
    def __init__(self):
        super().__init__({"revenue": "total"})
        self.calls = 0

    def generate(self, question, schemas, error_feedback):
        self.calls += 1
        return super().generate(question, schemas, error_feedback)


def make(max_cache_entries=128):
    generator = CountingGenerator()
    service = tq.TextToSqlService(
        retriever=tq.FakeSchemaRetriever(SCHEMAS), generator=generator,
        executor=tq.SandboxExecutor(tq.build_demo_warehouse()),
        max_cache_entries=max_cache_entries)
    return service, generator


class TestBoundedCacheV3(unittest.TestCase):
    def test_case_and_whitespace_variants_share_one_entry(self):
        service, generator = make()
        first = service.ask("show order revenue", "acme")
        again = service.ask("  Show   ORDER\trevenue ", "acme")
        self.assertFalse(first.cached)
        self.assertTrue(again.cached)
        self.assertEqual(1, generator.calls)
        self.assertEqual(first.rows, again.rows)
        self.assertEqual((service.cache_hits, service.cache_misses), (1, 1))

    def test_tenants_never_share_an_entry(self):
        service, generator = make()
        acme = service.ask("order status", "acme")
        globex = service.ask("order status", "globex")
        self.assertFalse(globex.cached)
        self.assertEqual((2, 1), (len(acme.rows), len(globex.rows)))
        self.assertEqual(2, generator.calls)

    def test_the_oldest_entry_is_evicted_at_the_limit(self):
        service, generator = make(max_cache_entries=2)
        for question in ("order status", "order total", "customer name"):
            service.ask(question, "acme")
        self.assertEqual(3, generator.calls)
        self.assertEqual(2, len(service._cache))
        self.assertFalse(service.ask("order status", "acme").cached)  # evicted, regenerated
        self.assertEqual(4, generator.calls)

    def test_a_hit_refreshes_the_entry_so_it_is_evicted_last(self):
        service, generator = make(max_cache_entries=2)
        service.ask("order status", "acme")
        service.ask("order total", "acme")
        self.assertTrue(service.ask("order status", "acme").cached)  # now most recent
        service.ask("customer name", "acme")  # evicts "order total", not "order status"
        self.assertTrue(service.ask("order status", "acme").cached)
        self.assertFalse(service.ask("order total", "acme").cached)
    def test_similar_tenant_ids_never_share_an_entry(self):
        service, generator = make()
        service.ask("order status", "acme")
        for other in ("ACME", " acme", "acme ", "acmf", "zeta"):
            result = service.ask("order status", other)
            self.assertFalse(result.cached, other)
        self.assertEqual(6, generator.calls)
        self.assertEqual((service.cache_hits, service.cache_misses), (0, 6))
        self.assertTrue(service.ask("order status", "acme").cached)

    def test_a_hit_reports_the_stored_correction_count(self):
        service = tq.TextToSqlService(
            retriever=tq.FakeSchemaRetriever(SCHEMAS),
            generator=tq.BrokenThenFixedGenerator(tq.FakeSqlGenerator({"revenue": "total"})),
            executor=tq.SandboxExecutor(tq.build_demo_warehouse()))
        first = service.ask("show order revenue", "acme")
        again = service.ask("SHOW order revenue", "acme")
        self.assertEqual((first.corrections, first.cached), (1, False))
        self.assertEqual((again.corrections, again.cached), (1, True))
        self.assertEqual(first.sql, again.sql)


    def test_failed_questions_are_not_cached_and_count_as_misses(self):
        service, generator = make()
        failing = tq.TextToSqlService(
            retriever=tq.FakeSchemaRetriever(SCHEMAS),
            generator=tq.BrokenThenFixedGenerator(tq.FakeSqlGenerator()),
            executor=tq.SandboxExecutor(tq.build_demo_warehouse()), max_corrections=0)
        self.assertIsNotNone(failing.ask("order status", "acme").error)
        self.assertEqual(0, len(failing._cache))
        self.assertEqual((failing.cache_hits, failing.cache_misses), (0, 1))
    def test_words_are_not_merged_and_a_cap_of_one_works(self):
        service, generator = make(max_cache_entries=1)
        service.ask("order status", "acme")
        self.assertFalse(service.ask("orderstatus", "acme").cached)  # a different question
        self.assertEqual(2, generator.calls)
        self.assertEqual(1, len(service._cache))
        self.assertTrue(service.ask("orderstatus", "acme").cached)

    def test_the_default_cache_holds_many_questions(self):
        generator = CountingGenerator()
        service = tq.TextToSqlService(
            retriever=tq.FakeSchemaRetriever(SCHEMAS), generator=generator,
            executor=tq.SandboxExecutor(tq.build_demo_warehouse()))  # default cache size
        for question in ("order status", "order total", "customer name", "customer region"):
            service.ask(question, "acme")
        self.assertTrue(all(service.ask(q, "acme").cached for q in
                            ("order status", "order total", "customer name", "customer region")))
        self.assertEqual(4, generator.calls)


    def test_validation_and_defaults(self):
        with self.assertRaises(ValueError) as ctx:
            make(max_cache_entries=0)
        self.assertEqual("max_cache_entries must be positive", str(ctx.exception))
        self.assertEqual(128, tq.DEFAULT_CACHE_ENTRIES)
        service, _ = make()
        self.assertEqual((0, 0), (service.cache_hits, service.cache_misses))
        with self.assertRaises(ValueError):
            service.ask("   ", "acme")

    def test_a_cached_answer_is_a_copy(self):
        service, _ = make()
        service.ask("order total", "acme")
        hit = service.ask("order total", "acme")
        hit.rows.append(("tampered",))
        self.assertNotIn(("tampered",), service.ask("order total", "acme").rows)

    def test_v1_behavior_is_unchanged(self):
        service, _ = make()
        result = service.ask("show order revenue", "acme")
        self.assertIn("SELECT total FROM orders", result.sql)
        self.assertIn("tenant_id = 'acme'", result.sql)
        self.assertEqual([(99.5,), (12.0,)], result.rows)


if __name__ == "__main__":
    unittest.main()
