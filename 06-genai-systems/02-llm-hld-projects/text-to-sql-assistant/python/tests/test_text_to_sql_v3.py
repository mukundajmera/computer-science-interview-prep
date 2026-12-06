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


class FixedSqlGenerator(tq.SqlGenerator):
    def __init__(self, sql):
        self._sql = sql

    def generate(self, question, schemas, error_feedback):
        return self._sql


class TestRowLevelSecurityV3(unittest.TestCase):
    def ask(self, sql, tenant):
        service = tq.TextToSqlService(
            retriever=tq.FakeSchemaRetriever(SCHEMAS), generator=FixedSqlGenerator(sql),
            executor=tq.SandboxExecutor(tq.build_demo_warehouse()), max_corrections=0)
        return service.ask("order status", tenant)

    def test_predicate_goes_before_group_order_and_limit_with_exact_text(self):
        f = tq.enforce_row_level_security
        self.assertEqual("SELECT a FROM t WHERE tenant_id = 'acme'", f("SELECT a FROM t;", "acme"))
        self.assertEqual("SELECT a FROM t WHERE (x=1 OR y=2) AND tenant_id = 'acme' ORDER BY a LIMIT 5",
                         f("SELECT a FROM t WHERE x=1 OR y=2 ORDER BY a LIMIT 5", "acme"))
        self.assertEqual("SELECT a, COUNT(*) FROM t WHERE tenant_id = 'acme' GROUP BY a HAVING COUNT(*) > 1",
                         f("SELECT a, COUNT(*) FROM t GROUP BY a HAVING COUNT(*) > 1", "acme"))
        self.assertEqual("SELECT a FROM t WHERE (n = 'order by') AND tenant_id = 'acme'",
                         f("SELECT a FROM t WHERE n = 'order by'", "acme"))

    def test_tail_keywords_inside_parentheses_are_not_the_split_point(self):
        f = tq.enforce_row_level_security
        self.assertEqual("SELECT SUM(total) OVER (ORDER BY total) FROM orders WHERE tenant_id = 'acme'",
                         f("SELECT SUM(total) OVER (ORDER BY total) FROM orders", "acme"))
        self.assertEqual("SELECT COUNT(*) FROM orders WHERE tenant_id = 'acme' HAVING COUNT(*) > 1",
                         f("SELECT COUNT(*) FROM orders HAVING COUNT(*) > 1", "acme"))

    def test_group_by_and_order_by_queries_run_and_are_scoped(self):
        acme = self.ask("SELECT status, COUNT(*) FROM orders GROUP BY status", "acme")
        self.assertIsNone(acme.error)
        self.assertEqual([("pending", 1), ("shipped", 1)], sorted(acme.rows))
        ordered = self.ask("SELECT total FROM orders ORDER BY total", "acme")
        self.assertEqual([(12.0,), (99.5,)], ordered.rows)

    def test_or_in_the_generated_where_cannot_escape_the_tenant(self):
        sql = "SELECT total FROM orders WHERE status = 'shipped' OR status = 'pending'"
        self.assertEqual([(250.0,)], self.ask(sql, "globex").rows)

    def test_quote_in_tenant_id_is_escaped_not_interpolated(self):
        result = self.ask("SELECT total FROM orders", "x' OR '1'='1")
        self.assertEqual("SELECT total FROM orders WHERE tenant_id = 'x'' OR ''1''=''1'", result.sql)
        self.assertEqual([], result.rows)

    def test_comments_and_subselects_are_rejected(self):
        with self.assertRaises(tq.SafetyError):
            tq.enforce_row_level_security("SELECT a FROM t -- x", "acme")
        with self.assertRaises(tq.SafetyError):
            tq.enforce_row_level_security("SELECT a FROM (SELECT a FROM t)", "acme")
        self.assertIsNotNone(self.ask("SELECT total FROM orders /* c */", "acme").error)

    def test_unbalanced_parentheses_cannot_escape_the_wrapped_where(self):
        for sql in ("SELECT * FROM orders WHERE status='shipped') OR (1=1",
                    "SELECT * FROM orders WHERE 1=1) OR tenant_id IN ('globex'",
                    "SELECT * FROM orders WHERE a=1))",
                    "SELECT * FROM orders WHERE (a=1",
                    "SELECT * FROM orders WHERE ((a=1) OR b=2",
                    "SELECT * FROM orders WHERE a=1 ORDER BY (b",
                    "SELECT * FROM orders WHERE a=1 ORDER BY b)"):
            with self.subTest(sql=sql):
                with self.assertRaises(tq.SafetyError):
                    tq.enforce_row_level_security(sql, "acme")
                result = self.ask(sql, "acme")
                self.assertEqual(([], None, "unbalanced parentheses"), (result.rows, result.sql, result.error))

    def test_balanced_and_quoted_parentheses_still_pass(self):
        f = tq.enforce_row_level_security
        self.assertEqual("SELECT * FROM orders WHERE ((a=1) OR (b=2)) AND tenant_id = 'acme'",
                         f("SELECT * FROM orders WHERE (a=1) OR (b=2)", "acme"))
        self.assertEqual("SELECT * FROM orders WHERE (s = ')(') AND tenant_id = 'acme'",
                         f("SELECT * FROM orders WHERE s = ')('", "acme"))

    def test_the_cache_still_keeps_tenants_apart_with_the_rewritten_sql(self):
        service = tq.TextToSqlService(
            retriever=tq.FakeSchemaRetriever(SCHEMAS),
            generator=FixedSqlGenerator("SELECT total FROM orders WHERE status = 'shipped' OR status = 'pending'"),
            executor=tq.SandboxExecutor(tq.build_demo_warehouse()))
        self.assertEqual([(250.0,)], service.ask("order status", "globex").rows)
        self.assertEqual([(99.5,), (12.0,)], service.ask("order status", "acme").rows)
        self.assertEqual([(250.0,)], service.ask("ORDER  status", "globex").rows)


if __name__ == "__main__":
    unittest.main()
